package com.michele.eurocoins.ui.list

import com.michele.eurocoins.data.DescriptionIndexes
import com.michele.eurocoins.data.SearchSuggestion
import com.michele.eurocoins.data.SearchVocabularies
import com.michele.eurocoins.data.findCoins
import com.michele.eurocoins.data.Found
import com.michele.eurocoins.data.Excerpt
import com.michele.eurocoins.data.dedicatedFirst
import androidx.lifecycle.ViewModel
import com.michele.eurocoins.data.searchQuery
import androidx.lifecycle.viewModelScope
import com.michele.eurocoins.R
import com.michele.eurocoins.data.Coin
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.CoinRepository
import com.michele.eurocoins.data.CollectionItem
import com.michele.eurocoins.data.FinishEntry
import com.michele.eurocoins.data.MintFinish
import com.michele.eurocoins.data.displayCountry
import com.michele.eurocoins.data.flagEmojiForCountry
import com.michele.eurocoins.data.matchesQuery
import com.michele.eurocoins.data.stableKey
import com.michele.eurocoins.text.str
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Quale sottoinsieme di monete mostra una lista. */
sealed interface CoinFilter {
    data object All : CoinFilter

    /**
     * [commonOnly] = false: monete emesse dal singolo paese in quell'anno (esclude le
     * emissioni comuni, mostrate a parte). [commonOnly] = true: solo le monete
     * dell'emissione comune di quell'anno, se esiste — vedi § Emissioni comuni in STORIA.md.
     */
    data class Year(val year: Int, val commonOnly: Boolean = false) : CoinFilter

    /** [paese] è il valore stabile `Coin.paese`, non il nome mostrato in UI. */
    data class Country(val paese: String) : CoinFilter
}

class CoinListViewModel(
    private val repository: CoinRepository,
    private val filter: CoinFilter,
    /** Il filtro con cui la lista si apre (da Statistics), vedi [startOptions]. */
    start: CoinListOptions = CoinListOptions(),
    /**
     * Le monete trovate dalla ricerca del catalogo ([searchQuery]): un elenco a parte, che di quello della scheda All
     * ([searchOf]) ha filtro e ordine, gli stessi oggetti. Se si cercasse nella scheda, svuotando il testo non sarebbe più
     * dov'era.
     */
    private val searchOf: CoinListViewModel? = null,
    searchQuery: StateFlow<String>? = null,
) : ViewModel() {

    private val ownQuery = MutableStateFlow("")
    private val query: StateFlow<String> = searchQuery ?: ownQuery
    private val options: MutableStateFlow<CoinListOptions> = searchOf?.options ?: MutableStateFlow(start)

    val sortChoices: List<CoinSort> = filter.sortChoices()
    val defaultSort: CoinSort = filter.defaultSort()

    /** Se l'elenco è raggruppato per paese: la lista delle mancanti da condividere lo segue. */
    fun groupsByCountry(options: CoinListOptions): Boolean = when (filter) {
        CoinFilter.All -> options.group == CoinGroup.COUNTRY
        is CoinFilter.Country -> true
        is CoinFilter.Year -> false
    }

    val uiState: StateFlow<CoinListUiState> = combine(
        repository.coins,
        query,
        repository.collectionItems,
        options,
    ) { coins, q, items, opts -> compute(coins, q, items, opts) }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState(),
    )

    // Catalogo già letto: lo stato iniziale è completo e l'elenco non passa da "0 coins" e schermata vuota.
    private fun initialState(): CoinListUiState {
        val coins = repository.coinsNow
        val items = repository.collectionNow
        return if (coins != null && items != null) {
            compute(coins, query.value, items, options.value)
        } else {
            CoinListUiState(loading = true)
        }
    }

    private fun compute(
        coins: List<Coin>,
        q: String,
        items: List<CollectionItem>,
        opts: CoinListOptions,
    ): CoinListUiState {
        val scoped = when (filter) {
            CoinFilter.All -> coins
            is CoinFilter.Year -> coins.filter { it.anno == filter.year && it.emissioneComune == filter.commonOnly }
            is CoinFilter.Country -> coins.filter { it.paese == filter.paese }
        }
        val byKey = items.groupBy { it.coinKey }
        val wanted = searchQuery(q, withSeries = false)
        val found = if (wanted.isEmpty) Found(scoped) else findCoins(scoped, wanted) { DescriptionIndexes.ofCoins(coins) }
        fun shown(part: List<Coin>) = part
            .filter { coin ->
                val mine = byKey[coin.stableKey].orEmpty()
                when (opts.ownership) {
                    OwnershipFilter.ALL -> true
                    OwnershipFilter.OWNED -> mine.isNotEmpty()
                    OwnershipFilter.MISSING -> mine.isEmpty()
                } && (opts.qualities.isEmpty() || mine.any { it.quality in opts.qualities })
            }
            .let { list ->
                if (filter == CoinFilter.All) {
                    sortAll(list, opts)
                } else {
                    when (opts.sort) {
                        CoinSort.DEFAULT -> list
                        CoinSort.YEAR_DESC -> list.sortedByDescending { it.anno }
                        CoinSort.YEAR_ASC -> list.sortedBy { it.anno }
                        CoinSort.COUNTRY_AZ -> list.sortedBy { it.displayCountry() }
                        CoinSort.COUNTRY_ZA -> list.sortedByDescending { it.displayCountry() }
                    }
                }
            }
        val named = shown(found.named)
        val described = shown(found.described).dedicatedFirst()
        return CoinListUiState(
            title = when (filter) {
                CoinFilter.All -> str(R.string.all_coins)
                is CoinFilter.Year -> if (filter.commonOnly) "${filter.year} · ${str(R.string.joint_issue)}" else filter.year.toString()
                is CoinFilter.Country -> scoped.firstOrNull()?.let { "${flagEmojiForCountry(it.paese)} ${it.displayCountry()}" }.orEmpty()
            },
            query = q,
            options = opts,
            coins = named + described,
            described = described.size,
            excerpts = found.excerpts(),
            collection = byKey,
            loading = false,
            // La ricerca del catalogo ha il suo, che guarda anche l'altro catalogo (`BrowseViewModel.extras`).
            suggestion = if (searchOf != null || wanted.isEmpty || found.all.isNotEmpty()) null
            else SearchVocabularies.of(coins).suggest(q, wanted.words) { text ->
                findCoins(scoped, searchQuery(text, withSeries = false)) { DescriptionIndexes.ofCoins(coins) }.all.isNotEmpty()
            },
        )
    }

    private val _scrollTo = MutableStateFlow<Long?>(null)

    /**
     * Moneta da portare in vista alla prossima apparizione della lista: la imposta il dettaglio a
     * pagine quando si scorre fino a un'altra moneta, la lista la legge al ritorno e la azzera
     * ([consumeScrollTo]). Resta in attesa mentre la lista non è composta (c'è il dettaglio sopra).
     */
    val scrollTo: StateFlow<Long?> = _scrollTo

    fun requestScrollTo(coinId: Long) {
        _scrollTo.value = coinId
    }

    fun consumeScrollTo() {
        _scrollTo.value = null
    }

    /** Query attuale, letta subito (uiState arriva con qualche fotogramma di ritardo). */
    val currentQuery: String get() = query.value

    fun onQueryChange(newQuery: String) {
        ownQuery.value = newQuery
    }

    fun onOptionsChange(newOptions: CoinListOptions) {
        options.value = newOptions
    }

    /** Tocco con Quick add sulla casella: aggiunge Standard o la toglie (vedi `quickTapFor`). */
    fun onQuickToggle(coin: Coin, items: List<CollectionItem>) {
        viewModelScope.launch { repository.quickToggle(coin, items) }
    }

    /** [editableMints]: le zecche che il pannello può cambiare (`null` = tutte), vedi `CollectionSheet`. */
    fun onSaveCollection(coin: Coin, entries: Map<MintFinish, FinishEntry>, editableMints: Set<String>?, note: String?) {
        viewModelScope.launch { repository.saveCollection(coin, entries, editableMints, note) }
    }

    /** Conferma di rimozione del Quick add: toglie tutte le voci della moneta, anche quelle con zecca. */
    fun onRemoveAll(coin: Coin) {
        viewModelScope.launch { repository.saveCollection(coin, emptyMap(), editableMints = null) }
    }
}

