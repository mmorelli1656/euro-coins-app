package com.michele.eurocoins.widget

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import com.michele.eurocoins.data.Progress
import com.michele.eurocoins.ui.components.RING_SIZE_DP
import com.michele.eurocoins.ui.components.RING_STROKE_DP
import com.michele.eurocoins.ui.components.RingKind
import com.michele.eurocoins.ui.components.ringShape
import kotlin.math.roundToInt

// Le immagini sono maschere bianche: il colore lo dà il widget (tint), così può seguire il tema e i colori del
// telefono senza ridisegnarle. Della traccia resta solo la trasparenza.
private const val MASK = 0xFFFFFFFF.toInt()
private const val TRACK_MASK = 0x38FFFFFF

/** Percentuale: 14 dp nell'anello da 64 della Home, qui un po' più piccola perché non tocchi il "+". */
private const val LABEL_RATIO = 0.2f

/** Raggio dello stacco attorno al "+" (cerchio di 34 dp più 4 dp): lì l'anello si cancella. */
private const val GAP_RADIUS_DP = 21f

/** Le due parti dell'anello, da colorare diversamente. */
internal class RingMasks(
    /** Traccia ancora da fare e percentuale. */
    val ink: Bitmap,
    /** Il tratto ondulato di quello che c'è. */
    val wave: Bitmap,
)

/**
 * L'anello della Home disegnato fermo (nei widget non si possono usare Canvas di Compose né animazioni): stessa
 * geometria ([ringShape]), scalata da 64 a [sizeDp]. [progress] `null` = solo la traccia, senza percentuale
 * (catalogo non ancora letto). [plusCenterDp] è il centro del "+" (uguale in x e y), dove resta un buco.
 */
internal fun ringMasks(resources: Resources, sizeDp: Int, progress: Progress?, plusCenterDp: Float): RingMasks {
    val metrics = resources.displayMetrics
    val size = (sizeDp * metrics.density).roundToInt()
    fun bitmap() = Bitmap.createBitmap(metrics, size, size, Bitmap.Config.ARGB_8888)
    val ink = bitmap()
    val wave = bitmap()
    val inkCanvas = Canvas(ink)
    val waveCanvas = Canvas(wave)
    val unit = size / RING_SIZE_DP
    val center = size / 2f

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = RING_STROKE_DP * unit
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val shape = ringShape(progress?.fraction ?: 0f, size.toFloat(), unit)
    val radius = shape.radius
    when (shape.kind) {
        RingKind.EMPTY -> inkCanvas.drawCircle(center, center, radius, paint.apply { color = TRACK_MASK })
        RingKind.FULL -> waveCanvas.drawCircle(center, center, radius, paint.apply { color = MASK })
        RingKind.PARTIAL -> {
            if (shape.trackSweepDeg > 0f) {
                val oval = RectF(center - radius, center - radius, center + radius, center + radius)
                inkCanvas.drawArc(oval, shape.trackStartDeg, shape.trackSweepDeg, false, paint.apply { color = TRACK_MASK })
            }
            val path = Path()
            shape.forEachWavePoint(center, center, wavePhase = 0f) { x, y, first ->
                if (first) path.moveTo(x, y) else path.lineTo(x, y)
            }
            waveCanvas.drawPath(path, paint.apply { color = MASK })
        }
    }

    if (progress != null) {
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MASK
            textSize = size * LABEL_RATIO
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        inkCanvas.drawText(progress.widgetPercent(), center, center - (text.ascent() + text.descent()) / 2f, text)
    }

    val hole = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
    val plus = plusCenterDp * metrics.density
    inkCanvas.drawCircle(plus, plus, GAP_RADIUS_DP * metrics.density, hole)
    waveCanvas.drawCircle(plus, plus, GAP_RADIUS_DP * metrics.density, hole)
    return RingMasks(ink, wave)
}
