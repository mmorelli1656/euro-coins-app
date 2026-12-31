package com.michele.eurocoins.ui.regular

import androidx.compose.foundation.layout.navigationBarsPadding
import com.michele.eurocoins.R
import com.michele.eurocoins.data.CoinTexts
import com.michele.eurocoins.data.QuickTap
import com.michele.eurocoins.data.RegularIssueSeries
import com.michele.eurocoins.data.coinNotes
import com.michele.eurocoins.data.inRegularCardOrder
import com.michele.eurocoins.data.quickTapForRegular
import com.michele.eurocoins.data.seriesTitle
import com.michele.eurocoins.text.Texts
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.ShrinkingText
import com.michele.eurocoins.ui.components.AppSheet
import com.michele.eurocoins.ui.components.AppTopBar
import com.michele.eurocoins.ui.components.InfoNote
import com.michele.eurocoins.ui.components.NoteLine
import com.michele.eurocoins.ui.components.NotStruckSign
import com.michele.eurocoins.ui.components.CollectionEntryRow
import com.michele.eurocoins.ui.components.LocalCollectionNotes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import com.michele.eurocoins.ui.components.PillSegmented
import com.michele.eurocoins.ui.components.EfsHint
import com.michele.eurocoins.ui.components.EfsInfoDialog
import com.michele.eurocoins.data.YearOption
import com.michele.eurocoins.data.chipLabel
import androidx.compose.material3.FilterChip
import androidx.compose.material3.AssistChip
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.pager.rememberPagerState
import com.michele.eurocoins.ui.components.RemoveConfirmDialog
import com.michele.eurocoins.ui.components.SimpleDetailsFooter
import com.michele.eurocoins.ui.components.regularRemovalMessage
import com.michele.eurocoins.ui.detail.PagePositionPill
import com.michele.eurocoins.ui.detail.StackedPager
import kotlinx.coroutines.flow.drop
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImagePainter
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import com.michele.eurocoins.photos.detailPhotoRequest
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.MintLetterTable
import com.michele.eurocoins.data.formatCompactMintage
import com.michele.eurocoins.data.mintLetterCity
import com.michele.eurocoins.data.mintLetterTable
import com.michele.eurocoins.ui.components.LocalMintLetters
import androidx.compose.foundation.pager.HorizontalPager
import com.michele.eurocoins.ui.components.rememberTabPagerState
import com.michele.eurocoins.ui.components.TabPagerState
import com.michele.eurocoins.ui.components.keepScrollInside
import com.michele.eurocoins.ui.components.protectFromSheetDrag
import com.michele.eurocoins.ui.components.LocalProAccess
import com.michele.eurocoins.ui.components.LocalShowMints
import com.michele.eurocoins.ui.components.MintLetterBadges
import com.michele.eurocoins.data.NO_MINT
import com.michele.eurocoins.data.isOnlyNoFinishRegular
import com.michele.eurocoins.ui.components.LocalQuickAdd
import com.michele.eurocoins.ui.detail.AddToCollectionButton
import com.michele.eurocoins.ui.detail.CollectionEntries
import com.michele.eurocoins.ui.detail.CollectionSlot
import com.michele.eurocoins.ui.detail.OwnedCollectionFrame
import com.michele.eurocoins.ui.detail.rememberHeroPhotoSize
import androidx.compose.foundation.layout.BoxWithConstraints
import com.michele.eurocoins.data.mintLettersFor
import com.michele.eurocoins.ui.components.MintLettersProPrompt
import com.michele.eurocoins.ui.components.ProLockedRow
import com.michele.eurocoins.data.MintLevel
import com.michele.eurocoins.data.RegularCollectionItem
import com.michele.eurocoins.data.anyPurchaseDate
import com.michele.eurocoins.data.RegularIssueImage
import com.michele.eurocoins.data.displayCoinDescription
import com.michele.eurocoins.data.designerCredit
import com.michele.eurocoins.data.creditUrl
import com.michele.eurocoins.data.displayImageLicense
import com.michele.eurocoins.data.displayMint
import com.michele.eurocoins.data.displaySourceName
import com.michele.eurocoins.data.mintageSourceUrl
import com.michele.eurocoins.data.numistaCardOf
import com.michele.eurocoins.data.YearMintLabel
import com.michele.eurocoins.data.YearMintPart
import com.michele.eurocoins.data.numistaUrl
import com.michele.eurocoins.data.yearMintLabels
import com.michele.eurocoins.data.yearMintParts
import com.michele.eurocoins.data.formatCardMintage
import com.michele.eurocoins.data.MintageLegend
import com.michele.eurocoins.data.mintageLegend
import com.michele.eurocoins.data.mintageYearRows
import com.michele.eurocoins.data.isSingleYear
import com.michele.eurocoins.data.MintageYearRow
import com.michele.eurocoins.data.summarizeMintages
import com.michele.eurocoins.ui.components.RegularCollectionSheet
import com.michele.eurocoins.ui.detail.DetailCard
import com.michele.eurocoins.ui.detail.DetailsSection
import com.michele.eurocoins.ui.detail.SourceCredits
import com.michele.eurocoins.ui.detail.SourceItem
import com.michele.eurocoins.ui.detail.NotesCard
import com.michele.eurocoins.ui.detail.NO_VALUE
import com.michele.eurocoins.ui.detail.pageIn
import com.michele.eurocoins.ui.detail.HeroPlaceholder
import com.michele.eurocoins.ui.detail.SectionLabel
import com.michele.eurocoins.ui.detail.ValueLabel
import com.michele.eurocoins.ui.detail.sansTitleMedium
import com.michele.eurocoins.ui.theme.InkLight
import java.time.Year
import java.text.NumberFormat

