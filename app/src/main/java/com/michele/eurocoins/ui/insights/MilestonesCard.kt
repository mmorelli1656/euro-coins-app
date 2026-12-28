package com.michele.eurocoins.ui.insights

import androidx.compose.material.icons.filled.Add
import androidx.compose.ui.semantics.Role
import com.michele.eurocoins.ui.components.AppSheet
import com.michele.eurocoins.ui.components.TapSignSize
import com.michele.eurocoins.ui.components.OpensArrow
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.PillSegmentedRow
import com.michele.eurocoins.data.BadgeTarget
import com.michele.eurocoins.data.CollectionStats
import com.michele.eurocoins.data.Goal
import com.michele.eurocoins.data.GoalKind
import com.michele.eurocoins.data.GoalOption
import com.michele.eurocoins.data.GoalRow
import com.michele.eurocoins.data.MAX_GOALS
import com.michele.eurocoins.data.Progress
import com.michele.eurocoins.data.StatsCard
import com.michele.eurocoins.data.goalOptions
import com.michele.eurocoins.data.flagEmojiForCountry
import com.michele.eurocoins.data.suggestedGoal
import com.michele.eurocoins.ui.components.rememberAppSheet

/** Gli obiettivi personali visti dalla card: le righe di oggi e cosa fare quando si aggiunge o si toglie (vuoti da Free). */
internal class GoalsUi(
    val rows: List<GoalRow>,
    val goals: List<Goal>,
    val onAdd: (Goal) -> Unit,
    val onRemove: (String) -> Unit,
) {
    companion object {
        val Empty = GoalsUi(emptyList(), emptyList(), {}, {})
    }
}

/**
 * Milestones (2026-11-01, mockup approvato dopo tre giri): gli obiettivi li sceglie l'UTENTE, da elenchi chiusi generati dal
 * catalogo (vedi [Goal]); la card ne mostra uno per riga con un anello di avanzamento, il nome, "x / y · N to go" (o "Done"), la
 * freccia verso ciò che manca e una X per toglierlo. In fondo la pillola "New milestone" (al massimo [MAX_GOALS]). A card vuota
 * un invito con il suggerimento più vicino. Prima erano quattro traguardi fissi ("0 / 24 paesi"), a zero per quasi tutti e senza un
 * dopo.
 */
@Composable
internal fun MilestonesCard(stats: CollectionStats, ui: GoalsUi, onGo: (BadgeTarget) -> Unit) {
    var creating by rememberSaveable { mutableStateOf(false) }
    val suggestion = suggestedGoal(stats, ui.goals)
    StatCard(StatsCard.MILESTONES.title, StatsCard.MILESTONES.icon) {
        Column(modifier = Modifier.padding(top = 6.dp)) {
            if (ui.rows.isEmpty()) {
                Hint(str(R.string.goals_empty), Modifier.padding(vertical = 8.dp))
                if (suggestion != null) {
                    SuggestionRow(suggestion) { ui.onAdd(Goal(GoalKind.COUNTRY, suggestion.key)) }
                }
            }
            ui.rows.forEach { row -> GoalRowView(row, onGo, onRemove = { ui.onRemove(row.goal.id) }) }
        }
        val full = ui.goals.size >= MAX_GOALS
        Box(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
            OutlinedButton(onClick = { creating = true }, enabled = !full && !LocalLockedStats.current, shape = RoundedCornerShape(50)) {
                Text(str(R.string.new_milestone))
            }
        }
        if (full) Hint(str(R.string.goals_max, MAX_GOALS), Modifier.fillMaxWidth().padding(top = 6.dp))
    }
    if (creating) NewMilestoneSheet(stats, ui, onDismiss = { creating = false })
}

/** Il suggerimento della card vuota: si tocca e l'obiettivo è creato. */
@Composable
private fun SuggestionRow(option: GoalOption, onTap: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = !LocalLockedStats.current, onClickLabel = str(R.string.new_milestone), role = Role.Button, onClick = onTap)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ProgressRing(option.progress)
        Column(modifier = Modifier.weight(1f)) {
            Text(str(R.string.goal_suggested, option.label), style = MaterialTheme.typography.bodyLarge)
            Hint(plural(R.plurals.goal_left, option.progress.total - option.progress.owned))
        }
        // Il tocco aggiunge l'obiettivo, non apre niente: un "+" e non la freccia.
        Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(TapSignSize))
    }
}

