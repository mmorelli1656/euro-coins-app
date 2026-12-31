package com.michele.eurocoins.ui.regular

import com.michele.eurocoins.ui.components.listIndexOf
import com.michele.eurocoins.ui.components.DescribedHeader
import com.michele.eurocoins.data.missingRowsText
import com.michele.eurocoins.ui.components.rememberSearchField
import com.michele.eurocoins.data.SearchSuggestion
import com.michele.eurocoins.ui.components.rememberSearchBack
import com.michele.eurocoins.ui.components.SortSheet
import com.michele.eurocoins.ui.components.SearchShortcuts
import com.michele.eurocoins.ui.components.OtherCatalogRow
import com.michele.eurocoins.ui.components.CollectionFilterSheet
import com.michele.eurocoins.data.RegularAllOrder
import com.michele.eurocoins.data.SearchShortcut
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import com.michele.eurocoins.R
import com.michele.eurocoins.data.coinNotes
import com.michele.eurocoins.data.duplicateCount
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.AppTopBar
import com.michele.eurocoins.ui.components.EmptyState
import com.michele.eurocoins.ui.components.ListCount
import com.michele.eurocoins.ui.components.LocalCollectionNotes
import com.michele.eurocoins.data.YearOption
import com.michele.eurocoins.ui.components.ModeSelector
import com.michele.eurocoins.ui.components.regularRemovalMessage
import com.michele.eurocoins.ui.components.RemoveConfirmDialog
import com.michele.eurocoins.data.QuickTap
import com.michele.eurocoins.data.quickTapForRegular
import com.michele.eurocoins.ui.components.LocalQuickAdd
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import com.michele.eurocoins.ui.components.PrefetchThumbnails
import com.michele.eurocoins.photos.ThumbnailStyle
import com.michele.eurocoins.ui.components.ListRowHeight
import com.michele.eurocoins.ui.components.ScrollToRequestedItem
import com.michele.eurocoins.ui.components.rememberReturnHighlight
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.michele.eurocoins.data.DenominationRow
import com.michele.eurocoins.data.Excerpt
import com.michele.eurocoins.data.RegularAllGroup
import com.michele.eurocoins.data.seriesTitle
import com.michele.eurocoins.ui.browse.BrowseCard
import com.michele.eurocoins.ui.browse.CardFooter
import com.michele.eurocoins.ui.browse.CardGrid
import com.michele.eurocoins.ui.browse.CompletionFilter
import com.michele.eurocoins.ui.components.ChoiceSection
import com.michele.eurocoins.ui.components.CollectionProgressBar
import com.michele.eurocoins.ui.components.rememberBarMemory
import com.michele.eurocoins.ui.components.rememberBarTab
import com.michele.eurocoins.ui.components.FloatingSearchBar
import com.michele.eurocoins.ui.components.RegularCollectionSheet
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.michele.eurocoins.ui.components.floatingBarClearance
import com.michele.eurocoins.ui.components.rememberFloatingBarState
import com.michele.eurocoins.ui.components.rememberTabPagerState
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/**
 * Catalogo Regular Issues: un selettore Countries / Denominations / All. Countries è la griglia dei paesi
 * (un tocco apre le serie), Denominations una card per taglio (un tocco apre l'elenco di quel taglio in
 * tutti i paesi), All l'elenco di tutte le righe (il tocco apre il dettaglio, la casella il pannello di
 * collezione). In basso la stessa barra flottante delle commemorative: la ricerca trova sempre le monete e i risultati
 * prendono il posto delle schede; ordine e filtro sono quelli della scheda mostrata. Le schede si cambiano anche con uno swipe.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegularIssuesScreen(
    viewModel: RegularIssuesViewModel,
    onCountryClick: (String) -> Unit,
    onDenominationClick: (String) -> Unit,
    /** La ricerca con cui la pagina si è aperta, dall'altro catalogo. */
    startQuery: String,
    /** Dettaglio di una riga (serie GUARDATA e taglio) e l'elenco da cui è stata toccata. */
    onRowClick: (row: DenominationRow, list: List<DenominationRow>) -> Unit,
    /** La stessa ricerca nelle Commemorative. */
    onSearchCommemorative: (String) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val hazeState = remember { HazeState() }
    var showFilters by remember { mutableStateOf(false) }
    var showSort by remember { mutableStateOf(false) }
    val search = rememberSearchField(viewModel.query.value, viewModel::onQueryChange)
    val found by viewModel.found.collectAsState()
    // I risultati arrivano qualche fotogramma dopo la prima lettera: fino ad allora restano le schede.
    val searching = search.hasQuery && found.query.isNotBlank()
    val goBack = rememberSearchBack(search, startQuery, onBack)
    val quickAdd = LocalQuickAdd.current
    val notes = LocalCollectionNotes.current
    var editing by remember { mutableStateOf<DenominationRow?>(null) }
    // Quick add su una riga con dettagli (anni, finiture, prezzo, data): conferma di rimozione, mai il pannello.
    var removing by remember { mutableStateOf<DenominationRow?>(null) }

    // Le schede si cambiano dal selettore o con uno swipe: comanda il pager, il ViewModel ricorda dove si è fermato.
    val tabs = rememberTabPagerState(
        count = RegularBrowseMode.entries.size,
        initialPage = state.mode.ordinal,
        onSettled = { viewModel.onModeChange(RegularBrowseMode.entries[it]) },
    )
    val mode = RegularBrowseMode.entries[tabs.shown]
    // Cercando valgono il filtro e l'ordine della scheda All, da qualunque scheda si sia partiti.
    val scope = if (searching) RegularBrowseMode.ALL else mode
    // Mentre si cerca le schede non ci sono: qui resta dove erano scorse.
    val tabsState = rememberSaveableStateHolder()
    val onEdit = { row: DenominationRow ->
        when {
            !quickAdd -> editing = row
            quickTapForRegular(row.items, hasNote = notes.forItems(row.items).isNotEmpty()) == QuickTap.CONFIRM_REMOVE -> removing = row
            else -> viewModel.onQuickToggle(row)
        }
    }

    // Ciò che le barre a onda hanno già mostrato: resta anche mentre si guarda un elenco.
    val barMemory = rememberBarMemory()

    Scaffold(
        topBar = {
            AppTopBar(str(R.string.regular_issues), onBack = goBack)
        },
    ) { padding ->
        // Una barra per scheda: cambiando scheda lo stato riparte "visibile".
        val barState = rememberFloatingBarState(mode, searching)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .nestedScroll(barState.connection),
        ) {
            if (searching) {
                RegularRowList(
                    rows = found.rows,
                    described = found.described,
                    excerpts = found.excerpts,
                    viewModel = viewModel,
                    prefs = state.prefs,
                    query = found.query.trim(),
                    suggestion = found.extras.suggestion,
                    onSuggestion = search::write,
                    hazeState = hazeState,
                    onRowClick = onRowClick,
                    onEdit = onEdit,
                    aboveRows = {
                        SearchShortcuts(found.extras.shortcuts) { shortcut ->
                            when (shortcut) {
                                is SearchShortcut.Country -> onCountryClick(shortcut.paese)
                                is SearchShortcut.Value -> onDenominationClick(shortcut.taglio)
                                is SearchShortcut.Year -> Unit
                            }
                        }
                    },
                    belowRows = {
                        OtherCatalogRow(str(R.string.commemorative), found.extras.otherCount) { onSearchCommemorative(search.text.trim()) }
                    },
                )
            } else tabsState.SaveableStateProvider("tabs") { Column {
                ModeSelector(
                    modes = RegularBrowseMode.entries,
                    selected = mode,
                    label = { mode ->
                        when (mode) {
                            RegularBrowseMode.COUNTRIES -> str(R.string.countries)
                            RegularBrowseMode.DENOMINATIONS -> str(R.string.values)
                            RegularBrowseMode.ALL -> str(R.string.tab_all)
                        }
                    },
                    onSelected = { tabs.select(it.ordinal) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    position = tabs.position,
                )
                HorizontalPager(
                    state = tabs.pager,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    when (RegularBrowseMode.entries[page]) {
                        RegularBrowseMode.COUNTRIES -> Box {
                            val bars = rememberBarTab(barMemory, "countries", active = tabs.shown == page, loaded = state.loaded)
                            CardGrid(
                                loaded = state.loaded,
                                resetScrollKey = state.prefs.countriesAscending to state.prefs.countriesCompletion,
                                hazeState = hazeState,
                                filter = state.prefs.countriesFilter,
                                onRemoveFilter = { viewModel.setCountriesCompletion(CompletionFilter.ALL) },
                                empty = if (state.countries.isEmpty()) str(R.string.no_countries_filter) else null,
                            ) {
                                items(state.countries, key = { it.paese }) { card ->
                                    BrowseCard(onClick = { onCountryClick(card.paese) }) {
                                        Text(card.flag, fontSize = 34.sp)
                                        Text(
                                            card.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.padding(top = 4.dp),
                                        )
                                        Text(
                                            str(R.string.series_count, card.seriesCount),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 10.dp),
                                        )
                                        // Stessa barra a onda di Years/Countries nelle commemorative: righe possedute, non annate.
                                        CollectionProgressBar(card.progress, bars, key = card.paese, modifier = Modifier.padding(top = 7.dp))
                                    }
                                }
                            }
                        }
                        RegularBrowseMode.DENOMINATIONS -> Box {
                            val bars = rememberBarTab(barMemory, "values", active = tabs.shown == page, loaded = state.loaded)
                            CardGrid(
                                loaded = state.loaded,
                                resetScrollKey = state.prefs.denominationsLargestFirst to state.prefs.denominationsCompletion,
                                hazeState = hazeState,
                                filter = state.prefs.denominationsFilter,
                                onRemoveFilter = { viewModel.setDenominationsCompletion(CompletionFilter.ALL) },
                                empty = if (state.denominations.isEmpty()) str(R.string.no_values_filter) else null,
                            ) {
                                items(state.denominations, key = { it.taglio }) { card ->
                                    BrowseCard(onClick = { onDenominationClick(card.taglio) }) {
                                        // Nella posizione della bandiera delle card Countries: le due schede hanno la stessa grammatica.
                                        DenominationCoin(card.taglio)
                                        Text(
                                            card.taglio,
                                            style = MaterialTheme.typography.headlineMedium,
                                            modifier = Modifier.padding(top = 6.dp),
                                        )
                                        CardFooter(card.progress, bars, key = card.taglio)
                                    }
                                }
                            }
                        }
                        RegularBrowseMode.ALL -> if (state.loaded) {
                            RegularRowList(
                                rows = state.all,
                                viewModel = viewModel,
                                prefs = state.prefs,
                                query = "",
                                hazeState = hazeState,
                                onRowClick = onRowClick,
                                onEdit = onEdit,
                            )
                        }
                    }
                }
            } }

            // Una barra sola per schede e risultati: cambiandola, il campo perderebbe il cursore alla prima lettera.
            FloatingSearchBar(
                search = search,
                placeholder = str(R.string.find_a_coin),
                filterActive = when (scope) {
                    RegularBrowseMode.COUNTRIES -> state.prefs.countriesFilter
                    RegularBrowseMode.DENOMINATIONS -> state.prefs.denominationsFilter
                    RegularBrowseMode.ALL -> state.prefs.allFilter
                } != null,
                onFilterClick = { showFilters = true },
                onSortClick = { showSort = true },
                hazeState = hazeState,
                barState = barState,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }

    if (showFilters) {
        val onDismiss = { showFilters = false }
        when (scope) {
            RegularBrowseMode.COUNTRIES -> CollectionFilterSheet(CompletionFilter.entries, state.prefs.countriesCompletion, { it.label }, viewModel::setCountriesCompletion, onDismiss)
            RegularBrowseMode.DENOMINATIONS -> CollectionFilterSheet(CompletionFilter.entries, state.prefs.denominationsCompletion, { it.label }, viewModel::setDenominationsCompletion, onDismiss)
            RegularBrowseMode.ALL -> CollectionFilterSheet(
                options = OwnershipFilter.entries,
                selected = state.prefs.allOwnership,
                label = { it.label },
                onSelect = viewModel::setAllOwnership,
                onDismiss = onDismiss,
                keepOpenOn = OwnershipFilter.OWNED,
                qualities = state.prefs.allQualities,
                onToggleQuality = viewModel::toggleAllQuality,
            )
        }
    }

    if (showSort) {
        val onDismiss = { showSort = false }
        when (scope) {
            RegularBrowseMode.COUNTRIES -> SortSheet(canReset = !state.prefs.countriesAscending, onReset = viewModel::resetCountriesOrder, onDismiss = onDismiss) {
                ChoiceSection(
                    title = str(R.string.sort_by_name),
                    options = listOf(true, false),
                    selected = state.prefs.countriesAscending,
                    label = { if (it) str(R.string.a_z) else str(R.string.z_a) },
                    onSelect = viewModel::setCountriesAscending,
                )
            }
            RegularBrowseMode.DENOMINATIONS -> SortSheet(canReset = !state.prefs.denominationsLargestFirst, onReset = viewModel::resetDenominationsOrder, onDismiss = onDismiss) {
                ChoiceSection(
                    title = str(R.string.sort_by_value),
                    options = listOf(true, false),
                    selected = state.prefs.denominationsLargestFirst,
                    label = { if (it) str(R.string.largest_first) else str(R.string.smallest_first) },
                    onSelect = viewModel::setDenominationsLargestFirst,
                )
            }
            RegularBrowseMode.ALL -> SortSheet(canReset = state.prefs.allOrder != RegularAllOrder(), onReset = viewModel::resetAllOrder, onDismiss = onDismiss) {
                ChoiceSection(
                    title = str(R.string.sort_first_by),
                    options = RegularAllGroup.entries,
                    selected = state.prefs.allOrder.group,
                    label = { it.label },
                    onSelect = viewModel::setAllGroup,
                )
                ChoiceSection(
                    title = str(R.string.country_order),
                    options = listOf(true, false),
                    selected = state.prefs.allOrder.countryAscending,
                    label = { if (it) str(R.string.a_z) else str(R.string.z_a) },
                    onSelect = viewModel::setAllCountryAscending,
                )
                ChoiceSection(
                    title = str(R.string.value_order),
                    options = listOf(true, false),
                    selected = state.prefs.allOrder.largestFirst,
                    label = { if (it) str(R.string.largest_first) else str(R.string.smallest_first) },
                    onSelect = viewModel::setAllLargestFirst,
                )
            }
        }
    }

    val current = editing
    if (current != null) {
        // La serie del taglio (di origine) per la chiave, la serie GUARDATA per il titolo del pannello.
        RegularCollectionSheet(
            countryName = current.countryName,
            series = current.denomination.series,
            seriesNumber = current.seriesNumber,
            denomination = current.denomination.image,
            savedItems = current.items,
            onSave = { entries, editableMints, newNotes ->
                viewModel.onSaveCollection(current, entries, editableMints, newNotes)
            },
            onDismiss = { editing = null },
        )
    }

    removing?.let { target ->
        RemoveConfirmDialog(
            message = regularRemovalMessage(
                denomination = target.denomination.image.taglio,
                where = "${target.countryName} · ${seriesTitle(target.seriesNumber)}",
                years = target.items.map { YearOption(it.anno, it.variety) },
                mints = target.items.map { it.mint },
                copies = target.items.map { it.copies },
                notes = notes.forItems(target.items).size + target.items.coinNotes(),
            ),
            onConfirm = {
                viewModel.onRemoveAll(target)
                removing = null
            },
            onDismiss = { removing = null },
        )
    }
}

