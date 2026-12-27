package com.michele.eurocoins.ui.settings

import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.ui.text.style.TextAlign
import com.michele.eurocoins.ui.components.OpensOutside
import com.michele.eurocoins.ui.components.openWebPage
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material.icons.outlined.VisibilityOff
import com.michele.eurocoins.R
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.text.str
import com.michele.eurocoins.data.collectionCsvFileName
import com.michele.eurocoins.ui.components.CsvExportProPrompt
import com.michele.eurocoins.ui.components.LocalProAccess
import com.michele.eurocoins.data.pro.note
import androidx.compose.ui.semantics.Role
import java.time.LocalDate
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import com.michele.eurocoins.ui.components.OpensArrow
import com.michele.eurocoins.ui.components.ProPill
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.BuildConfig
import com.michele.eurocoins.data.pro.DebugProMode
import com.michele.eurocoins.data.pro.ProBilling
import com.michele.eurocoins.ui.backup.BackupSection
import com.michele.eurocoins.data.backup.BackupStatus
import com.michele.eurocoins.ui.backup.BackupUiState
import com.michele.eurocoins.ui.backup.BackupViewModel
import com.michele.eurocoins.ui.theme.PriceFieldDark
import com.michele.eurocoins.ui.theme.PriceFieldFocusLight
import com.michele.eurocoins.text.AppLanguage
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
    onLicensesClick: () -> Unit,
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
    val language by settingsViewModel.language.collectAsState()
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
                title = { Text(str(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = str(R.string.back)) }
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
            TourSpotBox(headerSpotFor(accountSpot)) { SectionHeader(str(R.string.section_account), first = true) }
            TourSpotBox(accountSpot) { BackupSection(backupViewModel) }

            Spacer(Modifier.height(12.dp))
            TourSpotBox(otherSpot) { ProSection(billing) }

            TourSpotBox(
                spot = headerSpotFor(collectionSpot),
                modifier = Modifier.onGloballyPositioned { collectionTop = it.positionInParent().y.roundToInt() },
            ) { SectionHeader(str(R.string.collection)) }
            SettingsGroup {
                // Il percorso guidato evidenzia SOLO questa riga: Cataloghi e CSV, nella stessa card, porterebbero fuori.
                TourSpotBox(collectionSpot) {
                    SwitchRow(
                        // "Simple mode" e non più "Quick add" (2026-12-19, mockup approvato): è una modalità vera, il
                        // pannello dei dettagli non si apre più. La chiave salvata resta `quick_add`.
                        title = str(R.string.simple_mode),
                        subtitle = str(R.string.simple_mode_text),
                        checked = quickAdd,
                        onCheckedChange = settingsViewModel::setQuickAdd,
                        icon = Icons.Outlined.CheckCircle,
                    )
                }
                TourSpotBox(otherSpot) {
                    Column {
                        RowDivider()
                        // Microstati, scheda iniziale e zecche tedesche stanno in una sottopagina: si toccano una volta sola.
                        ActionRow(
                            icon = Icons.Outlined.AutoStories,
                            title = str(R.string.catalogs),
                            subtitle = catalogsHiddenNote(
                                hideCommemorative = hideCommemorativeMicrostates,
                                hideRegular = hideRegularMicrostates,
                                // Senza Pro la funzione si vede sempre (bloccata): "nascosta" vale solo con il Pro.
                                germanMintsHidden = isPro && !showMints,
                            ) ?: CATALOGS_ROW_TEXT,
                            onClick = onCatalogsClick,
                        ) { OpensArrow() }
                        RowDivider()
                        // L'esito ("Saved 298 entries.") prende il posto del sottotitolo.
                        ActionRow(
                            icon = Icons.Outlined.TableView,
                            title = str(R.string.pro_csv_title),
                            subtitle = exportMessage?.text ?: str(R.string.csv_row_text),
                            subtitleIsError = exportMessage?.isError == true,
                            announceSubtitle = true,
                            onClick = {
                                when {
                                    !isPro -> csvProPrompt = true
                                    owned.total == 0 -> settingsViewModel.showExportMessage(
                                        ExportMessage(str(R.string.add_coins_first), isError = false),
                                    )
                                    else -> {
                                        settingsViewModel.showExportMessage(null)
                                        exportLauncher.launch(collectionCsvFileName(LocalDate.now()))
                                    }
                                }
                            },
                        ) { if (isPro) OpensArrow() else ProPill() }
                    }
                }
            }

            TourSpotBox(otherSpot) {
                Column {
                    SectionHeader(str(R.string.appearance))
                    SettingsGroup {
                        ChoiceRow(Icons.Outlined.DarkMode, str(R.string.theme)) {
                            // Ordine Auto, Light, Dark = ordine dell'enum; "Auto" segue il telefono.
                            SegmentedChoice(
                                options = ThemeMode.entries,
                                selected = themeMode,
                                label = { it.label },
                                onSelect = settingsViewModel::setThemeMode,
                            )
                        }
                        RowDivider()
                        ChoiceRow(Icons.Outlined.Language, str(R.string.language_title)) {
                            SegmentedChoice(
                                options = AppLanguage.entries,
                                selected = AppLanguage.fromCode(language) ?: AppLanguage.ENGLISH,
                                label = { it.label },
                                onSelect = settingsViewModel::setLanguage,
                            )
                        }
                        RowDivider()
                        SwitchRow(
                            title = str(R.string.rotate_coins),
                            subtitle = str(R.string.rotate_coins_text),
                            checked = rotateHomeCoins,
                            onCheckedChange = settingsViewModel::setRotateHomeCoins,
                            icon = Icons.Outlined.Autorenew,
                        )
                    }

                    SectionHeader(str(R.string.about))
                    SettingsGroup {
                        // Il link nell'app, oltre a quello nella scheda di Play, lo chiedono le regole di Google sui dati.
                        ActionRow(
                            icon = Icons.Outlined.PrivacyTip,
                            title = str(R.string.privacy_policy),
                            onClick = { context.openWebPage(PRIVACY_URL + str(R.string.privacy_anchor)) },
                        ) { OpensOutside() }
                        RowDivider()
                        ActionRow(icon = Icons.Outlined.Description, title = str(R.string.licenses), onClick = onLicensesClick) { OpensArrow() }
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

                    // In fondo e da sola, senza titolo: "Zona pericolosa" gridava, e la conferma protegge già. Niente freccia:
                    // è un'azione, non una pagina.
                    Spacer(Modifier.height(24.dp))
                    val hasCoins = owned.total > 0
                    SettingsGroup {
                        ActionRow(
                            icon = Icons.Outlined.Delete,
                            title = str(R.string.reset_collection),
                            // Solo il totale: il dettaglio per sezione sta nel dialog di conferma.
                            subtitle = if (hasCoins) plural(R.plurals.reset_count, owned.total) else str(R.string.collection_empty_now),
                            destructive = true,
                            enabled = hasCoins,
                            onClick = { confirmReset = true },
                        )
                    }
                }
            }
            Text(
                text = str(R.string.app_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            )
            Spacer(Modifier.height(24.dp))
            // Spazio sotto l'ultima riga: la scheda del passo copre il fondo e la sezione evidenziata deve poter salire.
            if (touring) Spacer(Modifier.height(TourCardClearance))
        }

        when (tourStep) {
            TOUR_ACCOUNT -> SetupTourCard(
                step = TOUR_ACCOUNT,
                text = TOUR_ACCOUNT_TEXT,
                hint = null,
                leftLabel = str(R.string.skip),
                onLeft = onBack,
                rightLabel = str(R.string.next),
                onRight = { tourStep = TOUR_COLLECTION },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
            TOUR_COLLECTION -> SetupTourCard(
                step = TOUR_COLLECTION,
                text = quickAddTourText(quickAdd),
                hint = TOUR_QUICK_ADD_HINT,
                leftLabel = str(R.string.back),
                onLeft = { tourStep = TOUR_ACCOUNT },
                rightLabel = str(R.string.done),
                onRight = onBack,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        }
    }

    if (csvProPrompt) {
        CsvExportProPrompt(onDismiss = { csvProPrompt = false }, onGoPro = LocalProAccess.current.onGoPro)
    }

    if (confirmReset) {
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            onDismissRequest = { confirmReset = false },
            title = { DialogTitle(str(R.string.reset_question)) },
            text = {
                // Stessa grammatica del dialog di ripristino: riquadro con cosa si toglie e il totale, poi la nota sul
                // backup. Rossa con icona solo se qualcosa andrebbe perso davvero, normale se il backup ce l'ha.
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(str(R.string.reset_text))
                    CountsBox(heading = str(R.string.reset_removes), rows = owned.rows(), total = coinsText(owned.total))
                    val note = resetBackupNote(backupState, owned.total)
                    if (resetBackupNoteIsWarning(backupState)) DialogWarning(note) else Text(note)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    settingsViewModel.resetCollection()
                }) { Text(str(R.string.reset), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(str(R.string.cancel)) } },
        )
    }

}

