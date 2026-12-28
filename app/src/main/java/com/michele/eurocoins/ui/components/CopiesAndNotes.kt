package com.michele.eurocoins.ui.components

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.MAX_COPIES
import com.michele.eurocoins.data.MAX_NOTE_LENGTH
import com.michele.eurocoins.data.RegularCollectionItem
import com.michele.eurocoins.data.RegularCollectionNote
import com.michele.eurocoins.data.YearOption
import com.michele.eurocoins.data.hasNote
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.text.str

/*
 * Doppioni e note (Pro, 2026-12-25, mockup approvato): i pezzi condivisi dai pannelli della collezione, dai dettagli e dalle
 * liste. Senza Pro numeri e note già registrati si vedono ma non si cambiano.
 */

/**
 * Le note dell'utente, fornite da `MainActivity` a tutte le schermate: ogni riga, pannello e dettaglio ne ha bisogno (anche
 * solo per chiedere conferma prima di togliere), e così non passano da sette ViewModel.
 */
@Immutable
class CollectionNotes(private val coins: Map<String, String>, private val regular: List<RegularCollectionNote>) {
    /** La nota di una commemorativa, per `Coin.stableKey`. */
    fun forCoin(coinKey: String): String? = coins[coinKey]

    /** Le note delle annate (e varietà) tra [items], le voci di una riga Regular. */
    fun forItems(items: List<RegularCollectionItem>): Map<YearOption, String> =
        if (regular.isEmpty()) emptyMap()
        else items.mapNotNull { item -> regular.firstOrNull { item.hasNote(it) } }.associate { YearOption(it.anno, it.variety) to it.note }

    companion object {
        val Empty = CollectionNotes(emptyMap(), emptyList())
    }
}

val LocalCollectionNotes = compositionLocalOf { CollectionNotes.Empty }

/**
 * Tondo "×1" delle card di finitura, tra il nome e il calendario: con una copia ha lo stesso contorno verde del calendario
 * vuoto, menta da due in su. Fino al 2026-12-28 era un numero grigio, per non attirare l'occhio: nessuno capiva che si tocca. Il tocco apre la pagina delle monete. Scartata l'opzione B (contatori sempre in vista sotto
 * le finiture): allungava il pannello a tutti per una cosa che usano in pochi.
 */
