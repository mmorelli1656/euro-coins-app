package com.michele.eurocoins.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Selettore delle schede di un catalogo: Years / Countries / All (Commemorative) e Values / Countries / All
 * (Regular Issues). Prima ognuna delle due schermate aveva una copia identica. Dal 2026-12-19 è il selettore a
 * pillola che scorre ([PillSegmented]), non più il `SegmentedButton` bordato di Material.
 */
@Composable
fun <T> ModeSelector(
    modes: List<T>,
    selected: T,
    label: (T) -> String,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    position: (() -> Float)? = null,
) {
    PillSegmented(options = modes, selected = selected, label = label, onSelect = onSelected, modifier = modifier, position = position)
}