/**
 * Dettaglio di un taglio: stessa struttura del dettaglio Commemorative
 * (`CoinDetailScreen.kt`, building block `DetailCard`/`SectionLabel`/`FooterLine`/
 * `ValueLabel`/`DetailsSection` esportati da lì e riusati qui). **DETAILS (zecca fisica/incisore/
 * disegnatore) viene da Numista per (serie, taglio)** (`RegularIssueImage.zeccaFisicaRaw`/...):
 * "—" dove Numista non ha il campo (il disegnatore manca quasi sempre) o non ha il type
 * (Bulgaria). La descrizione del singolo taglio ("About this coin", `NotesCard` riusata da
 * Commemorative) sta dopo COLLECTION; compare solo se esiste. La descrizione della SERIE non è
 * qui: sta solo nella schermata del paese (`RegularIssueCountryScreen`), scelta dell'utente.
 *
 * **MINTAGES è diversa da Commemorative**: lì un anno = una tiratura per qualità; qui una serie
 * copre più anni, quindi ogni qualità può avere una tiratura DIVERSA per anno (vedi
 * `RegularIssueImage.tirature`, da Numista abbinate alla serie per anni — vuota solo dove Numista
 * non ha il type). La card compatta mostra la SOMMA per qualità (con didascalia "all years", o l'anno
 * stesso se ce n'è uno solo — mai una somma spacciata per la tiratura di un anno), e un pulsante
 * "View by year" (solo se c'è più di un anno) apre `RegularMintageHistorySheet`: una tabella,
 * un anno per riga in ordine crescente, tre colonne Standard/BU/Proof affiancate come nella card
 * compatta — non tre elenchi separati per qualità (scartato: con molti anni per Standard si
 * sarebbe dovuto scorrere oltre tutti quegli anni prima di arrivare a BU/Proof). Un bottom sheet
 * (non un pannello che si espande in pagina) perché è modale: l'unica superficie che scorre
 * mentre è aperto è lui stesso, senza l'ambiguità di due scroll attivi insieme (la pagina sotto e
 * un riquadro con altezza fissa dentro) — scelta dopo un giro di mockup con l'utente.
 *
 * "Zoom" è la card foto grande di
 * questa schermata stessa (come nel dettaglio Commemorative, che non ha un dialog di
 * ingrandimento separato — vedi STORIA.md § Dettaglio moneta, "Tocco sulla foto per ingrandirla:
 * non c'è nel dettaglio").
 */
/**
 * Dettaglio a pagine: scorrendo a sinistra e a destra si passa alla riga successiva/precedente della lista da cui
 * si è arrivati ([pages], nell'ordine di quella lista: gli 8 tagli di una serie, un taglio in tutti i paesi o
 * tutta la scheda All), senza aggiungere voci alla cronologia. Stesso pager, stessa animazione "mazzo" e stesso
 * contatore "4 / 12" del dettaglio commemorativo (`CoinDetailScreen`, `DetailPager.kt`); barra del titolo e
 * contatore seguono la pagina corrente. [viewModelFor] dà il ViewModel di una pagina (stessa chiave = stessa
 * istanza, per la pagina e per il titolo); [onPageShown] è chiamata quando si ferma una pagina diversa da quella
 * di partenza, per far scorrere la lista di origine su quella riga al ritorno.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegularDenominationDetailScreen(
    pages: List<RegularPageKey>,
    initialPage: RegularPageKey,
    viewModelFor: @Composable (RegularPageKey) -> RegularDenominationDetailViewModel,
    onPageShown: (RegularPageKey) -> Unit,
    onBack: () -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = pages.indexOf(initialPage).coerceAtLeast(0)) { pages.size }
    val currentState by viewModelFor(pages[pageIn(pages, pagerState.currentPage)]).uiState.collectAsState()
    val currentOnPageShown by rememberUpdatedState(onPageShown)
    LaunchedEffect(pagerState) {
        // drop(1): la prima emissione è la pagina di partenza, la lista è già lì.
        snapshotFlow { pagerState.settledPage }.drop(1).collect { currentOnPageShown(pages[pageIn(pages, it)]) }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = currentState.series?.let { str(R.string.country_series, currentState.countryName, currentState.seriesNumber) }
                    ?: currentState.countryName,
                onBack = onBack,
                actions = {
                    if (pages.size > 1) PagePositionPill("${pageIn(pages, pagerState.currentPage) + 1} / ${pages.size}")
                },
            )
        },
    ) { padding ->
        StackedPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
            key = { pages[it].id },
        ) { page ->
            RegularDenominationDetailPage(viewModelFor(pages[page]))
        }
    }
}

/** Una pagina del dettaglio: il taglio di [viewModel], con il proprio scorrimento verticale e i propri pannelli. */
@Composable
private fun RegularDenominationDetailPage(viewModel: RegularDenominationDetailViewModel) {
    val state by viewModel.uiState.collectAsState()
    var showSheet by remember { mutableStateOf(false) }
    // Anno scelto nella card COLLECTION quando si apre "Edit collection": il pannello si apre su quello.
    var sheetYear by remember { mutableStateOf<YearOption?>(null) }
    var showMintageHistory by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    var viewport by remember { mutableStateOf<Rect?>(null) }

    val series = state.series
    val image = state.image
    if (series == null || image == null) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }
    if (showSheet) {
        RegularCollectionSheet(
            countryName = state.countryName,
            series = series,
            seriesNumber = state.seriesNumber,
            denomination = image,
            savedItems = state.items,
            onSave = { entries, editableMints, notes ->
                viewModel.onSaveCollection(entries, editableMints, notes)
            },
            onDismiss = { showSheet = false },
            initialYear = sheetYear,
        )
    }
    val notes = LocalCollectionNotes.current.forItems(state.items)
    if (removing) {
        RemoveConfirmDialog(
            message = regularRemovalMessage(
                denomination = image.taglio,
                where = "${state.countryName} · ${seriesTitle(state.seriesNumber)}",
                years = state.items.map { YearOption(it.anno, it.variety) },
                mints = state.items.map { it.mint },
                copies = state.items.map { it.copies },
                notes = notes.size + state.items.coinNotes(),
            ),
            onConfirm = {
                viewModel.onRemoveAll()
                removing = false
            },
            onDismiss = { removing = false },
        )
    }
    if (showMintageHistory) {
        RegularMintageHistorySheet(
            countryName = state.countryName,
            paese = series.paese,
            seriesNumber = state.seriesNumber,
            denomination = image,
            onDismiss = { showMintageHistory = false },
        )
    }
    BoxWithConstraints {
        val photoSize = rememberHeroPhotoSize(image.taglio, maxWidth, maxHeight)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { viewport = it.boundsInWindow() }
                .verticalScroll(scrollState)
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DenominationHero(image, photoSize)
                RegularCollectionCard(
                    items = state.items,
                    onEdit = { year ->
                        sheetYear = year
                        showSheet = true
                    },
                    onQuickToggle = viewModel::onQuickToggle,
                    onSimpleRemove = {
                        if (quickTapForRegular(state.items, hasNote = notes.isNotEmpty()) == QuickTap.CONFIRM_REMOVE) removing = true
                        else viewModel.onQuickToggle()
                    },
                )
                RegularMintageCard(image = image, onViewByYear = { showMintageHistory = true })
                image.displayCoinDescription(series)?.let { NotesCard(it, scrollState, { viewport }) }
                DenominationCreditFooter(series, image)
            }
        }
    }
}

