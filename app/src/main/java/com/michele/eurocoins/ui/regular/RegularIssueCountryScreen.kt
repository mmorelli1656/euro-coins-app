package com.michele.eurocoins.ui.regular

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.QuickTap
import com.michele.eurocoins.data.RegularIssueSeries
import com.michele.eurocoins.data.SeriesPeriod
import com.michele.eurocoins.data.YearOption
import com.michele.eurocoins.data.coinNotes
import com.michele.eurocoins.data.displayDescription
import com.michele.eurocoins.data.duplicateCount
import com.michele.eurocoins.data.hasOwnNote
import com.michele.eurocoins.data.quickTapForRegular
import com.michele.eurocoins.data.seriesTextCredits
import com.michele.eurocoins.data.seriesTextLabel
import com.michele.eurocoins.data.seriesTitle
import com.michele.eurocoins.data.seriesWithDistinctTexts
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.LocalCollectionNotes
import com.michele.eurocoins.ui.components.LocalQuickAdd
import com.michele.eurocoins.ui.components.RegularCollectionSheet
import com.michele.eurocoins.ui.components.RemoveConfirmDialog
import com.michele.eurocoins.ui.components.regularRemovalMessage
import com.michele.eurocoins.ui.detail.NotesCard
import com.michele.eurocoins.ui.detail.PagePositionPill
import com.michele.eurocoins.ui.detail.SourceCredits
import com.michele.eurocoins.ui.detail.SourceItem
import com.michele.eurocoins.ui.detail.StackedPager
import com.michele.eurocoins.ui.detail.pageIn
import com.michele.eurocoins.ui.theme.appBarColors

/**
 * Le serie divisionali (1 cent - 2 euro) di un paese. Un paese con più serie (8 su 25: Vaticano 6, Belgio 3...) si apre sulla
 * vetrina ([SeriesShowcase]): il 2 euro di ogni serie, che porta alle sue 8 monete, e sotto le descrizioni. Con una serie sola
 * si va dritti alle monete. [seriesNumber] (1-based) è la serie da aprire: dalla vetrina, o da una medaglia o un obiettivo;
 * null = nessuna.
 */
@Composable
fun RegularIssueCountryScreen(
    viewModel: RegularIssueCountryViewModel,
    seriesNumber: Int?,
    onSeriesClick: (Int) -> Unit,
    onDenominationClick: (SeriesUiState, String) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    when {
        // Dati non ancora letti: il pager deve nascere quando sa quante pagine ha, o perderebbe quella da cui ripartire.
        state.series.isEmpty() -> CountryScaffold(state, onBack) {}
        seriesNumber == null && state.series.size > 1 -> CountryScaffold(state, onBack) { ShowcasePage(state, it, onSeriesClick) }
        else -> SeriesPages(state, viewModel, startIndex = (seriesNumber ?: 1) - 1, onDenominationClick, onBack)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountryScaffold(
    state: RegularIssueCountryUiState,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                colors = appBarColors(),
                title = { Text("${state.flag} ${state.countryName}".trim()) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = str(R.string.back))
                    }
                },
                actions = actions,
            )
        },
        content = content,
    )
}

/** La vetrina delle serie, alta quanto lo spazio che avanza, e sotto le descrizioni. */
@Composable
private fun ShowcasePage(state: RegularIssueCountryUiState, padding: PaddingValues, onSeriesClick: (Int) -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val available = maxHeight - padding.calculateTopPadding() - padding.calculateBottomPadding() - PAGE_BOTTOM
        ScrollingPage(padding) { scrollState, viewport ->
            ShowcaseStack(available) {
                SeriesShowcase(state.series, onSeriesClick, Modifier.padding(horizontal = SHOWCASE_MARGIN))
                SeriesTexts(state.series.map { it.series }, SHOWCASE_MARGIN, scrollState, viewport, compact = true)
            }
        }
    }
}

/** Altezza dei testi quando sono chiusi, scritta durante il layout (non è stato osservabile). */
private class ClosedTexts {
    var height = Int.MAX_VALUE
}

/**
 * La vetrina (primo figlio) riempie l'altezza [available] che i testi sotto lasciano libera; se non basta, la pagina scorre.
 * Conta l'altezza dei testi CHIUSI: quando se ne apre uno le monete restano ferme e la pagina si allunga.
 */
