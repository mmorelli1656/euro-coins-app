package com.michele.eurocoins.photos

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import com.michele.eurocoins.data.LUXEMBOURG_2026_COINS
import com.michele.eurocoins.data.LUXEMBOURG_2026_PHOTO_SIZE
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

private const val BOX = "#xywh="

/** Un riquadro di una foto, in pixel del file. */
internal data class PhotoBox(val x: Int, val y: Int, val width: Int, val height: Int)

/** Il file da scaricare per [url]: per una moneta ritagliata da una foto di gruppo la foto intera, altrimenti [url] stesso. */
internal fun fileUrlOf(url: String): String = url.substringBefore(BOX)

/** Il riquadro scritto in [url], `null` se è una foto normale. */
internal fun boxOf(url: String): PhotoBox? {
    val numbers = url.substringAfter(BOX, "").split(',').mapNotNull(String::toIntOrNull)
    return if (numbers.size == 4) PhotoBox(numbers[0], numbers[1], numbers[2], numbers[3]) else null
}

/** Tutte le monete che stanno nello stesso file di [url], lei compresa. */
internal fun coinsInSameFile(url: String): List<String> =
    (LUXEMBOURG_2026_COINS.values.filter { fileUrlOf(it) == fileUrlOf(url) } + url).distinct()

/**
 * Taglia dalla foto di gruppo [file] tutte le sue monete e le salva come foto grandi: uno scaricamento basta per tutte. Ogni
 * riquadro si legge da solo (la foto intera sarebbe 27 megapixel, oltre 100 MB in memoria) e dall'originale, prima di ridurlo.
 * Lancia [IOException] se il file non si legge.
 */
internal fun cutCoins(file: File, urls: List<String>, large: LargePhotoStore) {
    @Suppress("DEPRECATION") // quella nuova c'è solo da Android 12
    val decoder = BitmapRegionDecoder.newInstance(file.path, false) ?: throw IOException("Foto illeggibile")
    try {
        // Meglio il segnaposto di un pezzo di moneta sbagliato.
        check(decoder.width to decoder.height == LUXEMBOURG_2026_PHOTO_SIZE) { "La foto non ha più la misura di prima" }
        for (url in urls) {
            val box = boxOf(url) ?: continue
            if (large.find(url) != null) continue
            val area = Rect(box.x, box.y, box.x + box.width, box.y + box.height)
            val coin = decoder.decodeRegion(area, BitmapFactory.Options()) ?: throw IOException("Riquadro illeggibile")
            large.write(url, coin.atMost(LARGE_PHOTO_PX))
        }
    } finally {
        decoder.recycle()
    }
}

private fun Bitmap.atMost(side: Int): Bitmap {
    val scale = side.toFloat() / maxOf(width, height)
    return if (scale >= 1f) this else Bitmap.createScaledBitmap(this, (width * scale).roundToInt(), (height * scale).roundToInt(), true)
}
