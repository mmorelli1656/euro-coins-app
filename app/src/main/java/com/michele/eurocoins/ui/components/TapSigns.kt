package com.michele.eurocoins.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * I segni che dicono "qui si tocca" (2026-12-26), uguali in tutta l'app: prima c'erano due frecce diverse in tre colori.
 * Una riga che apre un'altra pagina o un pannello ha SEMPRE questa, a destra, e nient'altro ce l'ha.
 */
@Composable
fun OpensArrow(modifier: Modifier = Modifier) {
    Icon(
        Icons.Filled.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.size(TapSignSize),
    )
}

/** Misura dei segni di tocco; dove la freccia può mancare si riserva lo stesso spazio, così i numeri non si spostano. */
val TapSignSize = 20.dp
