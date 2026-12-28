package com.michele.eurocoins.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.michele.eurocoins.R
import com.michele.eurocoins.text.markedText
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.AppSheet
import com.michele.eurocoins.ui.components.coinShadow
import com.michele.eurocoins.ui.components.rememberAppSheet
import kotlin.math.cos
import kotlin.math.sin

/**
 * Il benvenuto del primo avvio: da mostrare o già visto. Chi chiude l'app con la scheda aperta lo ritrova alla prossima
 * apertura, da capo: niente è stato salvato, quindi non c'è uno stato a metà.
 */
enum class Welcome { PENDING, DONE }

/**
 * Stato iniziale del benvenuto. Un valore già salvato vince. Senza valore, un telefono che ha già seminato il
 * catalogo ([hasPriorData], l'hash dell'asset in SharedPreferences `dataset`) è un'installazione esistente (chiunque
 * aggiorni l'app): il benvenuto non gli si mostra. Va calcolato PRIMA del primo seeding, e salvato subito, altrimenti alla
 * seconda apertura anche un'installazione nuova risulterebbe "esistente". Nella versione 5 "Set up", "Later" e la chiusura
 * della scheda salvavano DONE subito: chi ha lasciato a metà il vecchio percorso guidato non rivede niente.
 */
internal fun resolveWelcome(stored: String?, hasPriorData: Boolean): Welcome =
    Welcome.entries.firstOrNull { it.name == stored } ?: if (hasPriorData) Welcome.DONE else Welcome.PENDING

/**
 * La scelta già segnata nel benvenuto: "solo le monete che ho" (Simple mode) per chi è nuovo, quella salvata se ce n'è già una
 * ("Replay" nelle build di sviluppo). È solo ciò che la scheda mostra: finché non la si chiude non si salva niente, e il valore
 * di base di `quick_add` resta spento, o si accenderebbe anche a chi aggiorna senza averla mai toccata.
 */
internal fun welcomeSimpleMode(stored: Boolean?): Boolean = stored ?: true

/**
 * Scheda di benvenuto sulla Home (2026-12-28): dice a cosa serve l'app e fa una sola domanda, quella che cambia ogni tocco dopo.
 * Prima chiedeva l'accesso a Google e portava a un percorso di due passi nelle Impostazioni, senza nominare le monete.
 * Chiuderla in qualunque modo vale "Start": si salva la scelta che si vede ([onDone]). [onRestore] invece non la salva: chi
 * torna con un backup pieno di dettagli non deve trovarsi Simple mode accesa.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomeSheet(initialSimple: Boolean, onDone: (simple: Boolean) -> Unit, onRestore: () -> Unit) {
    var simple by rememberSaveable { mutableStateOf(initialSimple) }
    val dismiss = { onDone(simple) }
    val sheet = rememberAppSheet(dismiss)
    AppSheet(onDismiss = dismiss, state = sheet) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
        ) {
            // Con i caratteri molto grandi lo spazio serve alle parole: il disegno è un di più.
            if (LocalDensity.current.fontScale < HIDE_COINS_FONT_SCALE) {
                WelcomeCoins()
                Spacer(Modifier.height(20.dp))
            }
            Text(
                str(R.string.welcome),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Default),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().semantics { heading() },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                str(R.string.welcome_text),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
            Text(
                str(R.string.welcome_question),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
            )
            Spacer(Modifier.height(10.dp))
            Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WelcomeChoice(str(R.string.welcome_simple), str(R.string.welcome_simple_text), selected = simple) { simple = true }
                WelcomeChoice(str(R.string.welcome_details), str(R.string.welcome_details_text), selected = !simple) { simple = false }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                str(R.string.welcome_note),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            Button(onClick = { sheet.close() }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(str(R.string.welcome_start), fontSize = 16.sp)
            }
            Spacer(Modifier.height(4.dp))
            // Una riga per chi cambia telefono, non una richiesta: porta alle Impostazioni, dove accesso e ripristino stanno in cima.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { sheet.close(then = onRestore) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    markedText(
                        str(R.string.welcome_restore),
                        SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private const val HIDE_COINS_FONT_SCALE = 1.5f

/** Una delle due risposte: menta = scelta, come ovunque nell'app. */
@Composable
private fun WelcomeChoice(title: String, text: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) colors.secondaryContainer else Color.Transparent)
            .border(1.dp, if (selected) Color.Transparent else colors.outline, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val content = if (selected) colors.onSecondaryContainer else colors.onSurface
        Icon(
            if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(24.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium), color = content)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = if (selected) content else colors.onSurfaceVariant)
        }
    }
}

