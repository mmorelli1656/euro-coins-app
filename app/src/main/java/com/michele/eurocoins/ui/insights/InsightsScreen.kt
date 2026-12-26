package com.michele.eurocoins.ui.insights

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.PillSegmentedRow
import com.michele.eurocoins.ui.components.rememberTabPagerState
import com.michele.eurocoins.ui.theme.appBarColors

/** Le schede di Insights, libere per tutti. Una nuova scheda è una voce qui e un ramo nel pager. */
private enum class InsightsTab(@param:StringRes private val labelRes: Int) {
    HISTORY(R.string.tab_history),
    COINS(R.string.tab_coins),
    FINISHES(R.string.tab_finishes),
    ;

    val label: String get() = str(labelRes)
}

/**
 * Insights (2026-10-25): l'euro da leggere e da toccare, a schede come Years / Countries / All. **History** (si apre per
 * prima): la storia dell'euro, la mappa del lato comune al 2007, gli stati per accordo. **Coins**: di che metalli sono fatte
 * le monete. **Finishes** (2026-12-26): Standard, BU e Proof a confronto. Statistics, che parla della propria collezione, dal 2026-12-26 è una pagina sua ([StatisticsScreen]). Ogni
 * scheda ha le sue fonti. Il selettore sta fermo in alto mentre il contenuto scorre; le schede si cambiano anche con uno swipe.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(onBack: () -> Unit) {
    // Si cambia scheda dal selettore o con uno swipe; la pagina è salvata dal pager.
    val tabs = rememberTabPagerState(count = InsightsTab.entries.size, initialPage = 0)

    Scaffold(
        topBar = {
            TopAppBar(
                colors = appBarColors(),
                title = { Text(str(R.string.insights)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = str(R.string.back)) }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            PillSegmentedRow(
                count = InsightsTab.entries.size,
                selectedIndex = tabs.shown,
                onSelect = tabs::select,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                position = tabs.position,
            ) { index, _ -> Text(InsightsTab.entries[index].label, maxLines = 1) }
            // Una pagina per scheda, ognuna con il suo scorrimento (lo ricorda anche uscendo di scena).
            HorizontalPager(
                state = tabs.pager,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { page ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    when (InsightsTab.entries[page]) {
                        InsightsTab.HISTORY -> HistoryTab()
                        InsightsTab.COINS -> CoinsTab()
                        InsightsTab.FINISHES -> FinishesTab()
                    }
                }
            }
        }
    }
}
