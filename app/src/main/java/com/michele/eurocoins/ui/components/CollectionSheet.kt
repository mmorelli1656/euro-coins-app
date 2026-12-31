package com.michele.eurocoins.ui.components

import com.michele.eurocoins.data.totalCents
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.michele.eurocoins.data.hasUnsavedChanges
import com.michele.eurocoins.data.coins
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.NO_MINT
import com.michele.eurocoins.data.canSaveCollection
import com.michele.eurocoins.data.Coin
import com.michele.eurocoins.data.displayTema
import com.michele.eurocoins.data.coinNotes
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.CollectionItem
import com.michele.eurocoins.data.FinishEntry
import com.michele.eurocoins.data.MintFinish
import com.michele.eurocoins.data.missingFromDraft
import com.michele.eurocoins.data.finishesExcludedBy
import com.michele.eurocoins.data.panelFinishes
import com.michele.eurocoins.data.mintLettersFor
import com.michele.eurocoins.data.displayCountry
import com.michele.eurocoins.data.stableKey
import com.michele.eurocoins.text.localDecimals
import com.michele.eurocoins.text.Texts
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.theme.Motion
import com.michele.eurocoins.ui.theme.PriceFieldDark
import com.michele.eurocoins.ui.theme.PriceFieldFocusDark
import com.michele.eurocoins.ui.theme.PriceFieldFocusLight
import com.michele.eurocoins.ui.theme.PriceFieldLight

/** Sottotitolo di ogni finitura nel pannello (testo nostro, in inglese). */
private val CoinQuality.descriptor: String
    get() = when (this) {
        CoinQuality.STANDARD -> str(R.string.finish_standard)
        CoinQuality.BU -> str(R.string.finish_bu)
        CoinQuality.PROOF -> str(R.string.finish_proof)
        CoinQuality.NO_FINISH -> str(R.string.finish_none)
    }

private val CardHeight = 64.dp

// Altezza FISSA della pillola: senza, il segnaposto "0.00" (vuoto) faceva la pillola più alta
// del campo con una cifra, e appena si iniziava a scrivere si assottigliava.
private val PriceFieldHeight = 40.dp

