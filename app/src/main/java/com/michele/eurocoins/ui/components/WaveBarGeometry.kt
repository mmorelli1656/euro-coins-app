package com.michele.eurocoins.ui.components

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// Geometria della barra a onda delle card di Anni, Paesi e Tagli, senza Compose: stesso linguaggio dell'anello
// (RingGeometry.kt), steso in orizzontale.

internal const val BAR_STROKE_DP = 4f

/** Altezza della barra: tratto più onda, con un filo d'aria. */
internal const val BAR_HEIGHT_DP = 12f

/** Altezza e lunghezza dell'onda. */
class BarWave internal constructor(internal val amplitudeDp: Float, internal val lengthDp: Float)

/** Card di Anni, Paesi e Tagli: strette, una decina di onde a barra piena. */
val CardWave = BarWave(amplitudeDp = 1.7f, lengthDp = 14f)

/**
 * Statistics, dove le barre sono larghe fino al doppio: con 14 dp ce ne stavano 22 e sembrava una molla (2026-12-31). Una misura sola
 * per tutta la pagina; con 26 dp nelle barre corte restava una gobba sola.
 */
val PageWave = BarWave(amplitudeDp = 1.9f, lengthDp = 20f)

/** Tratto in cui l'onda si spegne a ciascuna delle due estremità. */
private const val BAR_TAPER_DP = 7f

/** Spazio visibile tra la parte piena e la traccia (oltre ai cappucci tondi). */
private const val BAR_GAP_DP = 4f

/** Salendo al 100%, la parte finale della salita in cui l'onda si distende e lo spazio si chiude. */
private const val BAR_SETTLING = 0.6f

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
    private val step: Float = 1f,
) {
    /**
     * I punti dell'onda, uno alla volta (il primo con `first` vero). [wavePhase] in radianti la fa scorrere:
     * a un giro intero è identica a quella ferma.
     */
    inline fun forEachWavePoint(centerY: Float, wavePhase: Float, emit: (x: Float, y: Float, first: Boolean) -> Unit) {
        // Punti a passo fisso da sinistra: mentre la barra si allunga quelli già disegnati non si spostano (niente tremolio).
        var i = 0
        do {
            val x = min(start + step * i, end)
            emit(x, centerY + offsetAt(x, wavePhase), i == 0)
            i++
        } while (x < end)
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
 * almeno un punto di traccia: la barra non deve sembrare completa.
 *
 * [completing] non è nullo quando la card è completa e la barra ci sta salendo: va da 0 a 1 lungo la salita, partita da
 * [from]. Nella seconda parte l'onda si distende e lo spazio si chiude a poco a poco, senza scatti.
 */
internal fun waveBarShape(fraction: Float, width: Float, unit: Float, completing: Float? = null, from: Float = 0f, wave: BarWave = CardWave): WaveBarShape {
    val start = BAR_STROKE_DP * unit / 2f
    val end = max(start, width - start)
    if (fraction <= 0.0005f) return WaveBarShape(RingKind.EMPTY, start, start, start, end)
    if (fraction >= 1f - 0.0005f) return WaveBarShape(RingKind.FULL, start, end, end, end)

    // 1 = com'è una barra incompleta, 0 = completa. Morbida ai due capi.
    val open = if (completing == null) 1f else ((1f - completing) / BAR_SETTLING).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
    // Distanza tra i centri dei cappucci: mezzo tratto per parte più lo spazio visibile.
    val gap = (BAR_GAP_DP + BAR_STROKE_DP) * unit * open
    val filledEnd = (start + (end - start) * fraction)
        .coerceAtMost(end - gap)
        .coerceAtLeast(start + BAR_MIN_SEGMENT_PX)
    val trackStart = min(end, filledEnd + gap)
    val nearFull = if (completing == null) fraction else from
    val valueFade = min(1f, fraction / 0.1f) * min(1f, (1f - nearFull) / 0.05f) * open
    return WaveBarShape(
        kind = RingKind.PARTIAL,
        start = start,
        end = filledEnd,
        trackStart = trackStart,
        trackEnd = max(end, trackStart + BAR_MIN_SEGMENT_PX),
        amplitude = wave.amplitudeDp * unit * valueFade,
        taper = BAR_TAPER_DP * unit,
        wavelength = wave.lengthDp * unit,
        step = BAR_STEP_DP * unit,
    )
}
