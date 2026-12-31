package com.michele.eurocoins.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.Progress
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.theme.Motion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** Durata del riempimento al primo avvio. */
private const val INTRO_DURATION_MS = Motion.STORY_OPEN

/**
 * Attesa prima di far partire l'animazione del primo avvio, contata da quando i dati sono
 * pronti: l'animazione di apertura dell'app (e la splash) dura ancora qualche centinaio di
 * millisecondi e ne copriva l'inizio, che quindi non si vedeva. Vale solo per il primo avvio: gli
 * aggiornamenti aspettano [Motion.STORY_DELAY], perché quasi sempre arrivano tornando alla Home.
 */
private const val INTRO_START_DELAY_MS = 450L

/** Durata quando il conteggio cambia a schermata già mostrata: solo la differenza. */
private const val UPDATE_DURATION_MS = Motion.STORY_UPDATE

/**
 * Curva "Emphasized" di Material 3 (cubic-bezier 0.2, 0, 0, 1), usata solo per il pulse finale del
 * numero. Il riempimento usa la FastOutSlowIn standard di Compose (0.4, 0, 0.2, 1).
 */
private val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/**
 * Derivata massima della FastOutSlowIn (cubic-bezier 0.4, 0, 0.2, 1) rispetto al progresso lineare,
 * calcolata sul punto più ripido della curva (u ≈ 0.42 → ≈ 2.73). Serve a sapere quale sia la
 * velocità di picco di un riempimento senza doverla misurare a ogni fotogramma: v_picco =
 * PEAK_SLOPE × differenza / durata.
 */
private const val FAST_OUT_SLOW_IN_PEAK_SLOPE = 2.75f

/**
 * Stato dell'animazione del riepilogo "x / y collected" della Home (oggi l'anello, [CollectionProgressRing]; fino
 * al 2026-12-20 la barra "liquido"):
 *
 * - **Primo avvio (cold start)**: [playIntro] vero e [lastShown] nullo → [shownOwned] sale da 0
 *   al valore vero (dopo [INTRO_START_DELAY_MS]).
 * - **Si torna alla schermata nello stesso processo**: [lastShown] arriva già valorizzato dal
 *   ViewModel, si riparte da lì e solo la differenza si anima.
 * - **Il valore cambia a schermata visibile**: stesso trattamento del caso precedente.
 *
 * [agitation] (0..1) è la velocità istantanea del riempimento rapportata al suo picco: nulla a
 * barra ferma, massima nel punto più ripido della curva. L'anello ne ricava l'ampiezza dell'onda:
 * mentre sale è "agitata", quando si ferma torna all'ampiezza a riposo, in
 * modo continuo perché la FastOutSlowIn ha derivata nulla all'inizio e alla fine (niente scatti).
 * Alla fine di ogni animazione un piccolo impulso ("pulse") tocca il numero. "Resume da RAM" non
 * ha bisogno di codice dedicato: finché il processo resta vivo l'Activity non viene distrutta.
 */
