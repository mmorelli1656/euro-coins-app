package com.michele.eurocoins.ui.home

import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import com.michele.eurocoins.text.markedText
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.AppTopBar
import androidx.compose.runtime.Composable
import com.michele.eurocoins.ui.theme.VerdigrisDark
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import com.michele.eurocoins.photos.ThumbnailStyle
import com.michele.eurocoins.photos.inBackground
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.Progress
import com.michele.eurocoins.ui.components.CollectionProgressRing
import com.michele.eurocoins.ui.components.CoinTileShape
import com.michele.eurocoins.ui.components.coinShadow
import com.michele.eurocoins.ui.components.coinTileColor
import com.michele.eurocoins.ui.components.onCoinTileColor
import com.michele.eurocoins.ui.components.ProgressAnimation
import com.michele.eurocoins.ui.components.rememberProgressAnimation
import com.michele.eurocoins.ui.components.ShrinkingText
import com.michele.eurocoins.ui.settings.WelcomeSheet

/**
 * Schermata d'ingresso: due schede di pari peso che si dividono l'altezza,
 * entrambe navigabili — Commemorative verso il catalogo delle 2€
 * commemorative, Regular Issues verso le serie divisionali (1c-2€) per
 * paese (dataset `ec_national_sides` della pipeline, arrivato dopo le
 * commemorative: vedi STORIA.md § Scopo del progetto).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onCommemorativeClick: () -> Unit,
    onRegularIssuesClick: () -> Unit,
    onInsightsClick: () -> Unit,
    onStatisticsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    showWelcome: Boolean,
    /** La risposta già segnata nel benvenuto. */
    welcomeSimple: Boolean,
    onWelcomeDone: (simple: Boolean) -> Unit,
    onWelcomeRestore: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val showBackupReminder by viewModel.showBackupReminder.collectAsState()

    // Primo avvio: scheda di benvenuto (è una finestra a sé, la posizione nella composizione non conta).
    if (showWelcome) WelcomeSheet(initialSimple = welcomeSimple, onDone = onWelcomeDone, onRestore = onWelcomeRestore)

    // Animazione della barra: onda + conteggio da 0 solo al primo avvio del processo
    // (lastShownOwned del ViewModel ancora nullo); tornando da un'altra schermata o se il
    // valore cambia a schermata aperta, anima solo la differenza dal valore mostrato l'ultima
    // volta. "playIntro" congela la scelta "primo avvio o no" alla prima composizione: se nel
    // frattempo l'animazione segna il ViewModel, non deve cambiare a metà.
    val playIntro = remember { viewModel.lastShownOwned == null }
    val progressAnimation = rememberProgressAnimation(
        owned = state.progress.owned,
        ready = state.progress.total > 0,
        playIntro = playIntro,
        lastShown = viewModel.lastShownOwned,
        onShown = { viewModel.lastShownOwned = it },
    )
    // Stessa animazione, per la barra "collected" di Regular Issues: non più ferma a 0, ora
    // conta i tagli distinti posseduti (vedi HomeViewModel.regularIssueOwnedCount).
    val playRegularIntro = remember { viewModel.lastShownRegularOwned == null }
    val regularProgressAnimation = rememberProgressAnimation(
        owned = state.regularIssueOwnedCount,
        ready = state.regularIssueCoinsCount > 0,
        playIntro = playRegularIntro,
        lastShown = viewModel.lastShownRegularOwned,
        onShown = { viewModel.lastShownRegularOwned = it },
    )

    // Foto effettivamente mostrate per slot: quando le 4 sono arrivate, quel set diventa il ripiego per
    // le aperture in cui le foto del giorno non si caricano (vedi `ShowcaseCoin`). Nessuna dissolvenza né
    // attesa: le monete sono lì appena la foto è decodificata (dalla cache su disco, se c'è).
    val shown = remember(state.showcase) { mutableStateMapOf<Int, String>() }
    LaunchedEffect(shown.size) {
        if (shown.size == SHOWCASE_SIZE) viewModel.saveLastShowcase((0 until SHOWCASE_SIZE).map { shown.getValue(it) })
    }
    val regularShown = remember(state.regularIssueShowcase) { mutableStateMapOf<Int, String>() }
    LaunchedEffect(regularShown.size) {
        if (regularShown.size == SHOWCASE_SIZE) {
            viewModel.saveLastRegularIssueShowcase((0 until SHOWCASE_SIZE).map { regularShown.getValue(it) })
        }
    }

    // Precarica le foto dei set di domani (con la rotazione accesa): domani la Home è già pronta, anche senza rete se oggi
    // l'app è stata aperta online. Solo quando le 8 di oggi sono arrivate: alla prima apertura rallentavano proprio quelle.
    val context = LocalContext.current
    val todayReady = shown.size == SHOWCASE_SIZE && regularShown.size == SHOWCASE_SIZE
    LaunchedEffect(todayReady, state.nextShowcase, state.regularIssueNextShowcase) {
        if (!todayReady) return@LaunchedEffect
        val loader = SingletonImageLoader.get(context)
        val tomorrow = state.nextShowcase.mapNotNull { it.urlImmagineFonte }.map { showcaseRequest(context, it, ThumbnailStyle.HOME) } +
            state.regularIssueNextShowcase.filterNotNull().map { showcaseRequest(context, it, ThumbnailStyle.HOME_REGULAR) }
        tomorrow.forEach { loader.enqueue(it.newBuilder(context).inBackground(true).build()) }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.app_name),
                onBack = null,
                actions = {
                    // Icone in cerchi tonali (restyling A, 2026-12-19): libere sulla barra sembravano decorazioni.
                    // Tutti uguali, anche Statistics (2026-12-26): la menta vuol dire "scelto".
                    val tonal = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    )
                    FilledTonalIconButton(onClick = onInsightsClick, colors = tonal) {
                        Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = str(R.string.insights))
                    }
                    FilledTonalIconButton(onClick = onStatisticsClick, colors = tonal) {
                        Icon(Icons.Outlined.BarChart, contentDescription = str(R.string.pro_statistics))
                    }
                    FilledTonalIconButton(onClick = onSettingsClick, colors = tonal, modifier = Modifier.padding(end = 8.dp)) {
                        Icon(Icons.Filled.Settings, contentDescription = str(R.string.settings))
                    }
                },
            )
        },
    ) { padding ->
        // Altezza delle schede: si dividono lo spazio disponibile ma mai oltre CardMaxHeight (sugli
        // schermi alti l'avanzo resta libero in fondo) e mai sotto il proprio
        // contenuto (`heightIn(min)` cede al contenuto). Se le due schede non entrano (schermo basso)
        // la colonna scorre invece di comprimerle.
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(padding)) {
            val coinRoom = remember { CoinRoom() }
            HomeStack(
                available = maxHeight - HomePadding * 2,
                minBand = if (showBackupReminder) CompactBandHeight else BandHeight,
                coinRoom = coinRoom,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(HomePadding),
            ) {
                // Il backup sta in cima alle Impostazioni. Il promemoria resta finché il backup non riesce davvero o non lo si chiude.
                if (showBackupReminder) BackupReminder(onBackUp = onSettingsClick, onDismiss = viewModel::dismissBackupReminder)
                CommemorativeCard(
                    state = state,
                    progressAnimation = progressAnimation,
                    onClick = onCommemorativeClick,
                    onSlotLoaded = { slot, url -> shown[slot] = url },
                    compact = showBackupReminder,
                    coinRoom = coinRoom,
                    modifier = Modifier.fillMaxWidth(),
                )
                RegularIssuesCard(
                    state = state,
                    progressAnimation = regularProgressAnimation,
                    onClick = onRegularIssuesClick,
                    onSlotLoaded = { slot, url -> regularShown[slot] = url },
                    compact = showBackupReminder,
                    coinRoom = coinRoom,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * Le due schede (gli ultimi due figli) e, sopra, l'eventuale promemoria. Le schede si dividono ciò che resta di [available]
 * sotto il promemoria, misurato prima di loro: così la Home continua a stare in una schermata, dove lo spazio c'è.
 * Sono SEMPRE alte uguali: se il testo di una va a capo (caratteri grandi) si allunga anche l'altra, e l'avanzo diventa aria
 * attorno alle sue monete, che restano della misura di quelle dell'altra ([coinRoom]).
 */
@Composable
private fun HomeStack(available: Dp, minBand: Dp, coinRoom: CoinRoom, modifier: Modifier, content: @Composable () -> Unit) {
    Layout(modifier = modifier, content = content) { measurables, constraints ->
        val gap = CardGap.roundToPx()
        val loose = constraints.copy(minHeight = 0)
        val above = measurables.dropLast(2).map { it.measure(loose) }
        val left = available.roundToPx() - above.sumOf { it.height + gap }
        val cards = measurables.takeLast(2)
        val shared = ((left - gap) / 2).coerceIn(0, CardMaxHeight.roundToPx())
        val needed = cards.maxOf { it.minIntrinsicHeight(constraints.maxWidth) }
        val cardHeight = maxOf(shared, needed)
        coinRoom.height = (cardHeight - needed).toDp() + minBand
        val all = above + cards.map { it.measure(loose.copy(minHeight = cardHeight)) }
        // Mai meno dell'altezza dello schermo: un contenuto più basso di così Compose lo centrerebbe.
        val height = maxOf(constraints.minHeight, all.sumOf { it.height } + gap * (all.size - 1))
        layout(constraints.maxWidth, height) {
            var y = 0
            all.forEach {
                it.place(0, y)
                y += it.height + gap
            }
        }
    }
}

/** L'altezza della fascia nella scheda che ha i testi più alti: su quella si misurano le monete di TUTTE E DUE. */
private class CoinRoom {
    var height by mutableStateOf(BandHeight)
}

private val HomePadding = 16.dp
private val CardGap = 14.dp

/** Tetto all'altezza di una scheda sugli schermi alti. */
private val CardMaxHeight = 320.dp

/** Ingrandimento delle foto dentro il cerchio: taglia l'anello bianco dello sfondo del JPEG BCE. */
private const val PHOTO_ZOOM = 1.05f

/** Altezza fissa della fascia e aria sopra/sotto le monete; l'avanzo della scheda si distribuisce tra i testi. */
private val BandHeight = 153.dp
private val BandPadding = 20.dp

/** Come [BandHeight] e [BandPadding], ma il minimo quando sopra c'è il promemoria di backup. */
private val CompactBandHeight = 126.dp
private val CompactBandPadding = 15.dp

/**
 * Sovrapposizione tra monete vicine nella fascia. 30 dp dalla variante B2 (2026-12-20; era 14): le monete sono limitate
 * dalla larghezza (4 in fila), e con più sovrapposizione crescono fino al tetto dato dall'altezza della fascia
 * (~113 dp invece di ~104 su un telefono da 387 dp), riempiendo il verde che restava vuoto sopra e sotto.
 */
private val BandOverlap = 30.dp

/** Proporzioni dei diametri delle 4 monete: le centrali più grandi. */
private val BandRatios = listOf(0.85f, 1f, 1f, 0.85f)

/** Quanto salgono le due monete centrali della fascia. */
private val BandLift = 6.dp

/**
 * Sotto il promemoria di backup tutta la fila scende di tanto (2026-12-28): la fascia è più bassa e le due monete centrali
 * restavano a 9 dp dal bordo della scheda, che sembrava schiacciata. Così sono 15, e sotto resta più aria che sopra.
 */
private val CompactBandDrop = 6.dp

/**
 * Fascia di monete a bordo scheda, direttamente sul verde (restyling A del 2026-12-19: prima stava su un velo più
 * chiaro che tagliava la scheda in due). Prende tutta l'altezza che avanza
 * (la scheda ha altezza fissa, testi a parte): le monete crescono con la fascia, ma senza
 * uscire in larghezza. Ogni moneta è composta da [coin]. STESSA dimensione per Commemorative e
 * Regular Issues (scelta dell'utente, per pari peso tra le due schede): le foto EC di Regular
 * Issues sono 100×100 px contro le 270×270 di quelle BCE, quindi qui più sfocate — accettato,
 * vedi STORIA.md.
 */
@Composable
private fun CoinBand(compact: Boolean, room: CoinRoom, modifier: Modifier = Modifier, coin: @Composable (index: Int, size: Dp) -> Unit) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val fitWidth = (maxWidth - 12.dp + BandOverlap * (BandRatios.size - 1)) / BandRatios.sum()
        // Misura delle monete legata all'altezza FISSA della fascia (BandHeight), non a quella che ha ora: la fascia
        // prende l'avanzo della scheda e le monete non devono crescere con lei, solo stare al centro.
        // Solo sotto il promemoria di backup la fascia può essere più bassa, e lì si stringono anche loro.
        val base = minOf(BandHeight - BandPadding * 2, room.height - CompactBandPadding * 2, fitWidth)
        Row(
            modifier = Modifier.offset(y = if (compact) CompactBandDrop else 0.dp),
            horizontalArrangement = Arrangement.spacedBy(-BandOverlap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Le due centrali (le più grandi) salgono un po': la fila sembra disposta a mano, non allineata a righello.
            BandRatios.forEachIndexed { i, ratio ->
                Box(Modifier.offset(y = if (i == 1 || i == 2) -BandLift else 0.dp).coinShadow()) { coin(i, base * ratio) }
            }
        }
    }
}

/**
 * Riga unica di dati sotto il titolo: "584 coins · 24 countries · 2004–2025", numeri in grassetto e
 * etichette normali. Una riga sola: niente colonne da centrare e più altezza per la fascia di monete.
 */
@Composable
private fun StatsLine(color: Color, coins: String, countries: String, years: String) {
    Text(
        text = markedText(str(R.string.home_stats, coins, countries, years)),
        // 15 sp: a 16 sp la riga (~290 dp) supera la larghezza utile della scheda sui telefoni stretti.
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
        color = color,
        maxLines = 2,
    )
}

/**
 * Riga statistiche di Regular Issues: "N coins · M countries · P series", stesso stile di
 * [StatsLine] ma con etichette diverse sul terzo valore (lì è un intervallo di anni, che qui non
 * esiste in modo affidabile — vedi STORIA.md § dataset, `anni_citati` non è utilizzabile come
 * "anno di inizio"). "Coins" qui conta i disegni di taglio noti (`RegularIssueImage`), non le
 * monete della fascia: coerente con "584 coins" di Commemorative, che è il totale del catalogo.
 */
@Composable
private fun RegularIssuesStatsLine(color: Color, coins: String, countries: String, series: String) {
    Text(
        text = markedText(str(R.string.home_regular_stats, coins, countries, series)),
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
        color = color,
        maxLines = 2,
    )
}

/**
 * Vero solo a dati arrivati ([Progress.total] a zero = il database non ha ancora risposto): chi ha monete non deve vedere
 * passare la spiegazione all'apertura.
 */
internal val Progress.isEmptyCollection: Boolean get() = total > 0 && owned == 0

/**
 * Cosa sono le monete della scheda, al posto della riga di dati finché non se ne ha una (2026-12-28): a chi è nuovo
 * "Commemorative" ed "Emissioni ordinarie" non dicono niente. Ogni scheda decide per sé, e una riga ne sostituisce
 * un'altra dello stesso stile: alla prima moneta la pagina non si sposta.
 */
@Composable
private fun ExplanationLine(color: Color, text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp), color = color, maxLines = 2)
}

