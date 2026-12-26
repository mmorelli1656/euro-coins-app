package com.michele.eurocoins.ui.regular

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.michele.eurocoins.R
import com.michele.eurocoins.data.RegularIssueSeries
import com.michele.eurocoins.data.SeriesPeriod
import com.michele.eurocoins.data.seriesPeriod
import com.michele.eurocoins.data.seriesTitle
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.text.str
import kotlinx.coroutines.launch

/**
 * Titolo della pagina di un paese: "Series N" con il periodo sotto. Con più di una serie ([count]) è una scheda che si
 * tocca tutta, con la pillola "4 of 6" (posizione della serie, non monete possedute) e il simbolo neutro a due punte:
 * apre [SeriesPickerSheet]. Con una sola serie restano titolo e periodo, senza niente da toccare.
 */
@Composable
internal fun SeriesTitle(number: Int, count: Int, period: SeriesPeriod, onChoose: () -> Unit) {
    if (count < 2) {
        SeriesTitleText(number, period, Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp))
        return
    }
    val position = str(R.string.series_position, number, count)
    // TalkBack: un solo pulsante che dice tutto ("Series 4, 2014 – 2016, 4 of 6, Choose series").
    val spoken = listOfNotNull(seriesTitle(number), period.label, position, str(R.string.choose_series)).joinToString(", ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 5.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(role = Role.Button, onClick = onChoose)
            .semantics { contentDescription = spoken }
            .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SeriesTitleText(number, period, Modifier.weight(1f).clearAndSetSemantics {})
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
                .clearAndSetSemantics {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(position, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Icon(
                Icons.Filled.UnfoldMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** Titolo 20 sp Bold e periodo 15 sp: a 16/13 sp il titolo non staccava dal testo delle card sotto (14/13 sp). */
@Composable
private fun SeriesTitleText(number: Int, period: SeriesPeriod, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(
            seriesTitle(number),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
        )
        // Periodo come dato secondario: il numero resta il titolo, l'anno non compete con lui.
        period.label?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Scelta della serie di un paese: una riga per serie con numero, periodo completo e monete possedute ([ownedPerSeries],
 * stesso ordine di [seriesList]), quella scelta in menta. Il tocco sceglie e chiude; con tante serie il pannello scorre.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SeriesPickerSheet(
    seriesList: List<RegularIssueSeries>,
    selectedIndex: Int,
    ownedPerSeries: List<Int>,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp)
                .padding(bottom = 16.dp)
                .navigationBarsPadding()
                .selectableGroup(),
        ) {
            Text(
                str(R.string.choose_series),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Default),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).semantics { heading() },
            )
            seriesList.forEachIndexed { index, series ->
                SeriesOptionRow(
                    number = index + 1,
                    period = seriesPeriod(seriesList, series),
                    owned = ownedPerSeries.getOrElse(index) { 0 },
                    selected = index == selectedIndex,
                    onClick = {
                        onSelect(index)
                        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                    },
                )
            }
        }
    }
}

@Composable
private fun SeriesOptionRow(number: Int, period: SeriesPeriod, owned: Int, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val content = if (selected) colors.onSecondaryContainer else colors.onSurface
    val secondary = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.secondaryContainer else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(seriesTitle(number), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = content)
            period.label?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = secondary) }
        }
        if (owned > 0) {
            Text(plural(R.plurals.coins_count, owned), style = MaterialTheme.typography.bodyMedium, color = secondary)
        } else {
            // Il trattino da solo non si legge: TalkBack dice "No coins".
            val none = str(R.string.series_no_coins)
            Text(
                "–",
                style = MaterialTheme.typography.bodyMedium,
                color = secondary,
                modifier = Modifier.clearAndSetSemantics { contentDescription = none },
            )
        }
    }
}
