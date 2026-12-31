package com.michele.eurocoins.ui.components

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.Share
import androidx.compose.foundation.layout.PaddingValues
import android.content.Intent
import androidx.compose.foundation.background
import com.michele.eurocoins.text.str
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EuroSymbol
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.data.Excerpt
import com.michele.eurocoins.data.startingNear
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.remember
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow

/*
 * Parti comuni alle righe degli elenchi: `CoinRow` (commemorative) e `RegularCoinRow` (Regular Issues) hanno
 * per scelta la stessa misura e lo stesso segnaposto. Prima ognuna aveva una copia di queste costanti e
 * composable: stanno qui perché non possano divergere.
 */

/**
 * Altezza FISSA della card di una riga: miniatura ([ListThumbnailSize]) + 6 dp sopra e sotto, come a sinistra. Con i caratteri
 * grandi cresce quanto basta a una riga piccola e tre di titolo da 20 sp (o quattro da 15), più 10 dp di margini. Sulla carta sono
 * 76 sp, sul telefono 79: con 76 la quarta riga non entrava e tornavano i puntini.
 * Si moltiplica la scala, senza convertire gli 80 sp tutti insieme: Android ingrandisce meno le misure grandi, e la riga
 * resterebbe troppo bassa.
 */
val ListRowHeight: Dp
    @Composable get() = maxOf(96.dp, 80.dp * LocalDensity.current.fontScale + 10.dp)

/**
 * Cerchio lilla un po' più piccolo della foto (82 dp contro 84): a pari riquadro il lilla pieno sembrava più
 * grande della moneta, che nella foto BCE occupa il 97-98% del quadrato.
 */
private val ListPlaceholderSize = 82.dp

/** Il cerchio menta del segnaposto; vuoto mentre la foto arriva. */
@Composable
fun ListPlaceholderCircle(content: @Composable () -> Unit = {}) {
    Box(
        modifier = Modifier
            .size(ListPlaceholderSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Segnaposto senza foto, o con una foto che non si carica: l'euro pieno sul cerchio menta. */
@Composable
fun ListEuroPlaceholder() {
    ListPlaceholderCircle {
        Icon(
            imageVector = Icons.Filled.EuroSymbol,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(34.dp),
        )
    }
}

/**
 * La card di una riga degli elenchi, alta [ListRowHeight]: il tocco apre il dettaglio. Con [excerpt] (moneta trovata solo nella
 * descrizione) sotto, a tutta larghezza, c'è la frase con la parola cercata (variante B del mockup, 2026-12-31).
 */
@Composable
fun ListCard(highlighted: Boolean, onClick: () -> Unit, excerpt: Excerpt? = null, content: @Composable RowScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .returnHighlight(highlighted)
            .clickable(onClick = onClick),
    ) {
        Row(
            // Altezza FISSA: le card non cambiano misura con la lunghezza del titolo.
            modifier = Modifier.height(ListRowHeight).padding(start = 6.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
        if (excerpt != null) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 12.dp))
            ExcerptText(excerpt, Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 8.dp))
        }
    }
}

/** Al massimo due righe, tagliate in modo che la parola in evidenza ci stia sempre: con i caratteri grandi si parte più vicino. */
@Composable
private fun ExcerptText(excerpt: Excerpt, modifier: Modifier) {
    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val shown = remember(excerpt, scale) { excerpt.startingNear(before = (40 / scale).toInt(), atEnd = (75 / scale).toInt()) }
    val mark = SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    Text(
        text = buildAnnotatedString {
            append(shown.text)
            for (at in shown.marks) addStyle(mark, at.first, at.last + 1)
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/** "12 coins" in cima a un elenco, o "3 coins found" con una ricerca o un filtro. */
@Composable
fun ListCount(
    count: Int,
    /** C'è una ricerca scritta: "found". */
    searching: Boolean,
    /** Il filtro di collezione acceso ("Missing"), con la X che lo toglie. */
    filter: String? = null,
    onRemoveFilter: () -> Unit = {},
    /** Quante sono trovate solo nella descrizione: se sono tutte, [count] è 0 e qui sta il loro titoletto. */
    described: Int = 0,
    /** Il testo da mandare a qualcuno, `null` = niente "Share". */
    shareText: (() -> String)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 16.dp, end = if (shareText == null) 16.dp else 4.dp, top = if (filter == null) 8.dp else 0.dp, bottom = if (filter == null) 8.dp else 0.dp),
    ) {
        // FlowRow: con i caratteri grandi il conteggio va sotto la pillola invece di stringersi.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            if (filter != null) ActiveFilterPill(filter, onRemoveFilter)
            Text(
                text = if (count == 0 && described > 0) str(R.string.in_description, described)
                else plural(if (searching) R.plurals.coins_found else R.plurals.coins_count, count),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (shareText != null) ShareButton(shareText)
    }
}

/** Apre il pannello di condivisione di Android con [text], preparato solo al tocco. */
@Composable
private fun ShareButton(text: () -> String) {
    val context = LocalContext.current
    TextButton(
        onClick = {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text())
            context.startActivity(Intent.createChooser(send, null))
        },
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(str(R.string.share), maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 6.dp))
    }
}

/** Il titoletto tra le monete trovate dal titolo e quelle trovate solo nella descrizione. */
@Composable
fun DescribedHeader(count: Int) {
    Text(
        text = str(R.string.in_description, count),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp).semantics { heading() },
    )
}

/**
 * La posizione nella lista della riga [index] di [total], dopo l'intestazione e, per le ultime [described], dopo [DescribedHeader]
 * (che non c'è se sono tutte lì).
 */
internal fun listIndexOf(index: Int, total: Int, described: Int): Int = when {
    index < 0 -> -1
    described in 1 until total && index >= total - described -> index + 2
    else -> index + 1
}

/** Il filtro acceso, in menta perché è una scelta, con la X che lo toglie. L'area di tocco è 48 dp, più alta della pillola. */
@Composable
fun ActiveFilterPill(filter: String, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    val remove = str(R.string.remove_filter)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClickLabel = remove, role = Role.Button, onClick = onRemove),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                .padding(start = 12.dp, end = 9.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(filter, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Icon(
                Icons.Filled.Close,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