/**
 * Luce morbida dietro le monete (2026-12-25, scelta del proprietario su mockup): un'ellisse bianca tenue, larga il 62% e
 * alta il 58% della scheda, centrata sulla fascia e sfumata a zero. Stacca le monete dal verde, soprattutto quelle color
 * rame. Il raggio verticale non supera mai il centro della fascia: la luce non tocca né il bordo in alto né i testi
 * sotto, che restano sul verde pieno. Sta sotto monete e ombre; ferma, ricalcolata solo se cambiano le misure.
 */
private fun Modifier.coinGlow(alpha: Float, bandHeight: () -> Int): Modifier = drawWithCache {
    val centerY = bandHeight() / 2f
    val center = Offset(size.width / 2f, centerY)
    val radiusX = size.width * GlowWidth / 2f
    val radiusY = minOf(size.height * GlowHeight / 2f, centerY)
    if (radiusX <= 0f || radiusY <= 0f) return@drawWithCache onDrawBehind {}
    // Coda lunga (e non una retta fino a zero): senza un bordo netto dove la luce finisce.
    val brush = Brush.radialGradient(
        0f to Color.White.copy(alpha = alpha),
        0.35f to Color.White.copy(alpha = alpha * 0.72f),
        0.65f to Color.White.copy(alpha = alpha * 0.30f),
        0.85f to Color.White.copy(alpha = alpha * 0.08f),
        1f to Color.Transparent,
        center = center,
        radius = radiusX,
    )
    // Il gradiente radiale è tondo: l'ellisse si ottiene schiacciandolo in verticale.
    onDrawBehind {
        scale(scaleX = 1f, scaleY = radiusY / radiusX, pivot = center) { drawCircle(brush, radius = radiusX, center = center) }
    }
}

