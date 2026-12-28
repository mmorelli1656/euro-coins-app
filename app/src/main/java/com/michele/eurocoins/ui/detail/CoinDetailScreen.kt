package com.michele.eurocoins.ui.detail

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import com.michele.eurocoins.data.MintFinish
import com.michele.eurocoins.data.QuickTap
import com.michele.eurocoins.data.coinNotes
import com.michele.eurocoins.data.inCardOrder
import com.michele.eurocoins.data.quickTapFor
import com.michele.eurocoins.ui.components.ExpandArrow
import com.michele.eurocoins.R
import com.michele.eurocoins.data.displayNotes
import com.michele.eurocoins.text.Texts
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.NoteLine
import com.michele.eurocoins.ui.components.CollectionEntryRow
import com.michele.eurocoins.ui.components.LocalCollectionNotes
import androidx.compose.foundation.background
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.clickable
import androidx.compose.ui.layout.layout
import com.michele.eurocoins.ui.components.RemoveConfirmDialog
import com.michele.eurocoins.ui.components.SimpleDetailsFooter
import com.michele.eurocoins.ui.components.commemorativeRemovalMessageFor
import kotlin.math.roundToInt
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.drop
import androidx.compose.material3.TopAppBar
import com.michele.eurocoins.ui.theme.appBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImagePainter
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import com.michele.eurocoins.photos.detailPhotoRequest
import com.michele.eurocoins.data.Coin
import com.michele.eurocoins.data.displayTema
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.anyPurchaseDate
import com.michele.eurocoins.ui.components.LocalProAccess
import com.michele.eurocoins.ui.components.LocalShowMints
import com.michele.eurocoins.ui.components.MintLetterBadges
import com.michele.eurocoins.data.NO_MINT
import com.michele.eurocoins.data.mintLettersFor
import com.michele.eurocoins.data.CollectionItem
import com.michele.eurocoins.data.isOnlyNoFinish
import com.michele.eurocoins.ui.components.LocalQuickAdd
import com.michele.eurocoins.ui.components.SimpleOwnedContent
import com.michele.eurocoins.data.displayCountry
import com.michele.eurocoins.data.designerCredit
import com.michele.eurocoins.data.displayImageLicense
import com.michele.eurocoins.data.displaySourceName
import com.michele.eurocoins.data.imageSource
import com.michele.eurocoins.data.numistaUrl
import com.michele.eurocoins.data.displayMint
import com.michele.eurocoins.data.stableKey
import com.michele.eurocoins.ui.components.CollectionSheet
import com.michele.eurocoins.ui.theme.BackgroundDark
import com.michele.eurocoins.ui.theme.InkLight
import com.michele.eurocoins.ui.theme.OwnedBadgeLight
import com.michele.eurocoins.ui.theme.VerdigrisDark
import java.text.NumberFormat
import kotlinx.coroutines.launch