@Composable
fun CopiesCircle(copies: Int, finish: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val many = copies > 1
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (many) colors.secondaryContainer else colors.primary.copy(alpha = 0.08f))
            .then(if (many) Modifier else Modifier.border(1.5.dp, colors.primary, CircleShape))
            .clickable(role = Role.Button, onClickLabel = str(R.string.change_copies), onClick = onClick)
            .semantics { contentDescription = str(R.string.finish_copies_description, finish, copiesLabel(copies)) },
    ) {
        Text(
            text = "×$copies",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (many) colors.onSecondaryContainer else colors.primary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

/**
 * Il tondo di "No finish", che ha solo un numero e nessun dato da scrivere: il tocco apre un riquadro piccolo con − e +.
 * [onLockedTap] non nullo = senza Pro: il numero già registrato si legge, il tocco apre l'invito.
 */
@Composable
fun CopiesButton(copies: Int, onChange: (Int) -> Unit, finish: String, onLockedTap: (() -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    val dark = colors.surface.luminance() < 0.5f
    Box {
        CopiesCircle(copies, finish, onClick = onLockedTap ?: { open = true })
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(16.dp),
            // Nello scuro `surface` è lo stesso fondo delle card su cui il riquadro si apre: più chiaro, e con un filo di bordo.
            containerColor = if (dark) colors.surfaceContainerHighest else colors.surface,
            border = BorderStroke(1.dp, if (dark) colors.outline else colors.outlineVariant),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(208.dp).padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(str(R.string.finish_copies, finish), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                ) {
                    FilledTonalIconButton(onClick = { onChange(copies - 1) }, enabled = copies > 1) {
                        Icon(Icons.Filled.Remove, contentDescription = str(R.string.one_copy_less))
                    }
                    Text(copies.toString(), style = MaterialTheme.typography.titleLarge.copy(fontFamily = MaterialTheme.typography.bodyLarge.fontFamily))
                    FilledTonalIconButton(onClick = { onChange(copies + 1) }, enabled = copies < MAX_COPIES) {
                        Icon(Icons.Filled.Add, contentDescription = str(R.string.one_copy_more))
                    }
                }
            }
        }
    }
}

private fun copiesLabel(copies: Int): String = plural(R.plurals.copies_count, copies)

/** "×3" accanto al nome della finitura nel dettaglio; con una copia sola niente. */
@Composable
fun CopiesTag(copies: Int, modifier: Modifier = Modifier) {
    if (copies <= 1) return
    val colors = MaterialTheme.colorScheme
    Text(
        text = "×$copies",
        style = MaterialTheme.typography.labelLarge,
        color = colors.onSecondaryContainer,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
            .clip(CircleShape)
            .background(colors.secondaryContainer)
            .padding(horizontal = 8.dp, vertical = 1.dp)
            .semantics { contentDescription = copiesLabel(copies) },
    )
}

/**
 * "×3" sull'angolo della foto nelle righe delle liste ([count] da `duplicateCount`; 0 = niente). Sta nell'angolo che il
 * cerchio della foto lascia libero, così non toglie spazio al titolo. Bordo del colore della card, per staccarsi dalla foto.
 */
@Composable
fun DuplicateBadge(count: Int, modifier: Modifier = Modifier) {
    if (count <= 1) return
    val colors = MaterialTheme.colorScheme
    Text(
        text = "×$count",
        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
        color = colors.onSecondaryContainer,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
            .clip(CircleShape)
            .background(colors.secondaryContainer)
            .border(2.dp, colors.surface, CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .semantics { contentDescription = copiesLabel(count) },
    )
}

/**
 * Il campo della nota in fondo al pannello: una riga che cresce fino a tre scrivendo. Come il prezzo, si scrive solo se
 * c'è una finitura spuntata ([enabled]): una nota vive sulla moneta che si possiede, e senza voci non si salverebbe.
 */
@Composable
fun NoteField(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    /** Dentro la card di una singola moneta: senza i margini di una card sua. */
    inCard: Boolean = false,
    description: String = str(R.string.note),
) {
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface)
    // Da solo il campo porta in vista la riga del cursore e non il proprio bordo: con la tastiera aperta il fondo si tagliava.
    val intoView = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    val keyboard = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(focused, value, keyboard) { if (focused) intoView.bringIntoView() }
    BasicTextField(
        value = value,
        onValueChange = { onValueChange(it.replace('\n', ' ').take(MAX_NOTE_LENGTH)) },
        enabled = enabled,
        textStyle = style,
        maxLines = 3,
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(intoView)
            .onFocusChanged { focused = it.isFocused }
            .alpha(if (enabled) 1f else 0.38f)
            .semantics { contentDescription = description },
        decorationBox = { inner ->
            NoteBox(inCard) {
                Box {
                    if (value.isEmpty()) Text(str(R.string.add_a_note), style = style, color = colors.onSurfaceVariant)
                    inner()
                }
            }
        },
    )
}

/** La nota in sola lettura nel pannello di chi non ha (più) il Pro. */
@Composable
fun NoteReadOnly(text: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth()) { NoteBox { Text(text, style = MaterialTheme.typography.bodyMedium) } }
}

@Composable
private fun NoteBox(inCard: Boolean = false, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface)
            .heightIn(min = 48.dp)
            .padding(horizontal = if (inCard) 0.dp else 14.dp, vertical = 12.dp),
    ) {
        Icon(Icons.AutoMirrored.Outlined.StickyNote2, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
        content()
    }
}

/** La nota nella card Collection del dettaglio, intera, sotto le finiture. */
@Composable
fun NoteLine(text: String, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth().padding(horizontal = 2.dp),
    ) {
        Icon(
            Icons.AutoMirrored.Outlined.StickyNote2,
            contentDescription = str(R.string.note),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * Il fondo del pannello di collezione: con il Pro il campo della nota; senza, UNA riga con il lucchetto per copie e note
 * insieme (nessun altro invito sparso sulle card) e sopra, se c'è già, la nota in sola lettura.
 */
@Composable
fun NoteSection(note: String, onNoteChange: (String) -> Unit, enabled: Boolean, hasSavedExtras: Boolean, onLockedTap: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
        if (LocalProAccess.current.isPro) {
            NoteField(note, onNoteChange, enabled = enabled)
        } else {
            if (note.isNotEmpty()) NoteReadOnly(note)
            ProLockedRow(if (hasSavedExtras) str(R.string.edit_copies_pro) else str(R.string.copies_pro), onClick = onLockedTap)
        }
    }
}
