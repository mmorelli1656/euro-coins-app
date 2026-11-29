package com.michele.eurocoins.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EuroSymbol
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

/*
 * Parti comuni alle righe degli elenchi: `CoinRow` (commemorative) e `RegularCoinRow` (Regular Issues) hanno
 * per scelta la stessa misura e lo stesso segnaposto. Prima ognuna aveva una copia di queste costanti e
 * composable: stanno qui perché non possano divergere.
 */

/** Altezza FISSA della card di una riga: miniatura ([ListThumbnailSize]) + 2 dp di margine sopra e sotto + 6 dp di respiro. */
val ListRowHeight = 80.dp

/**
 * Cerchio lilla un po' più piccolo della foto (62 dp contro 64): a pari riquadro il lilla pieno sembrava più
 * grande della moneta, che nella foto BCE occupa il 97-98% del quadrato.
 */
private val ListPlaceholderSize = 62.dp

/** Il cerchio lilla del segnaposto; vuoto mentre la foto arriva. */
@Composable
fun ListPlaceholderCircle(content: @Composable () -> Unit = {}) {
    Box(
        modifier = Modifier
            .size(ListPlaceholderSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Segnaposto senza foto, o con una foto che non si carica: l'euro pieno sul cerchio lilla. */
@Composable
fun ListEuroPlaceholder() {
    ListPlaceholderCircle {
        Icon(
            imageVector = Icons.Filled.EuroSymbol,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(26.dp),
        )
    }
}