/**
 * Dettaglio a pagine: scorrendo a sinistra e a destra si passa alla moneta successiva/precedente
 * della lista da cui si è arrivati ([coinIds], nell'ordine di quella lista), senza aggiungere voci
 * alla cronologia — un solo "indietro" riporta alla lista, qualunque moneta si stia guardando.
 * Barra del titolo e contatore "4 / 12" stanno fuori dal pager e seguono la pagina corrente.
 * `beyondViewportPageCount = 1` compone anche le pagine vicine: la foto della prossima è già
 * caricata quando entra, invece di comparire a metà scorrimento.
 *
 * [viewModelFor] dà il ViewModel di una moneta (stessa chiave = stessa istanza, sia per la pagina sia per
 * il titolo); [onPageShown] è chiamata quando una pagina diversa da quella di partenza si ferma.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoinDetailScreen(
    coinIds: List<Long>,
    initialCoinId: Long,
    viewModelFor: @Composable (Long) -> CoinDetailViewModel,
    onPageShown: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = coinIds.indexOf(initialCoinId).coerceAtLeast(0)) { coinIds.size }
    // `currentPage` ripristinata da Android può superare l'elenco (vedi [pageIn]): mai usarla da sola come indice.
    val currentCoin by viewModelFor(coinIds[pageIn(coinIds, pagerState.currentPage)]).coin.collectAsState()
    val currentOnPageShown by rememberUpdatedState(onPageShown)
    LaunchedEffect(pagerState) {
        // drop(1): la prima emissione è la pagina di partenza, la lista è già lì.
        snapshotFlow { pagerState.settledPage }.drop(1).collect { currentOnPageShown(coinIds[pageIn(coinIds, it)]) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = appBarColors(),
                title = { Text(currentCoin?.let { "${it.displayCountry()} · ${it.anno}" } ?: "") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = str(R.string.back))
                    }
                },
                actions = {
                    if (coinIds.size > 1) PagePositionPill("${pageIn(coinIds, pagerState.currentPage) + 1} / ${coinIds.size}")
                },
            )
        },
    ) { padding ->
        StackedPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().padding(padding),
            key = { coinIds[it] },
        ) { page ->
            CoinDetailPage(viewModelFor(coinIds[page]))
        }
    }
}

/** Una pagina del dettaglio: la moneta di [viewModel], con il proprio scorrimento verticale e il proprio pannello. */
@Composable
private fun CoinDetailPage(viewModel: CoinDetailViewModel) {
    val coin by viewModel.coin.collectAsState()
    val items by viewModel.items.collectAsState()
    var showSheet by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    var viewport by remember { mutableStateOf<Rect?>(null) }

    val currentCoin = coin
    if (currentCoin == null) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }
    if (showSheet) {
        CollectionSheet(
            coin = currentCoin,
            currentItems = items,
            onSave = { entries, editableMints, note ->
                viewModel.onSaveCollection(entries, editableMints, note)
                showSheet = false
            },
            onDismiss = { showSheet = false },
        )
    }
    val note = LocalCollectionNotes.current.forCoin(currentCoin.stableKey)
    if (removing) {
        RemoveConfirmDialog(
            message = commemorativeRemovalMessageFor(
                currentCoin.displayTema(),
                items.map { MintFinish(it.mint, it.quality) },
                copies = items.map { it.copies },
                notes = items.coinNotes() + if (note != null) 1 else 0,
            ),
            onConfirm = {
                viewModel.onRemoveAll()
                removing = false
            },
            onDismiss = { removing = false },
        )
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { viewport = it.boundsInWindow() }
            .verticalScroll(scrollState),
    ) {
        // Hero card bianca (foto + titolo), poi tre card con la stessa etichetta maiuscola
        // (MINTAGES, COLLECTION, ABOUT THIS COIN) e i crediti in una riga in fondo.
        // Margini di 16 dp, 12 dp tra le card.
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CoinHero(currentCoin, owned = items.isNotEmpty())
            MintageCard(currentCoin)
            CollectionCard(
                items = items,
                note = note,
                paese = currentCoin.paese,
                onEdit = { showSheet = true },
                onQuickToggle = viewModel::onQuickToggle,
                // Come la casella dell'elenco: una voce semplice si toglie subito, una con dettagli chiede conferma.
                onSimpleRemove = {
                    if (quickTapFor(items, hasNote = note != null) == QuickTap.CONFIRM_REMOVE) removing = true else viewModel.onQuickToggle()
                },
            )
            currentCoin.displayNotes()?.let { NotesCard(it, scrollState, viewport = { viewport }) }
            ImageCreditFooter(currentCoin)
        }
    }
}

/**
 * Hero card: foto della moneta grande e titolo sotto, nello stesso riquadro bianco puro (angoli
 * 24 dp). Lo sfondo delle foto BCE è bianco puro (255,255,255), quindi la moneta sembra
 * appoggiata sulla card. Bianco FISSO, non del tema: il bianco crema mostrerebbe il bordo della
 * foto; testi scuri fissi di conseguenza anche nel tema scuro. Il titolo è sempre intero: le
 * righe in più allungano la card, che non ha altezza fissa.
 */
