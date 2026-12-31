package com.michele.eurocoins.ui.regular

import kotlinx.coroutines.flow.first
import com.michele.eurocoins.data.findCoins
import com.michele.eurocoins.data.findRows
import com.michele.eurocoins.data.Excerpt
import com.michele.eurocoins.data.DescriptionIndexes
import com.michele.eurocoins.data.SearchVocabularies
import com.michele.eurocoins.data.YearOption
import com.michele.eurocoins.data.searchShortcuts
import com.michele.eurocoins.data.searchQuery
import com.michele.eurocoins.data.SearchQuery
import com.michele.eurocoins.data.matchesQuery
import com.michele.eurocoins.data.CoinRepository
import com.michele.eurocoins.data.Coin
import com.michele.eurocoins.ui.browse.KEY_SEARCH
import com.michele.eurocoins.ui.components.SearchExtras
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.DenominationRow
import com.michele.eurocoins.data.Progress
import com.michele.eurocoins.data.REGULAR_DENOMINATIONS
import com.michele.eurocoins.data.RegularAllGroup
import com.michele.eurocoins.data.RegularAllOrder
import com.michele.eurocoins.data.RegularCollectionEntry
import com.michele.eurocoins.data.RegularCollectionItem
import com.michele.eurocoins.data.RegularIssueRepository
import com.michele.eurocoins.data.RegularIssueSeries
import com.michele.eurocoins.data.allDenominationRows
import com.michele.eurocoins.data.denominationProgress
import com.michele.eurocoins.data.denominationRows
import com.michele.eurocoins.data.displayCountry
import com.michele.eurocoins.data.flagEmojiForCountry
import com.michele.eurocoins.data.matchesAllQuery
import com.michele.eurocoins.data.ownsAnyQuality
import com.michele.eurocoins.data.regularProgress
import com.michele.eurocoins.data.stableKey
import com.michele.eurocoins.ui.browse.CompletionFilter
import com.michele.eurocoins.ui.browse.matches
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** L'ordine è quello dei segmenti: Denominations al posto di Years, come in Commemorative (Years / Countries / All). */
enum class RegularBrowseMode { DENOMINATIONS, COUNTRIES, ALL }

/** [paese] è la chiave stabile usata per navigare, [name] il nome mostrato. */
data class RegularIssueCountryCardData(
    val paese: String,
    val name: String,
    val flag: String,
    val seriesCount: Int,
    val progress: Progress,
)

/** [taglio] è la chiave ("2 euro") usata per navigare e da mostrare; [progress] sulle righe di tutti i paesi. */
data class DenominationCardData(val taglio: String, val progress: Progress)

/** Ordine e filtro delle tre schede; ognuna ha i suoi, così cambiando scheda non si perdono. */
data class RegularGridPrefs(
    /** true = A → Z (default); false = Z → A. */
    val countriesAscending: Boolean = true,
    /** true = dal più grande (2 euro → 1 cent, default); false = dal più piccolo. */
    val denominationsLargestFirst: Boolean = true,
    val countriesCompletion: CompletionFilter = CompletionFilter.ALL,
    val denominationsCompletion: CompletionFilter = CompletionFilter.ALL,
    val allOrder: RegularAllOrder = RegularAllOrder(),
    val allOwnership: OwnershipFilter = OwnershipFilter.ALL,
    /** Vuoto = nessun vincolo; altrimenti la riga deve avere almeno un'annata in una di queste qualità. */
    val allQualities: Set<CoinQuality> = emptySet(),
) {
    /** Le pillole dei filtri accesi. */
    val countriesFilter: String? get() = countriesCompletion.activeLabel
    val denominationsFilter: String? get() = denominationsCompletion.activeLabel
    val allFilter: String? get() = allOwnership.activeLabel
}

data class RegularIssuesUiState(
    val mode: RegularBrowseMode = RegularBrowseMode.COUNTRIES,
    val prefs: RegularGridPrefs = RegularGridPrefs(),
    /** false finché il dataset non è stato letto e raggruppato: la griglia resta trasparente finché non arriva. */
    val loaded: Boolean = false,
    val countries: List<RegularIssueCountryCardData> = emptyList(),
    val denominations: List<DenominationCardData> = emptyList(),
    /** Righe della scheda All dopo il filtro (una per serie e taglio). */
    val all: List<DenominationRow> = emptyList(),
    /** Tutti i paesi, in ordine di nome e senza filtro: per le scorciatoie della ricerca. */
    val countryKeys: List<String> = emptyList(),
    /** Il catalogo intero, per le parole delle descrizioni. */
    val series: List<RegularIssueSeries> = emptyList(),
)

