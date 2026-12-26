package com.michele.eurocoins.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest

/**
 * Un cerchio dentro una foto: l'indirizzo, la misura vera della foto e il cerchio da mostrare, tutto in pixel della foto.
 * [page] è la pagina da aprire dai crediti (la foto stessa se non ce n'è una).
 */
data class CoinCropPhoto(
    val url: String,
    val width: Float,
    val height: Float,
    val centerX: Float,
    val centerY: Float,
    val radius: Float,
    val page: String = url,
)

/**
 * Wikimedia risponde 403 al nome predefinito di OkHttp: ci vuole quello dell'app. Vale solo per queste foto, il resto
 * dell'app non cambia.
 */
private val APP_HEADERS = NetworkHeaders.Builder().set("User-Agent", "EuroCoins/1.0 (Android app)").build()

/**
 * Il ritaglio tondo di una foto (la moneta intera senza il foglio attorno, o una lettera da vicino). La foto arriva dalla
 * fonte come tutte le altre: si disegna più grande del cerchio e si sposta, senza copiarla né salvarne una versione nostra.
 */
@Composable
fun CoinCrop(photo: CoinCropPhoto, contentDescription: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val request = remember(context, photo) {
        ImageRequest.Builder(context).data(photo.url).httpHeaders(APP_HEADERS).build()
    }
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier.aspectRatio(1f).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        val perPixel = maxWidth / (photo.radius * 2)
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = ContentScale.FillBounds,
            // `requiredSize` più grande del cerchio lo CENTRA: lo spostamento va dal centro della foto a quello del ritaglio.
            modifier = Modifier
                .requiredSize(perPixel * photo.width, perPixel * photo.height)
                .offset(x = perPixel * (photo.width / 2 - photo.centerX), y = perPixel * (photo.height / 2 - photo.centerY)),
        )
    }
}
