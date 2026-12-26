package com.michele.eurocoins.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.browse.BrowseMode
import com.michele.eurocoins.ui.components.ProPill
import com.michele.eurocoins.ui.components.LocalProAccess
import com.michele.eurocoins.ui.regular.RegularBrowseMode
import com.michele.eurocoins.ui.theme.appBarColors

/** Etichetta della scheda iniziale di Commemorative, come nel selettore e nel riepilogo della riga. */
internal fun BrowseMode.settingsLabel(): String = when (this) {
    BrowseMode.YEARS -> str(R.string.years)
    BrowseMode.COUNTRIES -> str(R.string.countries)
    BrowseMode.ALL -> str(R.string.tab_all)
}

/** Etichetta della scheda iniziale di Regular Issues ("Values" è la scheda Denominations, vedi il selettore). */
internal fun RegularBrowseMode.settingsLabel(): String = when (this) {
    RegularBrowseMode.COUNTRIES -> str(R.string.countries)
    RegularBrowseMode.DENOMINATIONS -> str(R.string.values)
    RegularBrowseMode.ALL -> str(R.string.tab_all)
}

/**
 * Sottotitolo della riga "Catalogs" nelle Impostazioni: dice COSA c'è dentro, uguale per Free e Pro (le zecche si nominano
 * anche se sono bloccate: da Free è l'unico posto dove si scopre che esistono). Se qualcosa è nascosto lascia il posto a
 * [catalogsHiddenNote].
 */
internal val CATALOGS_ROW_TEXT: String get() = str(R.string.catalogs_row)

/**
 * Sottotitolo della riga quando qualcosa è nascosto: SOLO ciò che è nascosto (microstati, zecche tedesche), perché cambia ciò che si
 * vede e i totali. `null` se non è nascosto niente: allora vale [CATALOGS_ROW_TEXT].
 */
internal fun catalogsHiddenNote(
    hideCommemorative: Boolean,
    hideRegular: Boolean,
    germanMintsHidden: Boolean,
): String? {
    val microstates = when {
        hideCommemorative && hideRegular -> str(R.string.micro_hidden_both)
        hideCommemorative -> str(R.string.micro_hidden_commemorative)
        hideRegular -> str(R.string.micro_hidden_regular)
        else -> null
    }
    return listOfNotNull(microstates, str(R.string.mints_hidden).takeIf { germanMintsHidden })
        .takeIf { it.isNotEmpty() }?.joinToString("\n")
}

/**
 * Sottopagina "Catalogs" delle Impostazioni: per ciascun catalogo i microstati nascosti e la scheda che si apre per
 * prima. Spostata fuori dalla schermata principale (2026-10-11) perché sono cinque controlli che si toccano una volta
 * sola e allungavano la pagina di una schermata; le card sono quelle di prima ([CatalogCard]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogSettingsScreen(
    settingsViewModel: SettingsViewModel,
    /** "German mints" è del Pro: senza, l'interruttore è bloccato. */
    isPro: Boolean,
    onBack: () -> Unit,
) {
    val showMints by settingsViewModel.showMints.collectAsState()
    val hideCommemorativeMicrostates by settingsViewModel.hideCommemorativeMicrostates.collectAsState()
    val hideRegularMicrostates by settingsViewModel.hideRegularMicrostates.collectAsState()
    val defaultTab by settingsViewModel.defaultTab.collectAsState()
    val defaultRegularTab by settingsViewModel.defaultRegularTab.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                colors = appBarColors(),
                title = { Text(str(R.string.catalogs)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = str(R.string.back)) }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            // Una sezione per catalogo, ciascuna con le sue due impostazioni (interruttore, poi selettore):
            // i microstati si nascondono in modo indipendente e la scheda iniziale è quella del catalogo.
            SectionHeader(str(R.string.commemorative), first = true)
            CatalogCard(
                hideMicrostates = hideCommemorativeMicrostates,
                onHideMicrostatesChange = settingsViewModel::setHideCommemorativeMicrostates,
                options = BrowseMode.entries,
                selected = defaultTab,
                label = { it.settingsLabel() },
                onSelect = settingsViewModel::setDefaultTab,
            )

            SectionHeader(str(R.string.regular_issues))
            CatalogCard(
                hideMicrostates = hideRegularMicrostates,
                onHideMicrostatesChange = settingsViewModel::setHideRegularMicrostates,
                options = RegularBrowseMode.entries,
                selected = defaultRegularTab,
                label = { it.settingsLabel() },
                onSelect = settingsViewModel::setDefaultRegularTab,
            )

            // Le zecche tedesche valgono per ENTRAMBI i cataloghi, quindi una card a sé e non dentro una delle due.
            // Sta qui e non in "Collection" (2026-10-12): come "Hide microstates" mostra o nasconde una parte dei cataloghi.
            SectionHeader(str(R.string.pro_mints))
            SettingsGroup {
                if (isPro) {
                    SwitchRow(
                        title = str(R.string.show_mints),
                        subtitle = str(R.string.show_mints_text_pro),
                        checked = showMints,
                        onCheckedChange = settingsViewModel::setShowMints,
                        icon = Icons.Outlined.Factory,
                    )
                } else {
                    // Senza Pro la funzione si vede sempre, bloccata: la riga ha la pillola "Pro" e apre il pannello del Pro.
                    ActionRow(
                        icon = Icons.Outlined.Factory,
                        title = str(R.string.show_mints),
                        subtitle = str(R.string.show_mints_text),
                        onClick = LocalProAccess.current.onGoPro,
                        onClickLabel = str(R.string.go_pro),
                    ) { ProPill() }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