/** Hero card bianca: foto grande del taglio (o segnaposto) + etichetta sotto. Stessa forma di `CoinHero`. */
@Composable
private fun DenominationHero(image: RegularIssueImage, photoSize: Dp) {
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
            modifier = Modifier.size(photoSize),
            contentAlignment = Alignment.Center,
        ) {
            if (image.urlImmagineFonte == null) {
                HeroPlaceholder(str(R.string.image_not_published))
            } else {
                val context = LocalContext.current
                SubcomposeAsyncImage(
                    model = detailPhotoRequest(context, image.urlImmagineFonte, regular = true),
                    contentDescription = image.taglio,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    when (painter.state.collectAsState().value) {
                        is AsyncImagePainter.State.Success -> SubcomposeAsyncImageContent()
                        is AsyncImagePainter.State.Error -> HeroPlaceholder(str(R.string.image_not_loaded))
                        else -> Unit
                    }
                }
            }
        }
        Text(
            text = image.taglio,
            style = sansTitleMedium(),
            fontWeight = FontWeight.Bold,
            color = InkLight,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp, end = 4.dp),
        )
    }
}

/**
 * MINTAGES + DETAILS: stessa card unica di `MintageCard` in `CoinDetailScreen.kt`. DETAILS
 * (Mint/Engraver/Designer, `DetailsSection` riusata) legge i campi Numista del taglio, "—" se mancano.
 * MINTAGES invece è dinamica su `image.tirature` (vedi il commento in
 * cima al file per il perché somma+sheet invece di un numero solo): ogni colonna mostra la somma
 * della qualità con una didascalia piccola sotto ("all years" con più annate complete, "N of M years" se mancano anni, l'anno stesso con
 * una sola, nulla se la moneta esiste in un anno solo o se la qualità non ha alcun dato — coerente col trattino della card). "View by
 * year" compare solo se ci sono almeno due anni distinti in totale: con un solo anno la somma
 * coincide già col dato di quell'anno, un pulsante per aprire una tabella da una riga sola
 * sarebbe solo attrito.
 */
@Composable
private fun RegularMintageCard(image: RegularIssueImage, onViewByYear: () -> Unit) {
    val distinctYears = remember(image) { image.tirature.map { it.anno }.distinct().size }
    // Compatta ("14.2 B", "10.1 M", "19.0 k") solo se "View by year" esiste: lì i numeri sono esatti (vedi formatCardMintage).
    val compact = distinctYears > 1
    val singleYear = remember(image) { image.isSingleYear(Year.now().value) }
    DetailCard {
        SectionLabel(str(R.string.mintages))
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            CoinQuality.FINISHES.forEach { quality ->
                val summary = remember(image, quality) { summarizeMintages(image.tirature, quality, singleYear) }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    ValueLabel(
                        value = summary.total?.let { formatCardMintage(it, compact) } ?: NO_VALUE,
                        label = quality.label,
                        shrinkToFit = true,
                    )
                    summary.caption?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelSmall,
                            // Mai `outline`: è il colore dei filetti, come testo non si leggeva (contrasto 2:1).
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        // Nessuna tiratura in nessuna qualità (Bulgaria, che Numista non ha, e le serie senza dati): i tre trattini
        // da soli sembrano un errore, la nota dice che è un dato che manca.
        if (image.tirature.isEmpty()) {
            InfoNote(
                text = str(R.string.mintages_missing),
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                textAlign = TextAlign.Center,
            )
        }
        if (distinctYears > 1) {
            TextButton(
                onClick = onViewByYear,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp),
            ) {
                Text(str(R.string.view_by_year))
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 14.dp),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
        )
        SectionLabel(str(R.string.details))
        Spacer(Modifier.height(10.dp))
        val designer = image.designerCredit()
        DetailsSection(
            mint = image.displayMint() ?: NO_VALUE,
            designer = designer?.name ?: NO_VALUE,
            designerProbable = designer?.probable == true,
        )
    }
}