/**
 * Pannello per registrare una moneta: una card per qualità (Standard / BU /
 * Proof) con spunta a sinistra e prezzo pagato (facoltativo) a destra.
 *
 * **Altezza stabile**: il campo prezzo è SEMPRE presente; senza spunta è
 * attenuato e non editabile, con la spunta si attiva. Prima compariva solo se
 * spuntata e il pannello cambiava altezza a ogni tocco.
 *
 * Lavora su una BOZZA locale e scrive solo con "Save": chiudere il pannello
 * senza salvare non cambia nulla, quindi un tocco sbagliato non cancella un
 * prezzo già inserito. Alla prima apertura (moneta non ancora posseduta) NESSUNA
 * finitura è spuntata, come nel pannello delle Regular Issues (2026-10-13: prima
 * "Standard" era già spuntata, e chi aveva solo un BU la registrava in più
 * senza accorgersene); "Save" resta spento finché non c'è una spunta.
 *
 * Usato sia dall'elenco (casella accanto a ogni moneta) sia dal dettaglio.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionSheet(
    coin: Coin,
    savedItems: List<CollectionItem>,
    /**
     * Cosa salvare: le finiture spuntate per (zecca, finitura) e le zecche che il pannello può cambiare (`null` =
     * tutte). Senza Pro il pannello vede e cambia solo "No mint": le voci con zecca non entrano nella bozza e il
     * salvataggio le lascia intatte (un Pro scaduto non fa perdere ciò che l'utente aveva registrato). `note`: la nota
     * della moneta, `null` = resta com'è (senza Pro).
     */
    onSave: (Map<MintFinish, FinishEntry>, Set<String>?, note: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    // La finitura di cui è aperta la pagina delle monete, al posto delle card.
    var openCoins by remember(coin.stableKey) { mutableStateOf<MintFinish?>(null) }
    // Dati scritti e non salvati: chiudendo senza "Save" si chiede conferma ([LeaveConfirmDialog]).
    var unsaved by remember(coin.stableKey) { mutableStateOf(false) }
    var confirmLeave by remember(coin.stableKey) { mutableStateOf(false) }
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
    val letters = remember(coin.paese, showMints) { if (showMints) mintLettersFor(coin.paese) else emptyList() }
    // Il pannello cambia le zecche solo con il Pro E con la funzione accesa: altrimenti vede solo "No mint" e il
    // salvataggio lascia intatte le voci con zecca.
    val canEditMints = access.isPro && showMints
    var showProPrompt by remember { mutableStateOf(false) }
    val editableMints: Set<String>? = if (canEditMints) null else setOf(NO_MINT)
    val items = if (canEditMints) currentItems else currentItems.filter { it.mint == NO_MINT }
    val checked = remember(coin.stableKey) {
        mutableStateMapOf<MintFinish, Boolean>().apply {
            items.forEach { this[MintFinish(it.mint, it.quality)] = true }
        }
    }
    // Nessuna spunta preselezionata (2026-10-13, come le Regular Issues): una spunta già messa non si distingue da
    // una scelta dell'utente, e chi compra una commemorativa solo in BU o Proof registrerebbe senza accorgersene
    // anche una Standard che non ha. Chi vuole solo "ce l'ho" usa la casella con Quick add.
    // Le monete di ogni finitura (e zecca), ognuna con prezzo, data e nota suoi, tutti facoltativi: una finitura aggiunta
    // dopo parte vuota, non eredita i dati di un'altra.
    val coins = remember(coin.stableKey) {
        mutableStateMapOf<MintFinish, List<CoinDraft>>().apply {
            items.forEach { this[MintFinish(it.mint, it.quality)] = it.toDrafts() }
        }
    }
    // Pro sbloccato con il pannello aperto: le voci con zecca entrano nella bozza, o "Save" le cancellerebbe.
    LaunchedEffect(canEditMints) {
        if (canEditMints) {
            missingFromDraft(currentItems, checked.keys.toSet()) { MintFinish(it.mint, it.quality) }.forEach {
                coins[MintFinish(it.mint, it.quality)] = it.toDrafts()
                checked[MintFinish(it.mint, it.quality)] = true
            }
        }
    }
    val savedNote = sheet.whileOpen(LocalCollectionNotes.current.forCoin(coin.stableKey).orEmpty())
    var note by remember(coin.stableKey) { mutableStateOf(savedNote) }
    var showExtrasPrompt by remember { mutableStateOf(false) }
    var confirmLost by remember(coin.stableKey) { mutableStateOf(false) }
    // Le voci con zecca che questo pannello non vede restano salvate, e con loro la nota.
    val hiddenRemain = !canEditMints && currentItems.any { it.mint != NO_MINT }
    var confirmRemove by remember(coin.stableKey) { mutableStateOf(false) }
    // Si apre sulla zecca che ha qualcosa: "No mint" se c'è la voce semplice (o niente), altrimenti la prima lettera.
    // Senza Pro sempre "No mint" (le altre sono bloccate).
    var selectedMint by remember(coin.stableKey) {
        mutableStateOf(
            if (!canEditMints || items.isEmpty() || items.any { it.mint == NO_MINT }) NO_MINT
            else items.map { it.mint }.min(),
        )
    }
    // Puntino sul chip: finiture spuntate in bozza, più (senza Pro) le zecche già registrate che la bozza non vede.
    val withData: Set<String> = checked.filterValues { it }.keys.map { it.mint }.toSet() +
        (if (canEditMints) emptySet() else currentItems.map { it.mint }.filter { it != NO_MINT }.toSet())

    if (showProPrompt) {
        MintRecordProPrompt(onDismiss = { showProPrompt = false }, onGoPro = access.onGoPro)
    }
    if (showExtrasPrompt) {
        CopiesAndNotesProPrompt(onDismiss = { showExtrasPrompt = false }, onGoPro = access.onGoPro)
    }
    if (confirmRemove) {
        RemoveConfirmDialog(
            message = commemorativeRemovalMessageFor(
                coin.displayTema(),
                items.map { MintFinish(it.mint, it.quality) },
                copies = items.map { it.copies },
                notes = items.coinNotes() + if (savedNote.isNotEmpty() && !hiddenRemain) 1 else 0,
            ),
            onConfirm = { confirmRemove = false; onSave(emptyMap(), editableMints, null); sheet.close() },
            onDismiss = { confirmRemove = false },
        )
    }

    fun save() {
        if (sheet.closing) return
        onSave(
            checked.filterValues { it }.keys.associateWith { key ->
                val saved = (coins[key] ?: OneBlankCoin).toCoins()
                FinishEntry(saved[0].priceCents, saved[0].purchasedOn, saved[0].note, saved.drop(1))
            },
            editableMints,
            if (access.isPro) note else null,
        )
        sheet.close()
    }

    // Finiture tolte che hanno un prezzo, una data, una nota o più monete: "Save" li cancellerebbe, quindi prima lo si dice.
    val lost = items.filter { checked[MintFinish(it.mint, it.quality)] != true && it.hasCoinDetails }
    if (confirmLost) {
        RemoveConfirmDialog(
            message = commemorativeRemovalMessageFor(
                coin.displayTema(),
                lost.map { MintFinish(it.mint, it.quality) },
                copies = lost.map { it.copies },
                notes = lost.coinNotes(),
            ),
            onConfirm = { confirmLost = false; save() },
            onDismiss = { confirmLost = false },
        )
    }

    val nowUnsaved = hasUnsavedChanges(
        saved = items.associate { MintFinish(it.mint, it.quality) to it.coins() },
        draft = checked.filterValues { it }.keys.associateWith { (coins[it] ?: OneBlankCoin).toCoins() },
        savedNotes = mapOf(Unit to savedNote),
        // Senza finiture la nota non si salverebbe: tolta l'ultima, conta già quella.
        notes = if (hiddenRemain || checked.any { it.value }) mapOf(Unit to note) else emptyMap(),
        coinOf = {},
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
            val title = if (page.mint == NO_MINT) page.quality.label else "${page.quality.label} · ${page.mint}"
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
                text = coin.displayTema(),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(
                text = "${coin.displayCountry()} · ${coin.anno}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )

            if (letters.isNotEmpty()) {
                MintStrip(
                    paese = coin.paese,
                    mints = letters,
                    selected = selectedMint,
                    withData = withData,
                    locked = !access.isPro,
                    onSelect = { selectedMint = it },
                    onLockedTap = { showProPrompt = true },
                    modifier = Modifier.padding(bottom = 0.dp),
                )
                Spacer(Modifier.height(8.dp))
            }

            // Le card e la nota scorrono se con la tastiera aperta (o caratteri grandi) non ci stanno; i pulsanti restano fermi.
            Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // "No finish" (il tocco della Simple mode) compare solo se la moneta l'ha già salvata in questa zecca.
                    val hasNoFinish = items.any { it.mint == selectedMint && it.quality == CoinQuality.NO_FINISH }
                    panelFinishes(hasNoFinish).forEach { quality ->
                        val key = MintFinish(selectedMint, quality)
                        FinishCard(
                            quality = quality,
                            checked = checked[key] == true,
                            coins = coins[key] ?: OneBlankCoin,
                            onCheckedChange = {
                                // Le monete di "No finish" sono le stesse di cui ora si dice la finitura: il numero passa a questa.
                                if (it && quality != CoinQuality.NO_FINISH) {
                                    val noFinish = MintFinish(selectedMint, CoinQuality.NO_FINISH)
                                    coins[key] = coinsWhenTicked(coins[key] ?: OneBlankCoin, checked[noFinish] == true, coins[noFinish]?.size ?: 1)
                                }
                                checked[key] = it
                                // Una finitura vera sostituisce "No finish", e viceversa.
                                if (it) finishesExcludedBy(quality).forEach { other -> checked[MintFinish(selectedMint, other)] = false }
                            },
                            onCoinsChange = { coins[key] = it },
                            onOpenCoins = { openCoins = key },
                            onCopiesLockedTap = { showExtrasPrompt = true },
                        )
                    }
                }
                NoteSection(
                    note = note,
                    onNoteChange = { note = it },
                    enabled = hiddenRemain || checked.any { it.value },
                    hasSavedExtras = savedNote.isNotEmpty() || currentItems.any { it.copies > 1 || it.coinNote.isNotEmpty() },
                    onLockedTap = { showExtrasPrompt = true },
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Solo se la moneta ha già qualcosa di salvato: alla prima apertura non c'è niente da togliere.
                if (items.isNotEmpty()) {
                    RemoveButton(onClick = { confirmRemove = true })
                    Spacer(Modifier.weight(1f))
                }
                TextButton(onClick = { sheet.close() }) { Text(str(R.string.cancel)) }
                Button(
                    // Spento finché non c'è nulla da salvare: moneta non ancora in collezione e nessuna finitura
                    // spuntata. Con qualcosa di salvato resta acceso: tutto deselezionato + Save equivale a togliere.
                    // Con le sole voci di zecca nascoste si può comunque cambiare la nota.
                    enabled = canSaveCollection(hasSaved = items.isNotEmpty(), anyChecked = checked.any { it.value }) ||
                        (hiddenRemain && note != savedNote),
                    onClick = {
                        // Tutto deselezionato toglie la moneta, e con lei la nota scritta a mano: prima lo si dice.
                        val lostNote = checked.none { it.value } && savedNote.isNotEmpty() && !hiddenRemain
                        when {
                            lostNote -> confirmRemove = true
                            lost.isNotEmpty() -> confirmLost = true
                            else -> save()
                        }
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
 * Con più monete ([needsPage]) prezzo e data lasciano il posto al totale e a una freccia: la spunta resta sulla casella e il
 * resto della card apre la pagina delle monete.
 *
 * Riga a altezza fissa ([rememberFinishCardHeight]; sugli schermi più piccoli la finitura spuntata ha una seconda riga): cambia solo il colore di fondo (lilla
 * se spuntata) e l'attivazione del campo prezzo, mai le dimensioni. L'intera
 * card è `toggleable` DOPO il `clip`, così un unico ripple segue gli angoli da
 * 16 dp; il campo prezzo, quando è attivo, gestisce i propri tocchi (focus e
 * tastiera). Con il campo disattivato un tocco su di esso arriva alla card e
 * la spunta.
 *
 * Esportata (non più `private`): `RegularCollectionSheet` usa la stessa card per ogni finitura, così
 * il pannello delle monete circolanti è quello delle commemorative con in più il selettore dell'anno.
 */
@Composable
internal fun FinishCard(
    quality: CoinQuality,
    checked: Boolean,
    /** Le monete di QUESTA finitura, almeno una. */
    coins: List<CoinDraft>,
    onCheckedChange: (Boolean) -> Unit = {},
    onCoinsChange: (List<CoinDraft>) -> Unit = {},
    onOpenCoins: () -> Unit = {},
    onCopiesLockedTap: () -> Unit = {},
    /** Spenta: si legge ma non si tocca (Regular senza un anno scelto). */
    enabled: Boolean = true,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        SizedFinishCard(maxWidth, quality, checked, coins, onCheckedChange, onCoinsChange, onOpenCoins, onCopiesLockedTap, enabled)
    }
}

/** [FinishCard] disegnata sapendo quanto è larga ([width]): su uno schermo stretto si stringe o passa a due righe. */
@Composable
private fun SizedFinishCard(
    width: Dp,
    quality: CoinQuality,
    checked: Boolean,
    coins: List<CoinDraft>,
    onCheckedChange: (Boolean) -> Unit,
    onCoinsChange: (List<CoinDraft>) -> Unit,
    onOpenCoins: () -> Unit,
    onCopiesLockedTap: () -> Unit,
    enabled: Boolean,
) {
    val isPro = LocalProAccess.current.isPro
    val noFinish = quality == CoinQuality.NO_FINISH
    val many = checked && !noFinish && coins.needsPage
    val date = coins.first().date
    val cardHeight = rememberFinishCardHeight()
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    // Quanto spazio serve al nome più lungo ("Standard"), uguale per tutte le finiture così le card restano pari.
    val nameWidth = rememberFinishNameWidth()
    val translated = isPro && Texts.language.value != Texts.ENGLISH
    val widePrice = priceFieldWidth(compact = false)
    val compactPrice = priceFieldWidth(compact = true)
    // Con i caratteri di sistema ingranditi e il tondo delle copie "Standard" non ci starebbe (57 dp su 87 a 1.3): si
    // stringono gli spazi e il campo del prezzo, invece di alzare la card a chi ingrandisce il testo.
    // Lo stesso su uno schermo stretto: a 360 dp, con il Pro, "Standard" diventava "Standar" (2026-12-27).
    val tight = (isPro && LocalDensity.current.fontScale > 1.1f) || nameRoom(width, isPro, translated, widePrice) < nameWidth
    // Fuori dall'inglese i sottotitoli sono più lunghi ("Fondo specchio"): si stringono solo gli spazi, il prezzo resta largo.
    val snug = tight || translated
    // Schermo piccolo (320 dp) o piccolo e con caratteri grandi: nemmeno così si leggerebbero il nome ("St") o il sottotitolo
    // ("Fondo specch"). Data e prezzo vanno allora in una seconda riga, solo per la finitura spuntata.
    val needed = maxOf(nameWidth * MIN_NAME_SCALE, rememberDescriptorWidth() * MIN_DESCRIPTOR_SCALE)
    val stacked = !noFinish && !many && nameRoom(width, isPro, snug = true, compactPrice) < needed
    // Solo bordo, mai fondo pieno: con la spunta verde già presente, il lilla a tutta card era
    // ridondante ("pesante" secondo l'utente) e competeva con il verde come segnale di stato.
    // Bordo pieno (non più al 40% di opacità) e più spesso (2.5 dp, era 1.5): su fondo bianco un
    // bordo sottile e sbiadito si vedeva poco.
    val borderColor by animateColorAsState(
        targetValue = if (checked) (if (colors.surface.luminance() < 0.5f) PriceFieldDark else PriceFieldLight) else Color.Transparent,
        animationSpec = tween(Motion.SHORT),
        label = "cardBorderColor",
    )
    val nameAndNote: @Composable (Modifier) -> Unit = { modifier ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            // Con le copie servono tutti i dp: anche solo 4 di margine a destra tagliavano "Uncirculated".
            modifier = modifier
                .fillMaxHeight()
                .padding(end = if (isPro) 0.dp else 4.dp),
        ) {
            // Casella compatta: l'intera card è già `toggleable`, quindi i 48 dp di area di tocco minima di Material
            // (che toglievano 28 dp alle scritte) non servono. Con il pulsante della data e il prezzo, su un telefono da
            // 375 dp la colonna delle scritte era di 89 dp e "Brilliant Uncirculated" si tagliava; ora ne ha ~120.
            // Anche così sulla finitura non spuntata si tagliava ("Brilliant Uncirculat..."): il sottotitolo di BU è ora "Uncirculated".
            // Con più monete il resto della card fa altro, e la casella ha il suo tocco, alto quanto la card.
            Box(
                contentAlignment = Alignment.Center,
                modifier = if (!many) Modifier else Modifier
                    .fillMaxHeight()
                    .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
                    .semantics { contentDescription = quality.label },
            ) {
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                    Checkbox(checked = checked, onCheckedChange = null)
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                ShrinkingText(text = quality.label, style = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface))
                // Seconda riga: la data di QUESTA finitura se la card è spuntata e ce l'ha, altrimenti il sottotitolo
                // ("Circulation"...). La data si conserva in bozza anche se si toglie e rimette la spunta.
                // Stretta (vedi [tight]) la data perderebbe proprio l'anno: "25 Dec ’26" invece di "25 Dec 2…".
                val shownDate = if (checked && !many && date != null) shortDate(date, tight) else null
                val small = MaterialTheme.typography.bodySmall
                // Con i caratteri grandi "Fondo specchio" usciva "Fondo spe…": si rimpicciolisce.
                ShrinkingText(
                    text = shownDate ?: if (many) coinsLabel(coins.size) else quality.descriptor,
                    style = small.copy(
                        // Via anche la spaziatura di Material tra le lettere (0,4 sp).
                        letterSpacing = if (snug) 0.sp else small.letterSpacing,
                        fontWeight = if (shownDate != null) FontWeight.Medium else small.fontWeight,
                        color = if (shownDate != null) colors.onSurface else colors.onSurfaceVariant,
                    ),
                )
            }
        }
    }
    val controls: @Composable RowScope.() -> Unit = {
        // Il numero di copie: solo con la finitura spuntata, e con il Pro lo spazio resta riservato come per la data. Chi non
        // ha il Pro e non ha doppioni vede la card di sempre.
        if (checked && noFinish && (isPro || coins.size > 1)) {
            CopiesButton(
                copies = coins.size,
                onChange = { onCoinsChange(coins.withCount(it)) },
                finish = quality.label,
                onLockedTap = if (isPro) null else onCopiesLockedTap,
            )
        } else if (checked && isPro) {
            CopiesCircle(copies = 1, finish = quality.label, onClick = onOpenCoins)
        } else if (isPro) {
            Spacer(Modifier.size(FinishControlSize))
        }
        // Pulsante della data (tondo da 40 dp): solo con la finitura spuntata; senza, lo spazio resta riservato
        // così le scritte non cambiano larghezza a ogni tocco (stessa logica del campo prezzo, sempre presente).
        // "No finish" non ha né data né prezzo (mockup approvato): per registrarli si sceglie una finitura vera.
        if (!noFinish) {
            val coin = coins.first()
            if (checked) {
                PurchaseDateButton(epochDay = date, onChange = { onCoinsChange(coins.replacing(coin.copy(date = it))) }, finish = quality.label)
            } else {
                Spacer(Modifier.size(FinishControlSize))
            }
            // Nella seconda riga il prezzo sta a destra, allineato con il bordo della card.
            if (stacked) Spacer(Modifier.weight(1f))
            PriceField(
                value = coin.price,
                onValueChange = { onCoinsChange(coins.replacing(coin.copy(price = sanitizePrice(it)))) },
                enabled = checked,
                description = str(R.string.price_paid_for, quality.label),
                compact = tight && !stacked,
            )
        }
    }
    val card = Modifier
        .fillMaxWidth()
        .then(if (stacked) Modifier.heightIn(min = cardHeight) else Modifier.height(cardHeight))
        .clip(shape)
        .background(colors.surface)
        .border(2.5.dp, borderColor, shape)
        .then(
            if (many) Modifier.clickable(role = Role.Button, onClickLabel = str(R.string.see_the_coins), onClick = onOpenCoins)
            else Modifier.toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange),
        )
        .alpha(if (enabled) 1f else DISABLED_ALPHA)
        .padding(horizontal = if (snug) 10.dp else 12.dp, vertical = 8.dp)
    val gap = Arrangement.spacedBy(if (snug && !many) 4.dp else 8.dp)
    if (stacked) {
        Column(modifier = card) {
            nameAndNote(Modifier.fillMaxWidth().height(cardHeight - 16.dp))
            if (checked) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = gap, content = controls)
            }
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = gap, modifier = card) {
            nameAndNote(Modifier.weight(1f))
            if (many) {
                CopiesTag(coins.size)
                // Senza prezzi niente trattino: accanto a "×2" sembrava un pulsante per toglierne una.
                coins.toCoins().let { if (it.totalCents() != null) PriceText(it) }
                OpensArrow()
            } else {
                controls()
            }
        }
    }
}

