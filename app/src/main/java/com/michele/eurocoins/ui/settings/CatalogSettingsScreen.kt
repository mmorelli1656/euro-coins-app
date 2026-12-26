package com.michele.eurocoins.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.backup.SettingsCard
import com.michele.eurocoins.ui.browse.BrowseMode
import com.michele.eurocoins.ui.components.InfoNote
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
 * Titolo della riga che apre la sottopagina dei cataloghi nelle Impostazioni (variante A del mockup del
 * 2026-10-13): una frase che dice COSA c'è dentro, uguale per Free e Pro (le zecche si nominano anche se sono
 * bloccate: da Free è l'unico posto dove si scopre che esistono). Prima il titolo era "Catalog options", che
 * ripeteva la sezione "Catalogs", e il riepilogo elencava le schede iniziali ("Commemorative: Countries / Regular
 * Issues: Countries"): prolisso e poco utile, la scheda iniziale si cambia una volta sola.
 * Tra "German" e "mints" c'è uno spazio NON separabile (U+00A0): sul telefono la frase va a capo dopo "and" e
 * senza, a capo dopo "German", "mints" restava da solo sulla seconda riga.
 */
internal val CATALOGS_ROW_TITLE: String get() = str(R.string.catalogs_row)

/**
 * Riga di avviso sotto il titolo: SOLO ciò che è nascosto (microstati, zecche tedesche), perché cambia ciò che si
 * vede e i totali. `null` se non è nascosto niente: allora la riga è il solo titolo.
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
                catalogName = str(R.string.commemorative),
                hideMicrostates = hideCommemorativeMicrostates,
                onHideMicrostatesChange = settingsViewModel::setHideCommemorativeMicrostates,
                options = BrowseMode.entries,
                selected = defaultTab,
                label = { it.settingsLabel() },
                onSelect = settingsViewModel::setDefaultTab,
            )

            SectionHeader(str(R.string.regular_issues))
            CatalogCard(
                catalogName = str(R.string.regular_issues),
                hideMicrostates = hideRegularMicrostates,
                onHideMicrostatesChange = settingsViewModel::setHideRegularMicrostates,
                options = RegularBrowseMode.entries,
                selected = defaultRegularTab,
                label = { it.settingsLabel() },
                onSelect = settingsViewModel::setDefaultRegularTab,
            )

            // Le zecche tedesche valgono per ENTRAMBI i cataloghi, quindi una card a sé e non dentro una delle due.
            // Sta qui e non in "Collection" (2026-10-12): come "Hide microstates" mostra o nasconde una parte dei
            // cataloghi, non è un comportamento come Quick add. Opzione del Pro: senza, bloccata.
            SectionHeader(str(R.string.pro_mints))
            // Da bloccata tutta la card apre il pannello del Pro: la nota dice "Go Pro to unlock." e deve portare da qualche parte.
            val goPro = LocalProAccess.current.onGoPro
            SettingsCard(
                modifier = if (isPro) Modifier else Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClickLabel = str(R.string.go_pro), onClick = goPro),
            ) {
                SwitchRow(
                    title = str(R.string.show_mints),
                    subtitle = str(R.string.show_mints_text),
                    // Senza Pro il valore effettivo è sempre "acceso" (la funzione si vede, bloccata, con gli inviti).
                    checked = showMints || !isPro,
                    onCheckedChange = settingsViewModel::setShowMints,
                    enabled = isPro,
                )
                InfoNote(
                    text = if (isPro) {
                        str(R.string.mints_note_pro)
                    } else {
                        str(R.string.mints_note_free)
                    },
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