/**
 * Tabella di sola lettura delle tirature per anno: un anno per riga in ordine crescente, tre
 * colonne Standard/BU/Proof come nella card compatta ("—" dove quella qualità non ha un dato
 * quell'anno). Bottom sheet come `RegularCollectionSheet`, ma senza bozza/Save: qui non si scrive
 * nulla, solo si legge — vedi il commento in cima al file per il perché di uno sheet invece di un
 * pannello in pagina. Include gli anni con almeno un dato e quelli in cui una fonte ufficiale dice che
 * non fu coniata (moneta barrata, [NotStruckSign]): non serve un range esplicito di inizio/fine serie.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RegularMintageHistorySheet(
    countryName: String,
    paese: String,
    seriesNumber: Int,
    denomination: RegularIssueImage,
    onDismiss: () -> Unit,
) {
    val rows = remember(denomination) { mintageYearRows(denomination) }
    // etichetta "Mint · …" a ogni cambio di zecca; mappa vuota (nessuna etichetta) per i tagli a
    // zecca unica o senza dati — vedi yearMintLabels
    val mintLabels = remember(denomination) {
        yearMintLabels(denomination.zecchePerAnno, rows.filter { it.values.isNotEmpty() }.map { it.year })
    }
    // anni divisi tra zecche di paesi diversi (oggi Grecia 2002): il totale resta nella riga
    // dell'anno, le parti sotto — vedi yearMintParts
    val parts = remember(denomination) {
        denomination.zecchePerAnno.associate { it.anno to yearMintParts(it) }.filterValues { it.isNotEmpty() }
    }
    val entries = remember(rows, mintLabels, parts) {
        buildList {
            var previous: YearMintLabel? = null
            rows.forEach { row ->
                val year = row.year
                val label = mintLabels[year]
                if (label != null && label.sameAs != previous?.sameAs) add(YearTableEntry.Mint(year, label))
                // Un anno non coniato non ha zecca: il periodo continua dopo, senza ripetere l'etichetta.
                if (row.values.isNotEmpty()) previous = label
                add(YearTableEntry.Row(row))
                parts[year]?.forEach { add(YearTableEntry.Part(year, it)) }
            }
        }
    }
    val hasProbable = mintLabels.values.any { it.level == MintLevel.PROBABLE }
    val legend = remember(rows) { mintageLegend(rows) }
    val numberFormat = remember { NumberFormat.getIntegerInstance(Texts.locale) }

    // Zecche affiancate (Pro, oggi solo la Germania: variante C del mockup del 2026-10-11): una colonna per
    // lettera, una qualità alla volta. Dove il taglio non ha lettere `letterTable` è nulla e vale la tabella dei
    // totali di sempre; senza Pro la tabella dei totali resta e sopra c'è la riga che invita al Pro.
    val access = LocalProAccess.current
    val mintLetters = LocalMintLetters.current
    var showProPrompt by remember { mutableStateOf(false) }
    // "German mints" spento: nessuna tabella a zecche affiancate e nemmeno la riga che invita al Pro.
    val showMints = LocalShowMints.current
    // Una tabella per finitura, nell'ordine del selettore: scorrendo di lato si vedono due insieme. Lettere e anni sono gli stessi.
    val letterTables = remember(mintLetters, denomination, rows, showMints) {
        if (!showMints) return@remember emptyList()
        CoinQuality.FINISHES.mapNotNull { quality ->
            val totals = rows.mapNotNull { row -> row.values[quality]?.let { row.year to it } }.toMap()
            mintLetterTable(mintLetters, paese, denomination.taglio, rows.map { it.year }, quality, totals, denomination.nonConiate)
        }
    }
    if (showProPrompt) {
        MintLettersProPrompt(onDismiss = { showProPrompt = false }, onGoPro = access.onGoPro)
    }

    AppSheet(onDismiss = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Text(
                text = str(R.string.mintages_by_year),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = denomination.taglio,
                style = sansTitleMedium(),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(
                text = str(R.string.country_series, countryName, seriesNumber),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            // Dal titolo in giù il pannello non si trascina: la zona da cui si chiude trascinando e' solo la
            // maniglia con titolo e sottotitolo (prima partiva dalla riga "Year", dove il dito arrivava facilmente).
            Column(modifier = Modifier.protectFromSheetDrag()) {
                if (letterTables.isNotEmpty() && !access.isPro) {
                    ProLockedRow(
                        text = str(R.string.go_pro_mints, letterTables.first().letters.joinToString(", ")),
                        onClick = { showProPrompt = true },
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
                if (letterTables.isEmpty() || !access.isPro) {
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                        MintageHeaderCell(str(R.string.year), modifier = Modifier.weight(YEAR_COLUMN_WEIGHT), center = false)
                        CoinQuality.FINISHES.forEach { MintageHeaderCell(it.label, modifier = Modifier.weight(it.columnWeight()), center = true) }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    LazyColumn(modifier = Modifier.keepScrollInside().heightIn(max = 360.dp)) {
                        items(entries, key = { it.key }) { entry ->
                            when (entry) {
                                is YearTableEntry.Mint -> MintPeriodLabel(entry.label)
                                is YearTableEntry.Row -> {
                                    MintageValuesRow(
                                        label = entry.row.year.toString(),
                                        values = entry.row.values,
                                        notStruck = entry.row.notStruck,
                                        numberFormat = numberFormat,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                }
                                // parte di un anno diviso: più piccola e spenta, su fondo leggermente
                                // diverso, così si legge come dettaglio del totale della riga sopra
                                is YearTableEntry.Part -> {
                                    MintageValuesRow(
                                        label = entry.part.country,
                                        values = entry.part.values,
                                        numberFormat = numberFormat,
                                        small = true,
                                        modifier = Modifier
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                                            .padding(vertical = 5.dp),
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                }
                            }
                        }
                    }
                    legend?.let { MintageLegendLine(it) }
                    if (hasProbable) {
                        Text(
                            text = str(R.string.probable_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                } else {
                    MintLetterMatrix(tables = letterTables, paese = paese)
                }
            }
        }
    }
}

/**
 * Le zecche di un taglio affiancate (Pro): una riga per anno, una colonna per lettera (A D F G J), i valori di UNA
 * qualità scelta con il selettore in cima. Pensata per rispondere a "quale delle cinque è la più rara quest'anno?":
 * i numeri sono compatti e sempre a UNA cifra decimale ("119.4 M", "960.0 M", "85.0 k": coerenza e più spazio tra
 * le colonne, scelta del proprietario) perché si confrontano tra loro; il totale dell'anno è l'ultima colonna.
 * Nessuna evidenziazione della più bassa: provata in bronzo nel mockup e scartata (colore nuovo che nell'app non
 * esiste per i dati). Nessun segmento "Sets" (i pezzi venduti solo in set, bucket `altro`): proposto e scartato dal
 * proprietario il 2026-10-11, la tabella resta Standard / BU / Proof come il resto dell'app.
 *
 * Dal 2026-12-31 la finitura si cambia anche scorrendo di lato, con lo stesso [TabPagerState] delle schede. Lo scorrimento in
 * verticale è UNO, fuori dal pager: gli anni sono gli stessi nelle tre [tables] (una per finitura, nell'ordine di
 * `CoinQuality.FINISHES`), quindi l'anno in vista non cambia, nemmeno a metà gesto. Scartate tre liste da tenere allineate. Le righe
 * sono una ventina: non serve che siano pigre.
 */
