package com.michele.eurocoins.ui.components

import android.content.Context
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.request.Disposable
import coil3.request.ImageRequest
import com.michele.eurocoins.photos.CoinThumbnail
import com.michele.eurocoins.photos.ThumbnailStyle

/** Lato della miniatura negli elenchi (monete commemorative e tagli Regular Issues). */
val ListThumbnailSize = 84.dp

/** Lato della miniatura in pixel, per [CoinThumbnail]. */
@Composable
fun rememberThumbnailPx(): Int = with(LocalDensity.current) { ListThumbnailSize.roundToPx() }

/**
 * Richiesta Coil di una miniatura, costruita sempre qui: la riga e [PrefetchThumbnails] devono produrre la STESSA chiave
 * di cache in memoria, altrimenti il precaricamento non serve a niente. La dimensione è esplicita (non quella del layout):
 * così la richiesta non aspetta la misura per partire e il precaricamento non deve indovinarla.
 */
fun thumbnailRequest(context: Context, thumbnail: CoinThumbnail): ImageRequest =
    ImageRequest.Builder(context).data(thumbnail).memoryCacheKey(thumbnail.key).size(thumbnail.sizePx).build()

/** Quante righe tenere pronte oltre l'ultima visibile, e quante sopra la prima (per chi torna indietro). */
private const val PREFETCH_AHEAD = 24
private const val PREFETCH_BEHIND = 8

/** Gli indici da tenere pronti con le righe [first]..[last] sullo schermo, in un elenco di [count]: prima quelle in basso. */
internal fun prefetchWindow(first: Int, last: Int, count: Int): List<Int> =
    ((first..last + PREFETCH_AHEAD) + (first - 1 downTo first - PREFETCH_BEHIND)).filter { it in 0 until count }

/**
 * Prepara in anticipo le miniature delle righe vicine a quelle visibili, fino alla cache in memoria di Coil: quando la
 * riga arriva sullo schermo la foto c'è già. [urls] è l'elenco nell'ordine della lista (null = riga senza foto),
 * [firstIndex] quanti elementi della lista precedono la prima riga (l'intestazione "N coins"). Le righe ormai lontane si
 * annullano: altrimenti, scorrendo in fretta, le foto sullo schermo farebbero la coda dietro a tutte quelle saltate.
 */
@Composable
fun PrefetchThumbnails(listState: LazyListState, urls: List<String?>, style: ThumbnailStyle, firstIndex: Int = 0) {
    val context = LocalContext.current
    val sizePx = rememberThumbnailPx()
    LaunchedEffect(listState, urls) {
        val loader = SingletonImageLoader.get(context)
        val running = HashMap<String, Disposable>()
        try {
            snapshotFlow {
                val visible = listState.layoutInfo.visibleItemsInfo
                (visible.firstOrNull()?.index ?: 0) to (visible.lastOrNull()?.index ?: 0)
            }.collect { (first, last) ->
                val wanted = prefetchWindow(first - firstIndex, last - firstIndex, urls.size).mapNotNull { urls[it] }.toSet()
                running.entries.removeAll { (url, request) -> (url !in wanted).also { if (it) request.dispose() } }
                for (url in wanted) {
                    if (url !in running) running[url] = loader.enqueue(thumbnailRequest(context, CoinThumbnail(url, sizePx, style)))
                }
            }
        } finally {
            running.values.forEach { it.dispose() }
        }
    }
}
