package com.michele.eurocoins.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.mintLetterCity
import com.michele.eurocoins.data.mintLettersFor
import com.michele.eurocoins.text.markedText
import com.michele.eurocoins.text.str

/** L'unico paese con una spiegazione: la foto e il testo sono delle monete tedesche. */
private const val GERMANY = "Germania"

/**
 * Sotto i chip della zecca (Germania): "Look for the letter on the coin · Where?" apre la foto di una lettera da vicino e
 * l'elenco lettera-città (2026-12-26, mockup approvato). Stessa riga di [EfsHint]. **Si apre anche senza Pro**: è una
 * spiegazione; registrare la zecca resta del Pro.
 */
@Composable
fun MintLetterHint(paese: String, selected: String) {
    if (paese != GERMANY) return
    var open by remember { mutableStateOf(false) }
    if (open) MintLetterInfoDialog(selected = selected, onDismiss = { open = false })
    HintRow(
        text = AnnotatedString(str(R.string.mint_look)),
        question = str(R.string.mint_look_where),
        onClickLabel = str(R.string.mint_look_label),
        onClick = { open = true },
    )
}

/**
 * La foto è della 1 € e la frase parla solo di quella: sulle commemorative la lettera può stare altrove, e il dato di dove
 * non c'è. La riga della zecca scelta ([selected]) è evidenziata, come il taglio in [EfsInfoDialog].
 */
@Composable
private fun MintLetterInfoDialog(selected: String, onDismiss: () -> Unit) {
    AlertDialog(
        containerColor = MaterialTheme.colorScheme.surface,
        onDismissRequest = onDismiss,
        title = { DialogTitle(str(R.string.mint_info_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DialogPhoto(GERMAN_LETTER_PHOTO, contentDescription = str(R.string.mint_info_photo))
                Text(markedText(str(R.string.mint_info_text)))
                val shape = RoundedCornerShape(12.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), shape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    mintLettersFor(GERMANY).forEach { letter ->
                        val current = letter == selected
                        val color = if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(letter, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = color)
                            Text(
                                text = mintLetterCity(GERMANY, letter).orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (current) FontWeight.Medium else FontWeight.Normal,
                                color = if (current) color else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                DialogPhotoCredit(author = str(R.string.source_ecb), photo = GERMAN_LETTER_PHOTO, license = null)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(str(R.string.got_it)) } },
    )
}

/** La 1 € tedesca del 2002 della BCE (540×540), sulla "D" accanto all'anno. */
private val GERMAN_LETTER_PHOTO = CoinCropPhoto(
    url = "https://www.ecb.europa.eu/euro/coins/common/shared/img/de/Germany_1euro.jpg",
    width = 540f, height = 540f, centerX = 312f, centerY = 425f, radius = 68f,
)
