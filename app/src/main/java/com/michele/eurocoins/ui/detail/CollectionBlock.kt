package com.michele.eurocoins.ui.detail

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.theme.Motion

/*
 * La collezione nella pagina di una moneta (commemorative e ordinarie), subito sotto la foto (2026-12-28): il pulsante per
 * aggiungerla o la card "In collezione". Prima stava dopo le tirature, fuori dallo schermo.
 */

/** Il posto della collezione nella pagina: passando dal pulsante alla card (e ritorno) quello che sta sotto scivola, non salta. */
@Composable
internal fun CollectionSlot(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().animateContentSize(tween(Motion.NORMAL, easing = Motion.Standard)),
        content = content,
    )
}

/** La moneta manca: solo il pulsante, senza una card attorno. È l'unica azione piena della pagina. */
@Composable
internal fun AddToCollectionButton(onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(str(R.string.add_to_collection), textAlign = TextAlign.Center)
    }
}

/**
 * La moneta c'è: card con il bordo verde, "In collezione" e l'azione sulla stessa riga. L'azione è "Modifica", o "Rimuovi" in
 * Simple mode ([simpleMode]), dove il pannello non si apre mai. [content] sono i dettagli; senza (moneta segnata solo con il tocco)
 * la card è alta come il pulsante di prima.
 */
@Composable
internal fun OwnedCollectionFrame(simpleMode: Boolean, onAction: () -> Unit, content: (@Composable ColumnScope.() -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(2.dp, colors.primary, shape)
            .padding(start = 16.dp, end = 4.dp, top = if (content == null) 0.dp else 4.dp, bottom = if (content == null) 0.dp else 12.dp),
    ) {
        Row(modifier = Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
            SectionLabel(str(R.string.in_your_collection), modifier = Modifier.padding(start = 8.dp).weight(1f))
            // A voce l'azione intera: "Modifica" da solo, fuori dalla riga, non dice che cosa.
            val spoken = str(if (simpleMode) R.string.remove_from_collection else R.string.edit_collection)
            TextButton(onClick = onAction) {
                if (!simpleMode) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = str(if (simpleMode) R.string.remove else R.string.edit),
                    modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
                )
            }
        }
        if (content != null) Column(modifier = Modifier.padding(end = 12.dp), content = content)
    }
}

/** Le voci della card una sotto l'altra, con un filetto tra una e l'altra: niente riquadri, il bordo verde è già quello della card. */
@Composable
internal fun <T> CollectionEntries(entries: List<T>, row: @Composable (T) -> Unit) {
    Column {
        entries.forEachIndexed { index, entry ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            row(entry)
        }
    }
}
