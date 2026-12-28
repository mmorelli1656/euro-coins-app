package com.michele.eurocoins.ui.detail

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str

/** Sotto questa misura la moneta non è più la protagonista: piuttosto resta intera e si scorre. */
internal val MIN_HERO_PHOTO = 180.dp

/**
 * Il lato della foto del dettaglio: [full] (tutta la larghezza), oppure quanto basta perché subito sotto si veda senza
 * scorrere il pulsante "Aggiungi" o la riga "In collezione". [others] è l'altezza di tutto il resto, dal bordo in alto della
 * pagina fino a sotto quella riga. Se nemmeno [MIN_HERO_PHOTO] basta (titolo lunghissimo con i caratteri grandi) la foto resta intera.
 */
internal fun heroPhotoSize(full: Dp, viewport: Dp, others: Dp): Dp {
    val room = viewport - others
    return when {
        room >= full -> full
        room >= MIN_HERO_PHOTO -> room
        else -> full
    }
}

/**
 * [heroPhotoSize] per la pagina di una moneta larga [pageWidth] e alta [pageHeight]. Dipende solo dallo schermo e dal [title],
 * mai dalla foto che arriva né dalla collezione: aggiungendo o rimuovendo la moneta la foto non cambia misura.
 */
@Composable
internal fun rememberHeroPhotoSize(title: String, pageWidth: Dp, pageHeight: Dp): Dp {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val titleStyle = sansTitleMedium().copy(fontWeight = FontWeight.Bold)
    val buttonStyle = MaterialTheme.typography.labelLarge
    val buttonText = str(R.string.add_to_collection)
    val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return remember(title, buttonText, titleStyle, buttonStyle, density, pageWidth, pageHeight, navigationBar) {
        fun textHeight(text: String, style: androidx.compose.ui.text.TextStyle, width: Dp): Dp = with(density) {
            measurer.measure(text, style, constraints = Constraints(maxWidth = width.coerceAtLeast(1.dp).roundToPx())).size.height.toDp()
        }
        // Le misure di `CoinHero` e di `AddToCollectionButton`: margini della pagina 16, della card 12, del titolo 4.
        val titleHeight = textHeight(title, titleStyle, pageWidth - 64.dp)
        val button = (textHeight(buttonText, buttonStyle, pageWidth - 104.dp) + 16.dp).coerceAtLeast(48.dp)
        val others = 8.dp + 12.dp + 8.dp + titleHeight + 16.dp + 12.dp + button + 8.dp + navigationBar
        heroPhotoSize(full = pageWidth - 56.dp, viewport = pageHeight, others = others)
    }
}
