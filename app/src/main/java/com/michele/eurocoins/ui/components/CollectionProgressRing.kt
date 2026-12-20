package com.michele.eurocoins.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.michele.eurocoins.data.Progress
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// Geometria dell'anello "wavy" in stile Material 3 Expressive (CircularWavyProgressIndicator, che nella 1.3.2 non
// c'è): tratto ondulato per la parte fatta, traccia piatta e tenue per quella che manca, separate da uno spazio.
private val RingSize = 64.dp
private val RingStroke = 4.dp

/** Ampiezza dell'onda a riposo e al picco di velocità del riempimento (vedi [ProgressAnimation.agitation]). */
private val RingAmplitudeRest = 1.3.dp
private val RingAmplitudeMax = 1.9.dp

/** Lunghezza d'onda lungo la circonferenza: il numero di onde si arrotonda a un intero, così il giro si chiude. */
private val RingWavelength = 15.dp

/** Spazio tra la fine del tratto fatto e l'inizio della traccia (oltre ai cappucci tondi). */
private val RingGap = 4.dp

/** Passo di campionamento lungo l'arco. */
private val RingStep = 1.5.dp

/** Tetto al font di sistema per la percentuale dentro l'anello (lo stesso delle etichette delle medaglie). */
private const val MAX_PERCENT_FONT_SCALE = 1.15f

/** Un giro di fase dell'onda: stesso ritmo della vecchia barra "liquido". */
private const val RING_WAVE_PERIOD_MS = 1800

/**
 * Percentuale dentro l'anello, intera: "15%". Mai "100%" finché manca una moneta (99,6% → "99%") e mai "0%" se ce
 * n'è almeno una (0,2% → "1%"): l'arrotondamento non deve dire che la collezione è completa, o vuota, quando non lo è.
 */
internal fun ringPercentLabel(owned: Float, total: Int): String {
    if (total <= 0) return "0%"
    val ownedInt = owned.roundToInt()
    val raw = (owned / total * 100f).roundToInt()
    val shown = when {
        ownedInt >= total -> 100
        ownedInt <= 0 -> 0
        else -> raw.coerceIn(1, 99)
    }
    return "$shown%"
}

/**
 * Riepilogo "x / y collected" della Home a forma di anello (variante B2 del 2026-12-20): a sinistra "94 of 613" (il
 * numero dell'utente in grande) e sotto "collected", a DESTRA l'anello ondulato con la percentuale dentro (il cerchio
 * con la freccia, che stava sopra, è stato tolto: scelta del proprietario). Nella B l'anello stava a sinistra e la metà
 * destra della scheda restava vuota. Stesse
 * animazioni della barra "liquido" che sostituisce: riempimento e conteggio dal valore mostrato l'ultima volta,
 * impulso finale sul testo, onda che scorre sempre e si agita un po' mentre il valore sale.
 */
@Composable
fun CollectionProgressRing(
    progress: Progress,
    animation: ProgressAnimation,
    color: Color,
    trackColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
) {
    val shownOwned by remember(animation) { derivedStateOf { animation.shownOwned.roundToInt() } }
    val percent by remember(progress.total, animation) {
        derivedStateOf { ringPercentLabel(animation.shownOwned, progress.total) }
    }
    val pulseModifier = Modifier.graphicsLayer {
        scaleX = animation.pulseScale
        scaleY = animation.pulseScale
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold)) { append("$shownOwned") }
                    append(" of ${progress.total}")
                },
                color = labelColor,
                fontSize = 15.sp,
                maxLines = 1,
                modifier = pulseModifier,
            )
            Text("collected", color = labelColor.copy(alpha = 0.8f), fontSize = 13.sp, maxLines = 1)
        }
        Box(modifier = Modifier.size(RingSize), contentAlignment = Alignment.Center) {
            WavyRing(progress = progress, animation = animation, color = color, trackColor = trackColor, modifier = Modifier.fillMaxSize())
            // La percentuale cresce col font di sistema al massimo del 115%: l'anello ha misura fissa, e a 130% "100%"
            // toccherebbe il tratto (visto sul telefono: "59%" lo riempiva già quasi tutto).
            val capped = LocalDensity.current.let { Density(it.density, fontScale = it.fontScale.coerceAtMost(MAX_PERCENT_FONT_SCALE)) }
            CompositionLocalProvider(LocalDensity provides capped) {
                Text(
                    percent,
                    color = labelColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = pulseModifier,
                )
            }
        }
    }
}

