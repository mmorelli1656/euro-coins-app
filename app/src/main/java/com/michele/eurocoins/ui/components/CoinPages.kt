package com.michele.eurocoins.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.CoinCopy
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.MAX_COPIES
import com.michele.eurocoins.data.OwnedCoins
import com.michele.eurocoins.data.coins
import com.michele.eurocoins.data.formatPurchaseDate
import com.michele.eurocoins.data.totalCents
import com.michele.eurocoins.text.formatEuro
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.detail.NO_VALUE
import com.michele.eurocoins.ui.detail.sansTitleMedium
import com.michele.eurocoins.ui.theme.PriceFieldDark
import com.michele.eurocoins.ui.theme.PriceFieldFocusDark
import com.michele.eurocoins.ui.theme.PriceFieldFocusLight
import com.michele.eurocoins.ui.theme.PriceFieldLight
import kotlinx.coroutines.launch

/*
 * Le singole monete di una finitura (Pro, 2026-12-25, mockup approvati): la pagina dentro il pannello, dove ognuna ha prezzo,
 * data e nota, e l'elenco da leggere che si apre dal dettaglio. Nel pannello e nel dettaglio resta UNA riga con il numero e
 * il totale, lunga uguale con 2 monete o con 20 (scelta del proprietario: scartate le monete elencate nella card).
 */

/** "3 coins". */
internal fun coinsLabel(count: Int): String = plural(R.plurals.coins_count, count)

/** "€8.00", o il trattino se nessuna moneta ha un prezzo: "€0.00" direbbe che è stata pagata zero. */
internal fun totalLabel(coins: List<CoinCopy>): String =
    coins.totalCents()?.let { formatEuro(it) } ?: NO_VALUE

private fun coinsSummary(coins: List<CoinCopy>): String =
    listOfNotNull(coinsLabel(coins.size), coins.totalCents()?.let { totalLabel(coins) }).joinToString(" · ")

/** La data corta per i caratteri ingranditi: "25 Dec ’26", perché tagliata perderebbe proprio l'anno. */
internal fun shortDate(epochDay: Long, tight: Boolean): String =
    formatPurchaseDate(epochDay).let { if (tight) it.dropLast(4) + "’" + it.takeLast(2) else it }

/**
 * Il pannello dal basso della collezione, comune a commemorative e Regular. Con la pagina delle monete aperta ([pageOpen])
 * "indietro" torna alle finiture, e trascinare o toccare fuori non chiude niente: si perderebbero i dati appena scritti di
 * molte monete. "Indietro" si gestisce qui e non da Material, che chiuderebbe sempre tutto.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CollectionBottomSheet(
    pageOpen: Boolean,
    onClosePage: () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val locked = rememberUpdatedState(pageOpen)
    val mayChange = remember { { target: SheetValue -> target != SheetValue.Hidden || !locked.value } }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = mayChange)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = MaterialTheme.colorScheme.background,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
    ) {
        BackHandler {
            if (pageOpen) onClosePage()
            else scope.launch { state.hide() }.invokeOnCompletion { if (!state.isVisible) onDismiss() }
        }
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
            content = content,
        )
    }
}

/**
 * La pagina delle monete di una finitura, al posto delle card nello stesso pannello: una card per moneta. Lavora sulla bozza
 * del pannello: "Done" torna indietro e basta, a salvare è sempre "Save".
 */
