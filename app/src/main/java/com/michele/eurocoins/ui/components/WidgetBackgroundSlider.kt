package com.michele.eurocoins.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import kotlin.math.roundToInt

/** Quanto è pieno il fondo di un widget, da 0 a 100%: nelle Impostazioni e nella schermata del widget. */
@Composable
fun WidgetBackgroundSlider(percent: Int, onChange: (Int) -> Unit, onChangeFinished: () -> Unit = {}) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(str(R.string.background), style = MaterialTheme.typography.titleMedium)
            Text("$percent%", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = percent.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            onValueChangeFinished = onChangeFinished,
            valueRange = 0f..100f,
            modifier = Modifier.semantics { contentDescription = str(R.string.widget_background) },
        )
    }
}