private const val GlowWidth = 0.62f
private const val GlowHeight = 0.58f
private const val GlowAlphaDark = 0.24f
private const val GlowAlphaLight = 0.30f

/** Struttura condivisa: fascia di monete (occupa lo spazio che avanza), titolo, statistiche, footer. */
@Composable
private fun CardContent(
    band: @Composable (Modifier) -> Unit,
    title: String,
    titleColor: Color,
    stats: @Composable () -> Unit,
    footer: @Composable () -> Unit,
    /** Sopra le schede c'è il promemoria di backup: fascia e testi si stringono, o la seconda scheda uscirebbe dallo schermo. */
    compact: Boolean,
    /** Opacità al centro della luce dietro le monete (vedi [coinGlow]). */
    glow: Float,
) {
    // Altezza almeno quella chiesta da [HomeStack]: prima si misurano i testi, poi la fascia prende l'avanzo, ma mai meno di [BandHeight]. Con un
    // `weight` in una colonna la fascia si schiacciava quando i testi erano alti (schermo stretto e caratteri grandi) e le
    // monete uscivano tagliate in alto: ora è la scheda ad allungarsi, e la Home scorre. Dal restyling A (2026-12-19) l'avanzo va alla FASCIA, con le monete centrate dentro e della stessa misura
    // di prima (vedi [CoinBand]): senza il velo chiaro, l'avanzo tra i testi lasciava ~80 dp vuoti sotto le monete,
    // che sembravano staccate dal resto. Non è la vecchia "fascia che prende tutto" con le monete che crescono.
    // Altezza della fascia, nota dopo la misura: serve solo al disegno della luce, quindi non ricompone.
    var bandHeight by remember { mutableIntStateOf(0) }
    Layout(modifier = Modifier.fillMaxWidth().coinGlow(glow) { bandHeight }, content = {
        Box(Modifier.onSizeChanged { bandHeight = it.height }) { band(Modifier.fillMaxSize()) }
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = if (compact) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                // Niente cerchio con la freccia accanto al titolo dalla variante B2 (2026-12-20, scelta del proprietario):
                // la colonna destra è dell'anello, e la scheda si tocca comunque per intero.
                // Fraunces (headlineMedium, 26 sp) dal 2026-12-23: in sans la scritta "Euro Coins" era l'unica in serif della
                // Home e il titolo cambiava font aprendo la scheda.
                // Una riga che si stringe (2026-12-28): con i caratteri a 2.0 andava a capo a metà parola, "Commemorativ-e".
                ShrinkingText(title, style = MaterialTheme.typography.headlineMedium.copy(color = titleColor))
                stats()
            }
            Box(
                modifier = Modifier.fillMaxWidth().heightIn(min = 34.dp),
                contentAlignment = Alignment.CenterStart,
            ) { footer() }
        }
    }, measurePolicy = remember(compact) { CardMeasurePolicy(if (compact) CompactBandHeight else BandHeight) })
}

