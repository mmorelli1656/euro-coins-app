package com.michele.eurocoins.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.michele.eurocoins.text.markedText

/**
 * I pezzi delle Impostazioni (riordino del 2026-12-26, disegno approvato): titoli piccoli e grigi, UNA card per gruppo e
 * righe tutte uguali, icona a tratto grigia, nome, al massimo una riga di spiegazione e a destra il controllo.
 */

/** Titolo di un gruppo: piccolo e grigio, serve a orientarsi e non deve pesare più delle righe. */
@Composable
internal fun SectionHeader(title: String, first: Boolean = false) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(start = 14.dp, top = if (first) 4.dp else 22.dp, bottom = 8.dp)
            .semantics { heading() },
    )
}

/**
 * La card di un gruppo. Non ritaglia il contenuto: la cornice del percorso guidato attorno a UNA riga ([TourSpotBox]) esce
 * di 4 dp, e l'onda del tocco la ritaglia ogni riga da sé.
 */
@Composable
internal fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RowShape),
        content = content,
    )
}

/** Filetto tra due righe, allineato ai nomi e non alle icone. */
@Composable
internal fun RowDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
        modifier = Modifier.padding(start = 52.dp, end = 14.dp),
    )
}

/** Riga che si tocca tutta. [trailing] è il segno a destra: la freccia se apre una pagina, la pillola "Pro" se è bloccata. */
@Composable
internal fun ActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    subtitleIsError: Boolean = false,
    /** Il sottotitolo compare come risposta a un tocco (l'esito dell'esportazione): TalkBack lo legge da solo. */
    announceSubtitle: Boolean = false,
    /** Rosso: solo icona e nome, per ciò che cancella. */
    destructive: Boolean = false,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .clip(RowShape)
            .clickable(enabled = enabled, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
            .heightIn(min = RowMinHeight)
            .padding(RowPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val error = MaterialTheme.colorScheme.error
        RowIcon(icon, tint = if (destructive) error else MaterialTheme.colorScheme.onSurfaceVariant)
        RowTexts(
            title = title,
            subtitle = subtitle,
            titleColor = if (destructive) error else MaterialTheme.colorScheme.onSurface,
            subtitleColor = if (subtitleIsError) error else MaterialTheme.colorScheme.onSurfaceVariant,
            announceSubtitle = announceSubtitle,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

/**
 * Riga con interruttore: si tocca tutta, e per TalkBack è un solo interruttore con il suo nome. Senza [icon] e con
 * [padding] a zero sta dentro la card del backup, che ha già i suoi margini.
 */
@Composable
internal fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector? = null,
    padding: PaddingValues = RowPadding,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RowShape)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = if (icon != null) RowMinHeight else 48.dp)
            .padding(padding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (icon != null) RowIcon(icon)
        RowTexts(title, subtitle, modifier = Modifier.weight(1f))
        // Colori espliciti: l'outline del tema scuro è quasi uguale alla card, quindi da spento bordo e pallino usano onSurfaceVariant e la traccia lo sfondo.
        Switch(
            checked = checked,
            onCheckedChange = null,
            thumbContent = if (checked) {
                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize)) }
            } else {
                null
            },
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedIconColor = MaterialTheme.colorScheme.primary,
                uncheckedTrackColor = MaterialTheme.colorScheme.background,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }
}

/** Riga con un selettore a segmenti sotto il nome. Non si tocca la riga, solo i segmenti. */
@Composable
internal fun ChoiceRow(icon: ImageVector, title: String, choice: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(RowPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            RowIcon(icon)
            Text(title, style = rowTitleStyle())
        }
        choice()
    }
}

@Composable
private fun RowIcon(icon: ImageVector, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
}

@Composable
private fun RowTexts(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    announceSubtitle: Boolean = false,
) {
    Column(modifier = modifier) {
        Text(title, style = rowTitleStyle(), color = titleColor)
        if (subtitle != null) {
            Text(
                // Le parole tra `**` in evidenza, come nella nota che spiegava Simple mode: nero e mezzo grassetto, non un colore.
                text = markedText(subtitle, SpanStyle(fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)),
                style = MaterialTheme.typography.bodyMedium,
                color = subtitleColor,
                modifier = if (announceSubtitle) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier,
            )
        }
    }
}

private val RowShape = RoundedCornerShape(14.dp)
private val RowMinHeight = 60.dp
private val RowPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)

/** Un punto in meno di `titleMedium`: tra icona e interruttore "Monete diverse ogni giorno" deve stare su una riga. */
@Composable
private fun rowTitleStyle() = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp)
