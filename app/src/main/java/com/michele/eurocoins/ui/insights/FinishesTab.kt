package com.michele.eurocoins.ui.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.displaySourceName
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.CoinCrop
import com.michele.eurocoins.ui.components.CoinCropPhoto
import com.michele.eurocoins.ui.detail.DetailCard
import com.michele.eurocoins.ui.detail.SectionLabel
import com.michele.eurocoins.ui.detail.SourceCredits
import com.michele.eurocoins.ui.detail.SourceItem

/**
 * Scheda "Finishes" di Insights, libera per tutti (2026-12-26): cosa vogliono dire Standard, BU e Proof, le tre parole che
 * il pannello della collezione chiede di scegliere. Le due foto sono della STESSA moneta e della stessa fonte (2 € Vaticano
 * 2026, CFN): due monete diverse, o due luci diverse, non sarebbero un confronto. Niente foto di una Standard: di quella
 * moneta il CFN non ne ha una. Solo finiture: le lettere di zecca si spiegano dove si scelgono (`MintLetterHint`, `EfsHint`).
 */
@Composable
internal fun FinishesTab() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DetailCard {
            InsightsTitle(str(R.string.tab_finishes))
            Text(
                text = str(R.string.finishes_same_coin),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                FinishPhoto(CoinQuality.BU, BU_PHOTO, Modifier.weight(1f))
                FinishPhoto(CoinQuality.PROOF, PROOF_PHOTO, Modifier.weight(1f))
            }
            Text(
                text = str(R.string.finishes_blank),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 14.dp, bottom = 12.dp),
            )
            FinishFacts(
                CoinQuality.STANDARD, str(R.string.finish_standard),
                made = str(R.string.finishes_standard_made), looks = str(R.string.finishes_standard_looks), found = str(R.string.finishes_standard_found),
            )
            FinishFacts(
                CoinQuality.BU, str(R.string.finish_bu),
                made = str(R.string.finishes_bu_made), looks = str(R.string.finishes_bu_looks), found = str(R.string.finishes_bu_found),
            )
            FinishFacts(
                CoinQuality.PROOF, str(R.string.finish_proof),
                made = str(R.string.finishes_proof_made), looks = str(R.string.finishes_proof_looks), found = str(R.string.finishes_proof_found),
            )
        }
        DetailCard {
            SectionLabel(str(R.string.finishes_care))
            Text(
                text = str(R.string.finishes_care_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        val source = displaySourceName("vaticanstate_cfn")
        SourceCredits(
            sources = listOf(
                SourceItem(str(R.string.tab_finishes), "Monnaie de Paris", FINISHES_SOURCE),
                SourceItem(str(R.string.finishes_care), "Royal Canadian Mint", CARE_SOURCE),
                SourceItem(str(R.string.finishes_photo_of, CoinQuality.BU.label), source, BU_PHOTO.page),
                SourceItem(str(R.string.finishes_photo_of, CoinQuality.PROOF.label), source, PROOF_PHOTO.page),
            ),
            licenseLine = str(R.string.finishes_coin),
        )
    }
}

@Composable
private fun FinishPhoto(finish: CoinQuality, photo: CoinCropPhoto, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        CoinCrop(photo, contentDescription = str(R.string.finishes_photo_of, finish.label), modifier = Modifier.fillMaxWidth())
        Text(
            text = finish.label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** Una finitura: le stesse tre domande per tutte (com'è fatta, come si riconosce, dove si trova), così si confrontano. */
@Composable
private fun FinishFacts(finish: CoinQuality, fullName: String, made: String, looks: String, found: String) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    Column(modifier = Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(finish.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.alignByBaseline())
            Text(
                text = fullName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alignByBaseline(),
            )
        }
        FactRow(str(R.string.finishes_made), made)
        FactRow(str(R.string.finishes_looks), looks)
        FactRow(str(R.string.finishes_found), found)
    }
}

@Composable
private fun FactRow(label: String, text: String) {
    // Sei volte l'altezza del testo: con i caratteri grandi la colonna si allarga con l'etichetta, che resta su una riga. Non
    // `84.sp`: da Android 14 le misure grandi in sp non crescono, crescono solo quelle piccole come il testo.
    val textSize = MaterialTheme.typography.bodyMedium.fontSize
    val labelWidth = with(LocalDensity.current) { textSize.toDp() } * 6
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.width(labelWidth).alignByBaseline(),
        )
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).alignByBaseline())
    }
}

// Lette il 2026-12-26: stampi nuovi per le BU, tondelli scelti e coniatura una alla volta per le Proof; bordo e niente pulizia.
// Colpi di pressa e monete al minuto non sono nel testo: le pagine che li davano non si aprivano.
private const val FINISHES_SOURCE = "https://www.monnaiedeparis.fr/fr/institution-nos-savoir-faire-monnaies-en-or-et-en-argent"
private const val CARE_SOURCE = "https://mint.ca/store/mint/learn/caring-for-your-collection-1200006"

// Le foto grandi del CFN (2000×2485): quelle piccole (450 px, moneta di 340) sarebbero sfocate in un cerchio di 150 dp.
// I cerchi stanno qualche pixel dentro il bordo misurato della moneta: sul bordo giusto resterebbe un filo bianco del foglio.
private val BU_PHOTO = CoinCropPhoto("https://www.cfn.va/5853-large_default/a.jpg", 2000f, 2485f, centerX = 1007f, centerY = 1270f, radius = 743f)
private val PROOF_PHOTO = CoinCropPhoto("https://www.cfn.va/6026-large_default/a.jpg", 2000f, 2485f, centerX = 1000f, centerY = 1242f, radius = 746f)