/** Le righe trovate dalla ricerca [query], con il filtro e l'ordine della scheda All. */
data class RegularFoundState(
    val query: String = "",
    val rows: List<DenominationRow> = emptyList(),
    /** Quante delle ultime [rows] sono state trovate solo nella descrizione del taglio. */
    val described: Int = 0,
    /** Per quelle, la frase della descrizione con la parola cercata. */
    val excerpts: Map<DenominationRow, Excerpt> = emptyMap(),
    val extras: SearchExtras = SearchExtras(),
)

/**
 * Catalogo Regular Issues: tre schede, Countries (la griglia dei paesi, con ricerca, ordine e filtro
 * di completamento come in Commemorative), Denominations (una card per taglio, con il suo avanzamento
 * su tutti i paesi) e All (tutte le righe di tutti i tagli in un elenco, come All di Commemorative:
 * l'unico posto dove cercare una moneta precisa o filtrare "Missing" su tutto il catalogo).
 */
class RegularIssuesViewModel(
    private val repository: RegularIssueRepository,
    /** Solo per contare cosa la ricerca troverebbe nell'altro catalogo. */
    private val commemorative: CoinRepository,
    /** La ricerca scritta sta qui: Android può chiudere l'app in sottofondo, e riaprendola si ritrovano i risultati. */
    private val savedState: SavedStateHandle,
    /** Aperto dalle Commemorative con una ricerca già scritta. */
    startQuery: String = "",
    /** Scheda che si apre per prima, scelta in Impostazioni: letta una volta alla creazione, come in `BrowseViewModel`. */
    initialMode: RegularBrowseMode = RegularBrowseMode.COUNTRIES,
    /** Si apre sulla scheda All già su "Owned" (da Statistics, "Your collection": tocco su Regular Issues). */
    startOwned: Boolean = false,
) : ViewModel() {

    private val mode = MutableStateFlow(if (startOwned) RegularBrowseMode.ALL else initialMode)
    private val prefs = MutableStateFlow(
        if (startOwned) RegularGridPrefs(allOwnership = OwnershipFilter.OWNED) else RegularGridPrefs(),
    )

    val uiState: StateFlow<RegularIssuesUiState> = combine(
        repository.series,
        repository.collectionItems,
        mode,
        prefs,
    ) { series, collection, currentMode, p -> buildState(series, collection, currentMode, p) }
        // Raggruppamenti e progressi su ~330 righe: fuori dal thread principale.
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialState())

    init {
        // Come nelle commemorative: la prima ricerca non deve aspettare le parole delle descrizioni.
        viewModelScope.launch(Dispatchers.Default) {
            val series = repository.series.first()
            DescriptionIndexes.ofRegular(series)
            SearchVocabularies.of(commemorative.coins.first(), series)
        }
    }

    val query: StateFlow<String> = savedState.getStateFlow(KEY_SEARCH, startQuery)

    fun onQueryChange(value: String) {
        savedState[KEY_SEARCH] = value
    }

    val found: StateFlow<RegularFoundState> = combine(uiState, commemorative.coins, query, ::search)
        .flowOn(Dispatchers.Default)
        // Aperta con la ricerca già scritta: i risultati ci sono dal primo fotogramma, senza passare dalle schede.
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), commemorative.coinsNow?.let { search(uiState.value, it, query.value) } ?: RegularFoundState())

    private fun search(state: RegularIssuesUiState, coins: List<Coin>, text: String): RegularFoundState {
        if (text.isBlank() || !state.loaded) return RegularFoundState()
        val wanted = searchQuery(text)
        fun inRows(query: SearchQuery) = findRows(state.all, query) { DescriptionIndexes.ofRegular(state.series) }
        fun inCoins(query: String) = findCoins(coins, searchQuery(query, withSeries = false)) { DescriptionIndexes.ofCoins(coins) }.all.size
        val found = inRows(wanted)
        val otherCount = inCoins(text)
        return RegularFoundState(
            query = text,
            rows = found.all,
            described = found.described.size,
            excerpts = found.excerpts(),
            extras = SearchExtras(
                shortcuts = searchShortcuts(wanted, countries = state.countryKeys, tagli = REGULAR_DENOMINATIONS),
                otherCount = otherCount,
                // Con un filtro acceso le righe sono già meno: il consiglio è toglierlo, non riscrivere la parola.
                suggestion = if (found.all.isNotEmpty() || otherCount > 0 || state.prefs.allFilter != null) null
                else SearchVocabularies.of(coins, state.series).suggest(text, wanted.words) { inRows(searchQuery(it)).all.isNotEmpty() || inCoins(it) > 0 },
            ),
        )
    }

    private fun initialState(): RegularIssuesUiState {
        val series = repository.seriesNow
        val collection = repository.collectionNow
        return if (series != null && collection != null) {
            buildState(series, collection, mode.value, prefs.value)
        } else {
            RegularIssuesUiState(mode = mode.value)
        }
    }

    private fun buildState(
        series: List<RegularIssueSeries>,
        collection: List<RegularCollectionItem>,
        currentMode: RegularBrowseMode,
        p: RegularGridPrefs,
    ): RegularIssuesUiState {
        val countries = series
            .groupBy { it.paese }
            .map { (paese, list) ->
                RegularIssueCountryCardData(
                    paese = paese,
                    name = list.first().displayCountry(),
                    flag = flagEmojiForCountry(paese),
                    seriesCount = list.size,
                    progress = list.regularProgress(collection),
                )
            }
            .filter { it.progress.matches(p.countriesCompletion) }
            .let { list -> if (p.countriesAscending) list.sortedBy { it.name } else list.sortedByDescending { it.name } }
        val rows = denominationRows(series, collection)
        val denominations = REGULAR_DENOMINATIONS
            .map { DenominationCardData(it, rows[it].orEmpty().denominationProgress()) }
            .filter { it.progress.matches(p.denominationsCompletion) }
            .let { list -> if (p.denominationsLargestFirst) list.asReversed() else list }
        val all = allDenominationRows(rows, p.allOrder)
            .filter { p.allOwnership == OwnershipFilter.ALL || (p.allOwnership == OwnershipFilter.OWNED) == it.owned }
            .filter { it.ownsAnyQuality(p.allQualities) }
        return RegularIssuesUiState(
            mode = currentMode,
            prefs = p,
            loaded = true,
            countries = countries,
            denominations = denominations,
            all = all,
            series = series,
            countryKeys = series.distinctBy { it.paese }.sortedBy { it.displayCountry() }.map { it.paese },
        )
    }

    fun onModeChange(newMode: RegularBrowseMode) {
        mode.value = newMode
    }

    fun setCountriesAscending(value: Boolean) = prefs.update { it.copy(countriesAscending = value) }
    fun setDenominationsLargestFirst(value: Boolean) = prefs.update { it.copy(denominationsLargestFirst = value) }
    fun setCountriesCompletion(value: CompletionFilter) = prefs.update { it.copy(countriesCompletion = value) }
    fun setDenominationsCompletion(value: CompletionFilter) = prefs.update { it.copy(denominationsCompletion = value) }

    fun resetCountriesOrder() = setCountriesAscending(true)
    fun resetDenominationsOrder() = setDenominationsLargestFirst(true)

    private val _scrollTo = MutableStateFlow<RegularPageKey?>(null)

    /** Riga della scheda All da portare in vista al ritorno dal dettaglio a pagine (vedi [RegularPagerSession]); la lista la azzera. */
    val scrollTo: StateFlow<RegularPageKey?> = _scrollTo

    fun requestScrollTo(key: RegularPageKey) {
        _scrollTo.value = key
    }

    fun consumeScrollTo() {
        _scrollTo.value = null
    }

    fun setAllGroup(value: RegularAllGroup) = prefs.update { it.copy(allOrder = it.allOrder.copy(group = value)) }
    fun setAllCountryAscending(value: Boolean) = prefs.update { it.copy(allOrder = it.allOrder.copy(countryAscending = value)) }
    fun setAllLargestFirst(value: Boolean) = prefs.update { it.copy(allOrder = it.allOrder.copy(largestFirst = value)) }

    /** "Owned quality" esiste solo con Collection = Owned: uscendone le qualità spuntate si azzerano, non restano attive di nascosto. */
    fun setAllOwnership(value: OwnershipFilter) = prefs.update {
        it.copy(allOwnership = value, allQualities = if (value == OwnershipFilter.OWNED) it.allQualities else emptySet())
    }
    fun toggleAllQuality(value: CoinQuality) = prefs.update {
        it.copy(allQualities = if (value in it.allQualities) it.allQualities - value else it.allQualities + value)
    }
    fun resetAllOrder() = prefs.update { it.copy(allOrder = RegularAllOrder()) }

    /** Tocco con Quick add sulla casella di una riga di All: aggiunge la voce senza anno o la toglie. */
    fun onQuickToggle(row: DenominationRow) {
        viewModelScope.launch { repository.quickToggle(row.denomination, row.items) }
    }

    /** Salva dal pannello di una riga di All: stessa chiave (serie di origine) e finestra dell'elenco di un taglio. */
    fun onSaveCollection(row: DenominationRow, entries: List<RegularCollectionEntry>, editableMints: Set<String>?, notes: Map<YearOption, String>) {
        val series = row.denomination.series
        viewModelScope.launch {
            repository.saveCollection(series.stableKey, row.denomination.image.taglio, series.paese, entries, window = row.denomination, editableMints = editableMints, notes = notes)
        }
    }

    /** Conferma di rimozione: toglie tutte le voci della riga, anche quelle con zecca. */
    fun onRemoveAll(row: DenominationRow) {
        val series = row.denomination.series
        viewModelScope.launch {
            repository.saveCollection(series.stableKey, row.denomination.image.taglio, series.paese, emptyList(), window = row.denomination, editableMints = null)
        }
    }
}