/** Quanto si vede una card spenta: abbastanza da leggere cosa ci sarà. */
private const val DISABLED_ALPHA = 0.45f

/** Lato del tondo delle copie e di quello della data. */
private val FinishControlSize = 40.dp

/** Sotto questa parte della misura piena il nome della finitura non si rimpicciolisce più: la card passa a due righe. */
private const val MIN_NAME_SCALE = 0.85f

/** Lo stesso per il sottotitolo: è quanto lo riduce al massimo [ShrinkingText] (da 12 a 9 sp), oltre lo taglierebbe. */
private const val MIN_DESCRIPTOR_SCALE = 0.78f

/** Quanto resta al nome in una card larga [card] con tutto in una riga: tolti margini, casella, tondi, prezzo e spazi. */
private fun nameRoom(card: Dp, isPro: Boolean, snug: Boolean, price: Dp): Dp {
    val circles = if (isPro) 2 else 1
    val gap = if (snug) 4.dp else 8.dp
    val margins = (if (snug) 10.dp else 12.dp) * 2 + if (isPro) 0.dp else 4.dp
    val checkbox = 24.dp + 8.dp
    return card - margins - checkbox - FinishControlSize * circles - price - gap * (circles + 1)
}

/**
 * Altezza di ogni card, uguale per tutte: [CardHeight], o quanto serve alle due righe di testo se i caratteri di sistema sono
 * grandi (a 1.3 il sottotitolo usciva tagliato a metà, a 2.0 spariva).
 */
