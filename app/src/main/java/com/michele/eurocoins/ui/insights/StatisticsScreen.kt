package com.michele.eurocoins.ui.insights

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.BadgeTarget
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.SpentTarget
import com.michele.eurocoins.data.goalRows
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.LocalProAccess
import com.michele.eurocoins.ui.theme.appBarColors

/**
 * Statistics (Pro): la propria collezione in numeri, a un tocco dalla Home. Fino al 2026-12-26 era la terza scheda di
 * Insights, che si apre su History: due passaggi per la funzione principale del Pro. Da Free è la pagina vera sfocata, con
 * l'invito fermo al centro ([StatisticsLocked]). "Customize" sta in fondo alla pagina, a portata di pollice, non nella barra.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel,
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
    var customizing by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = appBarColors(),
                title = { Text(str(R.string.pro_statistics)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = str(R.string.back)) }
                },
            )
        },
    ) { padding ->
        if (pro.isPro) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                StatisticsContent(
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
        } else {
            // Da Free: la pagina vera, sfocata, che scorre sotto la card dell'invito ferma al centro (ha il suo scorrimento).
            stats?.let { StatisticsLocked(it, onGoPro = pro.onGoPro, modifier = Modifier.fillMaxSize().padding(padding)) }
        }
    }
    if (customizing && pro.isPro) {
        CustomizeSheet(layout = layout, onChange = viewModel::setLayout, onDismiss = { customizing = false })
    }
}
