package com.michele.eurocoins.ui.settings

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.runtime.rememberCoroutineScope
import com.michele.eurocoins.widget.WidgetBackground
import com.michele.eurocoins.widget.WidgetColors
import com.michele.eurocoins.data.collectionCsvFileName
import com.michele.eurocoins.ui.components.CsvExportProPrompt
import java.time.LocalDate
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import kotlin.math.roundToInt
import androidx.compose.ui.unit.sp
import com.michele.eurocoins.ui.components.CountsBox
import com.michele.eurocoins.ui.components.PillSegmented
import com.michele.eurocoins.ui.components.DialogTitle
import com.michele.eurocoins.ui.components.DialogWarning
import com.michele.eurocoins.ui.components.coinsText
import com.michele.eurocoins.ui.components.InfoNote
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.BuildConfig
import com.michele.eurocoins.data.pro.DebugProMode
import com.michele.eurocoins.data.pro.ProBilling
import com.michele.eurocoins.ui.backup.BackupSection
import com.michele.eurocoins.data.backup.BackupStatus
import com.michele.eurocoins.ui.backup.BackupUiState
import com.michele.eurocoins.ui.backup.BackupViewModel
import com.michele.eurocoins.ui.backup.SettingsCard
import com.michele.eurocoins.ui.theme.PriceFieldDark
import com.michele.eurocoins.ui.theme.PriceFieldFocusLight
import com.michele.eurocoins.ui.theme.ThemeMode
import com.michele.eurocoins.ui.theme.appBarColors