@Composable
private fun rememberFinishCardHeight(): Dp {
    val measurer = rememberTextMeasurer()
    val typography = MaterialTheme.typography
    // Righe misurate, non `lineHeight.toDp()`: da Android 14 con i caratteri al massimo una riga è più alta di così, e per pochi
    // pixel mancanti "Circolante" usciva minuscolo (2026-12-28).
    val text = measurer.measure("0", typography.bodyLarge).size.height + measurer.measure("0", typography.bodySmall).size.height
    return with(LocalDensity.current) { maxOf(CardHeight, text.toDp() + 20.dp) }
}

@Composable
private fun rememberFinishNameWidth(): Dp {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.bodyLarge
    return with(LocalDensity.current) { CoinQuality.FINISHES.maxOf { measurer.measure(it.label, style, maxLines = 1).size.width }.toDp() }
}

@Composable
private fun rememberDescriptorWidth(): Dp {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.bodySmall.copy(letterSpacing = 0.sp)
    return with(LocalDensity.current) { CoinQuality.FINISHES.maxOf { measurer.measure(it.descriptor, style, maxLines = 1).size.width }.toDp() }
}

@Composable
private fun priceTextStyle(): TextStyle = MaterialTheme.typography.bodyLarge.copy(
    color = MaterialTheme.colorScheme.onSurface,
    fontWeight = FontWeight.Medium,
    textAlign = TextAlign.End,
)

