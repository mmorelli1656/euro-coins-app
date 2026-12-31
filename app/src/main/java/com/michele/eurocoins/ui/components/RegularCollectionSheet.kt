package com.michele.eurocoins.ui.components

import androidx.compose.animation.core.tween
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.theme.Motion
import kotlinx.coroutines.flow.first
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import com.michele.eurocoins.data.hasUnsavedChanges
import com.michele.eurocoins.data.coins
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.data.NO_MINT
import com.michele.eurocoins.data.finishesExcludedBy
import com.michele.eurocoins.data.panelFinishes
import com.michele.eurocoins.data.canSaveCollection
import com.michele.eurocoins.data.mintLettersFor
import com.michele.eurocoins.data.MintFinish
import com.michele.eurocoins.data.missingFromDraft
import com.michele.eurocoins.data.coinNotes
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.RegularCollectionEntry
import com.michele.eurocoins.data.RegularCollectionItem
import com.michele.eurocoins.data.RegularIssueImage
import com.michele.eurocoins.data.RegularIssueSeries
import com.michele.eurocoins.data.YearOption
import com.michele.eurocoins.data.chipLabel
import com.michele.eurocoins.data.openingYear
import com.michele.eurocoins.data.regularYearOptions
import com.michele.eurocoins.data.seriesTitle
import com.michele.eurocoins.data.stableKey
import com.michele.eurocoins.data.varietyFor
import java.time.Year

/** Una casella della bozza: un anno (con varietà) in una finitura. Chiave delle mappe di spunte e prezzi. */
internal data class DraftKey(val year: Int, val variety: String, val mint: String, val quality: CoinQuality)