/**
 * Card di un catalogo (Commemorative o Regular Issues): interruttore dei microstati e scheda che si
 * apre per prima. Le due card sono identiche nella forma, cambiano solo le opzioni del selettore.
 */
@Composable
internal fun <T> CatalogCard(
    hideMicrostates: Boolean,
    onHideMicrostatesChange: (Boolean) -> Unit,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    SettingsGroup {
        SwitchRow(
            title = str(R.string.hide_microstates),
            subtitle = str(R.string.hide_microstates_text),
            checked = hideMicrostates,
            onCheckedChange = onHideMicrostatesChange,
            icon = Icons.Outlined.VisibilityOff,
        )
        RowDivider()
        ChoiceRow(Icons.Outlined.Tab, str(R.string.default_tab)) {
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
        SectionHeader(str(R.string.developer))
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.padding(start = 10.dp, top = 14.dp),
        ) {
            Text(
                str(R.string.debug_only),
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
            Text(str(R.string.pro_source), style = MaterialTheme.typography.titleMedium)
            Text(
                str(R.string.pro_source_text),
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
                Text(str(R.string.replay_tour), style = MaterialTheme.typography.titleMedium)
                Text(
                    str(R.string.replay_tour_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OpensArrow()
        }
    }
}

/**
 * Pro (acquisto una tantum che sblocca le funzioni in più; l'app non ha pubblicità): la card e, sotto, solo senza
 * Pro, il ripristino dell'acquisto. Il prezzo è quello di Play, nella valuta dell'utente.
 */
@Composable
private fun ProSection(billing: ProBilling) {
    val pro by billing.state.collectAsState()
    // L'esito di un ripristino/acquisto resta finché si è qui; uscendo dalla schermata sparisce.
    DisposableEffect(Unit) { onDispose { billing.clearMessage() } }

    // Colonna propria: `TourSpotBox` è un Box, senza la colonna il messaggio si sovrapporrebbe alla card.
    Column {
        ProCard(
            isPro = pro.isPro,
            price = pro.price,
            busy = pro.busy,
            onClick = LocalProAccess.current.onGoPro,
            onRestore = { billing.restore() },
        )
        pro.note?.let {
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
 * cerchio verdigris, come ogni "posseduto". Senza Pro, a destra una pillola piena col prezzo di Play e sotto un filetto
 * e "Restore Pro" centrato: dentro la card, non una scritta libera sul fondo.
 * Tutta la parte alta, prezzo compreso, è UN pulsante che apre il pannello del Pro (2026-12-26): da qui non si compra, o si
 * pagherebbe senza aver visto cosa include.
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
                .then(
                    if (isPro) Modifier
                    else Modifier.clickable(enabled = !busy, onClickLabel = str(R.string.see_included), role = Role.Button, onClick = onClick),
                )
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
                Text(if (isPro) "Euro Coins Pro" else str(R.string.go_pro), style = MaterialTheme.typography.titleMedium)
                Text(
                    if (isPro) str(R.string.pro_thanks) else str(R.string.pro_more),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isPro) {
                Icon(Icons.Filled.Check, contentDescription = str(R.string.active), tint = primary)
            } else {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(primary)
                        .padding(horizontal = 22.dp, vertical = 10.dp),
                ) {
                    Text(
                        price ?: str(R.string.pro_unlock),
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
                Text(str(R.string.restore_pro), maxLines = 1, softWrap = false)
            }
        }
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
    if (state.account == null) return str(R.string.reset_signed_out)
    val last = state.lastBackup ?: state.lastBackupLocal
    // Spazi non separabili dentro la data (U+00A0): a capo non deve restare "07:44" da solo. Senza parentesi e con
    // "from"/"on" davanti: la data tra parentesi, tenuta intera, saltava a capo lasciando una prima riga corta.
    val stamp = last?.replace(' ', ' ')
    return when {
        state.localStatus == BackupStatus.UpToDate ->
            stamp?.let { plural(R.plurals.reset_backup_ok_date, coins, it) } ?: plural(R.plurals.reset_backup_ok, coins)
        last != null -> str(R.string.reset_backup_old, stamp.orEmpty())
        else -> str(R.string.reset_no_backup)
    }
}

/**
 * La nota di [resetBackupNote] è un AVVISO (rosso con icona, come "Anything added since will be lost" del ripristino)
 * quando qualcosa non si potrà ripristinare (non collegato, modifiche non salvate, nessun backup) e una rassicurazione
 * (testo normale) quando il backup è aggiornato.
 */
internal fun resetBackupNoteIsWarning(state: BackupUiState): Boolean =
    state.account == null || state.localStatus != BackupStatus.UpToDate

private val DebugProMode.label: String
    get() = when (this) {
        DebugProMode.PLAY -> "Play"
        DebugProMode.PRO -> "Pro"
        DebugProMode.FREE -> str(R.string.debug_free)
    }

/** L'informativa pubblicata con GitHub Pages (`docs/privacy/`), in inglese e in italiano nella stessa pagina. */
private const val PRIVACY_URL = "https://mmorelli1656.github.io/euro-coins-app/privacy/"
