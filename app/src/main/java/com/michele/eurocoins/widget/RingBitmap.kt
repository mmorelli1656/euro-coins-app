package com.michele.eurocoins.widget

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.michele.eurocoins.data.Progress
import com.michele.eurocoins.ui.components.RING_SIZE_DP
import com.michele.eurocoins.ui.components.RING_STROKE_DP
import com.michele.eurocoins.ui.components.RingKind
import com.michele.eurocoins.ui.components.ringShape
import kotlin.math.roundToInt

// Gli stessi colori delle schede della Home: menta per il tratto fatto, inchiostro chiaro per traccia e percentuale.
// Vanno bene sul verde sia chiaro sia scuro, quindi l'anello non cambia con il tema.
private const val RING_COLOR = 0xFF86D3B4.toInt()
private const val TRACK_COLOR = 0x38E6ECE8
private const val LABEL_COLOR = 0xFFE6ECE8.toInt()

/** Percentuale: 14 dp nell'anello da 64 della Home, qui un po' più piccola perché non tocchi il "+". */
private const val LABEL_RATIO = 0.2f

/**
 * L'anello della Home disegnato fermo in un'immagine (nei widget non si possono usare Canvas di Compose né
 * animazioni): stessa geometria ([ringShape]), scalata da 64 a [sizeDp]. [progress] `null` = solo la traccia,
 * senza percentuale (catalogo non ancora letto).
 */
internal fun ringBitmap(resources: Resources, sizeDp: Int, progress: Progress?): Bitmap {
    val metrics = resources.displayMetrics
    val size = (sizeDp * metrics.density).roundToInt()
    val bitmap = Bitmap.createBitmap(metrics, size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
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
        RingKind.EMPTY -> canvas.drawCircle(center, center, radius, paint.apply { color = TRACK_COLOR })
        RingKind.FULL -> canvas.drawCircle(center, center, radius, paint.apply { color = RING_COLOR })
        RingKind.PARTIAL -> {
            if (shape.trackSweepDeg > 0f) {
                val oval = RectF(center - radius, center - radius, center + radius, center + radius)
                canvas.drawArc(oval, shape.trackStartDeg, shape.trackSweepDeg, false, paint.apply { color = TRACK_COLOR })
            }
            val path = Path()
            shape.forEachWavePoint(center, center, wavePhase = 0f) { x, y, first ->
                if (first) path.moveTo(x, y) else path.lineTo(x, y)
            }
            canvas.drawPath(path, paint.apply { color = RING_COLOR })
        }
    }

    if (progress != null) {
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = LABEL_COLOR
            textSize = size * LABEL_RATIO
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText(progress.widgetPercent(), center, center - (text.ascent() + text.descent()) / 2f, text)
    }
    return bitmap
}
