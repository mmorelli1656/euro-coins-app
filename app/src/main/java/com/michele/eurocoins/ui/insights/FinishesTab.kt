package com.michele.eurocoins.ui.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.displaySourceName
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.CoinCrop
import com.michele.eurocoins.ui.components.CoinCropPhoto
import com.michele.eurocoins.ui.detail.DetailCard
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
                text = str(R.string.finishes_proof_dark),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
            )
            FinishRow(CoinQuality.STANDARD, str(R.string.finishes_standard_text))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            FinishRow(CoinQuality.BU, str(R.string.finishes_bu_text))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            FinishRow(CoinQuality.PROOF, str(R.string.finishes_proof_text))
        }
        val source = displaySourceName("vaticanstate_cfn")
        SourceCredits(
            sources = listOf(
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

@Composable
private fun FinishRow(finish: CoinQuality, text: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Text(finish.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

// Le foto grandi del CFN (2000×2485): quelle piccole (450 px, moneta di 340) sarebbero sfocate in un cerchio di 150 dp.
// I cerchi stanno qualche pixel dentro il bordo misurato della moneta: sul bordo giusto resterebbe un filo bianco del foglio.
private val BU_PHOTO = CoinCropPhoto("https://www.cfn.va/5853-large_default/a.jpg", 2000f, 2485f, centerX = 1007f, centerY = 1270f, radius = 743f)
private val PROOF_PHOTO = CoinCropPhoto("https://www.cfn.va/6026-large_default/a.jpg", 2000f, 2485f, centerX = 1000f, centerY = 1242f, radius = 746f)
