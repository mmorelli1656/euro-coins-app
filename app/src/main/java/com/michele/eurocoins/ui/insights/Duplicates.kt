package com.michele.eurocoins.ui.insights

import androidx.compose.ui.semantics.Role
import com.michele.eurocoins.ui.components.OpensArrow
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.DuplicateItem
import com.michele.eurocoins.data.Duplicates
import com.michele.eurocoins.data.SpentTarget
import com.michele.eurocoins.data.StatsCard
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.ListRowHeight
import com.michele.eurocoins.ui.components.ListThumbnailSize
import com.michele.eurocoins.ui.components.LocalProAccess
import com.michele.eurocoins.ui.detail.sansTitleMedium
import com.michele.eurocoins.ui.theme.appBarColors

/**
 * La card "Duplicates" di Statistics (Pro, 2026-12-25, mockup approvato): quante monete avanzano e il tocco che apre la
 * pagina con l'elenco. Una pagina unica per i due cataloghi e non un filtro nelle liste, che li dividerebbe in due posti.
 * Senza doppioni resta, con una frase e niente da toccare: sparendo, chi la cercava non la trovava (proprietario, 2026-12-26).
 */
@Composable
internal fun DuplicatesCard(duplicates: Duplicates, onOpen: () -> Unit) {
    val locked = LocalLockedStats.current
    StatCard(StatsCard.DUPLICATES.title, StatsCard.DUPLICATES.icon) {
        if (duplicates.isEmpty) {
            Hint(str(R.string.no_duplicates))
            return@StatCard
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = !locked, role = Role.Button, onClick = onOpen)
                .padding(vertical = 4.dp),
        ) {
            Text(
                text = duplicates.spare.toString(),
                style = sansTitleMedium().copy(fontSize = 34.sp, fontWeight = FontWeight.Medium),
            )
            Text(
                text = plural(R.plurals.spare_coins, duplicates.spare),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 10.dp).weight(1f),
            )
            OpensArrow()
        }
    }
}

/**
 * La pagina "Duplicates": una riga per voce con più copie, prima le commemorative e poi le Regular Issues. "N spare" in
 * alto conta le copie oltre la prima. È del Pro come Statistics: se il Pro si perde mentre è aperta, si chiude (i numeri
 * restano visibili sulle monete).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuplicatesScreen(viewModel: StatisticsViewModel, onOpen: (SpentTarget) -> Unit, onBack: () -> Unit) {
    val stats by viewModel.stats.collectAsState()
    val isPro = LocalProAccess.current.isPro
    LaunchedEffect(isPro) { if (!isPro) onBack() }
    val duplicates = stats?.duplicates
    Scaffold(
        topBar = {
            TopAppBar(
                colors = appBarColors(),
                title = { Text(str(R.string.duplicates)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = str(R.string.back)) }
                },
                actions = {
                    if (duplicates != null && !duplicates.isEmpty) {
                        Text(
                            text = plural(R.plurals.spare_count, duplicates.spare),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 16.dp),
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (duplicates == null || !isPro) return@Scaffold
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
            contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 16.dp),
        ) {
            // Capita togliendo l'ultimo doppione dal dettaglio e tornando indietro.
            if (duplicates.isEmpty) item { Hint(str(R.string.no_duplicates), Modifier.padding(horizontal = 16.dp, vertical = 24.dp)) }
            section(str(R.string.commemorative), duplicates.commemorative, isRegular = false, onOpen)
            section(str(R.string.regular_issues), duplicates.regular, isRegular = true, onOpen)
        }
    }
}

private fun LazyListScope.section(title: String, rows: List<DuplicateItem>, isRegular: Boolean, onOpen: (SpentTarget) -> Unit) {
    if (rows.isEmpty()) return
    item {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 6.dp),
        )
    }
    items(rows) { DuplicateRow(it, isRegular, onOpen) }
}

/** Una riga come quelle delle liste (stessa altezza e miniatura), con la finitura in terza riga e il numero al posto del pulsante. */
@Composable
private fun DuplicateRow(item: DuplicateItem, isRegular: Boolean, onOpen: (SpentTarget) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val target = item.target
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface)
            .clickable(enabled = target != null) { target?.let(onOpen) }
            .heightIn(min = ListRowHeight)
            .padding(start = 6.dp, end = 12.dp, top = 2.dp, bottom = 2.dp),
    ) {
        CoinDisc(item.imageUrl, isRegular, "${item.where} ${item.title}", ListThumbnailSize)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.where,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                fontWeight = FontWeight.Bold,
                color = colors.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val spent = item.totalCents?.let { " · ${euro(it)}" }.orEmpty()
            Text(item.finish + spent, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1)
        }
        Text(
            text = "×${item.copies}",
            style = sansTitleMedium().copy(fontSize = 20.sp),
            color = colors.onSecondaryContainer,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.secondaryContainer)
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .semantics { contentDescription = plural(R.plurals.copies_count, item.copies) },
        )
    }
}
