package com.michele.eurocoins.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.TextUnit
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import kotlin.math.sqrt

/**
 * La moneta barrata: "non coniata", nelle tabelle delle tirature per anno. Diversa da "—", che è un dato assente. Solo dove
 * lo dice una fonte ufficiale (`RegularIssueImage.nonConiate`). Segue la misura del testo accanto; grigia, non si tocca.
 * [description] nulla = muta per TalkBack (nella legenda c'è già il testo).
 */
@Composable
fun NotStruckSign(fontSize: TextUnit, modifier: Modifier = Modifier, description: String? = str(R.string.not_struck)) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    val side = with(LocalDensity.current) { fontSize.toDp() }
    val spoken = if (description == null) Modifier else Modifier.semantics { contentDescription = description }
    Canvas(modifier.then(spoken).size(side)) {
        val line = size.minDimension * 0.1f
        val radius = (size.minDimension - line) / 2
        drawCircle(color, radius = radius, style = Stroke(line))
        val reach = radius / sqrt(2f)
        drawLine(color, center - Offset(reach, reach), center + Offset(reach, reach), strokeWidth = line, cap = StrokeCap.Round)
    }
}
