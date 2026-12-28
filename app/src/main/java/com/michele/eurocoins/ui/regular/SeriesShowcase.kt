package com.michele.eurocoins.ui.regular

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EuroSymbol
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.seriesTitle
import com.michele.eurocoins.photos.ThumbnailStyle
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.CoinProgressRing
import com.michele.eurocoins.ui.components.CoinTileShape
import com.michele.eurocoins.ui.components.ShrinkingText
import com.michele.eurocoins.ui.components.coinShadow
import com.michele.eurocoins.ui.components.coinTileColor
import com.michele.eurocoins.ui.components.onCoinTileColor
import com.michele.eurocoins.ui.home.ShowcaseCoin
import com.michele.eurocoins.ui.theme.GoldDark
import com.michele.eurocoins.ui.theme.VerdigrisDark

/**
 * La vetrina delle serie di un paese: una scheda verde come quelle della Home con il 2 euro di ogni serie, grande, dentro
 * l'anello delle monete possedute. Le monete sono le protagoniste (richiesta del proprietario, 2026-12-28): nelle schede larghe
 * di prima erano piccole e in alto, e con 2 serie la pagina era quasi tutta testo. Il tocco apre le 8 monete della serie. La
 * scheda può essere più alta del contenuto (`ShowcaseStack`): le monete restano al centro e della stessa misura.
 */
@Composable
internal fun SeriesShowcase(series: List<SeriesUiState>, onSeriesClick: (Int) -> Unit, modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val fill = coinTileColor(dark)
    val ink = onCoinTileColor(dark)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(CoinTileShape)
            .background(fill)
            .padding(horizontal = 4.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        val columns = showcaseColumns(series.size, maxWidth)
        val cell = maxWidth / columns
        // Con due righe di monete larghe (3 o 4 serie) la misura massima è più piccola, o la pagina scorrerebbe.
        val ring = minOf(cell - 8.dp, if (columns == 2 && series.size > 2) 135.dp else 163.dp)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (row in series.chunked(columns)) {
                // Una riga non piena sta al centro.
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    for (item in row) {
                        key(item.series.ordineCronologico) {
                            ShowcaseSeries(item, ring, fill, ink, Modifier.width(cell)) { onSeriesClick(item.number) }
                        }
                    }
                }
            }
        }
    }
}

/** Monete per riga: due, o tre dalle 5 serie in su (il Vaticano, 6). Sui tablet tutte in una riga. */
private fun showcaseColumns(count: Int, width: Dp): Int = when {
    width >= 560.dp -> count
    count > 4 -> 3
    else -> 2
}

@Composable
private fun ShowcaseSeries(series: SeriesUiState, ring: Dp, fill: Color, ink: Color, modifier: Modifier, onClick: () -> Unit) {
    val style = MaterialTheme.typography.bodyMedium
    val soft = ink.copy(alpha = 0.8f)
    val progress = series.progress
    val spoken = str(R.string.progress_collected, progress.owned, progress.total)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(ring), contentAlignment = Alignment.Center) {
            CoinProgressRing(
                progress = progress,
                color = VerdigrisDark,
                trackColor = ink.copy(alpha = 0.22f),
                // Attorno alle monete più piccole un anello più sottile, o peserebbe sulla foto.
                weight = (ring / 160.dp).coerceIn(0.7f, 1f),
                modifier = Modifier.fillMaxSize(),
            )
            Box(modifier = Modifier.coinShadow()) {
                ShowcaseCoin(
                    urls = listOfNotNull(series.denominations.firstOrNull()?.image?.urlImmagineFonte),
                    dataReady = true,
                    size = ring * COIN_IN_RING,
                    // Pieno e non trasparente: senza foto si vedrebbe l'ombra che c'è sotto.
                    tint = ink.copy(alpha = 0.12f).compositeOver(fill),
                    onLoaded = {},
                    fallback = { MissingPhoto(iconSize = ring * 0.3f) },
                    style = ThumbnailStyle.HOME_REGULAR,
                )
            }
        }
        ShrinkingText(
            seriesTitle(series.number),
            style = MaterialTheme.typography.titleMedium.copy(color = ink),
            modifier = Modifier.padding(top = 8.dp),
        )
        series.period.label?.let { ShrinkingText(it, style = style.copy(color = soft)) }
        ShrinkingText(
            "${progress.owned} / ${progress.total}",
            style = style.copy(color = ink),
            modifier = Modifier.semantics { contentDescription = spoken },
        )
    }
}

/** L'euro d'oro delle liste, in grande: foto mai scaricata e niente rete. Su questo verde l'oro è quello del tema scuro. */
@Composable
private fun MissingPhoto(iconSize: Dp) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Icon(Icons.Filled.EuroSymbol, contentDescription = null, tint = GoldDark, modifier = Modifier.size(iconSize))
    }
}

/** Il diametro della moneta rispetto all'anello: in mezzo resta un filo di verde anche dove l'onda rientra. */
private const val COIN_IN_RING = 0.8f
