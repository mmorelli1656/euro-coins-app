package com.michele.eurocoins.ui.regular

import androidx.annotation.StringRes
import com.michele.eurocoins.R
import com.michele.eurocoins.data.coinNotes
import com.michele.eurocoins.data.duplicateCount
import com.michele.eurocoins.text.str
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.DenominationRow
import com.michele.eurocoins.data.RegularAllGroup
import com.michele.eurocoins.data.RegularIssueSeries
import com.michele.eurocoins.data.seriesTitle
import com.michele.eurocoins.ui.browse.BrowseCard
import com.michele.eurocoins.ui.browse.CardFooter
import com.michele.eurocoins.ui.browse.CardGrid
import com.michele.eurocoins.ui.browse.CompletionFilter
import com.michele.eurocoins.ui.components.ChoiceSection
import com.michele.eurocoins.ui.components.CollectionProgressBar
import com.michele.eurocoins.ui.components.rememberBarMemory
import com.michele.eurocoins.ui.components.rememberBarTab
import com.michele.eurocoins.ui.components.FilterGroupHeader
import com.michele.eurocoins.ui.components.FilterSheet
import com.michele.eurocoins.ui.components.FloatingSearchBar
import com.michele.eurocoins.ui.components.MultiChoiceSection
import com.michele.eurocoins.ui.components.RegularCollectionSheet
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.michele.eurocoins.ui.components.floatingBarClearance
import com.michele.eurocoins.ui.components.rememberFloatingBarState
import com.michele.eurocoins.ui.components.rememberTabPagerState
import com.michele.eurocoins.ui.theme.appBarColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/**
 * Catalogo Regular Issues: un selettore Countries / Denominations / All. Countries è la griglia dei paesi
 * (un tocco apre le serie), Denominations una card per taglio (un tocco apre l'elenco di quel taglio in
 * tutti i paesi), All l'elenco di tutte le righe (il tocco apre il dettaglio, la casella il pannello di
 * collezione). In basso la stessa barra flottante di ricerca + FILTER delle commemorative, con query,
 * ordine e filtro propri di ogni scheda. Le schede si cambiano anche con uno swipe.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegularIssuesScreen(
    viewModel: RegularIssuesViewModel,
    onCountryClick: (String) -> Unit,
    onDenominationClick: (String) -> Unit,
    /** Dettaglio di un taglio dalla scheda All: serie GUARDATA e taglio. */
    onRowClick: (series: RegularIssueSeries, taglio: String) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val hazeState = remember { HazeState() }
    var showFilters by remember { mutableStateOf(false) }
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

    // Ciò che le barre a onda hanno già mostrato: resta anche mentre si guarda un elenco.
    val barMemory = rememberBarMemory()

    Scaffold(
        topBar = {
            TopAppBar(
                colors = appBarColors(),
                title = { Text(str(R.string.regular_issues)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = str(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        // Una barra per scheda: cambiando scheda lo stato riparte "visibile".
        val barState = rememberFloatingBarState(mode)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .nestedScroll(barState.connection),
        ) {
            Column {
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
                                resetScrollKey = state.prefs.countriesAscending,
                                hazeState = hazeState,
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
                            if (state.loaded && state.countries.isEmpty()) {
                                NoMatch(
                                    noMatch = R.string.no_countries_match, noMatchFilter = R.string.no_countries_filter,
                                    filtered = state.prefs.countriesCompletion != CompletionFilter.ALL,
                                    hint = str(R.string.countries_hint),
                                    query = state.prefs.countriesQuery.trim(),
                                )
                            }
                        }
                        RegularBrowseMode.DENOMINATIONS -> Box {
                            val bars = rememberBarTab(barMemory, "values", active = tabs.shown == page, loaded = state.loaded)
                            CardGrid(
                                loaded = state.loaded,
                                resetScrollKey = state.prefs.denominationsLargestFirst,
                                hazeState = hazeState,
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
                            if (state.loaded && state.denominations.isEmpty()) {
                                NoMatch(
                                    noMatch = R.string.no_values_match, noMatchFilter = R.string.no_values_filter,
                                    filtered = state.prefs.denominationsCompletion != CompletionFilter.ALL,
                                    hint = str(R.string.values_hint),
                                    query = state.prefs.denominationsQuery.trim(),
                                )
                            }
                        }
                        RegularBrowseMode.ALL -> Box {
                            // key(...) e non un LaunchedEffect: lo scorrimento si ricrea nella stessa composizione,
                            // come nelle liste di Commemorative (un effetto arriverebbe un fotogramma dopo).
                            key(state.prefs.allOrder) {
                                val listState = rememberLazyListState()
                                val thumbnailUrls = remember(state.all) { state.all.map { it.denomination.image.urlImmagineFonte } }
                                // Indice 0 della lista è il conteggio: la riga i è l'elemento i + 1.
                                PrefetchThumbnails(listState = listState, urls = thumbnailUrls, style = ThumbnailStyle.REGULAR, firstIndex = 1)
                                val scrollTarget by viewModel.scrollTo.collectAsState()
                                val highlight = rememberReturnHighlight<RegularPageKey>()
                                ScrollToRequestedItem(
                                    target = scrollTarget,
                                    listState = listState,
                                    ready = state.all.isNotEmpty(),
                                    rowHeight = ListRowHeight,
                                    indexOf = { key ->
                                        state.all.indexOfFirst {
                                            it.paese == key.paese && it.viewedSeries.ordineCronologico == key.ordine &&
                                                it.denomination.image.taglio == key.taglio
                                        }.let { if (it < 0) -1 else it + 1 }
                                    },
                                    highlight = highlight,
                                    onHandled = viewModel::consumeScrollTo,
                                )
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize().hazeSource(hazeState),
                                    contentPadding = PaddingValues(bottom = floatingBarClearance()),
                                ) {
                                    if (state.loaded) {
                                        item(key = "count") {
                                            ListCount(state.all.size, filtering = state.prefs.allQuery.isNotBlank() || state.prefs.allOwnership != OwnershipFilter.ALL)
                                        }
                                    }
                                    items(state.all, key = { "${it.paese}|${it.viewedSeries.ordineCronologico}|${it.denomination.image.taglio}" }) { row ->
                                        // Come CoinRow: riga piccola "Paese · …" in verde sopra, il taglio come titolo. La serie
                                        // serve: lo stesso 5 cent francese compare in tre serie con la stessa foto.
                                        RegularCoinRow(
                                            image = row.denomination.image,
                                            status = "${row.flag} ${row.countryName} · ${seriesTitle(row.seriesNumber)}".trim(),
                                            statusHighlight = true,
                                            title = row.denomination.image.taglio,
                                            owned = row.owned,
                                            duplicates = duplicateCount(row.items.map { it.copies }),
                                            onClick = { onRowClick(row.viewedSeries, row.denomination.image.taglio) },
                                            highlighted = highlight.key ==
                                                RegularPageKey(row.paese, row.viewedSeries.ordineCronologico, row.denomination.image.taglio),
                                            onEditCollection = {
                                                when {
                                                    !quickAdd -> editing = row
                                                    quickTapForRegular(row.items, hasNote = notes.forItems(row.items).isNotEmpty()) == QuickTap.CONFIRM_REMOVE -> removing = row
                                                    else -> viewModel.onQuickToggle(row)
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                            if (state.loaded && state.all.isEmpty()) {
                                NoMatch(
                                    noMatch = R.string.no_coins_match, noMatchFilter = R.string.no_coins_filter,
                                    filtered = state.prefs.allOwnership != OwnershipFilter.ALL,
                                    hint = str(R.string.all_hint),
                                    query = state.prefs.allQuery.trim(),
                                )
                            }
                        }
                    }
                }
            }

            when (mode) {
                RegularBrowseMode.COUNTRIES -> FloatingSearchBar(
                    query = viewModel.countriesQueryNow,
                    onQueryChange = viewModel::setCountriesQuery,
                    placeholder = str(R.string.filter_by_country),
                    filterActive = state.prefs.countriesFilterActive,
                    onFilterClick = { showFilters = true },
                    hazeState = hazeState,
                    barState = barState,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
                RegularBrowseMode.DENOMINATIONS -> FloatingSearchBar(
                    query = viewModel.denominationsQueryNow,
                    onQueryChange = viewModel::setDenominationsQuery,
                    placeholder = str(R.string.filter_by_value),
                    filterActive = state.prefs.denominationsFilterActive,
                    onFilterClick = { showFilters = true },
                    hazeState = hazeState,
                    barState = barState,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
                RegularBrowseMode.ALL -> FloatingSearchBar(
                    query = viewModel.allQueryNow,
                    onQueryChange = viewModel::setAllQuery,
                    placeholder = str(R.string.search_country_value_series),
                    filterActive = state.prefs.allFilterActive,
                    onFilterClick = { showFilters = true },
                    hazeState = hazeState,
                    barState = barState,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }

    if (showFilters) {
        when (mode) {
            RegularBrowseMode.COUNTRIES -> FilterSheet(
                onReset = viewModel::resetCountries,
                onDismiss = { showFilters = false },
            ) {
                ChoiceSection(
                    title = str(R.string.sort_by_name),
                    options = listOf(true, false),
                    selected = state.prefs.countriesAscending,
                    label = { if (it) str(R.string.a_z) else str(R.string.z_a) },
                    onSelect = viewModel::setCountriesAscending,
                )
                ChoiceSection(
                    title = str(R.string.collection),
                    options = CompletionFilter.entries,
                    selected = state.prefs.countriesCompletion,
                    label = { it.label },
                    onSelect = viewModel::setCountriesCompletion,
                )
            }
            RegularBrowseMode.DENOMINATIONS -> FilterSheet(
                onReset = viewModel::resetDenominations,
                onDismiss = { showFilters = false },
            ) {
                ChoiceSection(
                    title = str(R.string.sort_by_value),
                    options = listOf(true, false),
                    selected = state.prefs.denominationsLargestFirst,
                    label = { if (it) str(R.string.largest_first) else str(R.string.smallest_first) },
                    onSelect = viewModel::setDenominationsLargestFirst,
                )
                ChoiceSection(
                    title = str(R.string.collection),
                    options = CompletionFilter.entries,
                    selected = state.prefs.denominationsCompletion,
                    label = { it.label },
                    onSelect = viewModel::setDenominationsCompletion,
                )
            }
            RegularBrowseMode.ALL -> FilterSheet(
                onReset = viewModel::resetAll,
                onDismiss = { showFilters = false },
            ) {
                FilterGroupHeader(str(R.string.sort_header))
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
                FilterGroupHeader(str(R.string.filter_header))
                ChoiceSection(
                    title = str(R.string.collection),
                    options = OwnershipFilter.entries,
                    selected = state.prefs.allOwnership,
                    label = { it.label },
                    onSelect = viewModel::setAllOwnership,
                )
                if (state.prefs.allOwnership == OwnershipFilter.OWNED) {
                    MultiChoiceSection(
                        title = str(R.string.owned_quality),
                        options = CoinQuality.FINISHES,
                        selected = state.prefs.allQualities,
                        label = { it.label },
                        onToggle = viewModel::toggleAllQuality,
                    )
                }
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
            currentItems = current.items,
            onSave = { entries, editableMints, newNotes ->
                viewModel.onSaveCollection(current, entries, editableMints, newNotes)
                editing = null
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

/**
 * Nessuna card o riga corrisponde alla ricerca o al filtro. A differenza di Commemorative non c'è il
 * pulsante "Search all" sulle griglie: l'avviso resta semplice, la scheda All si sceglie dal selettore.
 */
@Composable
private fun NoMatch(@StringRes noMatch: Int, @StringRes noMatchFilter: Int, filtered: Boolean, hint: String, query: String) {
    EmptyState(title = if (query.isEmpty()) str(noMatchFilter) else str(noMatch, query), filtered = filtered, hint = hint)
}
