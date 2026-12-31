package com.michele.eurocoins.ui.regular

import com.michele.eurocoins.data.findRows
import com.michele.eurocoins.data.Excerpt
import com.michele.eurocoins.data.DescriptionIndexes
import com.michele.eurocoins.data.SearchSuggestion
import com.michele.eurocoins.data.SearchVocabularies
import com.michele.eurocoins.data.SearchQuery
import androidx.annotation.StringRes
import com.michele.eurocoins.data.matchesAllQuery
import com.michele.eurocoins.data.searchQuery
import com.michele.eurocoins.R
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.YearOption
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.michele.eurocoins.data.DenominationRow
import com.michele.eurocoins.data.RegularCollectionEntry
import com.michele.eurocoins.data.RegularCollectionItem
import com.michele.eurocoins.data.RegularIssueRepository
import com.michele.eurocoins.data.RegularIssueSeries
import com.michele.eurocoins.data.ownsAnyQuality
import com.michele.eurocoins.data.denominationRows
import com.michele.eurocoins.data.stableKey
import com.michele.eurocoins.text.str
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Filtro sul possesso di una riga dell'elenco di un taglio. */
enum class OwnershipFilter(@param:StringRes private val labelRes: Int) {
    ALL(R.string.tab_all),
    OWNED(R.string.filter_owned),
    MISSING(R.string.filter_missing),
    ;

    val label: String get() = str(labelRes)

    /** Il testo della pillola, `null` se non filtra niente. */
    val activeLabel: String? get() = if (this == ALL) null else label
}

/** Cosa tenere dell'elenco di un taglio: possesso e, con "Owned", le finiture. Come nella scheda All ([RegularGridPrefs]). */
internal data class DenominationListFilter(
    val ownership: OwnershipFilter = OwnershipFilter.ALL,
    val qualities: Set<CoinQuality> = emptySet(),
) {
    fun matches(row: DenominationRow): Boolean =
        (ownership == OwnershipFilter.ALL || (ownership == OwnershipFilter.OWNED) == row.owned) && row.ownsAnyQuality(qualities)

    /** Le finiture esistono solo con Owned: uscendone si azzerano, non restano attive di nascosto. */
    fun with(value: OwnershipFilter) = DenominationListFilter(value, if (value == OwnershipFilter.OWNED) qualities else emptySet())

    fun toggled(value: CoinQuality) = copy(qualities = if (value in qualities) qualities - value else qualities + value)
}

data class RegularDenominationListUiState(
    val loading: Boolean = true,
    val query: String = "",
    val ownership: OwnershipFilter = OwnershipFilter.ALL,
    /** Vuoto = nessun vincolo; altrimenti la riga deve avere almeno un'annata in una di queste finiture (solo con Owned). */
    val qualities: Set<CoinQuality> = emptySet(),
    /** Righe del taglio dopo ricerca e filtro. */
    val rows: List<DenominationRow> = emptyList(),
    /** Quante delle ultime [rows] sono state trovate solo nella descrizione del taglio. */
    val described: Int = 0,
    /** Per quelle, la frase della descrizione con la parola cercata. */
    val excerpts: Map<DenominationRow, Excerpt> = emptyMap(),
    /** Tutte le righe del taglio, prima di ricerca e filtro. */
    val total: Int = 0,
    /** Se la ricerca non trova niente in questo elenco, una parola vicina che qui trova qualcosa. */
    val suggestion: SearchSuggestion? = null,
) {
    val filterActive: Boolean get() = ownership.activeLabel != null
}

/**
 * Un taglio ("2 euro") in tutti i paesi: una riga per serie, ordinate per paese e poi per serie
 * ([denominationRows], stesso conto di [com.michele.eurocoins.data.regularProgress]). Ricerca per
 * paese, numero della serie o anno; filtro Owned / Missing.
 */
class RegularDenominationListViewModel(
    private val repository: RegularIssueRepository,
    private val taglio: String,
    /** La lista parte già su "Missing" (da Statistics, card Progress: tocco su un taglio = cosa manca). */
    startMissing: Boolean = false,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(DenominationListFilter(if (startMissing) OwnershipFilter.MISSING else OwnershipFilter.ALL))

    val uiState: StateFlow<RegularDenominationListUiState> = combine(
        repository.series,
        repository.collectionItems,
        query,
        filter,
    ) { series, collection, q, f -> buildState(series, collection, q, f) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialState())

    private fun initialState(): RegularDenominationListUiState {
        val series = repository.seriesNow
        val collection = repository.collectionNow
        return if (series != null && collection != null) {
            buildState(series, collection, query.value, filter.value)
        } else {
            RegularDenominationListUiState()
        }
    }

    private fun buildState(
        series: List<RegularIssueSeries>,
        collection: List<RegularCollectionItem>,
        q: String,
        f: DenominationListFilter,
    ): RegularDenominationListUiState {
        val all = denominationRows(series, collection)[taglio].orEmpty()
        val wanted = searchQuery(q)
        fun search(query: SearchQuery) = findRows(all.filter { f.matches(it) }, query, inTaglioList = true) { DescriptionIndexes.ofRegular(series) }
        val found = search(wanted)
        return RegularDenominationListUiState(
            loading = false,
            query = q,
            ownership = f.ownership,
            qualities = f.qualities,
            total = all.size,
            rows = found.all,
            described = found.described.size,
            excerpts = found.excerpts(),
            suggestion = if (q.isBlank() || found.all.isNotEmpty() || f != DenominationListFilter()) null
            else SearchVocabularies.of(emptyList(), series).suggest(q, wanted.words) { search(searchQuery(it)).all.isNotEmpty() },
        )
    }

    /** Query attuale, letta subito (uiState arriva con qualche fotogramma di ritardo). */
    val queryNow: String get() = query.value

    private val _scrollTo = MutableStateFlow<RegularPageKey?>(null)

    /** Riga da portare in vista al ritorno dal dettaglio a pagine (vedi [RegularPagerSession]); la lista la azzera. */
    val scrollTo: StateFlow<RegularPageKey?> = _scrollTo

    fun requestScrollTo(key: RegularPageKey) {
        _scrollTo.value = key
    }

    fun consumeScrollTo() {
        _scrollTo.value = null
    }

    fun onQueryChange(value: String) = query.update { value }
    fun onOwnershipChange(value: OwnershipFilter) = filter.update { it.with(value) }
    fun toggleQuality(value: CoinQuality) = filter.update { it.toggled(value) }
    fun resetFilters() = filter.update { DenominationListFilter() }

    /** Tocco con Quick add sulla casella di una riga: aggiunge la voce senza anno o la toglie. */
    fun onQuickToggle(row: DenominationRow) {
        viewModelScope.launch { repository.quickToggle(row.denomination, row.items) }
    }

    fun onSaveCollection(row: DenominationRow, entries: List<RegularCollectionEntry>, editableMints: Set<String>?, notes: Map<YearOption, String>) {
        val series = row.denomination.series
        viewModelScope.launch {
            repository.saveCollection(series.stableKey, taglio, series.paese, entries, window = row.denomination, editableMints = editableMints, notes = notes)
        }
    }

    /** Conferma di rimozione: toglie tutte le voci della riga, anche quelle con zecca. */
    fun onRemoveAll(row: DenominationRow) {
        val series = row.denomination.series
        viewModelScope.launch {
            repository.saveCollection(series.stableKey, taglio, series.paese, emptyList(), window = row.denomination, editableMints = null)
        }
    }
}
