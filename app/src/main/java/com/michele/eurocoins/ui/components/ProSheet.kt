package com.michele.eurocoins.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.pro.ProState
import com.michele.eurocoins.data.pro.canUnlock
import com.michele.eurocoins.data.pro.note
import com.michele.eurocoins.data.pro.unlockLabel
import com.michele.eurocoins.text.str

/**
 * Il pannello che dice cosa include il Pro, e l'UNICO posto da cui si compra (2026-12-26, approvato dopo tre mockup).
 * Uno solo per tutta l'app: sta in `MainActivity`, sopra la navigazione, e lo aprono la scheda delle Impostazioni e ogni
 * "Go Pro" ([ProAccess.onGoPro]) senza lasciare la schermata in cui si è.
 *
 * La riga sotto il pulsante è "Pay once, keep it forever" finché non c'è un esito da dire (pagamento in attesa, Play non
 * raggiungibile): il messaggio prende il suo posto, così si legge accanto al pulsante toccato e il pannello non salta.
 * A caratteri grandi scorrono le righe, il pulsante resta fermo. Con il Pro attivo il pannello si chiude da solo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProSheet(state: ProState, onUnlock: () -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    LaunchedEffect(state.isPro) {
        if (state.isPro) {
            try {
                sheetState.hide()
            } finally {
                onDismiss()
            }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                Text(
                    "Euro Coins Pro",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 6.dp).semantics { heading() },
                )
                ProFeatureRow(Icons.Outlined.BarChart, str(R.string.pro_statistics), str(R.string.pro_statistics_text))
                ProFeatureRow(Icons.Outlined.ContentCopy, str(R.string.pro_duplicates), str(R.string.pro_duplicates_text))
                ProFeatureRow(Icons.Outlined.Factory, str(R.string.pro_mints), str(R.string.pro_mints_text))
                ProFeatureRow(Icons.Outlined.TableView, str(R.string.pro_csv_title), str(R.string.pro_csv_row_text))
                ProFeatureRow(Icons.Outlined.VolunteerActivism, str(R.string.pro_support), str(R.string.pro_support_text))
            }
            Button(
                onClick = onUnlock,
                enabled = state.canUnlock,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            ) {
                Text(unlockLabel(state.price), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
            }
            val note = state.note
            Text(
                text = note ?: str(R.string.pro_pay_once),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = if (note != null) colors.onSurface else colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun ProFeatureRow(icon: ImageVector, title: String, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 1.dp).size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
            Text(text, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
