package com.michele.eurocoins.ui.regular

import com.michele.eurocoins.data.YearOption
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.michele.eurocoins.data.RegularCollectionEntry
import com.michele.eurocoins.data.RegularCollectionItem
import com.michele.eurocoins.data.RegularIssueImage
import com.michele.eurocoins.data.RegularIssueRepository
import com.michele.eurocoins.data.REGULAR_DENOMINATIONS
import com.michele.eurocoins.data.RegularIssueSeries
import com.michele.eurocoins.data.Progress
import com.michele.eurocoins.data.SeriesPeriod
import com.michele.eurocoins.data.seriesPeriod
import com.michele.eurocoins.data.SeriesDenomination
import com.michele.eurocoins.data.denominationsOf
import com.michele.eurocoins.data.displayCountry
import com.michele.eurocoins.data.ownedPerSeries
import com.michele.eurocoins.data.ownedYearsOf
import com.michele.eurocoins.data.rowItems
import com.michele.eurocoins.data.flagEmojiForCountry
import com.michele.eurocoins.data.stableKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Un taglio di una serie più quante annate distinte l'utente possiede (0 = non posseduto).
 * [denomination] porta la serie a cui il taglio APPARTIENE (diversa da quella guardata per i tagli
 * che non hanno cambiato disegno) e l'immagine già ritagliata alla finestra della serie guardata, vedi
 * [denominationsOf]; [items] sono solo le annate DENTRO quella finestra.
 */
data class DenominationUiState(
    val denomination: SeriesDenomination,
    val ownedYears: Int,
    val items: List<RegularCollectionItem>,
) {
    val series: RegularIssueSeries get() = denomination.series
    val image: RegularIssueImage get() = denomination.image
}

/** Una serie del paese: [number] è la posizione (1-based) nella lista, come nei titoli; [denominations] i suoi 8 tagli, dal 2 euro. */
data class SeriesUiState(
    val series: RegularIssueSeries,
    val number: Int,
    val period: SeriesPeriod,
    /** Righe possedute su righe della serie, vedi `ownedPerSeries`: la somma è la barra della scheda del paese. */
    val progress: Progress,
    val denominations: List<DenominationUiState>,
)

data class RegularIssueCountryUiState(
    val countryName: String = "",
    val flag: String = "",
    /** Tutte le serie del paese; vuota finché i dati non sono letti. */
    val series: List<SeriesUiState> = emptyList(),
)

/**
 * Le serie di un singolo paese (ordine già garantito da `ordineCronologico`, vedi `RegularIssueDao.observeAll`) più la
 * collezione utente sulle monete circolanti. Tutte insieme e non solo quella guardata: servono alle schede della pagina del
 * paese e al pager, che prepara anche le vicine (al massimo 48 righe, il Vaticano). La serie guardata la sa il pager.
 */
class RegularIssueCountryViewModel(
    private val repository: RegularIssueRepository,
    private val paese: String,
) : ViewModel() {

    val uiState: StateFlow<RegularIssueCountryUiState> = combine(repository.series, repository.collectionItems, ::buildState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialState())

    private fun initialState(): RegularIssueCountryUiState {
        val series = repository.seriesNow
        val collection = repository.collectionNow
        return if (series != null && collection != null) buildState(series, collection) else RegularIssueCountryUiState()
    }

    private fun buildState(all: List<RegularIssueSeries>, collection: List<RegularCollectionItem>): RegularIssueCountryUiState {
        val forCountry = all.filter { it.paese == paese }
        val owned = forCountry.ownedPerSeries(collection)
        return RegularIssueCountryUiState(
            countryName = forCountry.firstOrNull()?.displayCountry() ?: paese,
            flag = flagEmojiForCountry(paese),
            series = forCountry.mapIndexed { index, series ->
                val denominations = denominationsOf(forCountry, series)
                    .sortedByDescending { denominationRank(it.image.taglio) }
                    .map { denomination ->
                        val items = denomination.rowItems(collection)
                        DenominationUiState(denomination = denomination, ownedYears = ownedYearsOf(items), items = items)
                    }
                SeriesUiState(
                    series = series,
                    number = index + 1,
                    period = seriesPeriod(forCountry, series),
                    progress = Progress(owned[index], denominations.size),
                    denominations = denominations,
                )
            },
        )
    }

    /** Tocco con Quick add sulla casella di un taglio: aggiunge la voce senza anno o la toglie (vedi `quickTapForRegular`). */
    fun onQuickToggle(denomination: SeriesDenomination, items: List<RegularCollectionItem>) {
        viewModelScope.launch { repository.quickToggle(denomination, items) }
    }

    fun onSaveCollection(denomination: SeriesDenomination, entries: List<RegularCollectionEntry>, editableMints: Set<String>?, notes: Map<YearOption, String>) {
        val series = denomination.series
        viewModelScope.launch {
            repository.saveCollection(series.stableKey, denomination.image.taglio, series.paese, entries, window = denomination, editableMints = editableMints, notes = notes)
        }
    }

    /** Conferma di rimozione: toglie tutte le voci della riga, anche quelle con zecca. */
    fun onRemoveAll(denomination: SeriesDenomination) {
        val series = denomination.series
        viewModelScope.launch {
            repository.saveCollection(series.stableKey, denomination.image.taglio, series.paese, emptyList(), window = denomination, editableMints = null)
        }
    }
}

/**
 * Posizione di un taglio nell'elenco canonico (1 cent = 0 ... 2 euro = 7), da ordinare in modo
 * DECRESCENTE: la schermata di una serie parte dal taglio più grande (2 euro) e scende fino all'1 cent,
 * perché di solito i tagli grandi hanno i disegni più belli (richiesta dell'utente; non c'è un FILTER
 * con l'ordinamento in questa schermata). `RegularIssueSeries.immagini` non è garantita in un ordine: i
 * tagli aggiunti dall'arricchimento BCE (es. Andorra 1 euro, mai pubblicato dalla fonte EC) finiscono in
 * coda alla lista originale. Un taglio non riconosciuto vale -1: in ordine decrescente finisce in fondo,
 * invece di far fallire l'ordinamento.
 */
private fun denominationRank(taglio: String): Int = REGULAR_DENOMINATIONS.indexOf(taglio)