@Composable
private fun MintLetterMatrix(
    tables: List<MintLetterTable>,
    paese: String,
) {
    val qualities = CoinQuality.FINISHES
    val tabs = rememberTabPagerState(count = tables.size, initialPage = 0)
    val table = tables[tabs.shown]
    PillSegmented(
        options = qualities,
        selected = qualities[tabs.shown],
        label = { it.label },
        onSelect = { tabs.select(qualities.indexOf(it)) },
        modifier = Modifier.padding(bottom = 10.dp),
        position = tabs.position,
    )
    // La griglia resta a font NORMALE (2026-11-02): ha colonne a larghezza fissa e con il font al 130% "2002" andava a capo ("200" / "2") e
    // i numeri si tagliavano ("367.9 N"). Il selettore sopra e la legenda sotto continuano a seguire il font.
    val gridDensity = LocalDensity.current.let { Density(it.density, fontScale = 1f) }
    CompositionLocalProvider(LocalDensity provides gridDensity) {
    MatrixLine(
        modifier = Modifier.padding(bottom = 2.dp),
        verticalPadding = 4.dp,
        year = { MintageHeaderCell(str(R.string.year), modifier = Modifier, center = false) },
        cells = table.letters.map { letter -> { MintageHeaderCell(letter, modifier = Modifier, center = true) } },
        total = { MintageHeaderCell(str(R.string.total), modifier = Modifier, center = true) },
    )
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    Box(modifier = Modifier.keepScrollInside().heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
        HorizontalPager(state = tabs.pager, verticalAlignment = Alignment.Top, pageSpacing = 16.dp) { page -> MintLetterRows(tables[page]) }
    }
    }
    // Legenda: la lettera è sulla moneta, la città no. Spazi che non vanno a capo: "J" non resta mai separata da "Amburgo".
    Text(
        text = table.letters.joinToString(" · ") { letter -> mintLetterCity(paese, letter)?.let { "$letter $it".replace(' ', '\u00A0') } ?: letter },
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp),
    )
    // Sotto Standard gli anni vuoti hanno il simbolo: la Bundesbank non ha nessun ordine di conio per quei tagli e
    // anni (la Germania aveva scorte; in quegli anni solo set da collezione).
    table.legend?.let { MintageLegendLine(it) }
}

