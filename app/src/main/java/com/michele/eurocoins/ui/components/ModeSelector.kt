package com.michele.eurocoins.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Selettore delle schede di un catalogo: Years / Countries / All (Commemorative) e Values / Countries / All
 * (Regular Issues). Prima ognuna delle due schermate aveva una copia identica.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ModeSelector(
    modes: List<T>,
    selected: T,
    label: (T) -> String,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        modes.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = selected == mode,
                onClick = { onSelected(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                // Nessuna spunta: spostava l'etichetta fuori centro (come nei selettori di Impostazioni).
                icon = {},
                label = { Text(label(mode)) },
            )
        }
    }
}