/**
 * Pannello per registrare una moneta circolante posseduta. **Stesso pannello delle commemorative**
 * ([CollectionSheet]: tre card Standard / BU / Proof con il prezzo a destra, riuso di
 * [FinishCard]) più UN selettore dell'anno in cima: nelle commemorative l'anno è nel dataset, qui
 * (una serie copre più anni con lo stesso disegno) lo sceglie l'utente. Prima c'era una lista di
 * righe anno + prezzo da digitare, con "Add year" e rimozione: troppo diversa dall'altro pannello,
 * lenta per chi vuole solo registrare una moneta, e l'anno scritto a mano permetteva anni
 * impossibili o doppi.
 *
 * - **L'anno si sceglie da una lista** ([regularYearOptions]: dal primo anno della serie fino
 *   all'ultimo o a oggi), mai scritto. Il 2002 greco ha due voci (normale ed EFS): sono due monete.
 * - **Nessun anno già scelto** ([openingYear], 2026-12-31): "Year" diventa "Choose the year" in verde e finiture e zecche si
 *   vedono ma sono spente, così il pannello non cambia altezza. Un anno messo da noi non si distingue da una scelta. Se
 *   qualcosa è già in collezione, o l'anno è stato scelto nella scheda della moneta, si apre su quello.
 * - **Nessuna finitura spuntata**, per lo stesso motivo. Più anni si spuntano uno per uno senza toccare niente due volte.
 * - **Bozza per anno + Save**: cambiare anno non perde le spunte e i prezzi inseriti, "Save" scrive
 *   tutti gli anni insieme, chiudere senza salvare non cambia nulla (come [CollectionSheet]; se si perde qualcosa lo chiede). Gli
 *   anni con almeno una finitura in bozza hanno un puntino verde sul chip ([YearStrip]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegularCollectionSheet(
    countryName: String,
    series: RegularIssueSeries,
    /** Posizione (1-based) della serie nella lista del paese: vedi `seriesTitle` in `RegularIssueText.kt`. */
    seriesNumber: Int,
    denomination: RegularIssueImage,
    savedItems: List<RegularCollectionItem>,
    /**
     * Cosa salvare e le zecche che il pannello può cambiare (`null` = tutte): come in [CollectionSheet], senza Pro
     * il pannello vede e cambia solo "No mint" e il salvataggio lascia intatte le voci con zecca. `notes`: la nota di ogni
     * anno; vuota senza Pro, cioè "restano come sono".
     */
    onSave: (List<RegularCollectionEntry>, Set<String>?, notes: Map<YearOption, String>) -> Unit,
    onDismiss: () -> Unit,
    /** Anno su cui aprire il pannello (es. quello scelto nella card COLLECTION del dettaglio); null = il primo in collezione, o nessuno. */
    initialYear: YearOption? = null,
) {
    val stateKey = "${series.stableKey}|${denomination.taglio}"
    // La finitura (di un anno e di una zecca) di cui è aperta la pagina delle monete, al posto delle card.
    var openCoins by remember(stateKey) { mutableStateOf<DraftKey?>(null) }
    // Dati scritti e non salvati: chiudendo senza "Save" si chiede conferma ([LeaveConfirmDialog]).
    var unsaved by remember(stateKey) { mutableStateOf(false) }
    var confirmLeave by remember(stateKey) { mutableStateOf(false) }
    val sheet = rememberAppSheet(onDismiss, mayHide = {
        val free = openCoins == null && !unsaved
        // Trascinato giù o toccato fuori: torna su e chiede.
        if (openCoins == null && unsaved) confirmLeave = true
        free
    })
    val currentItems = sheet.whileOpen(savedItems)
    val access = LocalProAccess.current
    // Le lettere di zecca del paese (oggi la Germania): senza, nessuna riga Mint e il pannello è quello di sempre.
    val showMints = LocalShowMints.current
    val letters = remember(series.paese, showMints) { if (showMints) mintLettersFor(series.paese) else emptyList() }
    // Il pannello cambia le zecche solo con il Pro E con la funzione accesa (vedi [LocalShowMints]).
    val canEditMints = access.isPro && showMints
    var showProPrompt by remember { mutableStateOf(false) }
    val editableMints: Set<String>? = if (canEditMints) null else setOf(NO_MINT)
    // Con Pro la bozza ha TUTTE le voci; senza, solo quelle senza zecca (le altre restano intatte al salvataggio).
    val items = if (canEditMints) currentItems else currentItems.filter { it.mint == NO_MINT }
    var confirmRemove by remember(stateKey) { mutableStateOf(false) }
    val currentYear = remember { Year.now().value }
    // Gli anni da offrire e da cui aprire contano anche le voci con zecca che questo pannello non può cambiare.
    val owned = remember(stateKey) { currentItems.map { YearOption(it.anno, it.variety) }.distinct() }
    val options = remember(stateKey) { regularYearOptions(series, denomination, owned, currentYear) }
    val initial = remember(stateKey) { openingYear(options, initialYear, owned) }
    var selected by remember(stateKey) { mutableStateOf(initial) }
    // Si apre sulla zecca che ha qualcosa nell'anno iniziale: "No mint" se c'è la voce semplice (o niente),
    // altrimenti la prima lettera. Senza Pro sempre "No mint" (le altre sono bloccate).
    var selectedMint by remember(stateKey) {
        val atInitial = items.filter { YearOption(it.anno, it.variety) == initial }
        mutableStateOf(
            if (!canEditMints || atInitial.isEmpty() || atInitial.any { it.mint == NO_MINT }) NO_MINT
            else atInitial.map { it.mint }.min(),
        )
    }
    // La riga di aiuto sotto i chip (solo con la varietà EFS scelta) apre la spiegazione di cosa significa.
    var showVarietyInfo by remember(stateKey) { mutableStateOf(false) }
    val checked = remember(stateKey) {
        mutableStateMapOf<DraftKey, Boolean>().apply {
            // Nessuna spunta preselezionata: non si distingue da una scelta dell'utente.
            items.forEach { this[DraftKey(it.anno, it.variety, it.mint, it.quality)] = true }
        }
    }
    // Le monete di ogni finitura di ogni annata (e varietà e zecca), ognuna con prezzo, data e nota suoi: come in [CollectionSheet].
    val coins = remember(stateKey) {
        mutableStateMapOf<DraftKey, List<CoinDraft>>().apply {
            items.forEach { this[DraftKey(it.anno, it.variety, it.mint, it.quality)] = it.toDrafts() }
        }
    }
    // Come in [CollectionSheet]: Pro sbloccato con il pannello aperto, le voci con zecca entrano nella bozza.
    LaunchedEffect(canEditMints) {
        if (canEditMints) {
            missingFromDraft(currentItems, checked.keys.toSet()) { DraftKey(it.anno, it.variety, it.mint, it.quality) }.forEach {
                val key = DraftKey(it.anno, it.variety, it.mint, it.quality)
                coins[key] = it.toDrafts()
                checked[key] = true
            }
        }
    }
    val savedNotes = sheet.whileOpen(LocalCollectionNotes.current.forItems(currentItems))
    val notes = remember(stateKey) { mutableStateMapOf<YearOption, String>().apply { putAll(savedNotes) } }
    var showExtrasPrompt by remember { mutableStateOf(false) }
    // Il salvataggio toglierebbe una nota (nessuna finitura rimasta in quell'anno) o i dati scritti di una finitura: si chiede conferma.
    var confirmLost by remember(stateKey) { mutableStateOf(false) }
    // Voci con zecca che questo pannello non vede (senza Pro): contano solo per i puntini.
    val hidden = if (canEditMints) emptyList() else currentItems.filter { it.mint != NO_MINT }
    val withData: Set<YearOption> = checked.filterValues { it }.keys.map { YearOption(it.year, it.variety) }.toSet() +
        hidden.map { YearOption(it.anno, it.variety) }
    // Puntino sul chip della zecca: finiture spuntate (o già registrate) dell'anno scelto.
    val mintsWithData: Set<String> = checked.filterValues { it }.keys
        .filter { YearOption(it.year, it.variety) == selected }.map { it.mint }.toSet() +
        hidden.filter { YearOption(it.anno, it.variety) == selected }.map { it.mint }

    if (showProPrompt) {
        MintRecordProPrompt(onDismiss = { showProPrompt = false }, onGoPro = access.onGoPro)
    }
    if (showExtrasPrompt) {
        CopiesAndNotesProPrompt(onDismiss = { showExtrasPrompt = false }, onGoPro = access.onGoPro)
    }

    fun save() {
        if (sheet.closing) return
        onSave(
            checked.filterValues { it }.keys.map { key ->
                val saved = (coins[key] ?: OneBlankCoin).toCoins()
                RegularCollectionEntry(
                    anno = key.year,
                    quality = key.quality,
                    priceCents = saved[0].priceCents,
                    variety = key.variety,
                    purchasedOn = saved[0].purchasedOn,
                    mint = key.mint,
                    coinNote = saved[0].note,
                    others = saved.drop(1),
                )
            },
            editableMints,
            if (access.isPro) notes.toMap() else emptyMap(),
        )
        sheet.close()
    }

    val lostYears = savedNotes.keys - withData
    val lostItems = items.filter { checked[DraftKey(it.anno, it.variety, it.mint, it.quality)] != true && it.hasCoinDetails }
    if (confirmLost) {
        RemoveConfirmDialog(
            message = if (lostYears.isNotEmpty()) {
                val lost = items.filter { YearOption(it.anno, it.variety) in lostYears || it in lostItems }
                regularRemovalMessage(
                    denomination = denomination.taglio,
                    where = "$countryName · ${seriesTitle(seriesNumber)}",
                    years = lost.map { YearOption(it.anno, it.variety) }.distinct(),
                    mints = lost.map { it.mint },
                    copies = lost.map { it.copies },
                    notes = lostYears.size + lost.coinNotes(),
                )
            } else {
                // L'anno può restare con un'altra finitura: qui si nominano le finiture, non gli anni interi.
                val years = lostItems.map { YearOption(it.anno, it.variety) }.distinct()
                commemorativeRemovalMessageFor(
                    title = denomination.taglio + (years.singleOrNull()?.let { " · ${it.chipLabel()}" } ?: ""),
                    finishes = lostItems.map { MintFinish(it.mint, it.quality) },
                    copies = lostItems.map { it.copies },
                    notes = lostItems.coinNotes(),
                )
            },
            onConfirm = { confirmLost = false; save() },
            onDismiss = { confirmLost = false },
        )
    }
    if (confirmRemove) {
        RemoveConfirmDialog(
            message = regularRemovalMessage(
                denomination = denomination.taglio,
                where = "$countryName · ${seriesTitle(seriesNumber)}",
                years = items.map { YearOption(it.anno, it.variety) }.distinct(),
                mints = items.map { it.mint },
                copies = items.map { it.copies },
                notes = savedNotes.keys.count { year -> hidden.none { YearOption(it.anno, it.variety) == year } } + items.coinNotes(),
            ),
            onConfirm = { confirmRemove = false; onSave(emptyList(), editableMints, emptyMap()); sheet.close() },
            onDismiss = { confirmRemove = false },
        )
    }

    if (showVarietyInfo) EfsInfoDialog(taglio = denomination.taglio, onDismiss = { showVarietyInfo = false })

    val nowUnsaved = hasUnsavedChanges(
        saved = items.associate { DraftKey(it.anno, it.variety, it.mint, it.quality) to it.coins() },
        draft = checked.filterValues { it }.keys.associateWith { (coins[it] ?: OneBlankCoin).toCoins() },
        savedNotes = savedNotes,
        // La nota di un anno senza finiture non si salverebbe: tolta l'ultima, conta già quella.
        notes = notes.filterKeys { it in withData },
        coinOf = { YearOption(it.year, it.variety) },
    )
    SideEffect { unsaved = nowUnsaved }
    if (confirmLeave) {
        LeaveConfirmDialog(onLeave = { confirmLeave = false; sheet.close() }, onStay = { confirmLeave = false })
    }

    CollectionBottomSheet(
        pageOpen = openCoins != null,
        onClosePage = { openCoins = null },
        onLeave = { if (unsaved) confirmLeave = true else sheet.close() },
        sheet = sheet,
        onDismiss = onDismiss,
    ) {
        val page = openCoins
        if (page != null) {
            val drafts = coins[page] ?: OneBlankCoin
            val title = listOf(page.quality.label, YearOption(page.year, page.variety).chipLabel(), page.mint)
                .filter { it != NO_MINT }.joinToString(" · ")
            if (access.isPro) {
                CoinsPage(title, drafts, onChange = { coins[page] = it }, onDone = { openCoins = null })
            } else {
                CoinsReadPage(title, drafts.toCoins(), onBack = { openCoins = null }, onLockedTap = { showExtrasPrompt = true })
            }
        } else {
            Text(
                text = str(R.string.my_collection),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = denomination.taglio,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(
                text = "$countryName · ${seriesTitle(seriesNumber)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )

            YearStrip(
                options = options,
                selected = selected,
                withData = withData,
                varietyDetail = { series.varietyFor(denomination.taglio, it.year)?.detail },
                onSelect = { selected = it },
            )

            // Solo con la varietà EFS scelta: la lettera da cercare su questo taglio, senza aprire niente. L'altezza
            // si anima, così passare da "2002" a "2002 EFS" non fa saltare le card sotto.
            Box(Modifier.fillMaxWidth().animateContentSize(tween(Motion.NORMAL, easing = Motion.Standard))) {
                if (selected?.variety?.isNotEmpty() == true) {
                    EfsHint(taglio = denomination.taglio, onClick = { showVarietyInfo = true })
                }
            }

            // La zecca (oggi la Germania) sta SOTTO l'anno e sempre visibile, spenta finché non c'è un anno: farla comparire
            // dopo un tocco cambierebbe l'altezza del pannello e nasconderebbe la funzione.
            if (letters.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                MintStrip(
                    paese = series.paese,
                    mints = letters,
                    selected = selectedMint,
                    withData = mintsWithData,
                    locked = !access.isPro,
                    enabled = selected != null,
                    onSelect = { selectedMint = it },
                    onLockedTap = { showProPrompt = true },
                )
            }

            Spacer(Modifier.height(8.dp))
            // Le card e la nota scorrono se con la tastiera aperta (o caratteri grandi) non ci stanno; i pulsanti restano fermi.
            Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val year = selected
                    // Senza un anno le card si vedono ma sono spente: nella bozza non entra niente.
                    if (year == null) {
                        CoinQuality.FINISHES.forEach { FinishCard(quality = it, checked = false, coins = OneBlankCoin, enabled = false) }
                    } else {
                        // "No finish" (il tocco della Simple mode) compare solo se il taglio l'ha già salvata in quest'annata e zecca.
                        val hasNoFinish = items.any {
                            it.anno == year.year && it.variety == year.variety && it.mint == selectedMint &&
                                it.quality == CoinQuality.NO_FINISH
                        }
                        panelFinishes(hasNoFinish).forEach { quality ->
                            val key = DraftKey(year.year, year.variety, selectedMint, quality)
                            FinishCard(
                                quality = quality,
                                checked = checked[key] == true,
                                coins = coins[key] ?: OneBlankCoin,
                                onCheckedChange = {
                                    // Come nel pannello delle commemorative: il numero di "No finish" passa alla finitura vera.
                                    if (it && quality != CoinQuality.NO_FINISH) {
                                        val noFinish = key.copy(quality = CoinQuality.NO_FINISH)
                                        coins[key] = coinsWhenTicked(coins[key] ?: OneBlankCoin, checked[noFinish] == true, coins[noFinish]?.size ?: 1)
                                    }
                                    checked[key] = it
                                    // Una finitura vera sostituisce "No finish", e viceversa.
                                    if (it) {
                                        finishesExcludedBy(quality).forEach { other ->
                                            checked[key.copy(quality = other)] = false
                                        }
                                    }
                                },
                                onCoinsChange = { coins[key] = it },
                                onOpenCoins = { openCoins = key },
                                onCopiesLockedTap = { showExtrasPrompt = true },
                            )
                        }
                    }
                }
                NoteSection(
                    note = selected?.let { notes[it] }.orEmpty(),
                    onNoteChange = { text -> selected?.let { notes[it] = text } },
                    enabled = selected in withData,
                    hasSavedExtras = savedNotes.isNotEmpty() || currentItems.any { it.copies > 1 || it.coinNote.isNotEmpty() },
                    onLockedTap = { showExtrasPrompt = true },
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Solo se il taglio ha già qualcosa di salvato (nella finestra di questa serie): vedi RemoveFromCollection.kt.
                if (items.isNotEmpty()) {
                    RemoveButton(onClick = { confirmRemove = true })
                    Spacer(Modifier.weight(1f))
                }
                TextButton(onClick = { sheet.close() }) { Text(str(R.string.cancel)) }
                Button(
                    // Spento finché non c'è nulla da salvare: taglio non ancora in collezione e nessuna spunta in
                    // nessun anno. Con qualcosa di salvato resta acceso: tutto deselezionato + Save equivale a togliere.
                    // Con le sole voci di zecca nascoste si può comunque cambiare la nota.
                    enabled = canSaveCollection(hasSaved = items.isNotEmpty(), anyChecked = checked.any { it.value }) ||
                        (hidden.isNotEmpty() && notes.toMap() != savedNotes),
                    onClick = {
                        if (lostYears.isEmpty() && lostItems.isEmpty()) save() else confirmLost = true
                    },
                ) {
                    // Con i caratteri al massimo andava a capo ("Salv-a").
                    ShrinkingText(str(R.string.save), LocalTextStyle.current.copy(color = LocalContentColor.current))
                }
            }
        }
    }
}

/**
 * Scelta dell'anno: una STRISCIA di chip scorrevole di lato, direttamente nel pannello (prima una pillola
 * "Year" che apriva una finestra con una griglia a 5 colonne: una finestra sopra un pannello, un tocco in
 * più per cambiare anno e celle piccole; scelta dell'utente dopo quattro mockup). Stessi chip della card
 * COLLECTION del dettaglio (`FilterChip`: rettangoli con angoli morbidi, scelto in menta). Un puntino
 * verde davanti all'anno dice che ha già finiture spuntate (la bozza non salvata conta, come nella
 * griglia). La varietà EFS del 2002 greco è un chip a parte subito dopo il 2002 ("2002 EFS"): sono due
 * monete diverse. La striscia si centra sull'anno scelto e arriva fino ai bordi del pannello (i chip
 * escono di lato invece di fermarsi sul margine), così si capisce che scorre.
 */
@Composable
private fun YearStrip(
    options: List<YearOption>,
    /** `null` = ancora da scegliere: il titolo lo chiede e la striscia resta all'inizio. */
    selected: YearOption?,
    withData: Set<YearOption>,
    varietyDetail: (YearOption) -> String?,
    onSelect: (YearOption) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val density = LocalDensity.current
    // Centra l'anno scelto quando cambia (e alla prima apertura, appena il layout ha una larghezza).
    LaunchedEffect(selected) {
        if (selected == null) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.viewportEndOffset }.first { it > 0 }
        val info = listState.layoutInfo
        val viewport = info.viewportEndOffset - info.viewportStartOffset
        val itemWidth = info.visibleItemsInfo.firstOrNull { it.index == selectedIndex }?.size
            ?: with(density) { 72.dp.roundToPx() }
        listState.animateScrollToItem(selectedIndex, scrollOffset = -(viewport / 2 - itemWidth / 2))
    }
    Text(
        text = str(if (selected == null) R.string.choose_year else R.string.year),
        style = MaterialTheme.typography.bodyMedium,
        color = if (selected == null) colors.primary else colors.onSurfaceVariant,
    )
    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = StripEdge),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
            // Esce di StripEdge per lato: il pannello ha 16 dp di margine e i chip devono arrivare al bordo.
            .layout { measurable, constraints ->
                val edge = StripEdge.roundToPx()
                val width = constraints.maxWidth + 2 * edge
                val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                layout(constraints.maxWidth, placeable.height) { placeable.place(-edge, 0) }
            },
    ) {
        items(options, key = { "${it.year}|${it.variety}" }) { option ->
            val hasData = option in withData
            val isSelected = option == selected
            val description = varietyDetail(option)?.takeIf { option.variety.isNotEmpty() }
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(option) },
                label = { Text(option.chipLabel()) },
                leadingIcon = if (hasData) {
                    { Box(Modifier.size(8.dp).background(colors.primary, CircleShape)) }
                } else null,
                modifier = Modifier.semantics {
                    contentDescription = buildString {
                        append(option.label)
                        description?.let { append(", $it") }
                        if (hasData) append(", " + str(R.string.state_owned))
                        if (isSelected) append(", " + str(R.string.state_selected))
                    }
                },
            )
        }
    }
}

/** Margine laterale del pannello che la striscia dei chip attraversa. */
private val StripEdge = 16.dp