/** Le righe di una finitura, una per anno. */
@Composable
private fun MintLetterRows(table: MintLetterTable) {
    Column {
        table.rows.forEach { row ->
            MatrixLine(
                verticalPadding = 8.dp,
                year = {
                    Text(
                        text = row.anno.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                cells = row.values.mapIndexed { i, value -> { MatrixNumber(value, FontWeight.Normal, table.letters[i] in row.notStruck) } },
                // Il totale dell'anno è l'ultima colonna, su un velo chiaro (mockup del 2026-10-11, variante C):
                // sotto l'anno "stonava" come elemento diverso dalla griglia. È la somma delle zecche che hanno
                // il dato (i "—" accanto dicono quali): per questo non serve dire "N di 5".
                total = { MatrixNumber(row.total, FontWeight.Medium, table.noneStruck(row)) },
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        }
    }
}

/** "⊘ Not struck · — No data" sotto la tabella: ogni parte solo se nella tabella c'è quel segno (sotto BU tedesco resta "— No data"). */
@Composable
private fun MintageLegendLine(legend: MintageLegend) {
    val style = MaterialTheme.typography.labelSmall
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier.padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (legend.notStruck) NotStruckSign(fontSize = style.fontSize, description = null)
        Text(
            text = listOfNotNull(
                str(R.string.not_struck).takeIf { legend.notStruck },
                "$NO_VALUE ${str(R.string.no_data)}".takeIf { legend.noData },
            ).joinToString(" · "),
            style = style,
            color = color,
        )
    }
}

// 11 sp e anno a 38 dp: a 12 sp "800.0 M" riempiva la colonna e toccava i filetti (visto sul telefono, 375 dp).
private val MATRIX_NUMBER_SIZE = 11.sp
private val MATRIX_YEAR_WIDTH = 38.dp
private val MATRIX_RULE_WIDTH = 0.5.dp

/** Righe della tabella "by year": una per anno, più l'etichetta di zecca dove cambia. */
private sealed interface YearTableEntry {
    val key: String

    class Mint(val year: Int, val label: YearMintLabel) : YearTableEntry {
        override val key get() = "m$year"
    }

    class Row(val row: MintageYearRow) : YearTableEntry {
        override val key get() = "y${row.year}"
    }

    class Part(val year: Int, val part: YearMintPart) : YearTableEntry {
        override val key get() = "p$year-${part.country}"
    }
}

/**
 * Riga della tabella "by year": etichetta (anno, o paese della zecca per le parti) a sinistra e
 * tre colonne Standard/BU/Proof. Le parti ([small]) hanno il testo più piccolo, spento e rientrato.
 */
@Composable
private fun MintageValuesRow(
    label: String,
    values: Map<CoinQuality, Long>,
    numberFormat: NumberFormat,
    modifier: Modifier = Modifier,
    small: Boolean = false,
    notStruck: Set<CoinQuality> = emptySet(),
) {
    val base = if (small) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium
    val color = if (small) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShrinkingText(
            text = label,
            style = base.copy(color = color, fontWeight = if (small) FontWeight.Normal else FontWeight.SemiBold),
            modifier = Modifier.weight(YEAR_COLUMN_WEIGHT).padding(start = if (small) 8.dp else 0.dp),
        )
        CoinQuality.FINISHES.forEach { quality ->
            if (quality in notStruck) {
                Box(Modifier.weight(quality.columnWeight()), contentAlignment = Alignment.Center) { NotStruckSign(fontSize = base.fontSize) }
                return@forEach
            }
            Text(
                text = values[quality]?.let(numberFormat::format) ?: NO_VALUE,
                style = base.copy(fontFeatureSettings = "tnum"),
                color = color,
                fontWeight = if (small) FontWeight.Normal else FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(quality.columnWeight()),
            )
        }
    }
}

/**
 * "Mint · Finland" sopra il primo anno di ogni periodo con la stessa zecca. Pillola (etichetta,
 * non azione) nel colore `primary` come le etichette di sezione; il probabile resta in corsivo
 * col "?" (mai uguale al certo), il non noto è spento con solo il bordo.
 */
@Composable
private fun MintPeriodLabel(label: YearMintLabel) {
    val colors = MaterialTheme.colorScheme
    val unknown = label.level == MintLevel.UNKNOWN
    val textColor = if (unknown) colors.onSurfaceVariant else colors.primary
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .padding(top = 10.dp, bottom = 2.dp)
            .clip(shape)
            .then(
                if (unknown) Modifier.border(1.dp, colors.outline.copy(alpha = 0.6f), shape)
                else Modifier.background(colors.primary.copy(alpha = 0.14f)),
            )
            .padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        Text(
            text = str(R.string.mint) + " · ",
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
        )
        Text(
            text = label.text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            fontStyle = if (label.level == MintLevel.PROBABLE) FontStyle.Italic else FontStyle.Normal,
            color = textColor,
        )
    }
}

@Composable
private fun MintageHeaderCell(text: String, modifier: Modifier = Modifier, center: Boolean) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
        modifier = modifier,
    )
}

