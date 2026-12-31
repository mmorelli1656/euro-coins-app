package com.michele.eurocoins.ui.insights

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.BadgeCenter
import com.michele.eurocoins.data.BadgeId
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.OpensArrow
import com.michele.eurocoins.ui.theme.Motion
import kotlinx.coroutines.delay

/** Quanto resta in vista. Con TalkBack o i "tempi più lunghi" del telefono lo allunga il sistema. */
private const val NOTICE_MS = 4_000L

/** La barra in alto di Material: l'avviso sta appena sotto, così non copre né il titolo né "indietro". */
private val TopBarHeight = 64.dp

/**
 * L'avviso di una medaglia appena ottenuta ([BadgeCenter]): sopra qualunque schermata, senza bloccare niente. Il tocco apre
 * Medaglie. Due o più medaglie insieme stanno in un avviso solo.
 */
@Composable
internal fun BadgeNotice(center: BadgeCenter, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val badges by center.notice.collectAsState()
    // Mentre esce si vede ancora l'ultimo contenuto, non una riga vuota.
    var shown by remember { mutableStateOf(emptyList<BadgeId>()) }
    if (badges.isNotEmpty() && badges != shown) shown = badges
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(badges) {
        if (badges.isEmpty()) return@LaunchedEffect
        delay(accessibility?.calculateRecommendedTimeoutMillis(NOTICE_MS, containsIcons = true, containsText = true, containsControls = true) ?: NOTICE_MS)
        center.noticeShown()
    }
    AnimatedVisibility(
        visible = badges.isNotEmpty(),
        enter = slideInVertically(tween(Motion.LARGE, easing = Motion.Decisive)) { -it } + fadeIn(tween(Motion.NORMAL)),
        exit = slideOutVertically(tween(Motion.NORMAL, easing = Motion.Standard)) { -it } + fadeOut(tween(Motion.NORMAL)),
        modifier = modifier.statusBarsPadding().padding(top = TopBarHeight),
    ) {
        NoticeCard(shown) {
            center.noticeShown()
            onOpen()
        }
    }
}

@Composable
private fun NoticeCard(badges: List<BadgeId>, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .shadow(6.dp, shape)
            .clip(shape)
            .background(colors.primaryContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val single = badges.singleOrNull()
        if (single != null) {
            Medal(single, earned = true, size = 40.dp)
        } else {
            Box(Modifier.size(40.dp).background(colors.primary, RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.MilitaryTech, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(24.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (single != null) single.title else plural(R.plurals.badges_new, badges.size),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = colors.onPrimaryContainer,
            )
            Text(
                text = if (single != null) str(R.string.badge_new) else badges.joinToString(", ") { it.title },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onPrimaryContainer,
            )
        }
        OpensArrow()
    }
}
