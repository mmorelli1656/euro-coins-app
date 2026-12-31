package com.michele.eurocoins.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.SearchShortcut
import com.michele.eurocoins.data.SearchSuggestion
import com.michele.eurocoins.data.countryNameOrNull
import com.michele.eurocoins.data.flagEmojiForCountry
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.ui.browse.CommonIssueBadge
import com.michele.eurocoins.ui.navigation.InterceptBack

/** Ciò che accompagna le monete trovate: le pagine nominate dalla ricerca e quante monete ha l'altro catalogo. */
data class SearchExtras(
    val shortcuts: List<SearchShortcut> = emptyList(),
    val otherCount: Int = 0,
    /** Solo se la ricerca non trova niente in nessuno dei due cataloghi. */
    val suggestion: SearchSuggestion? = null,
)

/**
 * Con una ricerca scritta "indietro" (il gesto, il tasto e la freccia in alto, che riceve la funzione restituita) la svuota e
 * riporta alla scheda di prima; solo dopo si lascia la pagina. Se la ricerca è ancora quella con cui la pagina si è aperta
 * ([opened], dall'altro catalogo) si torna direttamente di là.
 */
@Composable
internal fun rememberSearchBack(search: SearchFieldState, opened: String, onBack: () -> Unit): () -> Unit {
    val focusManager = LocalFocusManager.current
    val clears = search.hasQuery && search.text.trim() != opened.trim()
    val clear = {
        focusManager.clearFocus()
        search.clear()
    }
    InterceptBack(enabled = clears, onBack = clear)
    return if (clears) clear else onBack
}

/** Le pagine nominate dalla ricerca, sopra le monete: una a tutta larghezza, da due in su su due colonne. */
@Composable
internal fun SearchShortcuts(shortcuts: List<SearchShortcut>, onClick: (SearchShortcut) -> Unit) {
    if (shortcuts.isEmpty()) return
    Column(
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 5.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (pair in shortcuts.chunked(2)) {
            // Le due card di una riga sono alte uguali.
            Row(modifier = Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (shortcut in pair) ShortcutCard(shortcut, Modifier.weight(1f).fillMaxHeight()) { onClick(shortcut) }
                if (pair.size == 1 && shortcuts.size > 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ShortcutCard(shortcut: SearchShortcut, modifier: Modifier, onClick: () -> Unit) {
    SearchCard(modifier, onClick) {
        val style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
        when (shortcut) {
            is SearchShortcut.Country -> {
                Text(flagEmojiForCountry(shortcut.paese), style = MaterialTheme.typography.titleLarge)
                // Con i caratteri al massimo un nome andava a capo a metà parola ("Vati-cano").
                ShrinkingText(
                    countryNameOrNull(shortcut.paese) ?: shortcut.paese,
                    style = style.copy(color = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.weight(1f),
                )
            }
            is SearchShortcut.Year -> {
                Text(shortcut.year.toString(), style = style)
                if (shortcut.joint) CommonIssueBadge()
                Spacer(Modifier.weight(1f))
            }
            is SearchShortcut.Value -> Text(shortcut.taglio, style = style, modifier = Modifier.weight(1f))
        }
    }
}

/** In fondo ai risultati: la stessa ricerca nell'altro catalogo ([catalog]), solo se là trova qualcosa. */
@Composable
internal fun OtherCatalogRow(catalog: String, count: Int, onClick: () -> Unit) {
    if (count == 0) return
    SearchCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), onClick) {
        Column(Modifier.weight(1f)) {
            Text(catalog, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
            Text(
                plural(R.plurals.coins_count, count),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SearchCard(modifier: Modifier, onClick: () -> Unit, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        content()
        OpensArrow()
    }
}