/**
 * Card COLLECTION: stessa forma di `CollectionCard` in `CoinDetailScreen.kt` (righe per finitura con
 * data e prezzo), ma qui la stessa moneta può essere in più ANNI (e nella varietà EFS), a differenza
 * delle commemorative dove l'anno è fisso dal dataset. Con un solo anno (o varietà) è identica alla
 * card delle commemorative, con l'anno nell'etichetta di ogni riga ("Standard · 2008"). Con più anni
 * (scelta dell'utente dopo quattro mockup: la lista piatta di finitura × anno × varietà arrivava a 30
 * righe, ~1.700 dp, con 10 anni e 3 finiture) in cima ci sono gli ANNI come chip, nello stesso stile
 * del selettore dell'anno del pannello, e sotto le righe di sempre solo per l'anno scelto: l'altezza
 * non cresce con il numero di anni e date e prezzi restano visibili. Anni in ordine cronologico, si apre sull'ultimo aggiunto;
 * oltre i primi 8 gli anni stanno dietro "+N". "Modifica" apre il pannello su
 * quell'anno. Dal 2026-12-28 sta subito sotto la foto, come nelle commemorative.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RegularCollectionCard(
    items: List<RegularCollectionItem>,
    onEdit: (YearOption?) -> Unit,
    onQuickToggle: () -> Unit,
    onSimpleRemove: () -> Unit,
) = CollectionSlot {
    // Simple mode: come nel dettaglio delle commemorative (CollectionCard), il pannello non si apre mai.
    val simpleMode = LocalQuickAdd.current
    if (items.isEmpty()) {
        AddToCollectionButton(onClick = { if (simpleMode) onQuickToggle() else onEdit(null) })
        return@CollectionSlot
    }

    val notes = LocalCollectionNotes.current.forItems(items)
    if (simpleMode && notes.isEmpty() && items.isOnlyNoFinishRegular()) {
        OwnedCollectionFrame(simpleMode = true, onAction = onQuickToggle)
        return@CollectionSlot
    }
    // Altezza delle righe uguale per TUTTI gli anni (se una sola data esiste in qualunque anno): cambiando
    // anno la card non deve saltare.
    val anyDate = anyPurchaseDate(items.filter { it.copies == 1 }.map { it.purchasedOn })
    // Anni (e varietà) in collezione in ordine CRONOLOGICO, dal più vecchio: come la griglia degli anni del
    // pannello e il "also: …" accanto, e prevedibile (un selettore di anni non deve avere un ordine casuale).
    val years = remember(items) {
        items.map { YearOption(it.anno, it.variety) }.distinct()
            .sortedWith(compareBy<YearOption> { it.year }.thenBy { it.variety })
    }
    // L'anno scelto all'apertura è l'ULTIMO AGGIUNTO (`addedAt` più recente; a parità, l'anno più recente: un
    // salvataggio con più anni nuovi li marca tutti con lo stesso istante): salvando un anno, il dettaglio
    // mostra subito quello. Si ricalcola solo se cambia l'insieme degli anni, quindi modificare un anno già
    // presente non sposta la scelta.
    var selected by remember(years) {
        val latest = items.maxWith(compareBy<RegularCollectionItem> { it.addedAt }.thenBy { it.anno })
        mutableStateOf(YearOption(latest.anno, latest.variety))
    }
    // Se l'anno scelto sparisce (tolto dal pannello) si torna al più recente invece di mostrare niente.
    val current = selected.takeIf { it in years } ?: years.first()
    val showYears = years.size > 1
    // In Simple mode gli anni si leggono e si sfogliano; "Rimuovi" li toglie tutti, come la casella dell'elenco.
    OwnedCollectionFrame(simpleMode = simpleMode, onAction = { if (simpleMode) onSimpleRemove() else onEdit(current) }) {
        // La riga di aiuto dell'EFS compare solo con la varietà scelta (anche se è l'unico anno, senza chip): la stessa
        // riga e la stessa spiegazione del pannello di collezione.
        var showVarietyInfo by remember { mutableStateOf(false) }
        if (showVarietyInfo) EfsInfoDialog(taglio = items.first().taglio, onDismiss = { showVarietyInfo = false })
        if (showYears) {
            // Con tanti anni i primi [YearChipsCollapsed] e un chip "+N" per mostrarli tutti ("Less" per
            // richiuderli). Numero fisso e non calcolato dal layout: `FlowRowOverflow` legge `shownItemCount`
            // fuori dalla fase di disegno e fa crashare l'app. Un anno scelto oltre i primi è sempre visibile.
            // Stesso stile dei chip del selettore dell'anno e del pannello FILTER: rettangoli con angoli
            // morbidi, scelto in menta.
            var expanded by remember { mutableStateOf(false) }
            val collapsible = years.size > YearChipsCollapsed + 1
            val showAll = !collapsible || expanded || years.indexOf(current) >= YearChipsCollapsed
            val shown = if (showAll) years else years.take(YearChipsCollapsed)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                shown.forEach { year ->
                    FilterChip(
                        selected = year == current,
                        onClick = { selected = year },
                        label = { Text(year.chipLabel()) },
                    )
                }
                if (collapsible) {
                    AssistChip(
                        onClick = {
                            if (showAll) {
                                expanded = false
                                selected = years.first()
                            } else {
                                expanded = true
                            }
                        },
                        label = { Text(if (showAll) str(R.string.less) else "+${years.size - shown.size}") },
                    )
                }
            }
        }
        if (current.variety.isNotEmpty()) {
            EfsHint(
                taglio = items.first().taglio,
                onClick = { showVarietyInfo = true },
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        // Le cinque zecche dell'anno scelto (oggi la Germania): cerchi pieni dove la moneta è posseduta. Si vedono
        // con il Pro, o dove l'utente ha già registrato una lettera (un Pro scaduto non le nasconde).
        val paese = items.first().paese
        val mintLetters = remember(paese) { mintLettersFor(paese) }
        if (LocalShowMints.current && mintLetters.isNotEmpty() && (LocalProAccess.current.isPro || items.any { it.mint != NO_MINT })) {
            MintLetterBadges(
                paese = paese,
                letters = mintLetters,
                owned = items.filter { YearOption(it.anno, it.variety) == current && it.mint != NO_MINT }.map { it.mint }.toSet(),
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }
        CollectionEntries(items.filter { !showYears || YearOption(it.anno, it.variety) == current }.inRegularCardOrder()) { item ->
            CollectionEntryRow(
                // L'anno è già nel chip scelto: nell'etichetta solo con un anno solo, dove i chip non ci sono.
                label = buildString {
                    append(item.quality.label)
                    if (!showYears) append(" · ${YearOption(item.anno, item.variety).chipLabel()}")
                    if (item.mint != NO_MINT) append(" · ${item.mint}")
                },
                quality = item.quality,
                item = item,
                withDate = anyDate,
            )
        }
        // La nota dell'anno scelto: ogni anno è una moneta diversa.
        notes[current]?.let { NoteLine(it, modifier = Modifier.padding(top = 8.dp)) }
        if (simpleMode) SimpleDetailsFooter()
    }
}

/** Chip degli anni mostrati prima del "+N": circa due righe su un telefono da 375 dp. */
private const val YearChipsCollapsed = 8

