package com.michele.eurocoins.ui.regular

import com.michele.eurocoins.ui.components.listIndexOf
import com.michele.eurocoins.ui.components.DescribedHeader
import com.michele.eurocoins.data.missingRowsText
import com.michele.eurocoins.R
import com.michele.eurocoins.ui.components.rememberSearchField
import com.michele.eurocoins.ui.components.CollectionFilterSheet
import com.michele.eurocoins.data.coinNotes
import com.michele.eurocoins.data.duplicateCount
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.AppTopBar
import com.michele.eurocoins.ui.components.EmptyState
import com.michele.eurocoins.ui.components.ListCount
import com.michele.eurocoins.ui.components.LocalCollectionNotes
import com.michele.eurocoins.data.seriesTitle
import com.michele.eurocoins.data.YearOption
import com.michele.eurocoins.ui.components.regularRemovalMessage
import com.michele.eurocoins.ui.components.RemoveConfirmDialog
import com.michele.eurocoins.data.QuickTap
import com.michele.eurocoins.data.quickTapForRegular
import com.michele.eurocoins.ui.components.LocalQuickAdd
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import com.michele.eurocoins.ui.components.PrefetchThumbnails
import com.michele.eurocoins.photos.ThumbnailStyle
import com.michele.eurocoins.ui.components.ListRowHeight
import com.michele.eurocoins.ui.components.ScrollToRequestedItem
import com.michele.eurocoins.ui.components.rememberReturnHighlight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.michele.eurocoins.data.DenominationRow
import com.michele.eurocoins.data.RegularIssueSeries
import com.michele.eurocoins.ui.components.FloatingSearchBar
import com.michele.eurocoins.ui.components.RegularCollectionSheet
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.michele.eurocoins.ui.components.floatingBarClearance
import com.michele.eurocoins.ui.components.rememberFloatingBarState
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/**
 * Un taglio in tutti i paesi: una riga per serie (41), il PAESE come titolo e "Series 2 · 2008 – 2013"
 * sopra — il taglio è già nella barra in alto, ripeterlo in ogni riga sarebbe rumore. La riga è la
 * stessa [RegularCoinRow] della schermata del paese: il tocco apre il dettaglio del taglio, la casella
 * il pannello di collezione. In basso la barra flottante (ricerca per paese, serie o anno) con il cerchio dei
 * filtri; quello dell'ordine non c'è, qui l'ordine è uno solo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegularDenominationListScreen(
    taglio: String,
    viewModel: RegularDenominationListViewModel,
    onRowClick: (series: RegularIssueSeries) -> Unit,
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

    Scaffold(
        topBar = {
            AppTopBar(taglio, onBack = onBack)
        },
    ) { padding ->
        val barState = rememberFloatingBarState()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .nestedScroll(barState.connection),
        ) {
            val search = rememberSearchField(viewModel.queryNow, viewModel::onQueryChange)
            val listState = rememberLazyListState()
            val thumbnailUrls = remember(state.rows) { state.rows.map { it.denomination.image.urlImmagineFonte } }
            // Indice 0 della lista è il conteggio: la riga i è l'elemento i + 1.
            PrefetchThumbnails(listState = listState, urls = thumbnailUrls, style = ThumbnailStyle.REGULAR, firstIndex = 1)
            val scrollTarget by viewModel.scrollTo.collectAsState()
            val highlight = rememberReturnHighlight<RegularPageKey>()
            ScrollToRequestedItem(
                target = scrollTarget,
                listState = listState,
                ready = state.rows.isNotEmpty(),
                rowHeight = ListRowHeight,
                indexOf = { key ->
                    listIndexOf(
                        state.rows.indexOfFirst { it.paese == key.paese && it.viewedSeries.ordineCronologico == key.ordine }, state.rows.size, state.described,
                    )
                },
                highlight = highlight,
                onHandled = viewModel::consumeScrollTo,
            )
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().hazeSource(hazeState),
                contentPadding = PaddingValues(bottom = floatingBarClearance()),
            ) {
                if (!state.loading) item(key = "count") {
                    ListCount(
                        count = state.rows.size - state.described,
                        searching = state.query.isNotBlank(),
                        filter = state.ownership.activeLabel,
                        onRemoveFilter = viewModel::resetFilters,
                        described = state.described,
                        shareText = if (state.ownership != OwnershipFilter.MISSING || state.rows.isEmpty()) null
                        else ({ missingRowsText(state.rows, state.query) }),
                    )
                }
                if (!state.loading && state.rows.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            title = if (state.query.isBlank()) str(R.string.no_coins_filter) else str(R.string.no_coins_match, state.query.trim()),
                            onClearFilters = if (state.filterActive) viewModel::resetFilters else null,
                            hint = str(R.string.regular_list_hint),
                            suggestion = state.suggestion,
                            onSuggestion = search::write,
                        )
                    }
                }
                val coinRow: @Composable (DenominationRow) -> Unit = { row ->
                    RegularCoinRow(
                        image = row.denomination.image,
                        status = row.seriesLabel,
                        statusHighlight = false,
                        title = "${row.flag} ${row.countryName}".trim(),
                        owned = row.owned,
                        duplicates = duplicateCount(row.items.map { it.copies }),
                        onClick = { onRowClick(row.viewedSeries) },
                        excerpt = state.excerpts[row],
                        highlighted = highlight.key == RegularPageKey(row.paese, row.viewedSeries.ordineCronologico, taglio),
                        onEditCollection = {
                            when {
                            !quickAdd -> editing = row
                            quickTapForRegular(row.items, hasNote = notes.forItems(row.items).isNotEmpty()) == QuickTap.CONFIRM_REMOVE -> removing = row
                            else -> viewModel.onQuickToggle(row)
                        }
                        },
                    )
                }
                val rowKey = { row: DenominationRow -> "${row.paese}|${row.viewedSeries.ordineCronologico}" }
                val named = state.rows.size - state.described
                items(state.rows.subList(0, named), key = rowKey) { coinRow(it) }
                if (named > 0 && state.described > 0) item(key = "described") { DescribedHeader(state.described) }
                items(state.rows.subList(named, state.rows.size), key = rowKey) { coinRow(it) }
            }
            FloatingSearchBar(
                search = search,
                placeholder = str(R.string.search_country_series_year),
                filterActive = state.filterActive,
                onFilterClick = { showFilters = true },
                hazeState = hazeState,
                barState = barState,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }

    if (showFilters) {
        CollectionFilterSheet(
            options = OwnershipFilter.entries,
            selected = state.ownership,
            label = { it.label },
            onSelect = viewModel::onOwnershipChange,
            onDismiss = { showFilters = false },
            keepOpenOn = OwnershipFilter.OWNED,
            qualities = state.qualities,
            onToggleQuality = viewModel::toggleQuality,
        )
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