/** Le righe di tutti i tagli, della scheda All o trovate dalla ricerca ([query]). */
@Composable
private fun RegularRowList(
    rows: List<DenominationRow>,
    /** Le ultime righe trovate solo nella descrizione. */
    described: Int = 0,
    /** Per quelle, la frase da mostrare sotto la riga. */
    excerpts: Map<DenominationRow, Excerpt> = emptyMap(),
    viewModel: RegularIssuesViewModel,
    prefs: RegularGridPrefs,
    query: String,
    hazeState: HazeState,
    onRowClick: (DenominationRow, List<DenominationRow>) -> Unit,
    onEdit: (DenominationRow) -> Unit,
    suggestion: SearchSuggestion? = null,
    onSuggestion: (String) -> Unit = {},
    aboveRows: @Composable () -> Unit = {},
    belowRows: @Composable () -> Unit = {},
) {
    // key(...) e non un LaunchedEffect: lo scorrimento si ricrea nella stessa composizione,
    // come nelle liste di Commemorative (un effetto arriverebbe un fotogramma dopo).
    key(prefs.allOrder, query) {
        val listState = rememberLazyListState()
        val thumbnailUrls = remember(rows) { rows.map { it.denomination.image.urlImmagineFonte } }
        // Indice 0 della lista è il conteggio: la riga i è l'elemento i + 1.
        PrefetchThumbnails(listState = listState, urls = thumbnailUrls, style = ThumbnailStyle.REGULAR, firstIndex = 1)
        val scrollTarget by viewModel.scrollTo.collectAsState()
        val highlight = rememberReturnHighlight<RegularPageKey>()
        ScrollToRequestedItem(
            target = scrollTarget,
            listState = listState,
            ready = rows.isNotEmpty(),
            rowHeight = ListRowHeight,
            indexOf = { key -> listIndexOf(rows.indexOfFirst { it.pageKey == key }, rows.size, described) },
            highlight = highlight,
            onHandled = viewModel::consumeScrollTo,
        )
        val removeFilter = { viewModel.setAllOwnership(OwnershipFilter.ALL) }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().hazeSource(hazeState),
            contentPadding = PaddingValues(bottom = floatingBarClearance()),
        ) {
            item(key = "count") {
                Column {
                    ListCount(
                        count = rows.size - described,
                        searching = query.isNotEmpty(),
                        filter = prefs.allFilter,
                        onRemoveFilter = removeFilter,
                        described = described,
                        shareText = if (prefs.allOwnership != OwnershipFilter.MISSING || rows.isEmpty()) null else ({ missingRowsText(rows, query) }),
                    )
                    aboveRows()
                }
            }
            if (rows.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        title = if (query.isEmpty()) str(R.string.no_coins_filter) else str(R.string.no_coins_match, query),
                        onClearFilters = if (prefs.allFilter == null) null else removeFilter,
                        hint = str(R.string.all_hint),
                        suggestion = suggestion,
                        onSuggestion = onSuggestion,
                    )
                }
            }
            val coinRow: @Composable (DenominationRow) -> Unit = { row ->
                // Come CoinRow: riga piccola "Paese · …" in verde sopra, il taglio come titolo. La serie
                // serve: lo stesso 5 cent francese compare in tre serie con la stessa foto.
                RegularCoinRow(
                    image = row.denomination.image,
                    status = "${row.flag} ${row.countryName} · ${seriesTitle(row.seriesNumber)}".trim(),
                    statusHighlight = true,
                    title = row.denomination.image.taglio,
                    owned = row.owned,
                    duplicates = duplicateCount(row.items.map { it.copies }),
                    onClick = { onRowClick(row, rows) },
                    highlighted = highlight.key == row.pageKey,
                    excerpt = excerpts[row],
                    onEditCollection = { onEdit(row) },
                )
            }
            val rowKey = { row: DenominationRow -> "${row.paese}|${row.viewedSeries.ordineCronologico}|${row.denomination.image.taglio}" }
            val named = rows.size - described
            items(rows.subList(0, named), key = rowKey) { coinRow(it) }
            if (named > 0 && described > 0) item(key = "described") { DescribedHeader(described) }
            items(rows.subList(named, rows.size), key = rowKey) { coinRow(it) }
            item(key = "below") { belowRows() }
        }
    }
}

internal val DenominationRow.pageKey: RegularPageKey
    get() = RegularPageKey(paese, viewedSeries.ordineCronologico, denomination.image.taglio)