/**
 * Fascia sopra e testi sotto, vedi [CardContent]. L'altezza minima è dichiarata a parte perché [HomeStack] la chiede prima di
 * misurare: la fascia non si può interrogare (`BoxWithConstraints` va in errore), e non serve, ha il suo minimo fisso.
 */
private class CardMeasurePolicy(private val minBand: Dp) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val (bandPart, textPart) = measurables
        val texts = textPart.measure(constraints.copy(minHeight = 0))
        val bandPx = maxOf(minBand.roundToPx(), constraints.minHeight - texts.height)
        val coins = bandPart.measure(Constraints.fixed(constraints.maxWidth, bandPx))
        return layout(constraints.maxWidth, bandPx + texts.height) {
            coins.place(0, 0)
            texts.place(0, bandPx)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        minBand.roundToPx() + measurables[1].minIntrinsicHeight(width)
}

@Composable
private fun CommemorativeCard(
    state: HomeUiState,
    progressAnimation: ProgressAnimation,
    onClick: () -> Unit,
    onSlotLoaded: (Int, String) -> Unit,
    compact: Boolean,
    coinRoom: CoinRoom,
    modifier: Modifier = Modifier,
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val onFill = onCoinTileColor(dark)
    Box(
        modifier = modifier
            .clip(CoinTileShape)
            .background(coinTileColor(dark))
            .clickable(onClick = onClick),
        propagateMinConstraints = true,
    ) {
        CardContent(
            band = { bandModifier ->
                CoinBand(compact, coinRoom, modifier = bandModifier) { i, size ->
                    // Catena per moneta: foto di oggi, poi quella dell'ultimo set mostrato, poi moneta disegnata.
                    ShowcaseCoin(
                        urls = listOfNotNull(state.showcase.getOrNull(i)?.urlImmagineFonte, state.lastShowcaseUrls.getOrNull(i)).distinct(),
                        dataReady = state.progress.total > 0,
                        size = size,
                        tint = onFill.copy(alpha = 0.10f),
                        onLoaded = { url -> onSlotLoaded(i, url) },
                        fallback = { RegularCoin(FallbackCoins[i % FallbackCoins.size], size) },
                    )
                }
            },
            title = str(R.string.commemorative),
            titleColor = onFill,
            stats = {
                if (state.progress.isEmptyCollection) {
                    ExplanationLine(onFill, str(R.string.commemorative_explained))
                } else {
                    val range = if (state.firstYear != null && state.lastYear != null) "${state.firstYear}–${state.lastYear}" else "—"
                    StatsLine(onFill, "${state.progress.total}", "${state.countries}", range)
                }
            },
            footer = {
                CollectionProgressRing(
                    progress = state.progress,
                    animation = progressAnimation,
                    color = VerdigrisDark, // tratto menta (restyling A, 2026-12-19)
                    trackColor = onFill.copy(alpha = 0.22f),
                    labelColor = onFill,
                )
            },
            compact = compact,
            glow = if (dark) GlowAlphaDark else GlowAlphaLight,
        )
    }
}

