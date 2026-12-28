package com.michele.eurocoins.ui.browse

import com.michele.eurocoins.ui.components.rememberSearchField
import com.michele.eurocoins.ui.components.rememberSearchBack
import com.michele.eurocoins.ui.components.SortSheet
import com.michele.eurocoins.ui.components.SearchShortcuts
import com.michele.eurocoins.ui.components.OtherCatalogRow
import com.michele.eurocoins.ui.components.CollectionFilterSheet
import com.michele.eurocoins.ui.components.ActiveFilterPill
import com.michele.eurocoins.ui.list.CoinListSortSheet
import com.michele.eurocoins.ui.list.CoinListFilterSheet
import com.michele.eurocoins.data.SearchShortcut
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.layout.Row
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import com.michele.eurocoins.R
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.AppTopBar
import com.michele.eurocoins.ui.components.EmptyState
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.key
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.michele.eurocoins.data.Progress
import com.michele.eurocoins.ui.components.ModeSelector
import com.michele.eurocoins.ui.components.ChoiceSection
import com.michele.eurocoins.ui.components.BarTab
import com.michele.eurocoins.ui.components.CollectionProgressBar
import com.michele.eurocoins.ui.components.rememberBarMemory
import com.michele.eurocoins.ui.components.rememberBarTab
import com.michele.eurocoins.ui.components.FloatingSearchBar
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.michele.eurocoins.ui.components.floatingBarClearance
import com.michele.eurocoins.ui.components.rememberFloatingBarState
import com.michele.eurocoins.ui.components.rememberTabPagerState
import com.michele.eurocoins.ui.list.CoinListContent
import com.michele.eurocoins.ui.list.CoinListViewModel
import com.michele.eurocoins.ui.theme.Motion
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/**
 * Catalogo commemorative: un selettore Years / Countries / All. Years e
 * Countries sono griglie di card (un tocco apre la lista filtrata), All è
 * l'elenco completo. In basso una barra flottante: la ricerca trova sempre le monete, da ogni scheda, e i risultati prendono
 * il posto delle schede (2026-12-28; prima Years e Countries cercavano solo le proprie card). I cerchi dell'ordine e dei
 * filtri valgono per la scheda mostrata. Le schede si cambiano anche con uno swipe (la barra resta ferma).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    viewModel: BrowseViewModel,
    allCoinsViewModel: CoinListViewModel,
    /** Le monete trovate dalla ricerca. */
    foundCoinsViewModel: CoinListViewModel,
    /** La ricerca con cui la pagina si è aperta, dall'altro catalogo. */
    startQuery: String,
    onYearClick: (Int, Boolean) -> Unit,
    onCountryClick: (String) -> Unit,
    /** La moneta e l'elenco da cui è stata toccata. */
    onCoinClick: (Long, CoinListViewModel) -> Unit,
    /** La stessa ricerca nelle Regular Issues. */
    onSearchRegular: (String) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val hazeState = remember { HazeState() }
    var showFilters by remember { mutableStateOf(false) }
    var showSort by remember { mutableStateOf(false) }
    val search = rememberSearchField(viewModel.query.value, viewModel::onQueryChange)
    val found by foundCoinsViewModel.uiState.collectAsState()
    val extras by viewModel.extras.collectAsState()
    val all by allCoinsViewModel.uiState.collectAsState()
    // I risultati arrivano qualche fotogramma dopo la prima lettera: fino ad allora restano le schede.
    val searching = search.hasQuery && found.query.isNotBlank()
    val goBack = rememberSearchBack(search, startQuery, onBack)
    // Le schede si cambiano dal selettore o con uno swipe: comanda il pager, il ViewModel ricorda dove si è fermato.
    val tabs = rememberTabPagerState(
        count = BrowseMode.entries.size,
        initialPage = state.mode.ordinal,
        onSettled = { viewModel.onModeChange(BrowseMode.entries[it]) },
    )
    val mode = BrowseMode.entries[tabs.shown]
    // Cercando valgono il filtro e l'ordine della scheda All, da qualunque scheda si sia partiti.
    val scope = if (searching) BrowseMode.ALL else mode
    // Mentre si cerca le schede non ci sono: qui resta dove erano scorse.
    val tabsState = rememberSaveableStateHolder()

    // Ciò che le barre a onda hanno già mostrato: resta anche mentre si guarda un elenco.
    val barMemory = rememberBarMemory()

    Scaffold(
        topBar = {
            AppTopBar(str(R.string.commemorative), onBack = goBack)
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
                CoinListContent(
                    viewModel = foundCoinsViewModel,
                    onCoinClick = { onCoinClick(it, foundCoinsViewModel) },
                    hazeState = hazeState,
                    scrollResetKey = found.query.trim(),
                    aboveCoins = {
                        SearchShortcuts(extras.shortcuts) { shortcut ->
                            when (shortcut) {
                                is SearchShortcut.Country -> onCountryClick(shortcut.paese)
                                is SearchShortcut.Year -> onYearClick(shortcut.year, shortcut.joint)
                                is SearchShortcut.Value -> Unit
                            }
                        }
                    },
                    belowCoins = {
                        OtherCatalogRow(str(R.string.regular_issues), extras.otherCount) { onSearchRegular(search.text.trim()) }
                    },
                )
            } else tabsState.SaveableStateProvider("tabs") { Column {
                ModeSelector(
                    modes = BrowseMode.entries,
                    selected = mode,
                    label = { mode ->
                        when (mode) {
                            BrowseMode.YEARS -> str(R.string.years)
                            BrowseMode.COUNTRIES -> str(R.string.countries)
                            BrowseMode.ALL -> str(R.string.tab_all)
                        }
                    },
                    onSelected = { tabs.select(it.ordinal) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    position = tabs.position,
                )

                HorizontalPager(
                    state = tabs.pager,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    when (BrowseMode.entries[page]) {
                        BrowseMode.YEARS -> Box {
                            val bars = rememberBarTab(barMemory, "years", active = tabs.shown == page, loaded = state.loaded)
                            CardGrid(
                                loaded = state.loaded,
                                resetScrollKey = state.prefs.yearsAscending to state.prefs.yearsCompletion,
                                hazeState = hazeState,
                                filter = state.prefs.yearsFilter,
                                onRemoveFilter = { viewModel.setYearsCompletion(CompletionFilter.ALL) },
                                empty = if (state.years.isEmpty()) str(R.string.no_years_filter) else null,
                            ) {
                                items(state.years, key = { "${it.year}_${it.commonOnly}" }) { card ->
                                    BrowseCard(
                                        onClick = { onYearClick(card.year, card.commonOnly) },
                                        badge = if (card.commonOnly) { { CommonIssueBadge() } } else null,
                                    ) {
                                        YearTitle(card.year)
                                        CardFooter(card.progress, bars, key = "${card.year}_${card.commonOnly}")
                                    }
                                }
                            }
                        }
                        BrowseMode.COUNTRIES -> Box {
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
                                        CardFooter(card.progress, bars, key = card.paese)
                                    }
                                }
                            }
                        }
                        BrowseMode.ALL -> CoinListContent(
                            viewModel = allCoinsViewModel,
                            onCoinClick = { onCoinClick(it, allCoinsViewModel) },
                            hazeState = hazeState,
                        )
                    }
                }
            } }

            // Una barra sola per schede e risultati: cambiandola, il campo perderebbe il cursore alla prima lettera.
            FloatingSearchBar(
                search = search,
                placeholder = str(R.string.find_a_coin),
                filterActive = when (scope) {
                    BrowseMode.YEARS -> state.prefs.yearsFilter
                    BrowseMode.COUNTRIES -> state.prefs.countriesFilter
                    BrowseMode.ALL -> all.options.activeFilter
                } != null,
                onFilterClick = { showFilters = true },
                sortActive = when (scope) {
                    BrowseMode.YEARS -> state.prefs.yearsAscending
                    BrowseMode.COUNTRIES -> !state.prefs.countriesAscending
                    BrowseMode.ALL -> all.options.sorted
                },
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
            BrowseMode.YEARS -> CollectionFilterSheet(CompletionFilter.entries, state.prefs.yearsCompletion, { it.label }, viewModel::setYearsCompletion, onDismiss)
            BrowseMode.COUNTRIES -> CollectionFilterSheet(CompletionFilter.entries, state.prefs.countriesCompletion, { it.label }, viewModel::setCountriesCompletion, onDismiss)
            BrowseMode.ALL -> CoinListFilterSheet(allCoinsViewModel, all.options, onDismiss)
        }
    }

    if (showSort) {
        val onDismiss = { showSort = false }
        when (scope) {
            BrowseMode.YEARS -> SortSheet(onReset = viewModel::resetYearsOrder, onDismiss = onDismiss) {
                ChoiceSection(
                    title = str(R.string.sort_by_year),
                    options = listOf(false, true),
                    selected = state.prefs.yearsAscending,
                    label = { if (it) str(R.string.oldest_first) else str(R.string.newest_first) },
                    onSelect = viewModel::setYearsAscending,
                )
            }
            BrowseMode.COUNTRIES -> SortSheet(onReset = viewModel::resetCountriesOrder, onDismiss = onDismiss) {
                ChoiceSection(
                    title = str(R.string.sort_by_name),
                    options = listOf(true, false),
                    selected = state.prefs.countriesAscending,
                    label = { if (it) str(R.string.a_z) else str(R.string.z_a) },
                    onSelect = viewModel::setCountriesAscending,
                )
            }
            BrowseMode.ALL -> CoinListSortSheet(allCoinsViewModel, all.options, onDismiss)
        }
    }
}

