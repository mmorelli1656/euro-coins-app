package com.michele.eurocoins.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.ui.theme.InkDark
import com.michele.eurocoins.ui.theme.TileDark

// La scheda verde con le monete in primo piano: le due della Home e la vetrina delle serie di un paese (SeriesShowcase).

internal val CoinTileShape = RoundedCornerShape(22.dp)

@Composable
internal fun coinTileColor(dark: Boolean): Color = if (dark) TileDark else MaterialTheme.colorScheme.primary

/** I testi sopra [coinTileColor]. */
@Composable
internal fun onCoinTileColor(dark: Boolean): Color = if (dark) InkDark else MaterialTheme.colorScheme.onPrimary

/**
 * Ombra morbida sotto una moneta della fascia (variante B del 2026-12-20): le monete sembrano appoggiate sulla scheda,
 * non incollate. Disegnata a mano (sfumatura radiale nera, spostata in basso) e non con `Modifier.shadow`: l'ombra
 * di sistema dipende dalla luce del dispositivo e sul verde scuro quasi non si vede. Il centro dell'ombra sta sotto la
 * moneta: si vede solo l'alone che esce in basso. La moneta seguente, disegnata dopo, getta l'ombra sul bordo della
 * precedente, come in una pila vera.
 */
internal fun Modifier.coinShadow(): Modifier = drawBehind {
    val r = size.minDimension / 2f
    val center = Offset(size.width / 2f, size.height / 2f + r * CoinShadowDrop)
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color.Black.copy(alpha = CoinShadowAlpha),
            0.80f to Color.Black.copy(alpha = CoinShadowAlpha),
            1f to Color.Transparent,
            center = center,
            radius = r * CoinShadowSpread,
        ),
        radius = r * CoinShadowSpread,
        center = center,
    )
}

/** Ombra delle monete: spostamento in basso e raggio rispetto al raggio della moneta, opacità al centro. */
private const val CoinShadowDrop = 0.14f
private const val CoinShadowSpread = 1.12f
private const val CoinShadowAlpha = 0.34f