/** Tagli mostrati (disegnati, non foto) nella fascia di Regular Issues, in ordine crescente. */
private class DrawnCoin(val label: String, val outer: Color, val inner: Color?)

private val RegularCoins = listOf(
    DrawnCoin("1c", Color(0xFFC08A6B), null), // rame
    DrawnCoin("10c", Color(0xFFD3B56C), null), // oro nordico
    DrawnCoin("1€", Color(0xFFD3B56C), Color(0xFFD9DBD9)), // bimetallica: anello oro, centro argento
    DrawnCoin("2€", Color(0xFFD9DBD9), Color(0xFFD3B56C)), // bimetallica: anello argento, centro oro
)

/**
 * Moneta disegnata (segnaposto delle serie divisionali finché non ci sono foto): colori dei metalli
 * veri ma attenuati (alpha), con bordo rilevato e taglio in mezzo.
 */
@Composable
private fun RegularCoin(coin: DrawnCoin, size: Dp) {
    val ink = Color(0xFF3B4A42)
    Box(
        modifier = Modifier
            .size(size)
            .alpha(0.62f)
            .clip(CircleShape)
            .background(coin.outer)
            .border(size * 0.03f, ink.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        // Cerchio interno sottile: bordo rilevato delle monete monometalliche, centro delle bimetalliche.
        Box(
            modifier = Modifier
                .size(size * 0.66f)
                .clip(CircleShape)
                .background(coin.inner ?: coin.outer)
                .border(size * 0.02f, ink.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                coin.label,
                color = ink,
                fontWeight = FontWeight.Bold,
                fontSize = with(LocalDensity.current) { (size * 0.24f).toSp() },
            )
        }
    }
}

@Composable
private fun RegularIssuesCard(
    state: HomeUiState,
    progressAnimation: ProgressAnimation,
    onClick: () -> Unit,
    onSlotLoaded: (Int, String) -> Unit,
    compact: Boolean,
    coinRoom: CoinRoom,
    modifier: Modifier = Modifier,
) {
    val regularProgress = Progress(owned = state.regularIssueOwnedCount, total = state.regularIssueCoinsCount)
    // Stesso trattamento pieno di CommemorativeCard: le due schede attive hanno pari peso, non
    // più una attiva e una "coming soon" tratteggiata.
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val onFill = onCoinTileColor(dark)
    Box(
        modifier = modifier
            .clip(CoinTileShape)
            .background(coinTileColor(dark))
            .clickable(onClick = onClick),
        propagateMinConstraints = true,
    ) {
        CardContent(
            // Stessa fascia di Commemorative, stessa dimensione (vedi CoinBand): foto reali con
            // rotazione giornaliera (Impostazioni "Rotate home coins"), moneta disegnata come
            // ripiego se manca la foto. RegularIssueImageTrim ritaglia il margine (non uniforme
            // da file a file) attorno alla moneta prima del crop del contenitore — vedi quella
            // classe per il perché.
            band = { bandModifier ->
                CoinBand(compact, coinRoom, modifier = bandModifier) { i, size ->
                    // Stessa catena di ripiego di Commemorative: foto di oggi, poi quella dell'ultimo
                    // set mostrato per intero, poi moneta disegnata — vedi ShowcaseCoin.
                    ShowcaseCoin(
                        urls = listOfNotNull(state.regularIssueShowcase.getOrNull(i), state.regularIssueLastShowcaseUrls.getOrNull(i)).distinct(),
                        dataReady = state.regularIssueCoinsCount > 0,
                        size = size,
                        tint = onFill.copy(alpha = 0.10f),
                        onLoaded = { url -> onSlotLoaded(i, url) },
                        fallback = { RegularCoin(RegularCoins[i], size) },
                        style = ThumbnailStyle.HOME_REGULAR,
                    )
                }
            },
            title = str(R.string.regular_issues),
            titleColor = onFill,
            stats = {
                if (regularProgress.isEmptyCollection) {
                    ExplanationLine(onFill, str(R.string.regular_issues_explained))
                } else {
                    RegularIssuesStatsLine(onFill, "${state.regularIssueCoinsCount}", "${state.regularIssueCountries}", "${state.regularIssueSeriesCount}")
                }
            },
            footer = {
                CollectionProgressRing(
                    progress = regularProgress,
                    animation = progressAnimation,
                    color = VerdigrisDark, // tratto menta (restyling A, 2026-12-19)
                    trackColor = onFill.copy(alpha = 0.22f),
                    labelColor = onFill,
                )
            },
            compact = compact,
            glow = if (dark) GlowAlphaDark else GlowAlphaLight,
        )
    }
}

/** Monete disegnate per gli slot della fascia Commemorative senza foto: due 2€ bimetalliche alternate. */
private val FallbackCoins = listOf(
    DrawnCoin("2€", Color(0xFFD3B56C), Color(0xFFD9DBD9)),
    DrawnCoin("2€", Color(0xFFD9DBD9), Color(0xFFD3B56C)),
)

/**
 * Una moneta della fascia con catena di ripiego: prova gli [urls] in ordine (foto di oggi, poi quella
 * dell'ultimo set mostrato: sta già nella cache su disco di Coil; è anche l'unico usato finché il database non ha risposto, così le monete ci sono già al primo fotogramma); se falliscono tutti, o non ce ne
 * sono (meno di 4 monete con foto), mostra [fallback] invece di un buco. Finché i dati non
 * sono pronti ([dataReady] falso) o una foto sta arrivando, resta un tondo tenue in [tint]. La usa anche la vetrina delle
 * serie di un paese (`SeriesShowcase`).
 */
@Composable
internal fun ShowcaseCoin(
    urls: List<String>,
    dataReady: Boolean,
    size: Dp,
    tint: Color,
    onLoaded: (String) -> Unit,
    fallback: @Composable () -> Unit,
    style: ThumbnailStyle = ThumbnailStyle.HOME,
) {
    val context = LocalContext.current
    var attempt by remember(urls) { mutableIntStateOf(0) }
    val url = urls.getOrNull(attempt)
    // Il tondo tenue sta sotto solo per il caso in cui la foto tardi; niente animazioni di entrata.
    Box(modifier = Modifier.size(size).clip(CircleShape).background(tint)) {
        if (url == null && dataReady) {
            fallback()
        } else if (url != null) {
            AsyncImage(
                model = remember(url, style) { showcaseRequest(context, url, style) },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onSuccess = { onLoaded(url) },
                onError = { attempt++ },
                modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = PHOTO_ZOOM, scaleY = PHOTO_ZOOM),
            )
        }
    }
}