@Composable
private fun GoalRowView(row: GoalRow, onGo: (BadgeTarget) -> Unit, onRemove: () -> Unit) {
    val go = row.go
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = go != null, role = Role.Button) { go?.let(onGo) }
            .padding(start = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ProgressRing(row.progress, done = row.done)
        Column(modifier = Modifier.weight(1f)) {
            Text(row.label, style = MaterialTheme.typography.bodyLarge)
            if (row.done) {
                Text(str(R.string.goal_done), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            } else {
                Hint((row.progress.total - row.progress.owned).let { plural(R.plurals.goal_to_go, it, it, row.progress.owned, row.progress.total) })
            }
        }
        // La freccia c'è solo dove il tocco apre qualcosa; lo spazio resta, così le X restano allineate.
        Box(modifier = Modifier.size(TapSignSize)) {
            if (go != null) OpensArrow()
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(40.dp), enabled = !LocalLockedStats.current) {
            Icon(
                Icons.Filled.Close,
                contentDescription = str(R.string.remove_named, row.label),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** L'anello di avanzamento: traccia tenue, arco pieno dall'alto e al centro il numero posseduto (una spunta se raggiunto). */
@Composable
internal fun ProgressRing(progress: Progress, done: Boolean = false) {
    val track = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val fill = MaterialTheme.colorScheme.primary
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2
            val arc = Size(size.width - stroke.width, size.height - stroke.width)
            drawArc(track, 0f, 360f, useCenter = false, topLeft = Offset(inset, inset), size = arc, style = stroke)
            val sweep = if (done) 1f else progress.fraction.coerceIn(0f, 1f)
            if (sweep > 0f) {
                drawArc(fill, -90f, 360f * sweep, useCenter = false, topLeft = Offset(inset, inset), size = arc, style = stroke)
            }
        }
        if (done) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = fill, modifier = Modifier.size(22.dp))
        } else {
            Text(progress.owned.toString(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
        }
    }
}

private fun GoalKind.title(): String = when (this) {
    GoalKind.COUNTRY -> str(R.string.country)
    GoalKind.YEAR -> str(R.string.year)
    GoalKind.SERIES -> str(R.string.goal_series)
    GoalKind.COINS -> str(R.string.tab_coins)
}

/**
 * "New milestone" (2026-11-01, mockup approvato in due giri): UN solo pannello dal basso. In cima lo stesso selettore a segmenti di
 * Progress (Country, Year, Series, Coins), sotto l'elenco di quel tipo: niente secondo passo e quindi niente "Back" (c'era, in alto
 * a sinistra, il punto più lontano dal pollice, e il gesto indietro di sistema chiudeva tutto). Niente testo da scrivere: ogni elenco
 * contiene solo ciò che si può ancora completare, dal più vicino, con l'avanzamento accanto; quello che c'è già è spento.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewMilestoneSheet(stats: CollectionStats, ui: GoalsUi, onDismiss: () -> Unit) {
    var kindName by rememberSaveable { mutableStateOf(GoalKind.COUNTRY.name) }
    val kind = GoalKind.entries.firstOrNull { it.name == kindName } ?: GoalKind.COUNTRY
    val sheet = rememberAppSheet(onDismiss)
    // Scelto un traguardo sparisce dalle scelte: non mentre il pannello scende.
    val goals = sheet.whileOpen(ui.goals)
    AppSheet(onDismiss = onDismiss, state = sheet) {
        Column(modifier = Modifier.padding(horizontal = 20.dp).navigationBarsPadding()) {
            Text(
                text = str(R.string.new_milestone),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Default),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            PillSegmentedRow(
                count = GoalKind.entries.size,
                selectedIndex = GoalKind.entries.indexOf(kind),
                onSelect = { kindName = GoalKind.entries[it].name },
                modifier = Modifier.padding(top = 12.dp),
            ) { index, _ ->
                // Quattro segmenti in una riga: con il font al 130% "Country" si tagliava in "Countr". Le etichette crescono al massimo del 115%.
                val capped = LocalDensity.current.let { Density(it.density, fontScale = it.fontScale.coerceAtMost(1.15f)) }
                CompositionLocalProvider(LocalDensity provides capped) { Text(GoalKind.entries[index].title(), maxLines = 1) }
            }
            Hint(str(R.string.goal_only_possible), Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp))
            // Altezza FISSA: cambiando tipo il pannello non deve ridimensionarsi (gli elenchi hanno lunghezze diverse; con solo un minimo il tipo Coins, di sei righe, restava più basso).
            Column(modifier = Modifier.height(440.dp).verticalScroll(rememberScrollState())) {
                val options = goalOptions(kind, stats, goals)
                if (options.isEmpty()) Hint(str(R.string.goal_nothing_left), Modifier.padding(vertical = 16.dp))
                options.forEachIndexed { index, option ->
                    OptionRow(kind, option, pile = pileSize(index)) {
                        if (!sheet.closing) ui.onAdd(Goal(kind, option.key))
                        sheet.close()
                    }
                }
                Box(modifier = Modifier.padding(bottom = 16.dp))
            }
        }
    }
}

/**
 * Una scelta. Davanti al nome: la bandiera per paesi e serie (come in Progress), la pila di monete per i numeri (la stessa delle
 * medaglie, ma che cresce di una moneta a ogni riga); gli ANNI restano solo il numero, che è già il suo simbolo (e
 * nemmeno le emissioni comuni hanno un segno: nell'elenco non c'è nessuna scritta, e il tocco su un anno le conta insieme).
 */
@Composable
private fun OptionRow(kind: GoalKind, option: GoalOption, pile: Int, onTap: () -> Unit) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    val alpha = if (option.taken) 0.45f else 1f
    Row(
        modifier = Modifier.fillMaxWidth().clickable(enabled = !option.taken, onClick = onTap).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when {
            option.paese != null -> Text(flagEmojiForCountry(option.paese), fontSize = 22.sp, modifier = Modifier.width(30.dp), textAlign = TextAlign.Center)
            kind == GoalKind.COINS -> {
                val tint = MaterialTheme.colorScheme.primary.copy(alpha = alpha)
                Box(modifier = Modifier.width(30.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(26.dp)) { drawCoinColumn(pile, tint) }
                }
            }
        }
        Text(
            option.label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
            modifier = Modifier.weight(1f),
        )
        Text(
            if (option.taken) str(R.string.goal_taken) else "${option.progress.owned} / ${option.progress.total}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
        )
    }
}

/**
 * Quante monete ha la pila della riga [index] (0-based) di "Coins": cresce di una a ogni riga, da una a [MAX_PILE]. Prima ogni riga aveva
 * la pila della medaglia più vicina e le sei scelte (100..225) erano tutte uguali: il simbolo non diceva niente.
 */
internal fun pileSize(index: Int): Int = (index + 1).coerceIn(1, MAX_PILE)
