package com.michele.eurocoins.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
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
import com.michele.eurocoins.ui.components.AppSheet
import com.michele.eurocoins.ui.components.OpensArrow
import com.michele.eurocoins.ui.components.rememberAppSheet
import com.michele.eurocoins.ui.settings.ActionRow

/** Quanto può crescere "20 / 20" nella pillola: di più, su un telefono stretto non resterebbe posto per il titolo. */
private const val MAX_PILL_FONT_SCALE = 1.3f

/**
 * La destra della barra della Home (2026-12-31, mockup approvato): le medaglie con il conto, Statistics e il menu. Prima erano tre
 * cerchi, Insights, Statistics e Impostazioni; con le medaglie in più sarebbero stati quattro. Nel menu sta ciò che si apre di rado.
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
    // Icone in cerchi tonali (restyling A, 2026-12-19): libere sulla barra sembravano decorazioni.
    // Tutti uguali, anche Statistics (2026-12-26): la menta vuol dire "scelto".
    val tonal = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    )
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    BadgesPill(badges, onBadgesClick)
    FilledTonalIconButton(onClick = onStatisticsClick, colors = tonal) {
        Icon(Icons.Outlined.BarChart, contentDescription = str(R.string.pro_statistics))
    }
    FilledTonalIconButton(onClick = { menuOpen = true }, colors = tonal, modifier = Modifier.padding(end = 8.dp)) {
        Icon(Icons.Filled.Menu, contentDescription = str(R.string.menu))
    }
    if (menuOpen) HomeMenu(onDismiss = { menuOpen = false }, onInsightsClick, onSettingsClick)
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

/** Il menu: due righe con il nome, dal basso. Il pannello scende e poi si apre la pagina. */
@Composable
private fun HomeMenu(onDismiss: () -> Unit, onInsightsClick: () -> Unit, onSettingsClick: () -> Unit) {
    val sheet = rememberAppSheet(onDismiss)
    fun open(page: () -> Unit) = sheet.close {
        onDismiss()
        page()
    }
    AppSheet(onDismiss, sheet) {
        Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 12.dp)) {
            ActionRow(
                icon = Icons.AutoMirrored.Outlined.MenuBook,
                title = str(R.string.insights),
                subtitle = str(R.string.insights_text),
                onClick = { open(onInsightsClick) },
                trailing = { OpensArrow() },
            )
            ActionRow(
                icon = Icons.Outlined.Settings,
                title = str(R.string.settings),
                subtitle = str(R.string.settings_text),
                onClick = { open(onSettingsClick) },
                trailing = { OpensArrow() },
            )
        }
    }
}
