package com.michele.eurocoins.ui.browse

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.michele.eurocoins.data.RegularIssueSeries
import com.michele.eurocoins.data.findRows
import com.michele.eurocoins.data.DescriptionIndexes
import com.michele.eurocoins.data.SearchVocabularies
import com.michele.eurocoins.data.findCoins
import androidx.annotation.StringRes
import com.michele.eurocoins.data.searchShortcuts
import com.michele.eurocoins.data.searchQuery
import com.michele.eurocoins.data.matchesAllQuery
import com.michele.eurocoins.data.denominationRows
import com.michele.eurocoins.data.allDenominationRows
import com.michele.eurocoins.data.SearchShortcut
import com.michele.eurocoins.data.RegularAllOrder
import com.michele.eurocoins.data.DenominationRow
import com.michele.eurocoins.data.RegularIssueRepository
import com.michele.eurocoins.ui.components.SearchExtras
import kotlinx.coroutines.flow.map
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.michele.eurocoins.R
import com.michele.eurocoins.data.Coin
import com.michele.eurocoins.data.CoinRepository
import com.michele.eurocoins.data.Progress
import com.michele.eurocoins.data.displayCountry
import com.michele.eurocoins.data.flagEmoji
import com.michele.eurocoins.data.progress
import com.michele.eurocoins.text.str
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

enum class BrowseMode { YEARS, COUNTRIES, ALL }

/** Filtro sullo stato di completamento di una card (anno o paese). */
enum class CompletionFilter(@param:StringRes private val labelRes: Int) {
    ALL(R.string.completion_all),
    INCOMPLETE(R.string.completion_incomplete),
    COMPLETE(R.string.completion_complete),
    ;

    val label: String get() = str(labelRes)

    /** Il testo della pillola, `null` se non filtra niente. */
    val activeLabel: String? get() = if (this == ALL) null else label
}

/** [commonOnly] separa la card "anno" (monete del singolo paese) da quella "anno · comune". */
data class YearCardData(val year: Int, val progress: Progress, val commonOnly: Boolean = false)

/** [paese] è la chiave stabile (`Coin.paese`) usata per navigare, [name] il nome mostrato. */
data class CountryCardData(val paese: String, val name: String, val flag: String, val progress: Progress)

/** Ordine e filtro delle due griglie; ognuna ha i suoi, così cambiando scheda non si perdono. */
data class GridPrefs(
    /** false = dal più recente (2025 → 2004, default); true = dal 2004. */
    val yearsAscending: Boolean = false,
    /** true = A → Z (default); false = Z → A. */
    val countriesAscending: Boolean = true,
    val yearsCompletion: CompletionFilter = CompletionFilter.ALL,
    val countriesCompletion: CompletionFilter = CompletionFilter.ALL,
) {
    val yearsFilter: String? get() = yearsCompletion.activeLabel
    val countriesFilter: String? get() = countriesCompletion.activeLabel
}

data class BrowseUiState(
    val mode: BrowseMode = BrowseMode.YEARS,
    val prefs: GridPrefs = GridPrefs(),
    /** false finché il catalogo non è stato letto e raggruppato: la UI tiene la griglia trasparente e la sfuma all'arrivo dei dati. */
    val loaded: Boolean = false,
    val years: List<YearCardData> = emptyList(),
    val countries: List<CountryCardData> = emptyList(),
)

internal fun Progress.matches(filter: CompletionFilter): Boolean = when (filter) {
    CompletionFilter.ALL -> true
    CompletionFilter.INCOMPLETE -> owned < total
    CompletionFilter.COMPLETE -> total > 0 && owned == total
}