/**
 * Impostazioni: un'unica schermata per account e backup, catalogo, aspetto e reset. Raggiunta
 * dall'ingranaggio della home; sostituisce la vecchia schermata Backup e la pillola del tema.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settingsViewModel: SettingsViewModel,
    backupViewModel: BackupViewModel,
    billing: ProBilling,
    /** true = si arriva dalla scheda di benvenuto: parte il percorso guidato (account, poi Simple mode). */
    tour: Boolean = false,
    onCatalogsClick: () -> Unit,
    onBack: () -> Unit,
) {
    val hideCommemorativeMicrostates by settingsViewModel.hideCommemorativeMicrostates.collectAsState()
    val hideRegularMicrostates by settingsViewModel.hideRegularMicrostates.collectAsState()
    val rotateHomeCoins by settingsViewModel.rotateHomeCoins.collectAsState()
    val quickAdd by settingsViewModel.quickAdd.collectAsState()
    val showMints by settingsViewModel.showMints.collectAsState()
    val proState by billing.state.collectAsState()
    val isPro = proState.isPro
    val themeMode by settingsViewModel.themeMode.collectAsState()
    val widgetStyle by settingsViewModel.widgetStyle.collectAsState()
    val owned by settingsViewModel.ownedCounts.collectAsState()
    val backupState by backupViewModel.state.collectAsState()
    var confirmReset by remember { mutableStateOf(false) }

    // Export CSV (Pro): il file lo sceglie l'utente con il "Salva con nome" di sistema, nessun permesso di archiviazione.
    val context = LocalContext.current
    val exportMessage by settingsViewModel.exportMessage.collectAsState()
    var csvProPrompt by remember { mutableStateOf(false) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) settingsViewModel.exportCsv(context.contentResolver, uri)
    }
    val scope = rememberCoroutineScope()

    // Percorso di primo avvio: il passo corrente sopravvive alla rotazione. La pagina scorre da sola alla zona
    // evidenziata; la posizione della sezione Collection si legge dal layout (positionInParent dentro la colonna
    // che scorre non dipende dallo scorrimento).
    var tourStep by rememberSaveable { mutableIntStateOf(if (tour) TOUR_ACCOUNT else TOUR_OFF) }
    val touring = tourStep != TOUR_OFF
    val scroll = rememberScrollState()
    var collectionTop by remember { mutableIntStateOf(0) }
    LaunchedEffect(tourStep, collectionTop) {
        when (tourStep) {
            TOUR_ACCOUNT -> scroll.animateScrollTo(0)
            TOUR_COLLECTION -> scroll.animateScrollTo(collectionTop)
        }
    }
    val accountSpot = tourSpotFor(tourStep, TOUR_ACCOUNT)
    val collectionSpot = tourSpotFor(tourStep, TOUR_COLLECTION)
    // Tutto il resto (Pro, Catalogs, Appearance…) resta attenuato e non si tocca finché dura il percorso.
    val otherSpot = if (touring) TourSpot.DIM else TourSpot.NONE

    Scaffold(
        topBar = {
            TopAppBar(
                colors = appBarColors(),
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            TourSpotBox(headerSpotFor(accountSpot)) { SectionHeader("Account and backup", first = true) }
            TourSpotBox(accountSpot) { BackupSection(backupViewModel) }

            Spacer(Modifier.height(12.dp))
            TourSpotBox(otherSpot) { ProSection(billing) }

            TourSpotBox(
                spot = headerSpotFor(collectionSpot),
                modifier = Modifier.onGloballyPositioned { collectionTop = it.positionInParent().y.roundToInt() },
            ) { SectionHeader("Collection") }
            TourSpotBox(collectionSpot) {
                SettingsCard {
                    SwitchRow(
                        // "Simple mode" e non più "Quick add" (2026-12-19, mockup approvato): è una modalità vera, il
                        // pannello dei dettagli non si apre più. La chiave salvata resta `quick_add`.
                        title = "Simple mode",
                        subtitle = "Only track which coins you have",
                        checked = quickAdd,
                        onCheckedChange = settingsViewModel::setQuickAdd,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    // Cosa cambia, dentro la card perché spiega l'interruttore; i dettagli nominati uno per uno ("details"
                    // da solo non lo dice).
                    InfoNote(
                        text = buildAnnotatedString {
                            append("One tap adds or removes a coin. Turn it off to add ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)) {
                                append("finish, year, price and date")
                            }
                            append(".")
                        },
                        verticalAlignment = Alignment.Top,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            TourSpotBox(otherSpot) {
                ExportCsvRow(
                    isPro = isPro,
                    message = exportMessage,
                    onClick = {
                        when {
                            !isPro -> csvProPrompt = true
                            owned.total == 0 -> settingsViewModel.showExportMessage(
                                ExportMessage("Add coins to your collection first.", isError = false),
                            )
                            else -> {
                                settingsViewModel.showExportMessage(null)
                                exportLauncher.launch(collectionCsvFileName(LocalDate.now()))
                            }
                        }
                    },
                )
            }

            TourSpotBox(otherSpot) {
                Column {
                    // Microstati, scheda iniziale e zecche tedesche stanno in una sottopagina (controlli che si toccano una volta
                    // sola): qui una riga che dice COSA c'è dentro, e solo se qualcosa è nascosto lo dice sotto.
                    SectionHeader("Catalogs")
                    CatalogsRow(
                        hiddenNote = catalogsHiddenNote(
                            hideCommemorative = hideCommemorativeMicrostates,
                            hideRegular = hideRegularMicrostates,
                            // Senza Pro la funzione si vede sempre (bloccata): "nascosta" vale solo con il Pro.
                            germanMintsHidden = isPro && !showMints,
                        ),
                        onClick = onCatalogsClick,
                    )

                    SectionHeader("Appearance")
                    SettingsCard {
                        // Stesso ordine delle sezioni dei cataloghi: prima l'interruttore, poi il selettore a segmenti.
                        SwitchRow(
                            title = "Rotate home coins",
                            subtitle = "Shows a different set of coins on the home screen every day.",
                            checked = rotateHomeCoins,
                            onCheckedChange = settingsViewModel::setRotateHomeCoins,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Theme", style = MaterialTheme.typography.titleMedium)
                            // Ordine Auto, Light, Dark = ordine dell'enum; "Auto" segue il telefono.
                            SegmentedChoice(
                                options = ThemeMode.entries,
                                selected = themeMode,
                                label = { it.label },
                                onSelect = settingsViewModel::setThemeMode,
                            )
                        }
                    }

                    SectionHeader("Widgets")
                    SettingsCard {
                        // I colori del telefono esistono da Android 12: prima c'è solo la trasparenza.
                        if (WidgetColors.phoneAvailable) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Colors", style = MaterialTheme.typography.titleMedium)
                                SegmentedChoice(
                                    options = WidgetColors.entries,
                                    selected = widgetStyle.colors,
                                    label = { it.label },
                                    onSelect = { settingsViewModel.setWidgetStyle(widgetStyle.copy(colors = it)) },
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Background", style = MaterialTheme.typography.titleMedium)
                            SegmentedChoice(
                                options = WidgetBackground.entries,
                                selected = widgetStyle.background,
                                label = { it.label },
                                onSelect = { settingsViewModel.setWidgetStyle(widgetStyle.copy(background = it)) },
                            )
                        }
                    }

                    // Solo nelle build di sviluppo: nella release `BuildConfig.DEBUG` è falso e R8 toglie tutto.
                    if (BuildConfig.DEBUG) {
                        DeveloperSection(
                            billing = billing,
                            // Rimette il percorso a "da fare" e torna alla Home, dove ricompare la scheda di benvenuto.
                            onReplayTour = {
                                settingsViewModel.restartSetupTour()
                                onBack()
                            },
                        )
                    }

                    SectionHeader("Danger zone")
                    ResetRow(owned = owned, onClick = { confirmReset = true })
                }
            }
            Spacer(Modifier.height(24.dp))
            // Spazio sotto l'ultima riga: la scheda del passo copre il fondo e la sezione evidenziata deve poter salire.
            if (touring) Spacer(Modifier.height(TourCardClearance))
        }

        when (tourStep) {
            TOUR_ACCOUNT -> SetupTourCard(
                step = TOUR_ACCOUNT,
                text = TOUR_ACCOUNT_TEXT,
                hint = null,
                leftLabel = "Skip",
                onLeft = onBack,
                rightLabel = "Next",
                onRight = { tourStep = TOUR_COLLECTION },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
            TOUR_COLLECTION -> SetupTourCard(
                step = TOUR_COLLECTION,
                text = quickAddTourText(quickAdd),
                hint = TOUR_QUICK_ADD_HINT,
                leftLabel = "Back",
                onLeft = { tourStep = TOUR_ACCOUNT },
                rightLabel = "Done",
                onRight = onBack,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        }
    }

    if (csvProPrompt) {
        // "Go Pro" porta alla card del Pro, in cima a questa stessa pagina: lì c'è il prezzo.
        CsvExportProPrompt(
            onDismiss = { csvProPrompt = false },
            onGoPro = { scope.launch { scroll.animateScrollTo(0) } },
        )
    }

    if (confirmReset) {
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            onDismissRequest = { confirmReset = false },
            title = { DialogTitle("Reset collection?") },
            text = {
                // Stessa grammatica del dialog di ripristino: riquadro con cosa si toglie e il totale, poi la nota sul
                // backup. Rossa con icona solo se qualcosa andrebbe perso davvero, normale se il backup ce l'ha.
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("This removes your collection from this phone.")
                    CountsBox(heading = "This removes", rows = owned.rows(), total = coinsText(owned.total))
                    val note = resetBackupNote(backupState, owned.total)
                    if (resetBackupNoteIsWarning(backupState)) DialogWarning(note) else Text(note)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    settingsViewModel.resetCollection()
                }) { Text("Reset", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }

}

@Composable
internal fun SectionHeader(
    title: String,
    first: Boolean = false,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
        // Neutro: il colore primario è riservato agli elementi interattivi, i titoli non devono sembrarlo.
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(start = 4.dp, top = if (first) 4.dp else 24.dp, bottom = 8.dp),
    )
}

/**
 * Card di un catalogo (Commemorative o Regular Issues): interruttore dei microstati e scheda che si
 * apre per prima. Le due card sono identiche nella forma, cambiano solo le opzioni del selettore.
 */
@Composable
internal fun <T> CatalogCard(
    catalogName: String,
    hideMicrostates: Boolean,
    onHideMicrostatesChange: (Boolean) -> Unit,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    SettingsCard {
        SwitchRow(
            title = "Hide microstates",
            subtitle = "Andorra, Monaco, San Marino, Vatican",
            checked = hideMicrostates,
            onCheckedChange = onHideMicrostatesChange,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Default tab", style = MaterialTheme.typography.titleMedium)
            Text(
                "Opens first in $catalogName",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SegmentedChoice(options = options, selected = selected, label = label, onSelect = onSelect)
        }
    }
}

@Composable
private fun <T> SegmentedChoice(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    // Larghezza di ogni segmento = larghezza MISURATA del testo (stile e dimensione carattere dell'utente) più il
    // padding del segmento, con un minimo di 64 dp di testo: con tre segmenti uguali "Denominations" andava a
    // capo, mentre i selettori con etichette corte (System / Light / Dark) restano pari. SIMMETRICA (il più
    // largo tra un segmento e il suo opposto): con pesi diversi sui due lati il segmento di mezzo non sta al
    // centro della barra. Contare i caratteri non bastava; con l'etichetta "Values" (non più "Denominations") i tre segmenti sono comunque quasi pari.
    val measurer = rememberTextMeasurer()
    val textStyle = MaterialTheme.typography.labelLarge
    val density = LocalDensity.current
    val textWidths = options.map { with(density) { measurer.measure(label(it), textStyle, maxLines = 1).size.width.toDp() } }
    // Selettore a pillola che scorre (restyling del 2026-12-19), con i pesi misurati qui sopra.
    PillSegmented(
        options = options,
        selected = selected,
        label = label,
        onSelect = onSelect,
        weights = options.indices.map { maxOf(textWidths[it], textWidths[options.lastIndex - it], 64.dp).value + 2 * 12f },
    )
}

/**
 * Sezione "Developer", SOLO nelle build di sviluppo (mockup A del 2026-10-08): il selettore "Pro source" (Play / Pro / Free,
 * 2026-12-19, era l'interruttore "Simulate Pro" che poteva solo aggiungere il Pro) sceglie se il Pro viene da Play, è sempre
 * attivo o mai, senza `adb` né acquisti: "Free" serve a vedere l'app gratuita con un account che ha comprato il Pro. Bordo tratteggiato ed etichetta "Debug only" perché non si scambi mai per una funzione
 * vera: nessun utente la vede, il chiamante la mostra solo con `BuildConfig.DEBUG`.
 */
@Composable
private fun DeveloperSection(billing: ProBilling, onReplayTour: () -> Unit) {
    var proMode by remember { mutableStateOf(billing.debugMode() ?: DebugProMode.PLAY) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        SectionHeader("Developer")
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.padding(start = 10.dp, top = 16.dp),
        ) {
            Text(
                "Debug only",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
    val outline = MaterialTheme.colorScheme.outline
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .drawBehind {
                drawRoundRect(
                    color = outline,
                    cornerRadius = CornerRadius(14.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
                )
            }
            .padding(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Pro source", style = MaterialTheme.typography.titleMedium)
            Text(
                "Play uses the real purchase. Not in release.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SegmentedChoice(
                options = DebugProMode.entries,
                selected = proMode,
                label = { it.label },
                onSelect = {
                    proMode = it
                    billing.setDebugMode(it)
                },
            )
        }
        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onReplayTour),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Replay setup tour", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Shows the welcome sheet again.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Pro (acquisto una tantum che sblocca le funzioni in più; l'app non ha pubblicità): la card e, sotto, solo senza
 * Pro, il ripristino dell'acquisto. Il prezzo è quello di Play, nella valuta dell'utente.
 */
@Composable
private fun ProSection(billing: ProBilling) {
    val activity = LocalContext.current as Activity
    val pro by billing.state.collectAsState()
    // L'esito di un ripristino/acquisto resta finché si è qui; uscendo dalla schermata sparisce.
    DisposableEffect(Unit) { onDispose { billing.clearMessage() } }

    ProCard(
        isPro = pro.isPro,
        price = pro.price,
        busy = pro.busy,
        onClick = { billing.purchase(activity) },
        onRestore = { billing.restore() },
    )
    if (!pro.isPro) {
        pro.message?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp),
            )
        }
    }
}

/**
 * Card Pro: neutra come le altre, l'accento è solo la corona nel verde dei campi dell'app; con il Pro attivo bordo e
 * cerchio verdigris, come ogni "posseduto". Senza Pro, a destra un pulsante pieno col prezzo di Play (l'unico
 * invito a pagare: la freccia prometteva una navigazione) e sotto un filetto e "Restore Pro" centrato: dentro la
 * card, non una scritta libera sul fondo.
 * Solo il pulsante avvia l'acquisto.
 */
@Composable
private fun ProCard(
    isPro: Boolean,
    price: String?,
    busy: Boolean,
    onClick: () -> Unit,
    onRestore: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val primary = MaterialTheme.colorScheme.primary
    val hairline = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (busy) 0.6f else 1f)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .then(if (isPro) Modifier.border(2.dp, primary, shape) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (isPro) primary else MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.WorkspacePremium,
                    contentDescription = null,
                    tint = if (isPro) MaterialTheme.colorScheme.onPrimary else if (dark) PriceFieldDark else PriceFieldFocusLight,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(if (isPro) "Euro Coins Pro" else "Go Pro", style = MaterialTheme.typography.titleMedium)
                Text(
                    when {
                        isPro -> "Thank you for your support!"
                        else -> "Statistics · Mints · CSV"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                if (!isPro) {
                    Text(
                        "Duplicates and notes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            if (isPro) {
                Icon(Icons.Filled.Check, contentDescription = "Active", tint = primary)
            } else {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(primary)
                        .clickable(enabled = !busy, onClick = onClick)
                        .padding(horizontal = 22.dp, vertical = 10.dp),
                ) {
                    Text(
                        price ?: "Unlock",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        if (!isPro) {
            HorizontalDivider(color = hairline)
            TextButton(onClick = onRestore, enabled = !busy, shape = RectangleShape, modifier = Modifier.fillMaxWidth()) {
                Text("Restore Pro", maxLines = 1, softWrap = false)
            }
        }
    }
}

/** Riga distruttiva: bordo e testo in colore d'errore; il tocco apre la conferma, non cancella. */
@Composable
private fun ResetRow(owned: OwnedCounts, onClick: () -> Unit) {
    val error = MaterialTheme.colorScheme.error
    val shape = RoundedCornerShape(14.dp)
    val enabled = owned.total > 0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, error, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Filled.Delete, contentDescription = null, tint = error)
        Column(modifier = Modifier.weight(1f)) {
            Text("Reset collection", style = MaterialTheme.typography.titleMedium, color = error)
            Text(
                // Solo il totale: il dettaglio per sezione ("2 commemorative coins and 4 Regular Issues coins") sta nel dialog di conferma.
                if (enabled) "Removes ${owned.total} ${if (owned.total == 1) "coin" else "coins"} from this device" else "Collection is currently empty",
                style = MaterialTheme.typography.bodyMedium,
                color = error,
            )
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = error)
    }
}

/** Riga con titolo, spiegazione e interruttore (stessa resa per tutte le opzioni on/off). */
@Composable
internal fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    /** false = bloccato (opzione del Pro senza Pro): attenuato e non toccabile. */
    enabled: Boolean = true,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.weight(1f).alpha(if (enabled) 1f else 0.6f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // Colori espliciti: l'outline del tema scuro (34351F) è quasi uguale alla card, quindi da spento bordo e pallino usano onSurfaceVariant e la traccia lo sfondo.
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            thumbContent = if (checked) {
                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize)) }
            } else {
                null
            },
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedIconColor = MaterialTheme.colorScheme.primary,
                uncheckedTrackColor = MaterialTheme.colorScheme.background,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }
}

/**
 * Cosa dire sul backup nel dialog del Reset: se la collezione si potrà ripristinare e da quando.
 * Il Reset non tocca Drive, ma il suo effetto dipende da quanto il backup è aggiornato. Niente consigli
 * ("restore before adding new coins" c'era e si è tolto: il dialog conferma un'azione voluta, il rischio
 * vero è il backup automatico che sovrascrive, e il testo non lo risolve).
 * [coins] serve solo al plurale ("has it" / "has them").
 */
internal fun resetBackupNote(state: BackupUiState, coins: Int = 2): String {
    if (state.account == null) return "You're not signed in, so there's no backup to restore from."
    val last = state.lastBackup ?: state.lastBackupLocal
    // Spazi non separabili dentro la data (U+00A0): a capo non deve restare "07:44" da solo. Senza parentesi e con
    // "from"/"on" davanti: la data tra parentesi, tenuta intera, saltava a capo lasciando una prima riga corta.
    val stamp = last?.replace(' ', ' ')
    val pronoun = if (coins == 1) "it" else "them"
    return when {
        state.localStatus == BackupStatus.UpToDate ->
            "Your Google Drive backup${stamp?.let { " from $it" } ?: ""} has $pronoun, so you can restore $pronoun."
        last != null -> "Anything added since your last backup on $stamp can't be restored."
        else -> "There's no backup on Google Drive, so this can't be undone."
    }
}

/**
 * La nota di [resetBackupNote] è un AVVISO (rosso con icona, come "Anything added since will be lost" del ripristino)
 * quando qualcosa non si potrà ripristinare (non collegato, modifiche non salvate, nessun backup) e una rassicurazione
 * (testo normale) quando il backup è aggiornato.
 */
internal fun resetBackupNoteIsWarning(state: BackupUiState): Boolean =
    state.account == null || state.localStatus != BackupStatus.UpToDate

/** Riga che apre la sottopagina dei cataloghi: la frase del contenuto, l'avviso se qualcosa è nascosto e la freccia. */
@Composable
private fun CatalogsRow(hiddenNote: String?, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(CATALOGS_ROW_TITLE, style = MaterialTheme.typography.titleMedium)
            hiddenNote?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Riga "Export to CSV" (2026-12-19, mockup approvato): card a sé sotto quella di Simple mode, come la riga di Catalogs.
 * Con il Pro la freccia (apre il "Salva con nome"); senza, la pillola menta "Pro" con il lucchetto e il tocco apre
 * l'invito. L'esito ("Saved 298 entries.") sta sotto la card, in rosso solo se il salvataggio è fallito.
 */
@Composable
private fun ExportCsvRow(isPro: Boolean, message: ExportMessage?, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val colors = MaterialTheme.colorScheme
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface)
                .clickable(onClick = onClick)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                Icons.Outlined.TableView,
                contentDescription = null,
                tint = if (isPro) colors.primary else colors.onSurfaceVariant,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("Export to CSV", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Your collection as a spreadsheet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            if (isPro) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.onSurfaceVariant)
            } else {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.secondaryContainer)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.onSecondaryContainer)
                    Text("Pro", style = MaterialTheme.typography.labelLarge, color = colors.onSecondaryContainer)
                }
            }
        }
        message?.let {
            Text(
                text = it.text,
                style = MaterialTheme.typography.bodyMedium,
                color = if (it.isError) colors.error else colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            )
        }
    }
}

private val DebugProMode.label: String
    get() = when (this) {
        DebugProMode.PLAY -> "Play"
        DebugProMode.PRO -> "Pro"
        DebugProMode.FREE -> "Free"
    }
