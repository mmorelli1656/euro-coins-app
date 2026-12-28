package com.michele.eurocoins.ui.browse

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import com.michele.eurocoins.R
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.EmptyState
import com.michele.eurocoins.ui.theme.appBarColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Button
import androidx.compose.runtime.key
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.michele.eurocoins.ui.components.FilterSheet
import com.michele.eurocoins.ui.components.FloatingSearchBar
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.michele.eurocoins.ui.components.floatingBarClearance
import com.michele.eurocoins.ui.components.rememberFloatingBarState
import com.michele.eurocoins.ui.components.rememberTabPagerState
import com.michele.eurocoins.ui.list.CoinListContent
import com.michele.eurocoins.ui.list.CoinListSearchBar
import com.michele.eurocoins.ui.list.CoinListViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/**
 * Catalogo commemorative: un selettore Years / Countries / All. Years e
 * Countries sono griglie di card (un tocco apre la lista filtrata), All è
 * l'elenco completo. In basso una barra flottante di ricerca + FILTER (che
 * contiene anche l'ordinamento) cambia contenuto con la scheda. Le schede si
 * cambiano anche con uno swipe (la barra resta ferma).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    viewModel: BrowseViewModel,
    allCoinsViewModel: CoinListViewModel,
    onYearClick: (Int, Boolean) -> Unit,
    onCountryClick: (String) -> Unit,
    onCoinClick: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val hazeState = remember { HazeState() }
    var showFilters by remember { mutableStateOf(false) }
    // Le schede si cambiano dal selettore o con uno swipe: comanda il pager, il ViewModel ricorda dove si è fermato.
    val tabs = rememberTabPagerState(
        count = BrowseMode.entries.size,
        initialPage = state.mode.ordinal,
        onSettled = { viewModel.onModeChange(BrowseMode.entries[it]) },
    )
    val mode = BrowseMode.entries[tabs.shown]
    // La scheda All ricorda dove era scorsa: un "Search all" la riporta in cima.
    var allListResets by rememberSaveable { mutableIntStateOf(0) }
    // Dal vicolo cieco di una griglia (nessuna card corrisponde): apre la scheda All con il testo già scritto.
    val searchAllCoins = { q: String ->
        allCoinsViewModel.onQueryChange(q)
        allListResets++
        tabs.select(BrowseMode.ALL.ordinal)
    }

    // Ciò che le barre a onda hanno già mostrato: resta anche mentre si guarda un elenco.
    val barMemory = rememberBarMemory()

    Scaffold(
        topBar = {
            TopAppBar(
                colors = appBarColors(),
                title = { Text(str(R.string.commemorative)) },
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
                                resetScrollKey = state.prefs.yearsAscending,
                                hazeState = hazeState,
                            ) {
                                items(state.years, key = { "${it.year}_${it.commonOnly}" }) { card ->
                                    BrowseCard(
                                        onClick = { onYearClick(card.year, card.commonOnly) },
                                        badge = if (card.commonOnly) { { CommonIssueBadge() } } else null,
                                    ) {
                                        Text(card.year.toString(), style = MaterialTheme.typography.headlineMedium)
                                        CardFooter(card.progress, bars, key = "${card.year}_${card.commonOnly}")
                                    }
                                }
                            }
                            if (state.loaded && state.years.isEmpty()) {
                                NoMatchState(
                                    noMatch = R.string.no_years_match,
                                    noMatchFilter = R.string.no_years_filter,
                                    filtered = state.prefs.yearsCompletion != CompletionFilter.ALL,
                                    hint = str(R.string.years_hint),
                                    query = state.prefs.yearsQuery.trim(),
                                    onSearchAll = { searchAllCoins(state.prefs.yearsQuery.trim()) },
                                )
                            }
                        }
                        BrowseMode.COUNTRIES -> Box {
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
                                        CardFooter(card.progress, bars, key = card.paese)
                                    }
                                }
                            }
                            if (state.loaded && state.countries.isEmpty()) {
                                NoMatchState(
                                    noMatch = R.string.no_countries_match,
                                    noMatchFilter = R.string.no_countries_filter,
                                    filtered = state.prefs.countriesCompletion != CompletionFilter.ALL,
                                    hint = str(R.string.countries_hint),
                                    query = state.prefs.countriesQuery.trim(),
                                    onSearchAll = { searchAllCoins(state.prefs.countriesQuery.trim()) },
                                )
                            }
                        }
                        BrowseMode.ALL -> CoinListContent(
                            viewModel = allCoinsViewModel,
                            onCoinClick = onCoinClick,
                            hazeState = hazeState,
                            scrollResetKey = allListResets,
                        )
                    }
                }
            }

            // La scheda "All" ha la sua barra (query e filtri del suo ViewModel).
            when (mode) {
                BrowseMode.YEARS -> FloatingSearchBar(
                    query = viewModel.yearsQueryNow,
                    onQueryChange = viewModel::setYearsQuery,
                    placeholder = str(R.string.filter_by_year),
                    filterActive = state.prefs.yearsFilterActive,
                    onFilterClick = { showFilters = true },
                    hazeState = hazeState,
                    barState = barState,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
                BrowseMode.COUNTRIES -> FloatingSearchBar(
                    query = viewModel.countriesQueryNow,
                    onQueryChange = viewModel::setCountriesQuery,
                    placeholder = str(R.string.filter_by_country),
                    filterActive = state.prefs.countriesFilterActive,
                    onFilterClick = { showFilters = true },
                    hazeState = hazeState,
                    barState = barState,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
                BrowseMode.ALL -> CoinListSearchBar(
                    viewModel = allCoinsViewModel,
                    placeholder = str(R.string.search_theme_country_year),
                    hazeState = hazeState,
                    barState = barState,
                )
            }
        }
    }

    if (showFilters) {
        when (mode) {
            BrowseMode.YEARS -> FilterSheet(
                onReset = viewModel::resetYears,
                onDismiss = { showFilters = false },
            ) {
                ChoiceSection(
                    title = str(R.string.sort_by_year),
                    options = listOf(false, true),
                    selected = state.prefs.yearsAscending,
                    label = { if (it) str(R.string.oldest_first) else str(R.string.newest_first) },
                    onSelect = viewModel::setYearsAscending,
                )
                ChoiceSection(
                    title = str(R.string.collection),
                    options = CompletionFilter.entries,
                    selected = state.prefs.yearsCompletion,
                    label = { it.label },
                    onSelect = viewModel::setYearsCompletion,
                )
            }
            BrowseMode.COUNTRIES -> FilterSheet(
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
            BrowseMode.ALL -> Unit
        }
    }
}

@Composable
internal fun CardGrid(
    resetScrollKey: Any,
    loaded: Boolean,
    hazeState: HazeState,
    content: androidx.compose.foundation.lazy.grid.LazyGridScope.() -> Unit,
) {
    // Cambiando l'ordine le card mantengono la loro chiave, quindi la griglia
    // resterebbe scorsa "a metà" sulla nuova sequenza: si riparte dall'inizio.
    // Stato ricreato nella stessa composizione (non con un LaunchedEffect, che
    // arriva un frame dopo e lascia un fotogramma con l'ordine nuovo scorso a metà).
    val gridState = key(resetScrollKey) { rememberLazyGridState() }
    // Alla prima apertura i dati arrivano qualche fotogramma dopo la schermata: senza questo la griglia
    // vuota lascia il posto alle card di colpo. Il fade parte dall'arrivo dei dati (vedi BrowseUiState.loaded).
    val alpha by animateFloatAsState(if (loaded) 1f else 0f, tween(220), label = "gridFade")
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha }.hazeSource(hazeState),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = floatingBarClearance()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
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

/** Pillola "Joint": segnala le card degli anni con un'emissione commemorativa congiunta (per intero, "Joint issue", dove c'è spazio). */
@Composable
private fun CommonIssueBadge() {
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

/**
 * Nessuna card di una griglia corrisponde. Con una ricerca porta anche alla scheda All (dove si cerca per tema, paese e anno)
 * con il testo già scritto; con il solo filtro non c'è niente da cercare altrove.
 */
@Composable
private fun NoMatchState(@StringRes noMatch: Int, @StringRes noMatchFilter: Int, filtered: Boolean, hint: String, query: String, onSearchAll: () -> Unit) {
    EmptyState(
        title = if (query.isEmpty()) str(noMatchFilter) else str(noMatch, query),
        filtered = filtered,
        hint = hint,
        action = if (query.isEmpty()) null else {
            {
                Button(onClick = onSearchAll, modifier = Modifier.padding(top = 8.dp)) {
                    Text(str(R.string.search_all_for, query), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
    )
}