@Composable
private fun CoinHero(coin: Coin, owned: Boolean) {
    val hasImage = !coin.immaginePlaceholder && coin.urlImmagineFonte != null
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            if (hasImage) {
                val context = LocalContext.current
                // DetailSharpen: nitidezza leggera alla risoluzione originale (la foto è ingrandita).
                val request = remember(coin.urlImmagineFonte) { detailPhotoRequest(context, coin.urlImmagineFonte, regular = false) }
                SubcomposeAsyncImage(
                    model = request,
                    contentDescription = coin.displayTema(),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    // Tondo con l'euro solo se la foto non c'è o non si carica ("non ancora pubblicata" e
                    // "non caricata ora" si distinguono dal testo, vedi scripts/validate_image_links.py
                    // nella pipeline dati). Mentre la foto arriva resta la sola card bianca.
                    when (painter.state.collectAsState().value) {
                        is AsyncImagePainter.State.Success -> SubcomposeAsyncImageContent()
                        is AsyncImagePainter.State.Error -> HeroPlaceholder(str(R.string.image_not_loaded))
                        else -> Unit
                    }
                }
            } else {
                HeroPlaceholder(str(R.string.image_not_published))
            }
            if (owned) HeroOwnedBadge(modifier = Modifier.align(Alignment.TopEnd))
        }
        // Titolo sempre per intero (anche su 3 righe): niente ellissi né espansione.
        Text(
            text = coin.displayTema(),
            style = sansTitleMedium(),
            fontWeight = FontWeight.Bold,
            color = InkLight,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp, end = 4.dp),
        )
    }
}

private val DetailCardShape = RoundedCornerShape(14.dp)

/**
 * Superficie delle card del dettaglio: colore del tema, bordo da 1 dp, angoli 16 dp.
 * Esportata (non più `private`): riusata da `RegularDenominationDetailScreen`, stesso linguaggio
 * visivo per il dettaglio dei tagli di Regular Issues.
 */
@Composable
fun DetailCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(DetailCardShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        content = content,
    )
}

/**
 * Titolo comune a tutte le card del dettaglio. Esportata, vedi [DetailCard]. Dal 2026-12-19 (restyling dei controlli)
 * in minuscolo con l'iniziale maiuscola, 15 sp in grassetto nel colore del testo: il maiuscoletto spaziato verde
 * ("MINTAGES") era la firma del Material 2.
 */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, fontFamily = FontFamily.Default),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    )
}

/**
 * Tipografia di questa schermata: solo sans. `titleMedium` del tema è serif (titoli delle altre
 * schermate), qui lo si sostituisce localmente senza toccare il tema.
 */
@Composable
fun sansTitleMedium(): TextStyle =
    MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Default)
/** Misure del testo delle note, scritte durante il layout (non sono stato osservabile). */
private class NotesMetrics {
    var natural = 0 // altezza naturale del testo con le righe attuali
    var closed = 0 // altezza da chiusa: le prime righe (dal layout a righe piene)
}

/**
 * Note storiche: 4 righe con ellissi; il pulsante "Show more ∨" / "Show less ∧" compare solo se
 * il testo è troncato.
 *
 * L'altezza del testo è animata a mano (non con `animateContentSize`): in chiusura il testo deve
 * restare a righe piene mentre il riquadro si accorcia, altrimenti le righe in più sparivano di
 * colpo e poi restava uno spazio vuoto che si restringeva (lo scatto). `showFull` tiene il
 * testo a righe piene per tutta l'animazione; a fine chiusura torna a 4 righe con ellissi
 * (stessa altezza, quindi senza salti). In espansione la pagina scorre in sincronia per
 * centrare la card.
 *
 * Esportata e con etichetta parametrica: `RegularDenominationDetailScreen` la riusa tale e quale
 * per la descrizione del singolo taglio ("About this coin") — stesso componente e stesso
 * comportamento, non una copia.
 *
 * [compact] (vetrina delle serie, dove il testo sta in secondo piano): 2 righe in grigio, niente pulsante ma la freccia accanto
 * al titolo, e si tocca tutta la card.
 */
