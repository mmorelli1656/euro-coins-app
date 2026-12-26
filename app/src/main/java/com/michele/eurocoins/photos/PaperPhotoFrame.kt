package com.michele.eurocoins.photos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import coil3.request.ImageRequest
import coil3.request.transformations
import coil3.size.Size
import coil3.transform.Transformation
import com.michele.eurocoins.data.isCfnPhoto
import com.michele.eurocoins.ui.components.DetailSharpen
import com.michele.eurocoins.ui.regular.RegularIssueImageTrim
import kotlin.math.roundToInt

/**
 * Ritaglia la moneta dal foglio bianco delle foto CFN ([findPaperCoin]) e, se [targetPx] è dato, la riduce a quella misura.
 * Va chiesta la foto intera ([Size.ORIGINAL], sono 450x559): ridotta prima del ritaglio, la moneta uscirebbe più piccola e
 * sfocata delle altre. Solo per le foto CFN: per tutte cambierebbe la chiave di 900 miniature già pronte.
 */
class PaperPhotoFrame(private val targetPx: Int? = null) : Transformation() {
    override val cacheKey: String = "PaperPhotoFrame-${targetPx ?: "full"}"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val pixels = IntArray(input.width * input.height)
        input.getPixels(pixels, 0, input.width, 0, 0, input.width, input.height)
        val coin = findPaperCoin(pixels, input.width, input.height) ?: return input
        val square = Bitmap.createBitmap(input, coin.left, coin.top, coin.width, coin.height)
        val framed = if (coin.disc) discOnTransparent(square) else square
        val scale = (targetPx ?: return framed).toFloat() / minOf(framed.width, framed.height)
        if (scale >= 1f) return framed
        return Bitmap.createScaledBitmap(framed, (framed.width * scale).roundToInt(), (framed.height * scale).roundToInt(), true)
    }

    /** Un pixel e mezzo in meno di raggio: il bordo del jpeg sfuma verso il pavimento e lascerebbe un filo grigio. */
    private fun discOnTransparent(square: Bitmap): Bitmap {
        val half = square.width / 2f
        val output = Bitmap.createBitmap(square.width, square.height, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = BitmapShader(square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
        Canvas(output).drawCircle(half, half, half - 1.5f, paint)
        return output
    }
}

/** La foto grande di un dettaglio, ritagliata se serve e con la nitidezza leggera ([DetailSharpen]). */
fun detailPhotoRequest(context: Context, url: String?, regular: Boolean): ImageRequest =
    ImageRequest.Builder(context).data(url).apply {
        when {
            isCfnPhoto(url) -> size(Size.ORIGINAL).transformations(PaperPhotoFrame(), DetailSharpen)
            // Senza il ritaglio del margine la moneta sarebbe più piccola del riquadro, con l'alone bianco attorno.
            regular -> transformations(RegularIssueImageTrim, DetailSharpen)
            else -> transformations(DetailSharpen)
        }
    }.build()
