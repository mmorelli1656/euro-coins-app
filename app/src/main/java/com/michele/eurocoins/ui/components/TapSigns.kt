package com.michele.eurocoins.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import com.michele.eurocoins.R
import com.michele.eurocoins.text.markedText
import com.michele.eurocoins.text.str

/*
 * I segni che dicono "qui si tocca" (regola del 2026-12-26, approvata dal proprietario), uguali in tutta l'app: un segno,
 * un significato. Prima c'erano due frecce diverse in tre colori, e una freccia in giù che apriva un pannello.
 *
 * - [OpensArrow]: la riga o la card apre un'altra pagina o un pannello.
 * - [ExpandArrow]: si allarga lì, sul posto.
 * - [TapHint]: dove un segno non si può mettere (bandiere, medaglie, monete disegnate).
 * - "Apri fuori" ([OpensOutside], piccolo accanto ai crediti): un sito esterno. "+": il tocco aggiunge.
 * - Nessun segno: pulsanti (anche se aprono un pannello), chip, pillole, interruttori, monete nelle liste, schede dei
 *   paesi, azioni come Reset. Mai un segno su qualcosa che non si tocca.
 */

/** Freccia grigia a destra: la riga apre un'altra pagina o un pannello. */
@Composable
fun OpensArrow(modifier: Modifier = Modifier) {
    Icon(
        Icons.Filled.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.size(TapSignSize),
    )
}

/** "Apri fuori": la riga apre un sito nel browser. */
@Composable
fun OpensOutside(modifier: Modifier = Modifier) {
    Icon(
        Icons.AutoMirrored.Filled.OpenInNew,
        contentDescription = str(R.string.opens_website),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.size(TapSignSize),
    )
}

/** Freccia in giù che si gira quando il contenuto è aperto. Grigia nelle righe; in un pulsante ha il colore del testo ([tint]). */
@Composable
fun ExpandArrow(
    open: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    contentDescription: String? = null,
) {
    val angle by animateFloatAsState(if (open) 180f else 0f, tween(200, easing = FastOutSlowInEasing), label = "expandArrow")
    Icon(
        Icons.Filled.ExpandMore,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(TapSignSize).rotate(angle),
    )
}

/**
 * L'invito a toccare dove una freccia non si può mettere: bandiere, monete e medaglie sembrano figure, e "Tap" in una frase
 * grigia non si notava (2026-11-01, mockup approvato). Sempre su una riga sua, con il dito davanti e "**Tap**" nel colore
 * primario.
 */
@Composable
fun TapHint(text: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(
            imageVector = Icons.Outlined.TouchApp,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = markedText(text, SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Misura dei segni di tocco; dove la freccia può mancare si riserva lo stesso spazio, così i numeri non si spostano. */
val TapSignSize = 20.dp
