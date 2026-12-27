package com.michele.eurocoins.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.Coin
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.MintLetterShare
import com.michele.eurocoins.data.displayCountry
import com.michele.eurocoins.data.displayTema
import com.michele.eurocoins.data.mintLetterCity
import com.michele.eurocoins.text.Texts
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.LocalMintLetters
import com.michele.eurocoins.ui.components.LocalProAccess
import com.michele.eurocoins.ui.components.LocalShowMints
import com.michele.eurocoins.ui.components.MintLettersProPrompt
import java.text.NumberFormat

/**
 * Sotto i tre numeri di MINTAGES di una commemorativa: "View by mint" (Pro), che apre le tirature per lettera di
 * zecca (oggi le 5 tedesche). Compare solo se il dato esiste per questa moneta. Senza Pro lo stesso posto ha un
 * pulsante menta con il lucchetto che apre l'invito (2026-10-11, mockup approvato). Stessa posizione e stessa
 * grammatica del "View by year" delle Regular Issues.
 */
@Composable
fun CoinMintLettersEntry(coin: Coin) {
    // "German mints" spento nelle Impostazioni: nessun pulsante, nemmeno quello bloccato con l'invito al Pro.
    if (!LocalShowMints.current) return
    val shares = LocalMintLetters.current.forCommemorative(coin.numistaId, coin.anno)
    if (shares.isEmpty()) return
    val access = LocalProAccess.current
    var open by remember { mutableStateOf(false) }

    if (open) {
        if (access.isPro) {
            CoinMintLettersSheet(coin = coin, shares = shares, onDismiss = { open = false })
        } else {
            MintLettersProPrompt(onDismiss = { open = false }, onGoPro = access.onGoPro)
        }
    }
    Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.Center) {
        if (access.isPro) {
            TextButton(onClick = { open = true }) {
                Text(str(R.string.view_by_mint))
            }
        } else {
            FilledTonalButton(onClick = { open = true }) {
                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(16.dp))
                Text(str(R.string.view_by_mint))
            }
        }
    }
}

/**
 * Bottom sheet di sola lettura (come `RegularMintageHistorySheet`): una riga per lettera con Standard / BU / Proof
 * e il totale in fondo, che coincide con i tre numeri della card (la somma delle lettere è controllata contro
 * `coins.json` in `MintLettersAssetTest`). "—" dove Numista non ha il dato, mai zero.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CoinMintLettersSheet(coin: Coin, shares: List<MintLetterShare>, onDismiss: () -> Unit) {
    val numberFormat = remember { NumberFormat.getIntegerInstance(Texts.locale) }
    fun format(value: Long?) = value?.let(numberFormat::format) ?: NO_VALUE
    fun total(quality: CoinQuality): Long? =
        shares.mapNotNull { it.mintageFor(quality) }.takeIf { it.isNotEmpty() }?.sum()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Text(
                text = str(R.string.mintages_by_mint),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = coin.displayTema(),
                style = sansTitleMedium(),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(
                text = "${coin.displayCountry()} · ${coin.anno}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            MintGridScale {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    HeaderCell(str(R.string.mint), Modifier.width(mintColumnWidth()), center = false)
                    CoinQuality.FINISHES.forEach { HeaderCell(it.label, Modifier.weight(it.columnWeight()), center = true) }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                shares.forEach { share ->
                    ValuesRow(
                        label = {
                            // Colonna della lettera a larghezza FISSA: con "  Città" dopo la lettera, la città partiva
                            // dove finiva la lettera (una "J" è più stretta di una "G") e i nomi non si allineavano.
                            Text(
                                text = share.lettera,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.width(LETTER_COLUMN_WIDTH * LocalDensity.current.fontScale),
                            )
                            mintLetterCity(coin.paese, share.lettera)?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    // "Monaco di Baviera" sta su due righe, sempre. Mai "Monaco" da solo: è il Principato, che ha i suoi euro.
                                    maxLines = 2,
                                )
                            }
                        },
                        values = CoinQuality.FINISHES.map { format(share.mintageFor(it)) },
                        bold = false,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                }
                ValuesRow(
                    label = { Text(str(R.string.total), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold) },
                    values = CoinQuality.FINISHES.map { format(total(it)) },
                    bold = true,
                )
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End).padding(top = 8.dp)) {
                Text(str(R.string.close))
            }
        }
    }
}

/**
 * La tabella segue i caratteri di sistema finché i numeri ci stanno: colonna della zecca, "30.000.000", due "715.000" e il vuoto tra loro
 * chiedono [GRID_WIDTH] a caratteri normali (misurato sul telefono). Se lo spazio è meno i caratteri si fermano prima, uguali in tutta
 * la tabella: a 280 dp, con i caratteri grandi, l'ultima cifra usciva tagliata.
 */
@Composable
private fun MintGridScale(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val fontScale = minOf(density.fontScale, maxWidth / GRID_WIDTH)
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            Column { content() }
        }
    }
}

private val GRID_WIDTH = 300.dp

// Lettera più "Monaco di" (la riga più lunga dopo l'a capo) e un po' di vuoto: di più toglierebbe posto ai numeri.
private val MINT_COLUMN_WIDTH = 88.dp

/** Cresce con i caratteri, o a 1.3 "Monaco di" andrebbe a capo anche lui. */
@Composable
private fun mintColumnWidth(): Dp = MINT_COLUMN_WIDTH * LocalDensity.current.fontScale

// Abbastanza larga per la lettera più larga (D, G) più il vuoto che prima era "  " davanti alla città.
private val LETTER_COLUMN_WIDTH = 24.dp

private fun CoinQuality.columnWeight(): Float = if (this == CoinQuality.STANDARD) 1.3f else 1f

@Composable
private fun HeaderCell(text: String, modifier: Modifier, center: Boolean) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
        modifier = modifier,
    )
}

@Composable
private fun ValuesRow(label: @Composable () -> Unit, values: List<String>, bold: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(modifier = Modifier.width(mintColumnWidth()), verticalAlignment = Alignment.CenterVertically) { label() }
        CoinQuality.FINISHES.forEachIndexed { index, quality ->
            Text(
                text = values[index],
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(quality.columnWeight()),
            )
        }
    }
}
