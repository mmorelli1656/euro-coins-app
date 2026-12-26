package com.michele.eurocoins.ui.list

import com.michele.eurocoins.R
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.DuplicateBadge
import com.michele.eurocoins.data.duplicateCount
import com.michele.eurocoins.ui.components.LocalCollectionNotes
import com.michele.eurocoins.ui.components.commemorativeRemovalMessageFor
import com.michele.eurocoins.ui.components.RemoveConfirmDialog
import com.michele.eurocoins.data.QuickTap
import com.michele.eurocoins.data.quickTapFor
import com.michele.eurocoins.ui.components.CollectionControl
import com.michele.eurocoins.ui.components.LocalQuickAdd
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.key
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Public

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme

import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text

import androidx.compose.material3.TopAppBar
import com.michele.eurocoins.ui.theme.appBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImagePainter
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import com.michele.eurocoins.data.Coin
import com.michele.eurocoins.data.MintFinish
import com.michele.eurocoins.data.displayCountry
import com.michele.eurocoins.data.displayTema
import com.michele.eurocoins.data.coinNotes
import com.michele.eurocoins.data.stableKey
import com.michele.eurocoins.ui.components.CoinThumbnailRing
import com.michele.eurocoins.ui.components.InfoNote
import com.michele.eurocoins.ui.components.CollectionSheet
import com.michele.eurocoins.ui.components.ListThumbnailSize
import com.michele.eurocoins.ui.components.ListRowHeight
import com.michele.eurocoins.ui.components.ListPlaceholderCircle
import com.michele.eurocoins.ui.components.ListEuroPlaceholder
import com.michele.eurocoins.ui.components.PrefetchThumbnails
import com.michele.eurocoins.ui.components.rememberThumbnailPx
import com.michele.eurocoins.ui.components.thumbnailRequest
import com.michele.eurocoins.ui.components.ScrollToRequestedItem
import com.michele.eurocoins.ui.components.rememberReturnHighlight
import com.michele.eurocoins.ui.components.returnHighlight
import com.michele.eurocoins.ui.components.ThumbnailColorFilter
import com.michele.eurocoins.ui.components.ThumbnailFilterQuality
import com.michele.eurocoins.ui.components.ThumbnailSharpen
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.michele.eurocoins.ui.components.floatingBarClearance
import com.michele.eurocoins.ui.components.rememberFloatingBarState
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoinListScreen(
    viewModel: CoinListViewModel,
    filter: CoinFilter,
    onCoinClick: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val hazeState = remember { HazeState() }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = appBarColors(),
                title = { Text(state.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = str(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        val barState = rememberFloatingBarState()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .nestedScroll(barState.connection),
        ) {
            CoinListContent(
                viewModel = viewModel,
                onCoinClick = onCoinClick,
                hazeState = hazeState,
                headerNote = if (filter is CoinFilter.Year && !filter.commonOnly && filter.year == IN_PROGRESS_YEAR) IN_PROGRESS_NOTE else null,
            )
            CoinListSearchBar(
                viewModel = viewModel,
                placeholder = when (filter) {
                    CoinFilter.All -> str(R.string.search_theme_country_year)
                    is CoinFilter.Year -> str(R.string.search_theme_country)
                    is CoinFilter.Country -> str(R.string.search_theme_year)
                },
                hazeState = hazeState,
                barState = barState,
            )
        }
    }
}

/**
 * Conteggio + elenco: riusato dalle liste filtrate (anno/paese) e dalla
 * scheda "All". La barra di ricerca è a parte ([CoinListSearchBar]) e
 * galleggia sopra: l'elenco è la sorgente del vetro ([hazeState]) e lascia
 * spazio in fondo perché l'ultima moneta non resti coperta.
 */
@Composable
fun CoinListContent(
    viewModel: CoinListViewModel,
    onCoinClick: (Long) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    headerNote: String? = null,
    /** Cambia = la lista riparte dall'inizio (es. "Search all coins" verso una scheda All già scorsa). */
    scrollResetKey: Any = Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val quickAdd = LocalQuickAdd.current
    var editing by remember { mutableStateOf<Coin?>(null) }
    // Quick add su una moneta con dettagli (BU, Proof, prezzo, data): conferma di rimozione, mai il pannello.
    var removing by remember { mutableStateOf<Coin?>(null) }

    editing?.let { coin ->
        CollectionSheet(
            coin = coin,
            currentItems = state.collection[coin.stableKey].orEmpty(),
            onSave = { entries, editableMints, note ->
                viewModel.onSaveCollection(coin, entries, editableMints, note)
                editing = null
            },
            onDismiss = { editing = null },
        )
    }

    val notes = LocalCollectionNotes.current
    removing?.let { coin ->
        val owned = state.collection[coin.stableKey].orEmpty()
        RemoveConfirmDialog(
            message = commemorativeRemovalMessageFor(
                coin.displayTema(),
                owned.map { MintFinish(it.mint, it.quality) },
                copies = owned.map { it.copies },
                notes = owned.coinNotes() + if (notes.forCoin(coin.stableKey) != null) 1 else 0,
            ),
            onConfirm = {
                // La conferma toglie TUTTO ciò che la riga vede, anche le voci con zecca.
                viewModel.onRemoveAll(coin)
                removing = null
            },
            onDismiss = { removing = null },
        )
    }

    val filtering = state.query.isNotBlank() || state.options.isActive
    // Stato nuovo a ogni cambio d'ordinamento: con le chiavi stabili la lista
    // altrimenti "segue" la moneta ancorata nella nuova sequenza e salta.
    val listState = key(state.options.orderKey, scrollResetKey) { rememberLazyListState() }
    // Indice 0 della lista è l'intestazione "N coins": la moneta i è l'elemento i + 1.
    val thumbnailUrls = remember(state.coins) { state.coins.map { if (it.hasImage()) it.urlImmagineFonte else null } }
    PrefetchThumbnails(listState = listState, urls = thumbnailUrls, transformations = CoinThumbnailTransformations, firstIndex = 1)
    val scrollTarget by viewModel.scrollTo.collectAsState()
    val highlight = rememberReturnHighlight<Long>()
    // Indice 0 della lista è l'intestazione "N coins": la moneta i è l'elemento i + 1.
    ScrollToRequestedItem(
        target = scrollTarget,
        listState = listState,
        ready = state.coins.isNotEmpty(),
        rowHeight = ListRowHeight,
        indexOf = { id -> state.coins.indexOfFirst { it.id == id }.let { if (it < 0) -1 else it + 1 } },
        highlight = highlight,
        onHandled = viewModel::consumeScrollTo,
    )
    // Alla prima apertura la lista arriva dopo la schermata (state.loading): senza il fade si vedeva
    // "0 coins" e poi le righe di colpo.
    val alpha by animateFloatAsState(if (state.loading) 0f else 1f, tween(220), label = "listFade")
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().graphicsLayer { this.alpha = alpha }.hazeSource(hazeState),
        contentPadding = PaddingValues(bottom = floatingBarClearance()),
    ) {
        item {
            Column {
                Text(
                    text = plural(if (filtering) R.plurals.coins_found else R.plurals.coins_count, state.coins.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                headerNote?.let { InfoNote(it, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) }
            }
        }
        items(state.coins, key = { it.id }) { coin ->
            CoinRow(
                coin = coin,
                owned = coin.stableKey in state.collection,
                duplicates = duplicateCount(state.collection[coin.stableKey].orEmpty().map { it.copies }),
                highlighted = highlight.key == coin.id,
                onClick = { onCoinClick(coin.id) },
                onEditCollection = {
                    val items = state.collection[coin.stableKey].orEmpty()
                    when {
                        !quickAdd -> editing = coin
                        quickTapFor(items, hasNote = notes.forCoin(coin.stableKey) != null) == QuickTap.CONFIRM_REMOVE -> removing = coin
                        else -> viewModel.onQuickToggle(coin, items)
                    }
                },
            )
        }
    }
}

/**
 * L'anno ancora in corso di catalogazione: alcune monete (Lituania, Grecia, Belgio, Andorra, Monaco, Lettonia) non sono
 * ancora uscite e quelle presenti non hanno ancora foto, tirature e descrizioni complete. Quando l'anno sarà completo
 * si toglie la nota (basta cancellare queste due costanti e il parametro `headerNote`).
 */
private const val IN_PROGRESS_YEAR = 2026
private val IN_PROGRESS_NOTE: String get() = str(R.string.in_progress_note)

/** Trasformazioni della miniatura, nello stesso ordine per la riga e per il precaricamento (stessa chiave di cache in memoria). */
private val CoinThumbnailTransformations = listOf<coil3.transform.Transformation>(ThumbnailSharpen)

/** Foto pubblicata dalla fonte (non placeholder e con URL): distinta dal caso "caricamento fallito a runtime". */
private fun Coin.hasImage() = !immaginePlaceholder && urlImmagineFonte != null

@Composable
private fun CoinRow(
    coin: Coin,
    owned: Boolean,
    /** Il "×N" sull'angolo della foto, 0 = niente (vedi `duplicateCount`). */
    duplicates: Int,
    // Vero per un attimo se la lista è scorsa da sola fino a questa riga (ritorno dal dettaglio a pagine).
    highlighted: Boolean = false,
    onClick: () -> Unit,
    onEditCollection: () -> Unit,
) {
    // Una card per moneta (bianca, bordo da 1 dp, angoli 14 dp, 8 dp tra una e l'altra): senza
    // card le righe stavano direttamente sul fondo e l'elenco risultava piatto, a differenza
    // delle card di Years/Countries. Il tocco sulla card apre il dettaglio.
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
            // Altezza FISSA: le card non cambiano misura con la lunghezza del titolo (max 2 righe).
            .height(ListRowHeight)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .returnHighlight(highlighted)
            .clickable(onClick = onClick)
            .padding(start = 6.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // La miniatura non ha un tocco proprio: segue la riga e apre il dettaglio.
        Box(modifier = Modifier.size(ListThumbnailSize), contentAlignment = Alignment.Center) {
            CoinThumbnail(coin)
            DuplicateBadge(duplicates, Modifier.align(Alignment.BottomEnd))
        }
        // Altezza della card fissa ([ListRowHeight]): il testo (sottotitolo + titolo a 2 righe) è centrato e
        // sta con 2 dp di margine sopra e sotto.
        Column(
            modifier = Modifier.padding(start = 8.dp, end = 12.dp, top = 2.dp, bottom = 2.dp).weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${coin.displayCountry()} · ${coin.anno}",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (coin.emissioneComune) {
                    Icon(
                        imageVector = Icons.Filled.Public,
                        contentDescription = str(R.string.joint_description),
                        // Stesso colore della riga "Paese · Anno" accanto: si legge come parte
                        // dell'etichetta, non come un nuovo accento aggiunto solo qui.
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp).size(13.dp),
                    )
                }
            }
            Text(
                text = coin.displayTema(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        CollectionControl(owned = owned, onClick = onEditCollection)
    }
}

@Composable
private fun CoinThumbnail(coin: Coin) {
    Box(
        modifier = Modifier
            .size(ListThumbnailSize)
            .aspectRatio(1f)
            .clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        // Icona dell'euro solo quando la foto NON c'è: non ancora pubblicata dalla fonte o non
        // caricata (rete assente, link morto). Mentre la foto sta arrivando resta il solo cerchio
        // lilla: a processo appena riaperto la cache in memoria è vuota e la lettura dal disco
        // richiede qualche decina di ms, e il lampo dell'icona sembrava un nuovo download (in
        // realtà la cache su disco regge). La distinzione "non pubblicata / non caricata" resta
        // nel dettaglio, dove c'è il testo (vedi scripts/validate_image_links.py nella pipeline).
        if (!coin.hasImage()) {
            ListEuroPlaceholder()
        } else {
            val context = LocalContext.current
            // ThumbnailSharpen: riduce alla misura della miniatura e rende nitido (vedi la classe).
            val sizePx = rememberThumbnailPx()
            val request = remember(coin.urlImmagineFonte, sizePx) {
                thumbnailRequest(context, coin.urlImmagineFonte!!, sizePx, CoinThumbnailTransformations)
            }
            SubcomposeAsyncImage(
                model = request,
                contentDescription = coin.displayTema(),
                contentScale = ContentScale.Crop,
                filterQuality = ThumbnailFilterQuality,
                colorFilter = ThumbnailColorFilter,
                modifier = Modifier.fillMaxSize(),
            ) {
                when (painter.state.collectAsState().value) {
                    is AsyncImagePainter.State.Success -> {
                        SubcomposeAsyncImageContent()
                        CoinThumbnailRing()
                    }
                    is AsyncImagePainter.State.Error -> ListEuroPlaceholder()
                    else -> ListPlaceholderCircle()
                }
            }
        }
    }
}