@Composable
fun NotesCard(
    note: String,
    scrollState: ScrollState,
    viewport: () -> Rect?,
    label: String = str(R.string.about_this_coin),
    compact: Boolean = false,
) {
    val closedLines = if (compact) 2 else 4
    var expanded by rememberSaveable(note) { mutableStateOf(false) }
    var showFull by remember(note) { mutableStateOf(expanded) }
    var animating by remember(note) { mutableStateOf(false) }
    var truncated by remember(note) { mutableStateOf(false) }
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val metrics = remember(note) { NotesMetrics() }
    val height = remember(note) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val spec = tween<Float>(NotesExpandMillis, easing = FastOutSlowInEasing)

    // In espansione, a ogni fotogramma: porta il centro della card verso il centro della zona
    // visibile (se la card è più alta della zona, il bordo superiore resta a filo con la zona). Solo al tocco: legato allo
    // stato ripartiva anche tornando sulla pagina con la card già aperta, e la pagina scorreva da sola.
    suspend fun keepCentered() {
        val start = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            if ((now - start) / 1_000_000 > NotesExpandMillis + 100) break
            val card = coords?.takeIf { it.isAttached } ?: continue
            val visible = viewport() ?: continue
            val bounds = card.boundsInWindow()
            val delta = minOf(bounds.center.y - visible.center.y, bounds.top - visible.top)
            if (delta > 0f) scrollState.scrollBy(delta)
        }
    }

    fun toggle() {
        if (animating) return
        if (!expanded) scope.launch { keepCentered() }
        scope.launch {
            animating = true
            if (!expanded) {
                height.snapTo(metrics.natural.toFloat()) // altezza da chiusa, senza salti
                val rest = metrics.natural
                showFull = true
                expanded = true
                repeat(6) { if (metrics.natural <= rest) withFrameNanos { } } // attende la misura piena
                height.animateTo(metrics.natural.toFloat(), spec)
            } else {
                expanded = false
                height.snapTo(metrics.natural.toFloat())
                height.animateTo(metrics.closed.toFloat(), spec)
                showFull = false
            }
            animating = false
        }
    }

    val expandable = truncated || expanded
    val toggleLabel = str(if (expanded) R.string.show_less else R.string.show_more)
    DetailCard(
        modifier = Modifier
            .onGloballyPositioned { coords = it }
            .then(if (compact) Modifier.clip(DetailCardShape).clickable(enabled = expandable, onClickLabel = toggleLabel) { toggle() } else Modifier),
    ) {
        if (compact) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(label, Modifier.weight(1f))
                // Sempre al suo posto, anche invisibile: se il testo è troncato si sa solo dopo averlo misurato, e la card cambierebbe altezza.
                ExpandArrow(expanded, Modifier.alpha(if (expandable) 1f else 0f))
            }
        } else {
            SectionLabel(label)
        }
        Text(
            text = note,
            color = if (compact) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
            style = MaterialTheme.typography.bodyMedium.copy(
                textAlign = TextAlign.Justify,
                lineHeight = 20.sp,
                lineBreak = LineBreak.Paragraph,
                hyphens = Hyphens.Auto,
            ),
            maxLines = if (showFull) Int.MAX_VALUE else closedLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = {
                if (showFull) metrics.closed = it.getLineBottom(minOf(closedLines - 1, it.lineCount - 1)).toInt()
                else truncated = it.hasVisualOverflow
            },
            modifier = Modifier
                .padding(top = if (compact) 4.dp else 8.dp)
                .clipToBounds()
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    metrics.natural = placeable.height
                    val h = if (animating) minOf(placeable.height, height.value.roundToInt()) else placeable.height
                    layout(placeable.width, h) { placeable.place(0, 0) }
                },
        )
        if (expandable && !compact) {
            TextButton(
                onClick = { toggle() },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(toggleLabel)
                Spacer(Modifier.width(4.dp))
                ExpandArrow(expanded, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/**
 * Una sola card per le informazioni tecniche: MINTAGES sopra, un filetto leggero, DETAILS
 * (zecca fisica e incisore) sotto — non due card separate (risparmia bordo/padding e riusa lo
 * stesso posto in cui MINTAGES ha già un blocco opzionale, l'avviso sul contingente autorizzato).
 */
@Composable
private fun MintageCard(coin: Coin) {
    DetailCard {
        SectionLabel(str(R.string.mintages))
        Spacer(Modifier.height(10.dp))
        MintageSection(coin)
        // "View by mint" (Pro): solo per le monete di cui c'è il dato per lettera di zecca (oggi la Germania).
        CoinMintLettersEntry(coin)
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 14.dp),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
        )
        SectionLabel(str(R.string.details))
        Spacer(Modifier.height(10.dp))
        val designer = coin.designerCredit()
        DetailsSection(coin.displayMint() ?: NO_VALUE, designer?.name ?: NO_VALUE, designerProbable = designer?.probable == true)
    }
}

/**
 * Zecca fisica e designer — mai nascosti (stesso criterio di MINTAGES: "—" se il dato manca, non si
 * distingue da "il dato non esiste"). **Solo il designer** (2026-10-18, scelta del proprietario): l'incisore
 * non si mostra, nel dato è quasi sempre la stessa persona; prima c'erano due colonne Engraver/Designer e
 * poi una riga unica con `creditRoles()` (2026-10-16), entrambe tolte. **Non una griglia a 3 colonne pari**
 * (scartata dopo un mockup): la zecca era spesso un nome istituzionale lungo (es. "State Mint of Stuttgart
 * / State Mints of Baden-Württemberg" per la Lettonia) e si schiacciava in un terzo di card; ora è il nome
 * del paese della zecca ("Germany", vedi `displayMint`). Mint e Designer su una riga intera ciascuno,
 * centrati, nomi che vanno a capo.
 *
 * Presi come stringhe già pronte (non un `Coin`) ed esportata (non più `private`): riusata da
 * `RegularDenominationDetailScreen`. Più persone ("A; B") → etichetta "Designers".
 */
@Composable
fun DetailsSection(mint: String, designer: String, designerProbable: Boolean = false) {
    ValueLabel(
        value = mint,
        // "Mints" con più paesi ("Finland, Netherlands"): sono le zecche usate nel tempo, non
        // quelle di ogni singola moneta — nessun nome di paese contiene una virgola
        label = if (mint.contains(", ")) str(R.string.mints) else str(R.string.mint),
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(14.dp))
    DesignerValue(
        name = designer,
        probable = designerProbable && designer != NO_VALUE,
        label = if (designer.contains("; ")) str(R.string.designers) else str(R.string.designer),
        modifier = Modifier.fillMaxWidth(),
    )
}
/**
 * Valore in evidenza sopra, etichetta piccola sotto, entrambi centrati — usato da MINTAGES e
 * DETAILS. Esportata, vedi [DetailsSection].
 */
@Composable
fun ValueLabel(value: String, label: String, modifier: Modifier = Modifier, shrinkToFit: Boolean = false) {
    // `shrinkToFit`: per i numeri in colonne di larghezza fissa (MINTAGES delle Regular Issues: la
    // somma di Standard può arrivare a 12.475.760.000, 14 caratteri). Una riga sola, corpo ridotto
    // in proporzione oltre i 12 caratteri che stanno a corpo pieno in una colonna da un terzo:
    // andare a capo spezzava la cifra a metà ("12,475,760,0" / "00").
    val baseStyle = sansTitleMedium()
    // "≈ 7.87 B": il simbolo a sinistra spostava le CIFRE a destra dell'asse su cui sono centrate le
    // etichette sotto (Standard/BU/Proof). Si bilancia con lo stesso "≈ " in coda, trasparente: la
    // stringa resta simmetrica e le cifre cadono sull'asse. Il testo letto da TalkBack è l'originale.
    val display = if (value.startsWith("≈ ")) {
        buildAnnotatedString {
            append(value)
            withStyle(SpanStyle(color = Color.Transparent)) { append(" ≈") }
        }
    } else {
        AnnotatedString(value)
    }
    val style = if (shrinkToFit && display.length > ShrinkAfterChars) {
        baseStyle.copy(fontSize = baseStyle.fontSize * (ShrinkAfterChars.toFloat() / display.length))
    } else {
        baseStyle
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = display,
            style = style,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = if (shrinkToFit) 1 else 2,
            softWrap = !shrinkToFit,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = value },
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Il vuoto minimo tra due tirature affiancate. */
private val MINTAGE_GAP = 8.dp

/**
 * Tiratura in una griglia a 3 colonne Standard / BU / Proof (senza filetti): la cifra
 * in evidenza sopra, l'etichetta della finitura centrata sotto.
 *
 * Standard/BU/Proof vengono da Numista (`tiraturaNumista*`), fonte indipendente da quella BCE
 * (`Coin.tiratura`) e mai fusa con essa. Il numero BCE va sulla riga Standard solo se Numista
 * non ha NESSUN dato per quella moneta (né standard, né BU, né proof): se invece Numista
 * distingue BU/proof ma non ha una riga standard, di solito è perché la moneta non ne ha una
 * (tiratura interamente divisa tra BU e proof) — cadere comunque sul numero BCE mostrerebbe
 * quella somma come una terza tiratura inventata. Non
 * mostrata una quarta riga "Other" (tirature Numista con commento non classificabile, es.
 * lotti in rotoli o coincard): a volte è la maggioranza della tiratura reale, ma per ora si
 * preferisce mostrare solo valori certi — vedi NOTES.md della pipeline.
 */
@Composable
private fun MintageSection(coin: Coin) {
    val numberFormat = NumberFormat.getIntegerInstance(Texts.locale)
    // Il ripiego sul numero BCE ha senso solo se Numista non sa nulla di questa moneta (né
    // standard, né BU, né proof): se invece Numista distingue BU/proof ma non ha una riga
    // "standard" a parte, di solito è perché quella moneta non ne ha una — l'intera tiratura è
    // divisa tra BU e proof (es. San Marino 2013: BU 110 000 + proof 5 000, BCE 115 000 totale,
    // nessuna finitura standard). Cadere comunque sul numero BCE in quel caso mostrerebbe quella
    // somma come se fosse una terza tiratura distinta — trovato confrontando i due dati a mano.
    val standardFromBce = coin.tiraturaNumistaStandard == null &&
        coin.tiraturaNumistaBu == null &&
        coin.tiraturaNumistaProof == null &&
        coin.tiratura != null
    val standard = if (standardFromBce) coin.tiratura else coin.tiraturaNumistaStandard
    val rows = listOf(
        CoinQuality.STANDARD.label to (standard?.let(numberFormat::format) ?: NO_VALUE),
        CoinQuality.BU.label to (coin.tiraturaNumistaBu?.let(numberFormat::format) ?: NO_VALUE),
        CoinQuality.PROOF.label to (coin.tiraturaNumistaProof?.let(numberFormat::format) ?: NO_VALUE),
    )
    // Tre colonne di larghezza UGUALE (un terzo della card ciascuna), con cifra ed etichetta
    // centrate sull'asse della propria colonna: con colonne larghe quanto il contenuto
    // (SpaceEvenly) quella con la cifra più larga spostava il baricentro e il gruppo sembrava
    // decentrato. Le tre cifre hanno SEMPRE lo stesso corpo ("tnum": larghezza fissa): se la più larga non sta nel suo
    // terzo (schermo da 320 dp o caratteri grandi) si rimpiccioliscono tutte insieme, o "30.000.000" finiva sopra "715.000".
    val measurer = rememberTextMeasurer()
    val baseStyle = sansTitleMedium().copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold)
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val widest = with(LocalDensity.current) {
            rows.maxOf { (_, value) -> measurer.measure(value, baseStyle, softWrap = false, maxLines = 1).size.width }.toDp()
        }
        val scale = minOf(1f, (maxWidth / rows.size - MINTAGE_GAP) / widest)
        // Il conto si fa in dp: da Android 14 gli sp non crescono in proporzione, e ridotti in sp i numeri uscivano ancora tagliati.
        val valueStyle = baseStyle.copy(fontSize = with(LocalDensity.current) { (baseStyle.fontSize.toDp() * scale).toSp() })
        Row(modifier = Modifier.fillMaxWidth()) {
            rows.forEach { (label, value) ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(text = value, style = valueStyle, maxLines = 1, softWrap = false)
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    // Il "contingente autorizzato" è un pattern osservato sul numero BCE (vedi NOTES.md):
    // si applica solo quando la riga Standard mostra davvero quel numero, non quando Numista
    // ha un proprio valore indipendente per la finitura standard.
    if (standardFromBce && coin.paese in PAESI_TIRATURA_SOSPETTA) {
        Text(
            text = str(R.string.quota_note, coin.displayCountry()),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Default),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

const val NO_VALUE = "—"

/**
 * Crediti in piccolo in fondo, nel formato comune a tutti i dettagli ([SourceCredits]): testo e
 * immagine dalla stessa fonte (BCE) in una voce sola con il link all'immagine, due se la foto viene dal CFN, "Data: Numista
 * N#…" con il link al type (tirature, zecca, incisore: l'attribuzione con N# la chiedono i
 * Termini API e prima mancava qui), e sotto la licenza e il credito dell'immagine, se la moneta ha
 * una foto. Sempre visibili (attribuzione).
 */
@Composable
private fun ImageCreditFooter(coin: Coin) {
    val sources = buildList {
        val imageSource = coin.imageSource()
        if (imageSource == coin.fonteDati || coin.fonteDati == "emittente_nazionale") {
            // Vaticano 2026: l'"emittente nazionale" è lo stesso CFN della foto, una voce sola con il suo nome.
            add(SourceItem(str(R.string.source), displaySourceName(imageSource), coin.urlImmagineFonte))
        } else {
            add(SourceItem(str(R.string.credit_text_label), displaySourceName(coin.fonteDati)))
            add(SourceItem(str(R.string.credit_image_label), displaySourceName(imageSource), coin.urlImmagineFonte))
        }
        coin.numistaId?.let { add(SourceItem(str(R.string.data), "Numista N#$it", numistaUrl(it))) }
    }
    // Senza foto (segnaposto €) non c'è una licenza da dichiarare: prima diceva "Unknown, to be verified".
    val license = if (coin.urlImmagineFonte.isNullOrBlank()) null else listOfNotNull(
        str(R.string.license, coin.displayImageLicense()),
        coin.attribuzioneImmagineRaw?.let { str(R.string.credit, it) },
    ).joinToString(" · ")
    SourceCredits(sources = sources, licenseLine = license)
}

@Composable
fun FooterLine(text: String) {
    Text(
        text = text,
        // Come le fonti sopra (SourceCredits): 13 sp Medium per leggersi sul fondo grigio-verde.
        // Interruzione bilanciata (`LineBreak.Heading`): la licenza ("Copyright of the issuing mint (editorial
        // use)") andava a capo lasciando "use)" da solo; così le due righe hanno lunghezza simile.
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineBreak = LineBreak.Heading),
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
    )
}

/**
 * Card della collezione. Non posseduta: card neutra con messaggio centrato e "Add to
 * collection" pieno (l'unica azione piena della schermata). Posseduta: card bianca con bordo verde,
 * badge OWNED in alto a destra, una pillola menta per finitura posseduta (nome a sinistra,
 * prezzo a destra) e "Edit collection" compatto (36 dp visivi, 48 dp di tocco) a destra.
 * Lo stesso pannello dell'elenco si apre da entrambi i pulsanti.
 */
@Composable
private fun CollectionCard(items: List<CollectionItem>, note: String?, paese: String, onEdit: () -> Unit, onQuickToggle: () -> Unit, onSimpleRemove: () -> Unit) {
    // Simple mode: il pannello non si apre mai. "Add to collection" aggiunge "No finish", una moneta segnata solo così
    // dice "In your collection", una con dettagli li mostra in sola lettura (vedi più sotto).
    val simpleMode = LocalQuickAdd.current
    if (items.isEmpty()) {
        DetailCard {
            SectionLabel(str(R.string.collection))
            Text(
                text = str(R.string.not_in_collection),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            )
            Button(
                onClick = if (simpleMode) onQuickToggle else onEdit,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(48.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(str(R.string.add_to_collection))
            }
        }
        return
    }
    // Con una nota si mostra la card con i dettagli, che la fa leggere (e la voce non è più "semplice").
    if (simpleMode && note == null && items.isOnlyNoFinish()) {
        val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        OwnedCollectionFrame(dark) { SimpleOwnedContent(onRemove = onQuickToggle) }
        return
    }

    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    val anyDate = anyPurchaseDate(items.filter { it.copies == 1 }.map { it.purchasedOn })
    OwnedCollectionFrame(dark) {
        // Solo le finiture possedute: una pillola per riga, nome a sinistra e prezzo a destra
        // (trattino se assente o 0,00, per tenere la colonna allineata). Solo bordo verde, mai
        // fondo pieno (era MintLight): la card ha già il bordo verde "posseduta" e il badge
        // OWNED, un terzo blocco di colore pieno competeva con quei due segnali. Bordo pieno
        // (non più al 40% di opacità) e più spesso (2 dp, era 1): su fondo bianco un bordo
        // sottile e sbiadito si vedeva poco. Etichetta nel colore normale del testo, prezzo
        // resta viola: è l'unico dato numerico della riga e mantenerlo colorato lo fa leggere
        // a colpo d'occhio anche col fondo bianco.
        // Le cinque zecche (oggi la Germania): cerchi pieni dove la moneta è posseduta. Si vedono con il Pro, o dove
        // l'utente ha già registrato una lettera (un Pro scaduto non le nasconde); senza nessuna delle due niente.
        val mintLetters = remember(paese) { mintLettersFor(paese) }
        val ownedMints = items.map { it.mint }.filter { it != NO_MINT }.toSet()
        if (LocalShowMints.current && mintLetters.isNotEmpty() && (LocalProAccess.current.isPro || ownedMints.isNotEmpty())) {
            MintLetterBadges(
                paese = paese,
                letters = mintLetters,
                owned = ownedMints,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        Column(
            modifier = Modifier.padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Una riga per finitura e per zecca.
            items.inCardOrder().forEach { item ->
                CollectionEntryRow(
                    label = if (item.mint == NO_MINT) item.quality.label else "${item.quality.label} · ${item.mint}",
                    quality = item.quality,
                    item = item,
                    withDate = anyDate,
                )
            }
        }
        note?.let { NoteLine(it, modifier = Modifier.padding(top = 12.dp)) }
        if (simpleMode) {
            SimpleDetailsFooter(onRemove = onSimpleRemove)
        } else {
            TextButton(
                onClick = onEdit,
                modifier = Modifier.align(Alignment.End).padding(top = 4.dp),
            ) {
                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(str(R.string.edit_collection))
            }
        }
    }
}

/**
 * Cornice della card COLLECTION di una moneta posseduta: bordo verdigris da 2 dp (lo stato "posseduta", come il badge
 * OWNED e le spunte), etichetta e badge in alto. Condivisa tra la card con i dettagli e quella della Simple mode.
 */
@Composable
internal fun OwnedCollectionFrame(dark: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(2.dp, colors.primary, shape)
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(str(R.string.collection), modifier = Modifier.weight(1f))
            OwnedBadge(dark)
        }
        content()
    }
}

/** Pillola "✓ OWNED": verde scuro con testo bianco (tema chiaro), invertita nello scuro. Esportata, vedi [DetailCard]. */
@Composable
fun OwnedBadge(dark: Boolean) {
    val bg = if (dark) VerdigrisDark else OwnedBadgeLight
    val fg = if (dark) BackgroundDark else Color.White
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(start = 8.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Check, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(text = str(R.string.owned), style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Default), fontWeight = FontWeight.Medium, color = fg)
    }
}

/**
 * "✓ OWNED" sull'angolo in alto a destra della foto della Hero (dettaglio commemorativa e taglio Regular),
 * perché lo stato di possesso si veda senza scorrere fino alla card COLLECTION. Sta DENTRO la pagina, quindi
 * segue lo swipe del pager da solo (in barra servirebbe portare lì lo stato della pagina corrente).
 * La Hero è bianca fissa anche nel tema scuro: qui servono sempre i colori del tema chiaro
 * (`OwnedBadge(dark = false)`: verde scuro, testo bianco); quelli dello scuro (salvia chiaro) su bianco si
 * leggerebbero male. Gli angoli del quadrato della foto sono liberi (la moneta è un disco inscritto).
 */
@Composable
fun HeroOwnedBadge(modifier: Modifier = Modifier) {
    Box(modifier = modifier) { OwnedBadge(dark = false) }
}

private const val NotesExpandMillis = 495

/** Caratteri oltre i quali [ValueLabel] con `shrinkToFit` riduce il corpo per restare su una riga. */
private const val ShrinkAfterChars = 12