@Composable
internal fun CardGrid(
    resetScrollKey: Any,
    loaded: Boolean,
    hazeState: HazeState,
    /** Il filtro acceso: la pillola che lo toglie, in una riga sua sopra le card. */
    filter: String? = null,
    onRemoveFilter: () -> Unit = {},
    /** Nessuna card con quel filtro. */
    empty: String? = null,
    content: androidx.compose.foundation.lazy.grid.LazyGridScope.() -> Unit,
) {
    // Cambiando l'ordine le card mantengono la loro chiave, quindi la griglia
    // resterebbe scorsa "a metà" sulla nuova sequenza: si riparte dall'inizio.
    // Si ricrea la griglia intera, nella stessa composizione: un LaunchedEffect arriva un frame dopo e lascia un
    // fotogramma scorso a metà; con il solo stato nuovo la griglia restava agganciata alla prima card, e la pillola
    // di un filtro appena acceso finiva nascosta sopra.
    // Alla prima apertura i dati arrivano qualche fotogramma dopo la schermata: senza questo la griglia
    // vuota lascia il posto alle card di colpo. Il fade parte dall'arrivo dei dati (vedi BrowseUiState.loaded).
    val alpha by animateFloatAsState(if (loaded) 1f else 0f, tween(Motion.NORMAL), label = "gridFade")
    key(resetScrollKey) {
        LazyVerticalGrid(
            state = rememberLazyGridState(),
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha }.hazeSource(hazeState),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = floatingBarClearance()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (filter != null) item(key = "filter", span = { GridItemSpan(maxLineSpan) }) { Row { ActiveFilterPill(filter, onRemoveFilter) } }
            if (loaded && empty != null) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) { EmptyState(title = empty, onClearFilters = onRemoveFilter, hint = "") }
            }
            content()
        }
    }
}

