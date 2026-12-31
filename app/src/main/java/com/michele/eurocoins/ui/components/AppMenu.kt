package com.michele.eurocoins.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/**
 * Il riquadro che si apre accanto a ciò che si è toccato: va messo in un `Box` con il suo pulsante. [onClosed] arriva quando è sparito del
 * tutto: chi apre una pagina la apre lì, o la chiusura e la pagina nuova si disegnano insieme e il passaggio va a scatti (2026-12-31).
 */
@Composable
fun AppMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    onClosed: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    val closed by rememberUpdatedState(onClosed)
    // Il contenuto esiste dall'inizio dell'apertura alla fine della chiusura: nessuna durata da indovinare.
    var shown by remember { mutableStateOf(false) }
    var wasShown by remember { mutableStateOf(false) }
    LaunchedEffect(shown) {
        if (wasShown && !shown) closed()
        wasShown = shown
    }
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = shape,
        // Nello scuro `surface` è lo stesso fondo delle card su cui il riquadro si apre: più chiaro, e con un filo di bordo.
        containerColor = if (dark) colors.surfaceContainerHighest else colors.surface,
        border = BorderStroke(1.dp, if (dark) colors.outline else colors.outlineVariant),
    ) {
        DisposableEffect(Unit) {
            shown = true
            onDispose { shown = false }
        }
        content()
    }
}
