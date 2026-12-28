package com.michele.eurocoins.ui.components

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// Geometria della barra a onda delle card di Anni, Paesi e Tagli, senza Compose: stesso linguaggio dell'anello
// (RingGeometry.kt), steso in orizzontale.

internal const val BAR_STROKE_DP = 4f

/** Altezza della barra: tratto più onda, con un filo d'aria. */
internal const val BAR_HEIGHT_DP = 12f

private const val BAR_AMPLITUDE_DP = 1.7f
private const val BAR_WAVELENGTH_DP = 14f

/** Tratto in cui l'onda si spegne a ciascuna delle due estremità. */
private const val BAR_TAPER_DP = 7f

/** Spazio visibile tra la parte piena e la traccia (oltre ai cappucci tondi). */
private const val BAR_GAP_DP = 4f

/** Negli ultimi tratti verso il 100% lo spazio si chiude. */
private const val BAR_CLOSING = 0.15f

/** Passo di campionamento dell'onda. */
private const val BAR_STEP_DP = 1.5f

/** Lunghezza minima di un segmento: con i cappucci tondi resta un punto, invece di sparire. */
private const val BAR_MIN_SEGMENT_PX = 0.01f

/**
 * Cosa disegnare, in pixel: ascisse dei centri dei cappucci. Con [RingKind.EMPTY] c'è solo la traccia, con
 * [RingKind.FULL] solo il tratto pieno e liscio, con [RingKind.PARTIAL] l'onda, uno spazio e la traccia.
 */
internal class WaveBarShape(
    val kind: RingKind,
    val start: Float,
    val end: Float,
    val trackStart: Float,
    val trackEnd: Float,
    val amplitude: Float = 0f,
    private val taper: Float = 1f,
    private val wavelength: Float = 1f,
    private val steps: Int = 0,
) {
    /**
     * I punti dell'onda, uno alla volta (il primo con `first` vero). [wavePhase] in radianti la fa scorrere:
     * a un giro intero è identica a quella ferma.
     */
    inline fun forEachWavePoint(centerY: Float, wavePhase: Float, emit: (x: Float, y: Float, first: Boolean) -> Unit) {
        for (i in 0..steps) {
            val x = start + (end - start) * i / steps
            emit(x, centerY + offsetAt(x, wavePhase), i == 0)
        }
    }

    /** Scostamento verticale dell'onda in [x]: nullo alle due estremità. */
    fun offsetAt(x: Float, wavePhase: Float): Float {
        val envelope = min(1f, min(x - start, end - x) / taper).coerceAtLeast(0f)
        return amplitude * envelope * sin(2f * PI.toFloat() * (x - start) / wavelength - wavePhase)
    }
}

/**
 * La forma della barra larga [width] pixel per una frazione [fraction]; [unit] = pixel per un dp. L'onda si spegne
 * anche nei valori molto bassi e vicino al 100%, come nell'anello. Finché manca una moneta resta sempre lo spazio con
 * almeno un punto di traccia: la barra non deve sembrare completa. Con [completing] (la card è completa e la barra ci
 * sta salendo) lo spazio invece si chiude a poco a poco: senza, l'ultimo pezzo compariva di colpo.
 */
internal fun waveBarShape(fraction: Float, width: Float, unit: Float, completing: Boolean = false): WaveBarShape {
    val start = BAR_STROKE_DP * unit / 2f
    val end = max(start, width - start)
    if (fraction <= 0.0005f) return WaveBarShape(RingKind.EMPTY, start, start, start, end)
    if (fraction >= 1f - 0.0005f) return WaveBarShape(RingKind.FULL, start, end, end, end)

    // Distanza tra i centri dei cappucci: mezzo tratto per parte più lo spazio visibile.
    val gap = (BAR_GAP_DP + BAR_STROKE_DP) * unit
    val filledEnd = (start + (end - start) * fraction)
        .coerceAtMost(if (completing) end else end - gap)
        .coerceAtLeast(start + BAR_MIN_SEGMENT_PX)
    val trackStart = if (completing) min(end, filledEnd + gap * min(1f, (1f - fraction) / BAR_CLOSING)) else filledEnd + gap
    val valueFade = min(1f, fraction / 0.1f) * min(1f, (1f - fraction) / 0.05f)
    return WaveBarShape(
        kind = RingKind.PARTIAL,
        start = start,
        end = filledEnd,
        trackStart = trackStart,
        trackEnd = max(end, trackStart + BAR_MIN_SEGMENT_PX),
        amplitude = BAR_AMPLITUDE_DP * unit * valueFade,
        taper = BAR_TAPER_DP * unit,
        wavelength = BAR_WAVELENGTH_DP * unit,
        steps = max(2, ((filledEnd - start) / (BAR_STEP_DP * unit)).roundToInt()),
    )
}
