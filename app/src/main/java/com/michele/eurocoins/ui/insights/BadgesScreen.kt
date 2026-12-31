package com.michele.eurocoins.ui.insights

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.Badge
import com.michele.eurocoins.data.BadgeTarget
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.AppTopBar
import com.michele.eurocoins.ui.components.LocalProAccess
import com.michele.eurocoins.ui.components.rememberBarMemory

/**
 * Medaglie: gratis e con una pagina sua, dalla pillola della Home (2026-12-31). Prima erano una card di Statistics, cioè dietro
 * il Pro: le medaglie servono a far crescere la collezione, e questo vale per tutti.
 */
@Composable
fun BadgesScreen(
    /** `null` = la collezione non è ancora letta. */
    badges: List<Badge>?,
    /** Il tasto di una medaglia non ancora conquistata: la destinazione la risolve la navigazione. */
    onBadgeClick: (BadgeTarget) -> Unit,
    onBack: () -> Unit,
) {
    val barMemory = rememberBarMemory()
    Scaffold(topBar = { AppTopBar(str(R.string.card_badges), onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            if (badges != null) BadgesCard(badges, LocalProAccess.current.isPro, barMemory, onBadgeClick)
            Spacer(Modifier.height(padding.calculateBottomPadding()))
        }
    }
}