/**
 * L'anello: parte in alto e gira in senso orario. Il tratto fatto è un'onda (raggio che oscilla attorno al raggio
 * medio), la traccia è un arco piatto che riprende dopo [RingGap]. L'ampiezza si spegne vicino a 0% e a 100% (come
 * nell'indicatore di Material): a 100% resta un cerchio pieno e liscio. Come la barra "liquido", tutto ciò che varia
 * per fotogramma è letto nel blocco di disegno e il [Path] è uno solo, riusato.
 */
@Composable
private fun WavyRing(
    progress: Progress,
    animation: ProgressAnimation,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    val phase = rememberInfiniteTransition(label = "ring_phase").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(RING_WAVE_PERIOD_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "ring_wave",
    )
    val path = remember { Path() }

    Canvas(modifier = modifier) {
        val strokePx = RingStroke.toPx()
        val maxAmpPx = RingAmplitudeMax.toPx()
        val radius = min(size.width, size.height) / 2f - strokePx / 2f - maxAmpPx
        val center = Offset(size.width / 2f, size.height / 2f)
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val arcTopLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(radius * 2f, radius * 2f)

        val fraction = if (progress.total == 0) 0f else (animation.shownOwned / progress.total).coerceIn(0f, 1f)
        val startDeg = -90f

        // 0%: solo la traccia, un cerchio intero.
        if (fraction <= 0.0005f) {
            drawCircle(color = trackColor, radius = radius, center = center, style = Stroke(width = strokePx))
            return@Canvas
        }
        // 100%: cerchio pieno, liscio.
        if (fraction >= 1f - 0.0005f) {
            drawCircle(color = color, radius = radius, center = center, style = Stroke(width = strokePx))
            return@Canvas
        }

        val sweepRad = 2f * PI.toFloat() * fraction
        // Spazio in angolo tra fatto e traccia, cappucci tondi compresi (mezzo tratto per parte).
        val gapRad = (RingGap.toPx() + strokePx) / radius
        val trackSweepRad = 2f * PI.toFloat() - sweepRad - 2f * gapRad
        if (trackSweepRad > 0f) {
            drawArc(
                color = trackColor,
                startAngle = startDeg + Math.toDegrees((sweepRad + gapRad).toDouble()).toFloat(),
                sweepAngle = Math.toDegrees(trackSweepRad.toDouble()).toFloat(),
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = stroke,
            )
        }

        // Ampiezza: riposo → massimo con l'agitazione del riempimento, spenta vicino agli estremi.
        val restPx = RingAmplitudeRest.toPx()
        val edgeFade = min(1f, fraction / 0.1f) * min(1f, (1f - fraction) / 0.05f)
        val ampPx = (restPx + (maxAmpPx - restPx) * animation.agitation) * edgeFade
        val waves = max(6, (2f * PI.toFloat() * radius / RingWavelength.toPx()).roundToInt())
        val startRad = startDeg / 180f * PI.toFloat()
        val steps = max(8, (sweepRad * radius / RingStep.toPx()).roundToInt())
        val wavePhase = 2f * PI.toFloat() * phase.value

        path.reset()
        for (i in 0..steps) {
            val t = sweepRad * i / steps
            val r = radius + ampPx * sin(waves * t - wavePhase)
            val x = center.x + r * cos(startRad + t)
            val y = center.y + r * sin(startRad + t)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path = path, color = color, style = stroke)
    }
}