@Composable
private fun ShowcaseStack(available: Dp, content: @Composable () -> Unit) {
    val closed = remember(available, LocalDensity.current) { ClosedTexts() }
    Layout(content = content) { measurables, constraints ->
        val loose = constraints.copy(minHeight = 0)
        val texts = measurables.drop(1).map { it.measure(loose) }
        val textsHeight = texts.sumOf { it.height }
        closed.height = minOf(closed.height, textsHeight)
        val showcase = measurables.first().measure(loose.copy(minHeight = (available.roundToPx() - closed.height).coerceAtLeast(0)))
        layout(constraints.maxWidth, showcase.height + textsHeight) {
            showcase.place(0, 0)
            var y = showcase.height
            for (text in texts) {
                text.place(0, y)
                y += text.height
            }
        }
    }
}

/**
 * Le monete di una serie. Da una serie all'altra si passa anche con uno swipe, con lo stesso pager del dettaglio di una moneta:
 * stessa animazione, stesso suggerimento le prime volte e stessa posizione "4 / 6" in alto. Con una serie sola è una pagina e basta.
 */
@Composable
private fun SeriesPages(
    state: RegularIssueCountryUiState,
    viewModel: RegularIssueCountryViewModel,
    startIndex: Int,
    onDenominationClick: (SeriesUiState, String) -> Unit,
    onBack: () -> Unit,
) {
    val pages = state.series
    val pagerState = rememberPagerState(initialPage = pageIn(pages, startIndex)) { pages.size }
    CountryScaffold(
        state = state,
        onBack = onBack,
        actions = { if (pages.size > 1) PagePositionPill("${pageIn(pages, pagerState.currentPage) + 1} / ${pages.size}") },
    ) { padding ->
        StackedPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
            key = { pages[it].series.ordineCronologico },
        ) { page ->
            SeriesPage(
                countryName = state.countryName,
                current = pages[page],
                showAbout = pages.size == 1,
                bottom = padding.calculateBottomPadding(),
                viewModel = viewModel,
                onDenominationClick = { onDenominationClick(pages[page], it) },
            )
        }
    }
}

/**
 * Una card per taglio (stesso linguaggio di `CoinRow` in Commemorative: miniatura, stato di possesso, casella). La casella apre
 * `RegularCollectionSheet` per registrare le annate possedute. La descrizione sta qui, sotto i tagli, solo se il paese ha una
 * serie sola ([showAbout]); altrimenti è nella pagina del paese.
 */
@Composable
private fun SeriesPage(
    countryName: String,
    current: SeriesUiState,
    showAbout: Boolean,
    bottom: Dp,
    viewModel: RegularIssueCountryViewModel,
    onDenominationClick: (String) -> Unit,
) {
    val quickAdd = LocalQuickAdd.current
    val notes = LocalCollectionNotes.current
    var editing by remember { mutableStateOf<DenominationUiState?>(null) }
    // Quick add su un taglio con dettagli (anni, finiture, prezzo, data): conferma di rimozione, mai il pannello.
    var removing by remember { mutableStateOf<DenominationUiState?>(null) }

    ScrollingPage(PaddingValues(bottom = bottom)) { scrollState, viewport ->
        SeriesTitle(current.number, current.period)
        for (denom in current.denominations) {
            key(denom.image.taglio) {
                DenominationRow(
                    denom = denom,
                    onClick = { onDenominationClick(denom.image.taglio) },
                    onEditCollection = {
                        when {
                            !quickAdd -> editing = denom
                            quickTapForRegular(denom.items, hasNote = notes.forItems(denom.items).isNotEmpty()) == QuickTap.CONFIRM_REMOVE -> removing = denom
                            else -> viewModel.onQuickToggle(denom.denomination, denom.items)
                        }
                    },
                )
            }
        }
        // La descrizione sta SOTTO i tagli: la lista (e le caselle della collezione) è ciò che si usa qui, il testo è
        // contesto da leggere una volta, come "About this coin" nel dettaglio.
        if (showAbout) SeriesTexts(listOf(current.series), ROWS_MARGIN, scrollState, viewport)
    }

    editing?.let { target ->
        // La serie del taglio, non quella guardata: un taglio rimasto invariato (es. Francia
        // 5 cent nella serie 2022) è la moneta della serie che l'ha introdotto, e si salva lì.
        RegularCollectionSheet(
            countryName = countryName,
            series = target.series,
            seriesNumber = current.number,
            denomination = target.image,
            currentItems = target.items,
            onSave = { entries, editableMints, newNotes ->
                viewModel.onSaveCollection(target.denomination, entries, editableMints, newNotes)
                editing = null
            },
            onDismiss = { editing = null },
        )
    }

    removing?.let { target ->
        RemoveConfirmDialog(
            message = regularRemovalMessage(
                denomination = target.image.taglio,
                where = "$countryName · ${seriesTitle(current.number)}",
                years = target.items.map { YearOption(it.anno, it.variety) },
                mints = target.items.map { it.mint },
                copies = target.items.map { it.copies },
                notes = notes.forItems(target.items).size + target.items.coinNotes(),
            ),
            onConfirm = {
                viewModel.onRemoveAll(target.denomination)
                removing = null
            },
            onDismiss = { removing = null },
        )
    }
}