@Composable
fun rememberProgressAnimation(
    owned: Int,
    ready: Boolean,
    playIntro: Boolean,
    lastShown: Int?,
    onShown: (Int) -> Unit,
): ProgressAnimation {
    val ownedAnim = remember { Animatable((lastShown ?: 0).toFloat()) }
    val pulse = remember { Animatable(1f) }
    val agitationState = remember { mutableFloatStateOf(0f) }
    var agitation by agitationState

    LaunchedEffect(owned, ready) {
        if (!ready) return@LaunchedEffect
        val isIntro = playIntro && lastShown == null
        if (isIntro || ownedAnim.value.roundToInt() != owned) {
            // Al primo avvio lascia finire l'animazione di apertura dell'app; al ritorno da un'altra pagina la dissolvenza, o
            // il numero cambiava mentre la Home era ancora trasparente.
            // Se l'utente esce durante l'attesa il LaunchedEffect viene annullato prima di
            // onShown: al ritorno l'intro riparte, come deve.
            delay(if (isIntro) INTRO_START_DELAY_MS else Motion.STORY_DELAY.toLong())
            val durationMs = if (isIntro) INTRO_DURATION_MS else UPDATE_DURATION_MS
            val delta = abs(owned - ownedAnim.value)
            // Velocità di picco attesa (monete al secondo): serve a normalizzare l'agitazione, così
            // un salto di 1 moneta e uno da 0 a 77 si agitano allo stesso modo relativo.
            val peakVelocity = (FAST_OUT_SLOW_IN_PEAK_SLOPE * delta / (durationMs / 1000f)).coerceAtLeast(1e-3f)
            try {
                ownedAnim.animateTo(
                    owned.toFloat(),
                    tween(durationMs, easing = FastOutSlowInEasing),
                ) {
                    agitation = (abs(velocity) / peakVelocity).coerceIn(0f, 1f)
                }
            } finally {
                agitation = 0f
            }
            // Micro-pulse di conferma sul numero, solo quando è appena finito di riempirsi.
            pulse.animateTo(1.08f, tween(120, easing = EmphasizedEasing))
            pulse.animateTo(1f, tween(180, easing = EmphasizedEasing))
        }
        onShown(owned)
    }

    return remember(ownedAnim, pulse, agitationState) { ProgressAnimation(ownedAnim, pulse, agitationState) }
}

class ProgressAnimation internal constructor(
    private val ownedAnim: Animatable<Float, AnimationVector1D>,
    private val pulse: Animatable<Float, AnimationVector1D>,
    private val agitationState: androidx.compose.runtime.FloatState,
) {
    val shownOwned: Float get() = ownedAnim.value
    val pulseScale: Float get() = pulse.value

    /** 0 = barra ferma, 1 = punto più ripido del riempimento. */
    val agitation: Float get() = agitationState.floatValue
}

/** Salita delle barre all'apertura di una scheda, e movimento della sola differenza tornando indietro. */
private const val BAR_OPEN_MS = 2000
private const val BAR_UPDATE_MS = Motion.STORY_UPDATE

/** Attesa prima di muoversi: lascia finire la dissolvenza tra le pagine e la comparsa della griglia. */
private const val BAR_DELAY_MS = Motion.STORY_DELAY

/** Giri dell'onda durante il movimento: interi, così si ferma nella stessa forma di una barra ferma. */
private const val BAR_WAVE_TURNS = 1

/**
 * Ciò che le barre di una schermata (Commemorative o Regular Issues) hanno già mostrato: quali schede sono state aperte
 * e il valore di ogni card. Vive con la schermata, anche mentre si guarda un elenco: al ritorno non si riparte da zero.
 */
class BarMemory internal constructor(
    internal val openedTabs: HashSet<String>,
    internal val shown: HashMap<String, Float>,
)

@Composable
@Suppress("UNCHECKED_CAST")
fun rememberBarMemory(): BarMemory = rememberSaveable(
    saver = listSaver(
        save = { listOf(it.openedTabs, it.shown) },
        restore = { BarMemory(it[0] as HashSet<String>, it[1] as HashMap<String, Float>) },
    ),
) { BarMemory(HashSet(), HashMap()) }

/**
 * Il movimento delle barre di UNA scheda: un orologio solo per tutte le card, da 0 a 1. Le card che entrano nello
 * schermo dopo, scorrendo, lo trovano già a 1 e sono subito piene e ferme.
 */
class BarTab internal constructor(internal val memory: BarMemory, internal val tab: String) {
    /** Vero se la scheda non era ancora mai stata guardata: le barre salgono da zero. */
    internal val firstOpening = tab !in memory.openedTabs
    internal val clock = Animatable(0f)
    internal var started by mutableStateOf(false)
}

/**
 * [active] = la scheda è quella scelta (dal dito a metà strada, o dal tocco sul selettore): le schede attraversate non
 * partono. [loaded] = i dati ci sono.
 */
@Composable
fun rememberBarTab(memory: BarMemory, tab: String, active: Boolean, loaded: Boolean): BarTab {
    val barTab = remember(memory, tab) { BarTab(memory, tab) }
    LaunchedEffect(barTab, active, loaded) {
        if (!active || !loaded) return@LaunchedEffect
        memory.openedTabs += tab
        barTab.started = true
        // Con le animazioni di sistema disattivate Compose salta direttamente al valore finale, attesa compresa.
        val duration = if (barTab.firstOpening) BAR_OPEN_MS else BAR_UPDATE_MS
        barTab.clock.animateTo(1f, tween(duration, BAR_DELAY_MS, FastOutSlowInEasing))
    }
    return barTab
}

