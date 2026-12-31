package com.michele.eurocoins.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.LocalProAccess
import com.michele.eurocoins.ui.components.ProPill
import com.michele.eurocoins.ui.theme.Motion
import kotlinx.coroutines.delay

/** Dopo quanto il menu di una Home che se n'è andata si considera chiuso: lei è già sfumata, e se si torna subito non lo si ritrova aperto. */
private const val FORGET_AFTER_MS = 400L

/** Il menu della Home, diviso tra il suo pulsante (nella barra) e il riquadro (sopra tutta la pagina). */
@Stable
internal class HomeMenuState {
    var open by mutableStateOf(false)

    /** Scelta una voce il menu resta com'è e se ne va con la pagina; un secondo tocco non ne apre un'altra. */
    var chosen by mutableStateOf(false)

    /** Dov'è il pulsante nella schermata. */
    var button by mutableStateOf(Rect.Zero)

    /** 0 = chiuso, 1 = aperto. */
    val opening = Animatable(0f)
}

@Composable
internal fun HomeMenuButton(state: HomeMenuState) {
    val scheme = MaterialTheme.colorScheme
    FilledTonalIconButton(
        onClick = { state.open = true },
        // In un cerchio tonale (restyling A, 2026-12-19): libera sulla barra l'icona sembrava una decorazione. La menta vuol dire "scelto".
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = if (state.open) scheme.secondaryContainer else scheme.surface,
            contentColor = if (state.open) scheme.onSecondaryContainer else scheme.onSurface,
        ),
        modifier = Modifier.padding(end = 8.dp).onGloballyPositioned { state.button = it.boundsInRoot() },
    ) {
        Icon(Icons.Filled.Menu, contentDescription = str(R.string.menu))
    }
}

/**
 * Il riquadro del menu: i nomi delle pagine sotto il pulsante, che intanto è menta. Prima era un pannello dal basso (2026-12-31): si toccava in
 * alto e la risposta arrivava dall'altra parte dello schermo, lo stesso difetto già tolto dalla scelta della serie.
 *
 * Va disegnato DENTRO la Home, sopra lo `Scaffold`, mai in una finestra sua (`DropdownMenu`, `Popup`): una finestra sfuma per conto suo, e
 * mentre diventava trasparente sotto ricompariva la Home. Così la pagina che se ne va è una sola immagine, menu compreso.
 */
@Composable
internal fun HomeMenuPanel(state: HomeMenuState, onStatisticsClick: () -> Unit, onInsightsClick: () -> Unit, onSettingsClick: () -> Unit) {
    LaunchedEffect(state.open) { state.opening.animateTo(if (state.open) 1f else 0f, tween(Motion.SHORT, easing = Motion.Standard)) }
    LaunchedEffect(state.chosen) {
        if (!state.chosen) return@LaunchedEffect
        delay(FORGET_AFTER_MS)
        state.opening.snapTo(0f)
        state.open = false
        state.chosen = false
    }
    // Non `InterceptBack`: funziona con il gesto "indietro" tra le pagine, che nella Home, la prima, è spento. Qui questo è l'unico gestore.
    BackHandler(enabled = state.open && !state.chosen) { state.open = false }
    if (!state.open && state.opening.value == 0f) return

    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.5f
    val closeText = str(R.string.close)
    val menuText = str(R.string.menu)
    fun close() {
        if (!state.chosen) state.open = false
    }
    Box(modifier = Modifier.fillMaxSize()) {
        // Un tocco fuori lo chiude, e non fa altro: la scheda sotto il dito non si apre.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .semantics {
                    contentDescription = closeText
                    onClick { close(); true }
                }
                .pointerInput(state) {
                    awaitEachGesture {
                        awaitFirstDown().consume()
                        close()
                    }
                },
        )
        Surface(
            // L'angolo sotto il pulsante è quasi vivo: dice da dove è uscito.
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 6.dp, bottomEnd = 18.dp, bottomStart = 18.dp),
            color = if (dark) scheme.surfaceContainerHighest else scheme.surface,
            border = BorderStroke(1.dp, if (dark) scheme.outline else scheme.outlineVariant),
            modifier = Modifier
                .layout { measurable, constraints ->
                    val panel = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                    layout(panel.width, panel.height) {
                        panel.place((state.button.right.toInt() - panel.width).coerceAtLeast(0), state.button.bottom.toInt())
                    }
                }
                .graphicsLayer {
                    alpha = state.opening.value
                    scaleX = 0.8f + 0.2f * state.opening.value
                    scaleY = scaleX
                    transformOrigin = TransformOrigin(1f, 0f)
                }
                .semantics { paneTitle = menuText },
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp).width(IntrinsicSize.Max).widthIn(min = 184.dp)) {
                fun choose(page: () -> Unit) {
                    if (state.chosen || !state.open) return
                    state.chosen = true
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

@Composable
private fun Entry(icon: ImageVector, title: String, trailing: @Composable (() -> Unit)? = null, onClick: () -> Unit) = DropdownMenuItem(
    text = { Text(title, style = MaterialTheme.typography.bodyLarge) },
    leadingIcon = { Icon(icon, contentDescription = null) },
    trailingIcon = trailing,
    onClick = onClick,
    contentPadding = PaddingValues(horizontal = 16.dp),
)
