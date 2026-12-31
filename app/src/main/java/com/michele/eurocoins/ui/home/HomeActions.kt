package com.michele.eurocoins.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.Progress
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.AppMenu
import com.michele.eurocoins.ui.components.LocalProAccess
import com.michele.eurocoins.ui.components.ProPill

/** Quanto può crescere "20 / 20" nella pillola: di più, su un telefono stretto non resterebbe posto per il titolo. */
private const val MAX_PILL_FONT_SCALE = 1.3f

/**
 * La destra della barra della Home (2026-12-31, mockup approvato): le medaglie con il conto e il menu, con tutte le altre pagine.
 * Statistics aveva un cerchio suo: accanto alla pillola la barra era troppo piena, e da Free portava a una pagina quasi tutta chiusa.
 */
@Composable
internal fun HomeActions(
    /** `null` finché la collezione non è letta: la pillola c'è già, senza il numero. */
    badges: Progress?,
    onBadgesClick: () -> Unit,
    onStatisticsClick: () -> Unit,
    onInsightsClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    BadgesPill(badges, onBadgesClick)
    HomeMenu(onStatisticsClick, onInsightsClick, onSettingsClick)
}

@Composable
private fun BadgesPill(badges: Progress?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val name = str(R.string.card_badges)
    val spoken = if (badges == null) name else name + ", " + str(R.string.badges_earned, badges.owned, badges.total)
    val capped = LocalDensity.current.let { Density(it.density, fontScale = it.fontScale.coerceAtMost(MAX_PILL_FONT_SCALE)) }
    Row(
        modifier = Modifier
            // I cerchi hanno 4 dp vuoti per lato nella loro area di tocco, la pillola no: senza, il titolo la tocca e a destra è più vicina.
            .padding(start = 8.dp, end = 4.dp)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(colors.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = spoken }
            .heightIn(min = 40.dp)
            .padding(start = 10.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Icons.Outlined.MilitaryTech, contentDescription = null, tint = colors.primary, modifier = Modifier.size(24.dp))
        CompositionLocalProvider(LocalDensity provides capped) {
            Text(
                // Il posto del numero c'è già prima di saperlo: la pillola non si allarga sotto il dito.
                text = if (badges == null) "0 / 16" else "${badges.owned} / ${badges.total}",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.alpha(if (badges == null) 0f else 1f).clearAndSetSemantics {},
            )
        }
    }
}

/**
 * Il menu: i nomi delle pagine in un riquadro sotto il suo pulsante, che intanto è menta. Prima era un pannello dal basso (2026-12-31): si toccava in
 * alto e la risposta arrivava dall'altra parte dello schermo, lo stesso difetto già tolto dalla scelta della serie.
 */
@Composable
private fun HomeMenu(onStatisticsClick: () -> Unit, onInsightsClick: () -> Unit, onSettingsClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var open by rememberSaveable { mutableStateOf(false) }
    var chosen by remember { mutableStateOf<(() -> Unit)?>(null) }
    // In un cerchio tonale (restyling A, 2026-12-19): libera sulla barra l'icona sembrava una decorazione. La menta vuol dire "scelto".
    val colors = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = if (open) scheme.secondaryContainer else scheme.surface,
        contentColor = if (open) scheme.onSecondaryContainer else scheme.onSurface,
    )
    Box(modifier = Modifier.padding(end = 8.dp)) {
        FilledTonalIconButton(onClick = { open = true }, colors = colors) {
            Icon(Icons.Filled.Menu, contentDescription = str(R.string.menu))
        }
        AppMenu(
            expanded = open,
            onDismiss = { open = false },
            modifier = Modifier.widthIn(min = 184.dp),
            // L'angolo sotto il pulsante è quasi vivo: dice da dove è uscito.
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 6.dp, bottomEnd = 18.dp, bottomStart = 18.dp),
            onClosed = {
                chosen?.invoke()
                chosen = null
            },
        ) {
            @Composable
            fun Entry(icon: ImageVector, title: String, onClick: () -> Unit, trailing: @Composable (() -> Unit)? = null) = DropdownMenuItem(
                text = { Text(title, style = MaterialTheme.typography.bodyLarge) },
                leadingIcon = { Icon(icon, contentDescription = null) },
                trailingIcon = trailing,
                onClick = {
                    // Un secondo tocco mentre si chiude non cambia pagina.
                    if (open) chosen = onClick
                    open = false
                },
                contentPadding = PaddingValues(horizontal = 16.dp),
            )
            val locked = !LocalProAccess.current.isPro
            Entry(Icons.Outlined.BarChart, str(R.string.pro_statistics), onStatisticsClick, trailing = if (locked) ({ ProPill() }) else null)
            Entry(Icons.AutoMirrored.Outlined.MenuBook, str(R.string.insights), onInsightsClick)
            Entry(Icons.Outlined.Settings, str(R.string.settings), onSettingsClick)
        }
    }
}