/** Larghezza delle cifre in un [PriceField], fissa. */
@Composable
private fun priceDigitsWidth(compact: Boolean): Dp {
    val measurer = rememberTextMeasurer()
    val style = priceTextStyle()
    return with(LocalDensity.current) { measurer.measure(if (compact) PriceSample.drop(1) else PriceSample, style).size.width.toDp() } + 2.dp
}

/** Larghezza di tutta la pillola del prezzo: margini, "€", spazio e cifre. */
@Composable
private fun priceFieldWidth(compact: Boolean): Dp {
    val measurer = rememberTextMeasurer()
    val style = priceTextStyle()
    return with(LocalDensity.current) { measurer.measure("€", style).size.width.toDp() } + 24.dp + 4.dp + priceDigitsWidth(compact)
}

/**
 * Campo prezzo: "€" + cifre come un'unica riga di testo, dentro una pillola
 * che cresce con il contenuto (nessuna larghezza fissa: "15000.00" non si
 * tronca e le etichette a sinistra prendono il resto).
 *
 * - Non spuntato: testo piatto al 38%, nessun contenitore.
 * - Spuntato: pillola con bordo verde da 1.5 dp e fondo chiaro traslucido; in
 *   focus bordo verde scuro e fondo pieno. Il bordo è SEMPRE da 1.5 dp
 *   (trasparente quando non serve) così niente si sposta al cambio di stato.
 * - "€" sta nel `decorationBox` con lo stesso [TextStyle] delle cifre, quindi
 *   condivide altezza di riga e linea di base. Il segnaposto "0.00" resta
 *   solo se il campo è vuoto e, insieme alla misura del testo, garantisce la larghezza
 *   minima di 4 caratteri.
 *
 * Esportato (non più `private`): riusato da `RegularCollectionSheet` per il prezzo di ogni
 * annata delle monete circolanti, stessa pillola.
 */