@Composable
internal fun BrowseCard(
    onClick: () -> Unit,
    badge: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Box {
            Column(modifier = Modifier.padding(14.dp)) { content() }
            // Fuori dal flusso del testo apposta: in riga con l'anno la scritta
            // ne cambiava l'altezza e rompeva l'allineamento con le card normali.
            if (badge != null) {
                Box(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) { badge() }
            }
        }
    }
}

/**
 * L'anno di una card, largo al massimo quanto lascia la pillola "Joint" nell'angolo: con i caratteri al massimo ci finiva sotto
 * ("2022" coperto da "Comune"). Si stringe in tutte le card, anche senza pillola, e della stessa misura: restano uguali tra loro.
 */
@Composable
private fun YearTitle(year: Int) {
    val style = MaterialTheme.typography.headlineMedium
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val widest = measurer.measure(WIDEST_YEAR, style, maxLines = 1).size.width
        val room = with(LocalDensity.current) { (maxWidth - JOINT_BADGE_ROOM).toPx() }
        val scale = (room / widest).coerceAtMost(1f)
        // In pixel: da Android 14 i caratteri ingranditi non crescono tutti uguali, e un numero più piccolo di sp cresce di più.
        val size = with(LocalDensity.current) { (style.fontSize.toPx() * scale).toSp() }
        Text(year.toString(), style = if (scale < 1f) style.copy(fontSize = size, lineHeight = size * 1.3f) else style, maxLines = 1, softWrap = false)
    }
}

/** Le cifre del carattere non sono larghe uguali: si misura sempre lo stesso anno, o "2011" uscirebbe più grande di "2020". */
private const val WIDEST_YEAR = "2020"

/** Quanto la pillola (che non cresce con i caratteri) entra nella larghezza del testo, più un po' d'aria. */
private val JOINT_BADGE_ROOM = 62.dp

/** Pillola "Joint", una sola per tutta l'app (anche in Statistics): segnala le card degli anni con un'emissione commemorativa congiunta (per intero, "Joint issue", dove c'è spazio). */
@Composable
internal fun CommonIssueBadge() {
    // Decorazione: non segue la dimensione del carattere di sistema, altrimenti a font grandi cresce
    // e copre l'anno della card (non c'è spazio in quell'angolo).
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f)) {
    Text(
        text = str(R.string.joint),
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(20.dp))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    )
    }
}

@Composable
internal fun CardFooter(progress: Progress, bars: BarTab, key: String) {
    Text(
        text = plural(R.plurals.coins_total, progress.total),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    // 7 dp sopra e non 10: la barra a onda è più alta di quella dritta, la card resta alta uguale.
    CollectionProgressBar(progress = progress, bars = bars, key = key, modifier = Modifier.padding(top = 7.dp))
}
