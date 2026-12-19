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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private val PillShape = RoundedCornerShape(50)

/**
 * Selettore a segmenti dell'app (restyling, 2026-12-19, variante A del mockup "controlli"): una traccia piena senza
 * bordi né divisori e una pillola MENTA che scorre sulla voce scelta (menta = "scelto" in tutta l'app, come i chip del
 * filtro). Sostituisce il `SegmentedButton` di Material a caselle bordate, che dava l'aria del 2018. Scartata la pillola
 * bianca (variante B): un secondo modo di dire "scelto", e nel chiaro si staccava poco dalla traccia.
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
    val thumb = colors.secondaryContainer
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(PillShape)
            .background(colors.surfaceContainerHighest)
            .padding(3.dp)
            .drawBehind {
                // Prima della prima animazione la pillola sta direttamente sulla misura: nessun fotogramma senza scelta.
                val (px, pw) = if (placed) x.value to w.value else (bounds[selectedIndex] ?: return@drawBehind)
                drawRoundRect(
                    color = thumb,
                    topLeft = Offset(px, 0f),
                    size = Size(pw, size.height),
                    cornerRadius = CornerRadius(size.height / 2),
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
                    LocalContentColor provides if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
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
) {
    PillSegmentedRow(
        count = options.size,
        selectedIndex = options.indexOf(selected),
        onSelect = { onSelect(options[it]) },
        modifier = modifier,
        weights = weights,
    ) { index, _ -> Text(label(options[index]), maxLines = 1) }
}
