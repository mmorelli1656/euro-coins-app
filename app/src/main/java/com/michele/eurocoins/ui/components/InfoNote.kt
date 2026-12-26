package com.michele.eurocoins.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp

/**
 * Nota informativa: testo grigio piccolo, senza riquadro né simbolo. Dice un fatto ("dati in arrivo", "tirature non
 * disponibili"), non un errore. Fino al 2026-12-26 aveva una "i" verde davanti, la stessa di `EfsHint` che invece si
 * tocca: la "i" resta solo dove apre una spiegazione. Testo corto, una riga.
 */
@Composable
fun InfoNote(text: String, modifier: Modifier = Modifier, textAlign: TextAlign = TextAlign.Start) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = textAlign,
        modifier = modifier,
    )
}
