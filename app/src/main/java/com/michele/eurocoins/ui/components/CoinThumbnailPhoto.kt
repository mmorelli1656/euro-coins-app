package com.michele.eurocoins.ui.components

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.BitmapImage
import coil3.SingletonImageLoader
import coil3.compose.AsyncImagePainter
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import coil3.decode.DataSource
import coil3.memory.MemoryCache
import com.michele.eurocoins.photos.CoinThumbnail
import com.michele.eurocoins.ui.theme.Motion

/** Dissolvenza di una foto che arriva dalla rete o dal disco: abbastanza corta da non sembrare un'attesa. */
const val PHOTO_FADE_MS = Motion.SHORT

/**
 * La foto di una moneta in un cerchio piccolo (elenchi, podio, doppioni), con nitidezza, contrasto e anello. Il
 * chiamante ritaglia il cerchio e dà i segnaposto: [waiting] mentre la foto arriva (niente icona: il lampo dell'euro
 * sembrava un nuovo download), [missing] se non si carica.
 */
@Composable
fun CoinThumbnailPhoto(
    thumbnail: CoinThumbnail,
    contentDescription: String?,
    waiting: @Composable () -> Unit,
    missing: @Composable () -> Unit,
) {
    val context = LocalContext.current
    // Già in memoria (è il caso di quasi tutte le righe, grazie al precaricamento): si disegna in questo stesso fotogramma.
    // Passando da SubcomposeAsyncImage per un fotogramma si vedeva comunque il cerchio vuoto.
    val ready = remember(thumbnail) { readyThumbnail(context, thumbnail) }
    if (ready != null) {
        Image(
            bitmap = ready,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            filterQuality = ThumbnailFilterQuality,
            colorFilter = ThumbnailColorFilter,
            modifier = Modifier.fillMaxSize(),
        )
        CoinThumbnailRing()
        return
    }
    SubcomposeAsyncImage(
        model = remember(thumbnail) { thumbnailRequest(context, thumbnail) },
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        filterQuality = ThumbnailFilterQuality,
        colorFilter = ThumbnailColorFilter,
        modifier = Modifier.fillMaxSize(),
    ) {
        // MAI painter.state.value (è uno StateFlow): vedi STORIA.md § "Stato di SubcomposeAsyncImage".
        when (val state = painter.state.collectAsState().value) {
            is AsyncImagePainter.State.Success -> {
                // Già in memoria = già al suo posto, senza dissolvenza. Il segnaposto resta sotto finché la foto lo copre.
                val fade = remember { Animatable(if (state.result.dataSource == DataSource.MEMORY_CACHE) 1f else 0f) }
                LaunchedEffect(Unit) { fade.animateTo(1f, tween(PHOTO_FADE_MS)) }
                if (fade.value < 1f) waiting()
                SubcomposeAsyncImageContent(modifier = Modifier.graphicsLayer { alpha = fade.value })
                CoinThumbnailRing()
            }
            is AsyncImagePainter.State.Error -> missing()
            else -> waiting()
        }
    }
}

private fun readyThumbnail(context: Context, thumbnail: CoinThumbnail): ImageBitmap? {
    val cached = SingletonImageLoader.get(context).memoryCache?.get(MemoryCache.Key(thumbnail.key))
    return (cached?.image as? BitmapImage)?.bitmap?.asImageBitmap()
}