/**
 * Pagina che scorre. `Column` e non `LazyColumn`: `NotesCard` (la descrizione) scorre la pagina per centrarsi quando si allarga e
 * vuole uno `ScrollState`; gli elementi sono al massimo 8, una lista lazy non farebbe risparmiare nulla.
 */
@Composable
private fun ScrollingPage(padding: PaddingValues, content: @Composable (ScrollState, () -> Rect?) -> Unit) {
    val scrollState = rememberScrollState()
    var viewport by remember { mutableStateOf<Rect?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = padding.calculateTopPadding())
            .onGloballyPositioned { viewport = it.boundsInWindow() }
            .verticalScroll(scrollState)
            .padding(bottom = padding.calculateBottomPadding() + PAGE_BOTTOM),
    ) {
        content(scrollState) { viewport }
    }
}

/** Titolo 20 sp Bold e periodo 15 sp: a 16/13 sp il titolo non staccava dal testo delle card sotto (14/13 sp). */
@Composable
private fun SeriesTitle(number: Int, period: SeriesPeriod) {
    Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp)) {
        Text(
            seriesTitle(number),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
        )
        // Periodo come dato secondario: il numero resta il titolo, l'anno non compete con lui.
        period.label?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Le descrizioni delle serie di un paese ([all]), ogni testo una volta sola, ciascuna in una card espandibile (`NotesCard`, la
 * stessa di "About this coin" nel dettaglio: 4 righe + "Show more"). Le fonti stanno tutte in fondo, SEMPRE visibili anche a
 * card chiuse, nel formato di tutti i crediti: centrate e con il link alla pagina da cui viene il testo ([seriesTextCredits]). Se
 * dentro c'è una frase nostra ([hasOwnNote]) lo si dice sotto. Senza descrizioni non compare niente. [compact]: sotto la vetrina
 * le card stanno in secondo piano, con 2 righe e la freccia.
 */
@Composable
private fun SeriesTexts(all: List<RegularIssueSeries>, margin: Dp, scrollState: ScrollState, viewport: () -> Rect?, compact: Boolean = false) {
    val described = seriesWithDistinctTexts(all)
    if (described.isEmpty()) return
    Column(
        modifier = Modifier.fillMaxWidth().padding(start = margin, end = margin, top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        for (series in described) {
            key(series.ordineCronologico) {
                NotesCard(series.displayDescription(), scrollState, viewport, label = seriesTextLabel(all, series), compact = compact)
            }
        }
        SourceCredits(
            sources = seriesTextCredits(all).map { SourceItem(it.label, it.source, it.url) },
            licenseLine = if (described.any { it.hasOwnNote }) str(R.string.series_own_note) else null,
        )
    }
}

/** La riga di un taglio nella serie: stato di possesso sopra, il taglio come titolo. */
@Composable
private fun DenominationRow(denom: DenominationUiState, onClick: () -> Unit, onEditCollection: () -> Unit) {
    RegularCoinRow(
        image = denom.image,
        // Solo la voce senza anno (Quick add): "Owned", non "0 years owned".
        status = when {
            denom.items.isEmpty() -> str(R.string.not_owned)
            denom.ownedYears == 0 -> str(R.string.owned)
            else -> plural(R.plurals.years_owned, denom.ownedYears)
        },
        statusHighlight = denom.items.isNotEmpty(),
        title = denom.image.taglio,
        owned = denom.items.isNotEmpty(),
        duplicates = duplicateCount(denom.items.map { it.copies }),
        onClick = onClick,
        onEditCollection = onEditCollection,
    )
}

/** L'aria in fondo alle pagine. */
private val PAGE_BOTTOM = 16.dp

/** I margini delle due pagine: quello della vetrina (come le schede della Home) e quello delle righe ([RegularCoinRow]). */
private val SHOWCASE_MARGIN = 16.dp
private val ROWS_MARGIN = 12.dp
