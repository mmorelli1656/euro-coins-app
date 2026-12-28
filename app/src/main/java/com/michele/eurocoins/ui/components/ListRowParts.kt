package com.michele.eurocoins.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EuroSymbol
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.text.plural

/*
 * Parti comuni alle righe degli elenchi: `CoinRow` (commemorative) e `RegularCoinRow` (Regular Issues) hanno
 * per scelta la stessa misura e lo stesso segnaposto. Prima ognuna aveva una copia di queste costanti e
 * composable: stanno qui perché non possano divergere.
 */

/**
 * Altezza FISSA della card di una riga: miniatura ([ListThumbnailSize]) + 2 dp di margine sopra e sotto + 6 dp di respiro. Con i
 * caratteri grandi cresce quanto basta a una riga piccola (16 sp) e due di titolo (20 sp): a 80 dp il titolo scendeva a una
 * riga, e due "175º anniversario dell…" non si distinguevano. Si moltiplica la scala, senza convertire i 56 sp tutti insieme:
 * Android ingrandisce meno le misure grandi, e la riga restava a 80.
 */
val ListRowHeight: Dp
    @Composable get() = maxOf(80.dp, 56.dp * LocalDensity.current.fontScale + 14.dp)

/**
 * Cerchio lilla un po' più piccolo della foto (62 dp contro 64): a pari riquadro il lilla pieno sembrava più
 * grande della moneta, che nella foto BCE occupa il 97-98% del quadrato.
 */
private val ListPlaceholderSize = 62.dp

/** Il cerchio menta del segnaposto; vuoto mentre la foto arriva. */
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

/** Segnaposto senza foto, o con una foto che non si carica: l'euro pieno sul cerchio menta. */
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

/** "12 coins" in cima a un elenco, o "3 coins found" con una ricerca o un filtro. */
@Composable
fun ListCount(count: Int, filtering: Boolean) {
    Text(
        text = plural(if (filtering) R.plurals.coins_found else R.plurals.coins_count, count),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}
