package com.michele.eurocoins.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/** Il riquadro che si apre accanto a ciò che si è toccato: va messo in un `Box` con il suo pulsante. */
@Composable
fun AppMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = shape,
        // Nello scuro `surface` è lo stesso fondo delle card su cui il riquadro si apre: più chiaro, e con un filo di bordo.
        containerColor = if (dark) colors.surfaceContainerHighest else colors.surface,
        border = BorderStroke(1.dp, if (dark) colors.outline else colors.outlineVariant),
        content = content,
    )
}
