package com.michele.eurocoins.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.launch

private val PillShape = RoundedCornerShape(50)

// Tema chiaro: traccia un filo più scura della `surfaceContainerHighest`, così la pillola bianca si stacca anche sulle card
// bianche. Si ricava dal tema in uso (con la palette dell'app viene DCE1DB) e non da un colore fisso: nella schermata
// "Widget" con i colori del telefono la traccia restava verde.
private const val LIGHT_TRACK_SHADE = 0.04f
private val ShadowNear = Color(0x1F0E1A14)
private val ShadowFar = Color(0x0F0E1A14)

/**
 * Selettore a segmenti dell'app (restyling, 2026-12-19, variante A del mockup "controlli"): una traccia piena senza
 * bordi né divisori e una pillola MENTA che scorre sulla voce scelta (menta = "scelto" in tutta l'app, come i chip del
 * filtro). Sostituisce il `SegmentedButton` di Material a caselle bordate, che dava l'aria del 2018.
 *
 * **Nel tema CHIARO la pillola è bianca con un'ombra morbida** su una traccia un po' più scura (2026-12-19, dopo la prova
 * sul telefono): la menta `D3E8DC` sulla traccia `E4E9E3` quasi non si vedeva e la scelta si leggeva solo dal testo. Nello
 * scuro resta menta: lì si stacca bene.
 *
 * Con [position] (le schede che si cambiano con uno swipe) la pillola non ha una molla sua: segue il valore, letto nel
 * disegno, e sta tra i due segmenti vicini in proporzione (2026-12-25).
 *
 * La pillola si disegna dietro i segmenti (`drawBehind`, letta nella fase di disegno: niente ricomposizione mentre
 * scorre) sulla posizione misurata di ogni segmento, quindi funziona anche con larghezze diverse ([weights]). Alla
 * prima misura sta già al suo posto (nessuna animazione d'apertura); dopo scorre con una molla smorzata.
 */
@Composable
fun PillSegmentedRow(
    count: Int,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    weights: List<Float>? = null,
    /** Posizione continua della pillola (indice con la virgola), per seguire il dito; null = scorre da sola su [selectedIndex]. */
    position: (() -> Float)? = null,
    label: @Composable (index: Int, selected: Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val bounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val x = remember { Animatable(0f) }
    val w = remember { Animatable(0f) }
    var placed by remember { mutableStateOf(false) }
    val target = bounds[selectedIndex]
    LaunchedEffect(target) {
        val (tx, tw) = target ?: return@LaunchedEffect
        if (!placed) {
            x.snapTo(tx); w.snapTo(tw); placed = true
        } else {
            val spec = spring<Float>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
            launch { x.animateTo(tx, spec) }
            w.animateTo(tw, spec)
        }
    }
    val light = colors.background.luminance() > 0.5f
    val track = if (light) {
        colors.onSurface.copy(alpha = LIGHT_TRACK_SHADE).compositeOver(colors.surfaceContainerHighest)
    } else {
        colors.surfaceContainerHighest
    }
    val thumb = if (light) colors.surface else colors.secondaryContainer
    val selectedText = if (light) colors.onSurface else colors.onSecondaryContainer
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(PillShape)
            .background(track)
            .padding(3.dp)
            .drawBehind {
                // Prima della prima animazione la pillola sta direttamente sulla misura: nessun fotogramma senza scelta.
                val (px, pw) = when {
                    position != null -> {
                        val at = position().coerceIn(0f, (count - 1).toFloat())
                        val from = bounds[at.toInt()] ?: return@drawBehind
                        val to = bounds[at.toInt() + 1] ?: from
                        val t = at - at.toInt()
                        lerp(from.first, to.first, t) to lerp(from.second, to.second, t)
                    }
                    placed -> x.value to w.value
                    else -> bounds[selectedIndex] ?: return@drawBehind
                }
                val radius = CornerRadius(size.height / 2)
                if (light) {
                    // Ombra finta in due strati (niente `shadow()` di sistema: andrebbe su un layer per segmento e scorrerebbe male).
                    drawRoundRect(ShadowFar, Offset(px - 1f, 2.dp.toPx()), Size(pw + 2f, size.height), radius)
                    drawRoundRect(ShadowNear, Offset(px, 1.dp.toPx()), Size(pw, size.height), radius)
                }
                drawRoundRect(
                    color = thumb,
                    topLeft = Offset(px, 0f),
                    size = Size(pw, size.height),
                    cornerRadius = radius,
                )
            }
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (index in 0 until count) {
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(weights?.getOrNull(index) ?: 1f)
                    .heightIn(min = 40.dp)
                    .onPlaced { bounds[index] = it.positionInParent().x to it.size.width.toFloat() }
                    .clip(PillShape)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides if (selected) selectedText else colors.onSurfaceVariant,
                ) {
                    ProvideTextStyle(
                        MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                        ),
                    ) { label(index, selected) }
                }
            }
        }
    }
}

/** [PillSegmentedRow] per il caso comune: un'etichetta di testo per opzione. */
@Composable
fun <T> PillSegmented(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    weights: List<Float>? = null,
    position: (() -> Float)? = null,
) {
    PillSegmentedRow(
        count = options.size,
        selectedIndex = options.indexOf(selected),
        onSelect = { onSelect(options[it]) },
        modifier = modifier,
        weights = weights,
        position = position,
    ) { index, _ ->
        // Su uno schermo piccolo con i caratteri grandi "Commemorative" usciva tagliata: si rimpicciolisce.
        ShrinkingText(label(options[index]), style = LocalTextStyle.current.copy(color = LocalContentColor.current))
    }
}
