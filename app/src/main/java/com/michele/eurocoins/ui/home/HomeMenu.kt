package com.michele.eurocoins.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.LocalProAccess
import com.michele.eurocoins.ui.components.ProPill
import com.michele.eurocoins.ui.theme.Motion

/**
 * Il menu: i nomi delle pagine in un riquadro sotto il suo pulsante, che intanto è menta. Prima era un pannello dal basso (2026-12-31): si toccava
 * in alto e la risposta arrivava dall'altra parte dello schermo, lo stesso difetto già tolto dalla scelta della serie.
 *
 * Non è un `DropdownMenu` ([com.michele.eurocoins.ui.components.AppMenu]): quello si chiude con un tempo suo. Insieme alla pagina nuova andava a
 * scatti, prima della pagina nuova si vedevano due movimenti e un'attesa. Qui la scelta apre subito la pagina e il riquadro, che è una
 * finestra a parte, sfuma con [pageAlpha]: la stessa dissolvenza della Home che se ne va.
 */
@Composable
internal fun HomeMenu(pageAlpha: () -> Float, onStatisticsClick: () -> Unit, onInsightsClick: () -> Unit, onSettingsClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    // Scelta una voce il menu resta com'è e se ne va con la pagina; un secondo tocco non ne apre un'altra.
    var chosen by remember { mutableStateOf(false) }
    val opening = remember { Animatable(0f) }
    LaunchedEffect(open) { opening.animateTo(if (open) 1f else 0f, tween(Motion.SHORT, easing = Motion.Standard)) }
    // Sfumato del tutto, il riquadro va tolto: anche invisibile si prenderebbe i tocchi della pagina nuova.
    val shown by remember { derivedStateOf { (open || opening.value > 0f) && !(chosen && pageAlpha() == 0f) } }

    // In un cerchio tonale (restyling A, 2026-12-19): libera sulla barra l'icona sembrava una decorazione. La menta vuol dire "scelto".
    val colors = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = if (open) scheme.secondaryContainer else scheme.surface,
        contentColor = if (open) scheme.onSecondaryContainer else scheme.onSurface,
    )
    Box(modifier = Modifier.padding(end = 8.dp)) {
        FilledTonalIconButton(onClick = { open = true }, colors = colors) {
            Icon(Icons.Filled.Menu, contentDescription = str(R.string.menu))
        }
        if (shown) {
            Popup(
                popupPositionProvider = UnderTheButton,
                onDismissRequest = { if (!chosen) open = false },
                properties = PopupProperties(focusable = true),
            ) {
                val dark = scheme.surface.luminance() < 0.5f
                Surface(
                    // L'angolo sotto il pulsante è quasi vivo: dice da dove è uscito.
                    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 6.dp, bottomEnd = 18.dp, bottomStart = 18.dp),
                    color = if (dark) scheme.surfaceContainerHighest else scheme.surface,
                    border = BorderStroke(1.dp, if (dark) scheme.outline else scheme.outlineVariant),
                    modifier = Modifier.graphicsLayer {
                        alpha = opening.value * pageAlpha()
                        scaleX = 0.8f + 0.2f * opening.value
                        scaleY = scaleX
                        transformOrigin = TransformOrigin(1f, 0f)
                    },
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp).width(IntrinsicSize.Max).widthIn(min = 184.dp)) {
                        fun choose(page: () -> Unit) {
                            if (chosen || !open) return
                            chosen = true
                            page()
                        }
                        val locked = !LocalProAccess.current.isPro
                        Entry(Icons.Outlined.BarChart, str(R.string.pro_statistics), trailing = if (locked) ({ ProPill() }) else null) { choose(onStatisticsClick) }
                        Entry(Icons.AutoMirrored.Outlined.MenuBook, str(R.string.insights)) { choose(onInsightsClick) }
                        Entry(Icons.Outlined.Settings, str(R.string.settings)) { choose(onSettingsClick) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Entry(icon: ImageVector, title: String, trailing: @Composable (() -> Unit)? = null, onClick: () -> Unit) = DropdownMenuItem(
    text = { Text(title, style = MaterialTheme.typography.bodyLarge) },
    leadingIcon = { Icon(icon, contentDescription = null) },
    trailingIcon = trailing,
    onClick = onClick,
    contentPadding = PaddingValues(horizontal = 16.dp),
)

/** Sotto il pulsante, con i bordi destri allineati. */
private object UnderTheButton : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize) =
        IntOffset((anchorBounds.right - popupContentSize.width).coerceAtLeast(0), anchorBounds.bottom)
}
