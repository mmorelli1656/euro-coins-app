package com.michele.eurocoins.ui.components

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// Geometria dell'anello ondulato, senza Compose: la usano l'anello della Home ([CollectionProgressRing], Canvas di
// Compose) e i widget della schermata del telefono (Canvas di Android, in una Bitmap). Le misure sono quelle
// dell'anello della Home, largo [RING_SIZE_DP]; il widget le scala in proporzione.

internal const val RING_SIZE_DP = 64f
internal const val RING_STROKE_DP = 4f

/**
 * L'onda del tratto: ampiezza a riposo ([restDp]) e al picco di velocità del riempimento ([maxDp], vedi
 * `ProgressAnimation.agitation`), e quante onde ci sono in un giro ([count]).
 */
internal class RingWave(val restDp: Float, val maxDp: Float, val count: Int)

/** Home e widget. */
internal val HomeWave = RingWave(restDp = 1.3f, maxDp = 1.9f, count = 12)

/**
 * Attorno alle monete della vetrina delle serie, dove l'anello è fino a due volte e mezzo quello della Home: con onde della
 * stessa misura ce ne stavano 32 e sembrava troppo fitto (2026-12-28). Due onde per ognuna delle 8 monete, quindi il tratto
 * finisce sempre a un'onda intera; 12 come in Home ricordava un tappo di bottiglia, 8 un cerchio storto.
 */
internal val CoinWave = RingWave(restDp = 2.4f, maxDp = 3.2f, count = 16)

/** Anellini di Milestones (48 dp): più piccoli di quello della Home, quindi meno onde, lunghe uguale. Fermi: massimo e riposo coincidono. */
internal val GoalWave = RingWave(restDp = 1.3f, maxDp = 1.3f, count = 8)

/** Spazio tra la fine del tratto fatto e l'inizio della traccia (oltre ai cappucci tondi). */
private const val RING_GAP_DP = 4f

/** Passo di campionamento lungo l'arco. */
private const val RING_STEP_DP = 1.5f

/** L'anello parte in alto e gira in senso orario. */
internal const val RING_START_DEG = -90f

/** Raggio medio dell'anello in un quadrato di lato [diameter]; [unit] = pixel per un dp dell'anello da [RING_SIZE_DP]. */
internal fun ringRadius(diameter: Float, unit: Float, wave: RingWave = HomeWave): Float =
    diameter / 2f - RING_STROKE_DP * unit / 2f - wave.maxDp * unit

/**
 * Cosa disegnare per una frazione [fraction] di monete possedute. [EMPTY]: solo la traccia, un cerchio intero.
 * [FULL]: cerchio pieno e liscio. [PARTIAL]: onda per la parte fatta, spazio, arco piatto per il resto.
 */
internal enum class RingKind { EMPTY, FULL, PARTIAL }

internal class RingShape(
    val kind: RingKind,
    val radius: Float,
    /** Arco della traccia in gradi (0 se non c'è posto). Ha senso solo con [RingKind.PARTIAL]. */
    val trackStartDeg: Float = 0f,
    val trackSweepDeg: Float = 0f,
    val sweepRad: Float = 0f,
    val amplitude: Float = 0f,
    val waves: Int = 0,
    val steps: Int = 0,
) {
    /**
     * I punti dell'onda, uno alla volta (il primo con `first` vero). [wavePhase] in radianti: la Home lo fa
     * scorrere nel tempo, il widget è fermo a 0.
     */
    inline fun forEachWavePoint(centerX: Float, centerY: Float, wavePhase: Float, emit: (x: Float, y: Float, first: Boolean) -> Unit) {
        val startRad = RING_START_DEG / 180f * PI.toFloat()
        for (i in 0..steps) {
            val t = sweepRad * i / steps
            val r = radius + amplitude * sin(waves * t - wavePhase)
            emit(centerX + r * cos(startRad + t), centerY + r * sin(startRad + t), i == 0)
        }
    }
}

/**
 * La forma dell'anello in un quadrato di lato [diameter]. L'ampiezza si spegne vicino a 0% e a 100% (come
 * nell'indicatore di Material). [agitation] (0..1) la porta verso il massimo mentre il valore sale.
 */
internal fun ringShape(fraction: Float, diameter: Float, unit: Float, agitation: Float = 0f, wave: RingWave = HomeWave): RingShape {
    val radius = ringRadius(diameter, unit, wave)
    if (fraction <= 0.0005f) return RingShape(RingKind.EMPTY, radius)
    if (fraction >= 1f - 0.0005f) return RingShape(RingKind.FULL, radius)

    val strokePx = RING_STROKE_DP * unit
    val sweepRad = 2f * PI.toFloat() * fraction
    // Spazio in angolo tra fatto e traccia, cappucci tondi compresi (mezzo tratto per parte).
    val gapRad = (RING_GAP_DP * unit + strokePx) / radius
    val trackSweepRad = 2f * PI.toFloat() - sweepRad - 2f * gapRad

    // Ampiezza: riposo → massimo con l'agitazione del riempimento, spenta vicino agli estremi.
    val restPx = wave.restDp * unit
    val maxPx = wave.maxDp * unit
    val edgeFade = min(1f, fraction / 0.1f) * min(1f, (1f - fraction) / 0.05f)
    return RingShape(
        kind = RingKind.PARTIAL,
        radius = radius,
        trackStartDeg = RING_START_DEG + Math.toDegrees((sweepRad + gapRad).toDouble()).toFloat(),
        trackSweepDeg = if (trackSweepRad > 0f) Math.toDegrees(trackSweepRad.toDouble()).toFloat() else 0f,
        sweepRad = sweepRad,
        amplitude = (restPx + (maxPx - restPx) * agitation) * edgeFade,
        waves = wave.count,
        steps = max(8, (sweepRad * radius / (RING_STEP_DP * unit)).roundToInt()),
    )
}
