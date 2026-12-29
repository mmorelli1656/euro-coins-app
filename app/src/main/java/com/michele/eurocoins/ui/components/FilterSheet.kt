package com.michele.eurocoins.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import com.michele.eurocoins.data.CoinQuality
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.theme.Motion

/**
 * Il pannello del cerchio "Filters" (2026-12-28, prima filtri e ordine stavano insieme): cosa tenere della collezione. È una
 * scelta sola, quindi toccandola il pannello si chiude da sé. Con [keepOpenOn] ("Owned") resta aperto, perché sotto
 * compaiono le finiture, e si chiude con "Done". "Reset" equivale alla prima voce: c'è perché lo si cerca, come in "Sort".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> CollectionFilterSheet(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    keepOpenOn: T? = null,
    qualities: Set<CoinQuality> = emptySet(),
    onToggleQuality: (CoinQuality) -> Unit = {},
) {
    val sheet = rememberAppSheet(onDismiss)
    // Mentre scende resta com'era al tocco, o le finiture sparirebbero sotto gli occhi.
    val open = keepOpenOn != null && selected == keepOpenOn
    val all = options.first()
    AppSheet(onDismiss = onDismiss, state = sheet) {
        SheetColumn {
            SheetTitle(
                title = str(R.string.filter),
                canReset = sheet.whileOpen(selected != all),
                onReset = {
                    onSelect(all)
                    sheet.close()
                },
            )
            ChoiceSection(
                title = str(R.string.collection),
                options = options,
                selected = selected,
                label = label,
                onSelect = {
                    onSelect(it)
                    if (it != keepOpenOn) sheet.close()
                },
            )
            if (sheet.whileOpen(open)) {
                MultiChoiceSection(
                    title = str(R.string.owned_quality),
                    options = CoinQuality.FINISHES,
                    selected = qualities,
                    label = { it.label },
                    onToggle = onToggleQuality,
                )
                Button(onClick = { sheet.close() }, modifier = Modifier.fillMaxWidth()) { Text(str(R.string.done)) }
            }
        }
    }
}

/**
 * Il pannello del cerchio "Sort": solo le scelte di ordine, che si applicano subito. "Reset" non tocca i filtri, e c'è solo con
 * un ordine diverso da quello di partenza ([canReset]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortSheet(canReset: Boolean, onReset: () -> Unit, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val sheet = rememberAppSheet(onDismiss)
    AppSheet(onDismiss = onDismiss, state = sheet) {
        SheetColumn {
            SheetTitle(str(R.string.sort_header), canReset, onReset)
            content()
            Button(onClick = { sheet.close() }, modifier = Modifier.fillMaxWidth()) { Text(str(R.string.done)) }
        }
    }
}

@Composable
private fun SheetColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .animateContentSize(tween(Motion.NORMAL, easing = Motion.Standard))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        content = content,
    )
}

/**
 * Titolo al centro e "Reset" a destra, solo se c'è qualcosa da rimettere com'era ([canReset]); il suo posto resta, o comparendo
 * sposterebbe tutto il pannello. Se al centro i due si toccherebbero, il titolo si sposta quanto basta verso
 * sinistra, e se non ci sta nemmeno così si rimpicciolisce: uno sopra l'altro non finiscono mai.
 */
@Composable
internal fun SheetTitle(title: String, canReset: Boolean, onReset: () -> Unit) {
    Layout(
        content = {
            ShrinkingText(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Default, color = MaterialTheme.colorScheme.onSurface),
                modifier = Modifier.semantics { heading() },
            )
            AnimatedVisibility(
                visible = canReset,
                enter = fadeIn(tween(Motion.SHORT, easing = Motion.Standard)),
                exit = fadeOut(tween(Motion.SHORT, easing = Motion.Standard)),
            ) {
                // Mentre svanisce non si tocca più.
                TextButton(onClick = { if (canReset) onReset() }) { Text(str(R.string.reset)) }
            }
        },
        modifier = Modifier.fillMaxWidth(),
    ) { parts, constraints ->
        val width = constraints.maxWidth
        val button = parts.getOrNull(1)?.measure(constraints.copy(minWidth = 0, maxWidth = width * 3 / 5, minHeight = 0))
        val taken = button?.width ?: 0
        val text = parts[0].measure(constraints.copy(minWidth = 0, maxWidth = width - taken, minHeight = 0))
        val height = maxOf(ResetHeight.roundToPx(), button?.height ?: 0, text.height)
        layout(width, height) {
            text.placeRelative(minOf((width - text.width) / 2, width - taken - text.width), (height - text.height) / 2)
            button?.placeRelative(width - taken, (height - button.height) / 2)
        }
    }
}

/** L'altezza di un pulsante con lo spazio per il dito. */
private val ResetHeight = 48.dp

/** Titolo centrato + una riga di chip tutti della stessa larghezza (le sezioni hanno al massimo 3 opzioni). */
@Composable
private fun ChipSection(title: String, chips: @Composable RowScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        // IntrinsicSize.Min + fillMaxHeight: se un'etichetta va a capo (font ingrandito) i chip restano alti uguali.
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = chips,
        )
    }
}

@Composable
private fun RowScope.EqualChip(selected: Boolean, text: String, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            // Una parola sola non va mai a capo ("Mancan-ti" con i caratteri grandi): si rimpicciolisce. Due parole sì.
            if (' ' in text) {
                Text(text, textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.fillMaxWidth())
            } else {
                ShrinkingText(
                    text = text,
                    style = LocalTextStyle.current.copy(color = LocalContentColor.current, textAlign = TextAlign.Center),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        modifier = Modifier.weight(1f).fillMaxHeight(),
        // Senza contorno (restyling A, 2026-12-19): il chip non scelto è pieno di un grigio tenue sul pannello
        // rialzato, quello scelto resta menta.
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            labelColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = Color.Transparent,
            selectedBorderColor = Color.Transparent,
        ),
    )
}

/** Una sezione del pannello: titolo + chip a scelta singola, a larghezza uguale. */
@Composable
fun <T> ChoiceSection(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    ChipSection(title) {
        options.forEach { option ->
            EqualChip(selected = option == selected, text = label(option), onClick = { onSelect(option) })
        }
    }
}

/** Come [ChoiceSection] ma a scelta multipla (nessuna selezione = nessun vincolo). */
@Composable
fun <T> MultiChoiceSection(
    title: String,
    options: List<T>,
    selected: Set<T>,
    label: (T) -> String,
    onToggle: (T) -> Unit,
) {
    ChipSection(title) {
        options.forEach { option ->
            EqualChip(selected = option in selected, text = label(option), onClick = { onToggle(option) })
        }
    }
}