/**
 * Crediti nel formato comune ([SourceCredits]). Testo del taglio e immagine possono avere fonti
 * diverse (vedi `RegularIssueImage.fonteDati`): se coincidono (testo BCE di ripiego + immagine
 * BCE) una voce sola, altrimenti due. "Data: Numista N#…" con il link al type compare ogni volta
 * che esiste un type: copre testo, tirature, zecca, incisore e disegnatore, ed è il minimo che
 * chiedono i Termini API (§4) — non va tolto. Dopo vengono le fonti ufficiali delle tirature corrette
 * o aggiunte ("Mintages: Gazzetta Ufficiale"), una voce per ente, nello stesso stile. Il testo introduttivo della serie (EC) non è in
 * questa schermata: è accreditato dove compare, in `RegularIssueCountryScreen`.
 */
@Composable
private fun DenominationCreditFooter(series: RegularIssueSeries, image: RegularIssueImage) {
    val imageSource = image.fonteDati.takeIf { it.isNotBlank() }
    val textSource = (CoinTexts.of(series, image.taglio)?.source ?: image.descrizioneFonte)?.takeIf { it == "ecb" }
    val sources = buildList {
        when {
            imageSource != null && textSource == imageSource ->
                add(SourceItem(str(R.string.source), displaySourceName(imageSource), image.creditUrl()))
            else -> {
                textSource?.let { add(SourceItem(str(R.string.credit_text_label), displaySourceName(it))) }
                imageSource?.let { add(SourceItem(str(R.string.credit_image_label), displaySourceName(it), image.creditUrl())) }
            }
        }
        image.numistaId?.let { add(SourceItem(str(R.string.data), "Numista N#$it", numistaUrl(it))) }
        image.fontiTirature.forEach { source ->
            val card = numistaCardOf(source)
            if (card != null) add(SourceItem(str(R.string.data), "Numista N#$card", numistaUrl(card)))
            else add(SourceItem(str(R.string.mintages), displaySourceName(source), mintageSourceUrl(source)))
        }
    }
    // Un taglio senza immagine non ha licenza da mostrare.
    val license = if (image.licenzaImmagine.isBlank()) null else listOfNotNull(
        str(R.string.license, image.displayImageLicense()),
        image.attribuzioneImmagineRaw?.let { str(R.string.credit, it) },
    ).joinToString(" · ")
    SourceCredits(sources = sources, licenseLine = license)
}

/**
 * Larghezza relativa delle colonne del pannello per anno: Standard più larga perché è l'unica che
 * arriva ai miliardi (4.000.000.000 della Germania 2002, 13 caratteri); BU e Proof per anno
 * restano sotto il milione. Con tre colonne uguali la cifra andava a capo a metà.
 */
private fun CoinQuality.columnWeight(): Float = when (this) {
    CoinQuality.STANDARD -> 1.5f
    CoinQuality.PROOF -> 0.9f
    else -> 0.95f
}

// Largo quanto basta per "Finlandia" nelle righe divise per zecca (Grecia 2002): a 0.6 si leggeva "Finlan…".
private const val YEAR_COLUMN_WEIGHT = 0.75f

/**
 * Una riga della tabella a zecche affiancate (anche l'intestazione): anno, una cella per lettera e il totale, con
 * un filetto verticale tra le colonne delle zecche e tra queste e il totale, che sta su un velo chiaro (la stessa
 * tinta delle righe "parte" della Grecia). Variante C del mockup del 2026-10-11, scelta dal proprietario perché la
 * separazione tra le colonne "era ancora poco netta". Tra anno e prima zecca non c'è filetto: l'anno è l'etichetta
 * della riga, non una colonna di dati.
 */
@Composable
private fun MatrixLine(
    verticalPadding: Dp,
    year: @Composable () -> Unit,
    cells: List<@Composable () -> Unit>,
    total: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rule = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    val tint = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
    Row(modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(
            modifier = Modifier.width(MATRIX_YEAR_WIDTH).fillMaxHeight().padding(vertical = verticalPadding),
            contentAlignment = Alignment.CenterStart,
        ) { year() }
        cells.forEachIndexed { index, cell ->
            if (index > 0) VerticalDivider(thickness = MATRIX_RULE_WIDTH, color = rule)
            Box(
                modifier = Modifier.weight(1f).fillMaxHeight().padding(vertical = verticalPadding),
                contentAlignment = Alignment.Center,
            ) { cell() }
        }
        VerticalDivider(thickness = MATRIX_RULE_WIDTH, color = rule)
        Box(
            modifier = Modifier.weight(1f).fillMaxHeight().background(tint).padding(vertical = verticalPadding),
            contentAlignment = Alignment.Center,
        ) { total() }
    }
}

@Composable
private fun MatrixNumber(value: Long?, weight: FontWeight, notStruck: Boolean) {
    if (notStruck) {
        NotStruckSign(fontSize = MATRIX_NUMBER_SIZE)
        return
    }
    Text(
        text = value?.let(::formatCompactMintage) ?: NO_VALUE,
        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum", fontSize = MATRIX_NUMBER_SIZE),
        fontWeight = weight,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
    )
}