class BrowseViewModel(
    private val repository: CoinRepository,
    /** Solo per contare cosa la ricerca troverebbe nell'altro catalogo. */
    private val regular: RegularIssueRepository,
    /** La ricerca scritta sta qui: Android può chiudere l'app in sottofondo, e riaprendola si ritrovano i risultati. */
    private val savedState: SavedStateHandle,
    /** Aperto dalle Regular Issues con una ricerca già scritta. */
    startQuery: String = "",
    /** Scheda con cui si apre il catalogo (Impostazioni → Default tab). */
    initialMode: BrowseMode = BrowseMode.YEARS,
) : ViewModel() {

    private val mode = MutableStateFlow(initialMode)
    private val prefs = MutableStateFlow(GridPrefs())

    val query: StateFlow<String> = savedState.getStateFlow(KEY_SEARCH, startQuery)

    fun onQueryChange(value: String) {
        savedState[KEY_SEARCH] = value
    }

    init {
        // Le parole delle descrizioni si preparano prima che si scriva: la prima ricerca non deve aspettarle.
        viewModelScope.launch(Dispatchers.Default) {
            val coins = repository.coins.first()
            DescriptionIndexes.ofCoins(coins)
            SearchVocabularies.of(coins, regular.series.first())
        }
    }

    val extras: StateFlow<SearchExtras> = combine(
        repository.coins,
        regular.series.map { it to allDenominationRows(denominationRows(it, emptyList()), RegularAllOrder()) },
        query,
        ::searchExtras,
    ).flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchExtras())

    private fun searchExtras(coins: List<Coin>, regularCatalog: Pair<List<RegularIssueSeries>, List<DenominationRow>>, text: String): SearchExtras {
        if (text.isBlank()) return SearchExtras()
        val here = searchQuery(text, withSeries = false)
        val (series, rows) = regularCatalog
        fun inCoins(query: String) = findCoins(coins, searchQuery(query, withSeries = false)) { DescriptionIndexes.ofCoins(coins) }.all.size
        fun inRows(query: String) = findRows(rows, searchQuery(query)) { DescriptionIndexes.ofRegular(series) }.all.size
        val otherCount = inRows(text)
        return SearchExtras(
            shortcuts = searchShortcuts(
                here,
                countries = coins.distinctBy { it.paese }.sortedBy { it.displayCountry() }.map { it.paese },
                years = coins.mapTo(mutableSetOf()) { SearchShortcut.Year(it.anno, it.emissioneComune) },
            ),
            otherCount = otherCount,
            // Contano le monete trovate senza il filtro: con un filtro acceso il consiglio è un altro, toglierlo.
            suggestion = if (otherCount > 0 || inCoins(text) > 0) null
            else SearchVocabularies.of(coins, series).suggest(text, here.words) { inCoins(it) > 0 || inRows(it) > 0 },
        )
    }

    val uiState: StateFlow<BrowseUiState> = combine(
        repository.coins,
        repository.ownedKeys,
        mode,
        prefs,
    ) { coins, owned, currentMode, p -> buildState(coins, owned, currentMode, p) }
        // Raggruppamenti e progressi su 584 monete: fuori dal thread principale, altrimenti
        // bloccano la transizione di apertura della schermata.
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialState())

    // Se il catalogo è già stato letto (di solito sì: Browse si apre dopo la home) lo stato iniziale è
    // già completo e la prima schermata non passa da una griglia vuota; altrimenti parte "non caricato".
    private fun initialState(): BrowseUiState {
        val coins = repository.coinsNow
        val items = repository.collectionNow
        return if (coins != null && items != null) {
            buildState(coins, items.map { it.coinKey }.toSet(), mode.value, prefs.value)
        } else {
            BrowseUiState(mode = mode.value)
        }
    }

    private fun buildState(coins: List<Coin>, owned: Set<String>, currentMode: BrowseMode, p: GridPrefs): BrowseUiState =
        BrowseUiState(
            mode = currentMode,
            loaded = true,
            prefs = p,
            years = coins
                .groupBy { it.anno }
                .toSortedMap(if (p.yearsAscending) naturalOrder() else reverseOrder())
                .flatMap { (year, list) ->
                    val regular = list.filterNot { it.emissioneComune }
                    val common = list.filter { it.emissioneComune }
                    buildList {
                        if (regular.isNotEmpty()) add(YearCardData(year, regular.progress(owned)))
                        if (common.isNotEmpty()) add(YearCardData(year, common.progress(owned), commonOnly = true))
                    }
                }
                .filter { it.progress.matches(p.yearsCompletion) },
            countries = coins
                .groupBy { it.paese }
                .map { (paese, list) ->
                    CountryCardData(
                        paese = paese,
                        name = list.first().displayCountry(),
                        flag = list.first().flagEmoji(),
                        progress = list.progress(owned),
                    )
                }
                .filter { it.progress.matches(p.countriesCompletion) }
                .let { list ->
                    if (p.countriesAscending) list.sortedBy { it.name } else list.sortedByDescending { it.name }
                },
        )

    fun onModeChange(newMode: BrowseMode) {
        mode.value = newMode
    }

    fun setYearsAscending(value: Boolean) = prefs.update { it.copy(yearsAscending = value) }
    fun setCountriesAscending(value: Boolean) = prefs.update { it.copy(countriesAscending = value) }
    fun setYearsCompletion(value: CompletionFilter) = prefs.update { it.copy(yearsCompletion = value) }
    fun setCountriesCompletion(value: CompletionFilter) = prefs.update { it.copy(countriesCompletion = value) }

    fun resetYearsOrder() = setYearsAscending(false)
    fun resetCountriesOrder() = setCountriesAscending(true)
}

internal const val KEY_SEARCH = "search"
