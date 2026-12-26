package com.michele.eurocoins.ui.insights

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.PillSegmentedRow
import com.michele.eurocoins.ui.components.rememberTabPagerState
import com.michele.eurocoins.data.BadgeTarget
import com.michele.eurocoins.data.goalRows
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.SpentTarget
import com.michele.eurocoins.ui.components.LocalProAccess
import com.michele.eurocoins.ui.theme.appBarColors

/** Le tre schede di Insights: le prime due sono libere, "Statistics" è del Pro (lucchetto sull'etichetta da Free). */
private enum class InsightsTab(@param:StringRes private val labelRes: Int, val proOnly: Boolean) {
    HISTORY(R.string.tab_history, false),
    COINS(R.string.tab_coins, false),
    STATISTICS(R.string.pro_statistics, true),
    ;

    val label: String get() = str(labelRes)
}

/**
 * Insights (2026-10-25): una pagina con tre schede a segmenti, come Years / Countries / All. **History** (si apre per
 * prima): la storia dell'euro, la mappa del lato comune al 2007, gli stati per accordo. **Coins**: di che metalli sono
 * fatte le monete. **Statistics** (Pro): completamento, paesi, traguardi, anni, finiture e spesa (vedi `StatisticsTab`),
 * in un'unica scheda e non Collection e Spending separate, per non avere quattro segmenti; da Free un'anteprima sfocata
 * con l'invito al Pro. Divisione scelta con il proprietario il 2026-10-25:
 * la pagina era arrivata a più di quattro schermate con due argomenti scollegati, la storia (da leggere) e i materiali
 * (da toccare). Ogni scheda ha le sue fonti. Il selettore sta fermo in alto mentre il contenuto scorre; le schede si cambiano anche con uno swipe.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    viewModel: InsightsViewModel,
    /** Apre la lista commemorative di un paese (già filtrata su "Missing"): [paese] è il valore stabile `Coin.paese`. */
    onCommemorativeCountryClick: (String) -> Unit,
    /** Apre la schermata Regular Issues di un paese. */
    onRegularCountryClick: (String) -> Unit,
    /** Apre la schermata di un paese Regular già sulla serie indicata (posizione 1-based). */
    onRegularSeriesClick: (String, Int) -> Unit,
    /** Apre la lista commemorative di un anno già su "Missing"; [joint] = la lista delle sole emissioni comuni di quell'anno. */
    onYearClick: (year: Int, joint: Boolean) -> Unit,
    /** Apre l'elenco di un taglio Regular ("2 euro") in tutti i paesi, già su "Missing". */
    onValueClick: (String) -> Unit,
    /** Apre le commemorative possedute in una finitura (già su Owned e sulla qualità). */
    onFinishClick: (CoinQuality) -> Unit,
    /** Apre il dettaglio di una voce della classifica "Most expensive". */
    onSpentItemClick: (SpentTarget) -> Unit,
    /** Apre ciò che si possiede nelle commemorative (scheda All su Owned). */
    onCommemorativeOwnedClick: () -> Unit,
    /** Apre ciò che si possiede nelle Regular Issues (scheda All su Owned). */
    onRegularOwnedClick: () -> Unit,
    /** Apre la pagina con le voci che hanno più copie. */
    onDuplicatesClick: () -> Unit,
    /** Il tasto di una medaglia non ancora conquistata: la destinazione la risolve la navigazione. */
    onBadgeClick: (BadgeTarget) -> Unit,
    onBack: () -> Unit,
) {
    val pro = LocalProAccess.current
    val stats by viewModel.stats.collectAsState()
    val layout by viewModel.layout.collectAsState()
    val goals by viewModel.goals.collectAsState()
    val goalsUi = remember(stats, goals) {
        GoalsUi(stats?.let { goalRows(goals, it) }.orEmpty(), goals, viewModel::addGoal, viewModel::removeGoal)
    }
    // Si cambia scheda dal selettore o con uno swipe; la pagina è salvata dal pager.
    val tabs = rememberTabPagerState(count = InsightsTab.entries.size, initialPage = 0)
    var customizing by rememberSaveable { mutableStateOf(false) }
    val tab = InsightsTab.entries[tabs.shown]
    val canCustomize = tab == InsightsTab.STATISTICS && pro.isPro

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
            ) { index, _ ->
                val entry = InsightsTab.entries[index]
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (entry.proOnly && !pro.isPro) Icon(Icons.Filled.Lock, contentDescription = "Pro", modifier = Modifier.size(14.dp))
                    Text(entry.label, maxLines = 1)
                }
            }
            // Una pagina per scheda, ognuna con il suo scorrimento (lo ricorda anche uscendo di scena).
            HorizontalPager(
                state = tabs.pager,
                verticalAlignment = Alignment.Top,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { page ->
                val pageTab = InsightsTab.entries[page]
                val lockedStats = stats
                if (pageTab == InsightsTab.STATISTICS && !pro.isPro) {
                    // Da Free: la pagina vera, sfocata, che scorre sotto la card dell'invito ferma al centro (ha il suo scorrimento).
                    if (lockedStats != null) {
                        StatisticsLocked(lockedStats, onGoPro = pro.onGoPro, modifier = Modifier.fillMaxSize())
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        when (pageTab) {
                            InsightsTab.HISTORY -> HistoryTab()
                            InsightsTab.COINS -> CoinsTab()
                            InsightsTab.STATISTICS -> StatisticsTab(
                                stats = stats,
                                onCommemorativeCountry = onCommemorativeCountryClick,
                                onRegularCountry = onRegularCountryClick,
                                onRegularSeries = onRegularSeriesClick,
                                onYear = onYearClick,
                                onValue = onValueClick,
                                onFinish = onFinishClick,
                                onSpentItem = onSpentItemClick,
                                onCommemorativeOwned = onCommemorativeOwnedClick,
                                onRegularOwned = onRegularOwnedClick,
                                onDuplicates = onDuplicatesClick,
                                onBadgeGo = onBadgeClick,
                                layout = layout,
                                onCustomize = { customizing = true },
                                goals = goalsUi,
                            )
                        }
                    }
                }
            }
        }
    }
    if (customizing && canCustomize) {
        CustomizeSheet(layout = layout, onChange = viewModel::setLayout, onDismiss = { customizing = false })
    }
}