/** Barra a onda ([WaveBar]) delle card di Anni, Paesi e Tagli, con sotto "x / y collected". */
@Composable
fun CollectionProgressBar(
    progress: Progress,
    bars: BarTab,
    key: String,
    modifier: Modifier = Modifier,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    labelStyle: TextStyle = MaterialTheme.typography.labelSmall,
) {
    Column(modifier = modifier) {
        WaveBar(
            progress.fraction,
            bars,
            key,
            Modifier.semantics(mergeDescendants = true) { progressBarRangeInfo = ProgressBarRangeInfo(progress.fraction, 0f..1f) },
        )
        Text(
            text = str(R.string.progress_collected, progress.owned, progress.total),
            style = labelStyle,
            color = labelColor,
            modifier = Modifier.padding(top = 1.dp),
        )
    }
}

/**
 * La barra a onda, da sola: dice quanto manca a un completamento (una quota o un conteggio usa una barra dritta). Sale (o si sposta della sola differenza) quando si
 * apre la scheda, con l'onda che scorre, e poi **sta ferma**. Le barre sono centinaia: sempre in movimento
 * distrarrebbero e consumerebbero batteria. Durante il movimento si ridisegna soltanto (orologio letto nel blocco di
 * disegno, [Path] riusato), da ferma non consuma niente. [key] identifica la barra nella [BarMemory] della schermata.
 * TalkBack non la legge: il numero lo dà il testo accanto, o chi la usa.
 */
@Composable
fun WaveBar(
    fraction: Float,
    bars: BarTab,
    key: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.outline,
    wave: BarWave = CardWave,
) {
    val target = fraction
    val memoryKey = "${bars.tab}/$key"
    val from = remember(bars, memoryKey, target) {
        bars.memory.shown[memoryKey] ?: if (bars.firstOpening) 0f else target
    }
    val started = bars.started
    SideEffect { if (started) bars.memory.shown[memoryKey] = target }
    val path = remember { Path() }

    Canvas(modifier = modifier.fillMaxWidth().height(BAR_HEIGHT_DP.dp)) {
        // Una barra che non cambia non legge l'orologio: non si ridisegna e la sua onda non scorre.
        val done = if (from == target) 1f else bars.clock.value
        val shape = waveBarShape(from + (target - from) * done, size.width, density, completing = done.takeIf { target >= 1f }, from = from, wave = wave)
        val phase = 2f * PI.toFloat() * BAR_WAVE_TURNS * done
        val mirrored = layoutDirection == LayoutDirection.Rtl
        scale(scaleX = if (mirrored) -1f else 1f, scaleY = 1f) {
            drawWaveBar(shape, phase, path, color, trackColor)
        }
    }
}

private fun DrawScope.drawWaveBar(shape: WaveBarShape, wavePhase: Float, path: Path, color: Color, trackColor: Color) {
    val width = BAR_STROKE_DP * density
    val y = size.height / 2f
    if (shape.kind != RingKind.FULL) {
        drawLine(trackColor, Offset(shape.trackStart, y), Offset(shape.trackEnd, y), width, StrokeCap.Round)
    }
    when (shape.kind) {
        RingKind.EMPTY -> Unit
        RingKind.FULL -> drawLine(color, Offset(shape.start, y), Offset(shape.end, y), width, StrokeCap.Round)
        RingKind.PARTIAL -> {
            path.reset()
            shape.forEachWavePoint(y, wavePhase) { x, py, first -> if (first) path.moveTo(x, py) else path.lineTo(x, py) }
            drawPath(path, color, style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
    // Il pallino in fondo segna l'arrivo (lo aveva la barra di Material): al 100% il tratto pieno lo copre.
    if (shape.kind != RingKind.FULL) drawCircle(color, radius = width / 2f, center = Offset(size.width - shape.start, y))
}
