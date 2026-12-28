package com.michele.eurocoins.ui.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Una riga sola che si rimpicciolisce (fino a 9 sp) quando non ci sta, invece di uscire tagliata: serve dove lo spazio è fisso
 * e i caratteri di sistema possono essere grandi. Il colore va nello stile: `BasicText` non legge quello di Material.
 *
 * Mai `TextOverflow.Ellipsis` qui: con Compose 1.8 e `softWrap = false` ogni testo finiva a 9 sp, anche dove lo spazio c'era.
 */
@Composable
internal fun ShrinkingText(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    // Con i caratteri al massimo 9 sp sono già 18 dp, e "Mancanti" o "Nessuna" uscivano ancora tagliati: lì si scende fino a 12 dp.
    val smallest = with(LocalDensity.current) { minOf(9.dp * fontScale, 12.dp).toSp() }
    BasicText(
        text = text,
        style = style,
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = smallest, maxFontSize = style.fontSize, stepSize = 0.5.sp),
        modifier = modifier,
    )
}