@Composable
internal fun ColumnScope.CoinsPage(title: String, coins: List<CoinDraft>, onChange: (List<CoinDraft>) -> Unit, onDone: () -> Unit) {
    val list = rememberLazyListState()
    var added by remember { mutableStateOf(false) }
    // Aggiunta una moneta, la si porta in vista: con tante monete finirebbe sotto il bordo.
    LaunchedEffect(coins.size) { if (added) list.animateScrollToItem(coins.size) }
    PageHeader(title, coins.toCoins(), onBack = onDone)
    LazyColumn(
        state = list,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.weight(1f, fill = false),
    ) {
        itemsIndexed(coins, key = { _, coin -> coin.id }) { index, coin ->
            CoinCard(
                name = str(R.string.coin_number, index + 1),
                coin = coin,
                onChange = { onChange(coins.replacing(it)) },
                // L'ultima moneta non si toglie da qui: non averne nessuna è la finitura senza spunta.
                onRemove = if (coins.size > 1) ({ onChange(coins - coin) }) else null,
            )
        }
        item(key = "add") {
            if (coins.size < MAX_COPIES) {
                TextButton(onClick = { added = true; onChange(coins.withNewCoin()) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(str(R.string.add_a_coin), modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
    Button(onClick = onDone, modifier = Modifier.padding(top = 8.dp).align(Alignment.End)) { Text(str(R.string.done)) }
}

/** Senza (più) il Pro: le stesse monete, da leggere, e l'invito in fondo. */
@Composable
internal fun ColumnScope.CoinsReadPage(title: String, coins: List<CoinCopy>, onBack: () -> Unit, onLockedTap: () -> Unit) {
    PageHeader(title, coins, onBack)
    CoinsList(coins, modifier = Modifier.weight(1f, fill = false))
    ProLockedRow(str(R.string.edit_copies_pro), onClick = onLockedTap, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun PageHeader(title: String, coins: List<CoinCopy>, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
        // Il disegno della freccia sta sul margine delle card, non i 48 dp dell'area di tocco.
        IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = str(R.string.back))
        }
        PageTitle(title, coins, modifier = Modifier.offset(x = (-8).dp))
    }
}

@Composable
private fun PageTitle(title: String, coins: List<CoinCopy>, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(coinsSummary(coins), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CoinCard(name: String, coin: CoinDraft, onChange: (CoinDraft) -> Unit, onRemove: (() -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    val tight = LocalDensity.current.fontScale > 1.1f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface)
            .padding(start = 14.dp, end = if (onRemove == null) 14.dp else 4.dp, top = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (tight) 4.dp else 8.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                Text(
                    text = coin.date?.let { shortDate(it, tight) } ?: str(R.string.no_date),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (coin.date != null) FontWeight.Medium else null,
                    color = if (coin.date != null) colors.onSurface else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            PurchaseDateButton(epochDay = coin.date, onChange = { onChange(coin.copy(date = it)) }, finish = name)
            PriceField(
                value = coin.price,
                onValueChange = { onChange(coin.copy(price = sanitizePrice(it))) },
                enabled = true,
                description = str(R.string.price_paid_for, name),
                compact = tight,
            )
            if (onRemove != null) {
                IconButton(onClick = onRemove, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = str(R.string.remove_named, name), tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                }
            }
        }
        NoteField(coin.note, { onChange(coin.copy(note = it)) }, enabled = true, inCard = true, description = str(R.string.note_for, name))
    }
}

/** L'elenco da leggere, dal dettaglio: data, prezzo e nota di ogni moneta. Per cambiarle c'è "Edit collection". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CoinsReadSheet(title: String, coins: List<CoinCopy>, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            PageTitle(title, coins, modifier = Modifier.padding(bottom = 12.dp))
            CoinsList(coins)
        }
    }
}

@Composable
private fun CoinsList(coins: List<CoinCopy>, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.surface)) {
        itemsIndexed(coins) { index, coin ->
            if (index > 0) HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.padding(horizontal = 14.dp))
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = coin.purchasedOn?.let { formatPurchaseDate(it) } ?: str(R.string.no_date),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (coin.purchasedOn != null) colors.onSurface else colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    PriceText(listOf(coin))
                }
                if (coin.note.isNotEmpty()) {
                    Text(coin.note, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
    }
}

/** Il prezzo (o il totale) nel colore dei prezzi, più tenue se manca. */
@Composable
internal fun PriceText(coins: List<CoinCopy>) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val ink = if (dark) PriceFieldFocusDark else PriceFieldFocusLight
    Text(
        text = totalLabel(coins),
        style = sansTitleMedium(),
        fontWeight = FontWeight.Bold,
        color = if (coins.totalCents() != null) ink else ink.copy(alpha = 0.7f),
        maxLines = 1,
        softWrap = false,
    )
}

/**
 * Una finitura nella card Collection dei due dettagli: nome a sinistra, prezzo a destra (il trattino se manca). Con più
 * monete il numero e il totale, e il tocco apre l'elenco: la freccia dice che si tocca, le altre righe restano ferme.
 *
 * [withDate]: se almeno una riga ha una data, tutte hanno la seconda riga ("No date" in grigio dove manca), così le card
 * hanno la stessa altezza; con più monete le date sono nell'elenco.
 */
@Composable
internal fun CollectionEntryRow(label: String, quality: CoinQuality, item: OwnedCoins, withDate: Boolean) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    // Rettangolo a 14 dp come le altre card del dettaglio, non una pillola: la pillola è dei controlli e delle etichette.
    val shape = RoundedCornerShape(14.dp)
    val coins = item.coins()
    val noFinish = quality == CoinQuality.NO_FINISH
    val hasList = !noFinish && (coins.size > 1 || item.coinNote.isNotEmpty())
    var open by remember { mutableStateOf(false) }
    if (open) CoinsReadSheet(label, coins, onDismiss = { open = false })
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (withDate) 58.dp else 44.dp)
            .clip(shape)
            .background(colors.surface)
            .border(2.dp, if (dark) PriceFieldDark else PriceFieldLight, shape)
            .clickable(enabled = hasList, role = Role.Button, onClickLabel = str(R.string.see_the_coins)) { open = true }
            .padding(start = 18.dp, end = if (hasList) 10.dp else 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                CopiesTag(item.copies)
            }
            if (withDate && coins.size == 1) PurchaseDateLine(item.purchasedOn)
        }
        // "No finish" non ha prezzo (il pannello non lo chiede): niente trattino, che direbbe "manca".
        if (!noFinish) PriceText(coins)
        if (hasList) Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}