/** Due monete segnate e un posto vuoto: cosa fa l'app, a colpo d'occhio. Solo un disegno, TalkBack legge la frase sotto. */
@Composable
private fun WelcomeCoins() {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)) {
        OwnedCoin(ring = SilverMetal, centre = GoldMetal, motif = TREE)
        OwnedCoin(ring = GoldMetal, centre = SilverMetal, motif = TEMPLE)
        // Più chiaro del bordo delle scelte: al buio il posto vuoto quasi spariva, ed è metà del messaggio.
        val line = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        Canvas(Modifier.size(WelcomeCoinSize)) {
            val unit = size.minDimension / 100f
            fun dashes(on: Float, off: Float) = PathEffect.dashPathEffect(floatArrayOf(on * unit, off * unit))
            drawCircle(line, radius = 48 * unit, style = Stroke(2.5f * unit, pathEffect = dashes(6f, 6f)))
            drawCircle(line, radius = 34 * unit, style = Stroke(2f * unit, pathEffect = dashes(5f, 6f)))
        }
    }
}

@Composable
private fun OwnedCoin(ring: List<Color>, centre: List<Color>, motif: String) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.size(WelcomeCoinSize)) {
        val path = remember(motif) { PathParser().parsePathString(motif).toPath() }
        Canvas(Modifier.size(WelcomeCoinSize).coinShadow()) {
            // Il disegno è pensato su un quadrato di 100 × 100.
            scale(size.minDimension / 100f, pivot = Offset.Zero) {
                val middle = Offset(50f, 50f)
                fun metal(shades: List<Color>) = Brush.linearGradient(shades, start = Offset.Zero, end = Offset(100f, 100f))
                val edge = Color.Black.copy(alpha = 0.2f)
                drawCircle(metal(ring), 49f, middle)
                drawCircle(edge, 49f, middle, style = Stroke(1f))
                repeat(12) {
                    val angle = Math.toRadians(it * 30.0)
                    drawCircle(Engraving.copy(alpha = 0.5f), 1.7f, Offset(50f + 42f * sin(angle).toFloat(), 50f - 42f * cos(angle).toFloat()))
                }
                drawCircle(metal(centre), 35f, middle)
                drawCircle(edge, 35f, middle, style = Stroke(1f))
                drawPath(path, Engraving.copy(alpha = 0.7f), style = Stroke(2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        // La spunta esce un poco dal bordo della moneta, con attorno un filo del colore della scheda.
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 5.dp, y = 5.dp)
                .size(34.dp)
                .background(colors.surface, CircleShape)
                .padding(3.dp)
                .background(colors.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(18.dp))
        }
    }
}

private val WelcomeCoinSize: Dp = 78.dp
private val SilverMetal = listOf(Color(0xFFECEDEB), Color(0xFFA3A8A5))
private val GoldMetal = listOf(Color(0xFFF0DDA0), Color(0xFFC6A556))
private val Engraving = Color(0xFF4A463A)

private const val TREE = "M50 72V48M50 60l-11 -9M50 56l11 -10M36 39a14 14 0 1 0 28 0a14 14 0 1 0 -28 0"
private const val TEMPLE = "M31 43L50 30l19 13zM35 47v18M45 47v18M55 47v18M65 47v18M30 69h40"