/**
 * Ordine dell'elenco "All": [CoinListOptions.group] dice quale asse ha la precedenza, le altre due la
 * direzione di paese (nome mostrato) e anno. Con il predefinito si lascia l'ordine del database
 * (anno decrescente, poi nome del paese mostrato, `inCatalogOrder()`): coincide con quello calcolato; `paese` e nome
 * mostrato differivano per alcuni paesi ("Città del Vaticano", "Paesi Bassi"), e chi non tocca niente
 * non deve vedere cambiare nulla. `sortedWith` è stabile: a parità di paese e anno resta l'ordine del database.
 */
internal fun sortAll(coins: List<Coin>, opts: CoinListOptions): List<Coin> {
    if (opts.isDefaultAllOrder) return coins
    val byCountry = if (opts.countryAscending) compareBy<Coin> { it.displayCountry() } else compareByDescending { it.displayCountry() }
    val byYear = if (opts.newestFirst) compareByDescending<Coin> { it.anno } else compareBy { it.anno }
    return when (opts.group) {
        CoinGroup.YEAR -> coins.sortedWith(byYear.then(byCountry))
        CoinGroup.COUNTRY -> coins.sortedWith(byCountry.then(byYear))
    }
}

/**
 * Il filtro di partenza di una lista aperta da Statistics: le monete possedute in una finitura ("By finish"), tutte quelle
 * possedute ("Your collection") o quelle che mancano (un paese, un anno, una medaglia). Senza niente, l'elenco intero.
 */
internal fun startOptions(missing: Boolean = false, quality: CoinQuality? = null, owned: Boolean = false): CoinListOptions = when {
    quality != null -> CoinListOptions(ownership = OwnershipFilter.OWNED, qualities = setOf(quality))
    owned -> CoinListOptions(ownership = OwnershipFilter.OWNED)
    missing -> CoinListOptions(ownership = OwnershipFilter.MISSING)
    else -> CoinListOptions()
}

data class CoinListUiState(
    val title: String = "",
    val query: String = "",
    val options: CoinListOptions = CoinListOptions(),
    val coins: List<Coin> = emptyList(),
    /** Quante delle ultime [coins] sono state trovate solo nella descrizione: stanno sotto un titoletto loro. */
    val described: Int = 0,
    /** Per quelle, la frase della descrizione con la parola cercata. */
    val excerpts: Map<Coin, Excerpt> = emptyMap(),
    /** Voci di collezione per chiave stabile della moneta (vedi Coin.stableKey): chiave presente = posseduta. */
    val collection: Map<String, List<CollectionItem>> = emptyMap(),
    val loading: Boolean = true,
    /** Se la ricerca non trova niente in questo elenco, una parola vicina che qui trova qualcosa. */
    val suggestion: SearchSuggestion? = null,
)