@Composable
fun PriceField(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    description: String,
    /** Più stretto di una cifra (999.99): un prezzo più lungo si scrive un po' più piccolo. */
    compact: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    val fieldColor = if (dark) PriceFieldDark else PriceFieldLight
    val focusColor = if (dark) PriceFieldFocusDark else PriceFieldFocusLight
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(12.dp)
    val idleFill = if (dark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.55f)
    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color.Transparent
            focused -> focusColor
            else -> fieldColor
        },
        animationSpec = tween(Motion.SHORT),
        label = "priceBorder",
    )
    val fillColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color.Transparent
            focused -> colors.surface
            else -> idleFill
        },
        animationSpec = tween(Motion.SHORT),
        label = "priceFill",
    )
    val textStyle = priceTextStyle()
    // Larghezza FISSA, tarata sul massimo (9999.99): un BasicTextField a riga singola
    // altrimenti si allarga a tutto lo spazio disponibile, e una larghezza legata al testo
    // faceva cambiare la pillola a ogni cifra disallineandola dalle altre card.
    val textWidth = priceDigitsWidth(compact)

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        interactionSource = interactionSource,
        // A misura piena "1234,50" non entrava nella pillola stretta e spariva del tutto (2026-12-27).
        textStyle = if (compact && value.length >= PriceSample.length) textStyle.copy(fontSize = textStyle.fontSize * 0.8f) else textStyle,
        cursorBrush = SolidColor(focusColor),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.38f)
            .height(PriceFieldHeight)
            .clip(shape)
            .background(fillColor)
            .border(1.5.dp, borderColor, shape)
            .padding(horizontal = 12.dp)
            .semantics { contentDescription = description },
        decorationBox = { inner ->
            Row(
                modifier = Modifier.fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "€",
                    style = textStyle.copy(color = if (enabled) focusColor else colors.onSurface),
                )
                Box(modifier = Modifier.width(textWidth), contentAlignment = Alignment.CenterEnd) {
                    if (value.isEmpty()) {
                        // Al 50% dell'inchiostro: prima era `onSurfaceVariant`, che nel tema è lo stesso colore delle
                        // cifre, e un "0.00" vuoto accanto a un "3.00" vero si leggeva uguale. La larghezza non cambia
                        // (la Box è fissa, vedi `textWidth`).
                        Text(text = localDecimals("0.00"), style = textStyle, color = colors.onSurface.copy(alpha = PlaceholderAlpha))
                    }
                    inner()
                }
            }
        },
    )
}

/** Campione che fissa la larghezza della pillola: il massimo consentito, 9999.99. */
private const val PriceSample = "0000.00"

/** Opacità del "0.00" del campo vuoto: ~3.2:1 su bianco nel tema chiaro, nettamente sotto le cifre vere. */
private const val PlaceholderAlpha = 0.5f

/**
 * Limita il prezzo a 9999.99: solo cifre e un separatore (`.` o `,`, mostrato sempre come `.`), al massimo
 * 4 cifre intere e 2 decimali. Così la pillola ha sempre la stessa larghezza.
 *
 * Esportata (non più `private`): riusata da `RegularCollectionSheet`.
 */
fun sanitizePrice(input: String): String {
    val separator = input.indexOfFirst { it == '.' || it == ',' }
    val integer = input.substring(0, if (separator >= 0) separator else input.length)
        .filter(Char::isDigit).take(4)
    if (separator < 0) return integer
    val decimals = input.substring(separator + 1).filter(Char::isDigit).take(2)
    return localDecimals("$integer.$decimals")
}
