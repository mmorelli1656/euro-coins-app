package com.michele.eurocoins.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.Progress
import com.michele.eurocoins.text.markedText
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.theme.Motion
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt

// La geometria dell'onda sta in RingGeometry.kt, condivisa con i widget della schermata del telefono.
private val RingSize = RING_SIZE_DP.dp

/** Tetto al font di sistema per la percentuale dentro l'anello (lo stesso delle etichette delle medaglie). */
private const val MAX_PERCENT_FONT_SCALE = 1.15f

/** Per quanto l'onda della Home scorre, e quanti giri fa: interi, così si ferma nella stessa forma di partenza. */
private const val RING_WAVE_RUN_MS = 2800
private const val RING_WAVE_TURNS = 2

/** Parte già in movimento e rallenta fino a velocità zero: mai uno stop di colpo. */
private val RingSlowDown = Easing { t -> 1f - (1f - t) * (1f - t) }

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
 * impulso finale sul testo, onda che si agita un po' mentre il valore sale. L'onda scorre quando si arriva sulla Home e
 * quando il valore cambia, per meno di tre secondi, poi **si ferma**.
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
                markedText(str(R.string.ring_owned_of, shownOwned, progress.total), SpanStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold)),
                color = labelColor,
                fontSize = 15.sp,
                maxLines = 1,
                modifier = pulseModifier,
            )
            Text(str(R.string.collected), color = labelColor.copy(alpha = 0.8f), fontSize = 13.sp, maxLines = 1)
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
 * medio), la traccia è un arco piatto che riprende dopo uno spazio. L'ampiezza si spegne vicino a 0% e a 100% (come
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
    // In giri. Riparte quando l'anello torna sullo schermo (si arriva sulla Home) e quando il valore cambia; tornando dallo
    // sfondo la schermata è rimasta com'era. Con le animazioni di sistema disattivate Compose salta subito alla fine.
    val phase = remember { Animatable(0f) }
    LaunchedEffect(progress) {
        phase.snapTo(phase.value % 1f)
        phase.animateTo(RING_WAVE_TURNS.toFloat(), tween(RING_WAVE_RUN_MS, easing = RingSlowDown))
    }
    val path = remember { Path() }

    Canvas(modifier = modifier) {
        val fraction = if (progress.total == 0) 0f else (animation.shownOwned / progress.total).coerceIn(0f, 1f)
        val shape = ringShape(fraction, min(size.width, size.height), density, animation.agitation)
        drawRing(shape, unit = density, wavePhase = 2f * PI.toFloat() * phase.value, path, color, trackColor)
    }
}

/**
 * L'anello ondulato attorno a una moneta (vetrina delle serie), senza percentuale. Quando la pagina si apre sale da zero al
 * suo valore, con l'onda che scorre, e poi **si ferma**: più anelli sempre in movimento porterebbero l'occhio via dalle foto.
 * Tornando da una serie si muove solo la differenza, se c'è. [weight] assottiglia tratto e onda attorno alle monete più piccole.
 */
@Composable
internal fun CoinProgressRing(progress: Progress, color: Color, trackColor: Color, weight: Float, modifier: Modifier = Modifier) {
    // Il valore già mostrato: resta con la pagina anche mentre si guarda una serie. 0 = pagina appena aperta.
    var shown by rememberSaveable { mutableIntStateOf(0) }
    val from = remember(progress.owned) { shown }
    // Da 0 a 1 durante il riempimento; 1 = fermo.
    val fill = remember(progress.owned) { Animatable(if (from == progress.owned) 1f else 0f) }
    LaunchedEffect(fill) {
        shown = progress.owned
        fill.animateTo(1f, tween(if (from == 0) COIN_RING_OPEN_MS else COIN_RING_UPDATE_MS, COIN_RING_DELAY_MS, FastOutSlowInEasing))
    }
    val path = remember { Path() }
    Canvas(modifier = modifier) {
        val done = fill.value
        val fraction = if (progress.total == 0) 0f else (from + (progress.owned - from) * done) / progress.total
        val unit = density * weight
        // Più agitata a metà del riempimento; la fase fa un giro intero, quindi l'onda si ferma dov'era partita.
        val shape = ringShape(fraction, min(size.width, size.height), unit, agitation = 4f * done * (1f - done), wave = CoinWave)
        drawRing(shape, unit, wavePhase = 2f * PI.toFloat() * done, path, color, trackColor)
    }
}

/** L'anello ondulato fermo, senza scritte: gli obiettivi di Milestones. */
@Composable
internal fun StillProgressRing(fraction: Float, color: Color, trackColor: Color, wave: RingWave, modifier: Modifier = Modifier) {
    val path = remember { Path() }
    Canvas(modifier = modifier) {
        drawRing(ringShape(fraction, min(size.width, size.height), density, wave = wave), density, wavePhase = 0f, path, color, trackColor)
    }
}

/** Riempimento all'apertura della pagina e per una differenza; parte quando la dissolvenza tra le pagine è quasi finita. */
private const val COIN_RING_OPEN_MS = Motion.STORY_OPEN
private const val COIN_RING_UPDATE_MS = Motion.STORY_UPDATE
private const val COIN_RING_DELAY_MS = Motion.STORY_DELAY

/** Disegna [shape] al centro. [unit] = pixel per un dp dell'anello, lo stesso passato a [ringShape]; [path] si riusa. */
private fun DrawScope.drawRing(shape: RingShape, unit: Float, wavePhase: Float, path: Path, color: Color, trackColor: Color) {
    val stroke = Stroke(width = RING_STROKE_DP * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = shape.radius
    when (shape.kind) {
        // 0%: solo la traccia, un cerchio intero.
        RingKind.EMPTY -> drawCircle(color = trackColor, radius = radius, center = center, style = Stroke(width = stroke.width))
        // 100%: cerchio pieno, liscio.
        RingKind.FULL -> drawCircle(color = color, radius = radius, center = center, style = Stroke(width = stroke.width))
        RingKind.PARTIAL -> {
            if (shape.trackSweepDeg > 0f) {
                drawArc(
                    color = trackColor,
                    startAngle = shape.trackStartDeg,
                    sweepAngle = shape.trackSweepDeg,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = stroke,
                )
            }
            path.reset()
            shape.forEachWavePoint(center.x, center.y, wavePhase) { x, y, first ->
                if (first) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path = path, color = color, style = stroke)
        }
    }
}
