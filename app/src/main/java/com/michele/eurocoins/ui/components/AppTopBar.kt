package com.michele.eurocoins.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.theme.appBarColors

/**
 * La barra in alto di tutte le schermate: la freccia per tornare ([onBack], assente in Home), il titolo su una riga e le
 * eventuali [actions]. Un titolo che non ci sta si rimpicciolisce ([ShrinkingText]): con i caratteri grandi "Monaco di
 * Baviera" o "Serie ordinarie" andavano a capo e la barra, alta sempre uguale, li tagliava.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}) {
    // Barra nuova a ogni cambio di tema: Material ne anima il colore con una molla, e restava indietro rispetto alla pagina.
    key(MaterialTheme.colorScheme.background) {
        TopAppBar(
            colors = appBarColors(),
            title = {
                ShrinkingText(
                    text = title,
                    style = LocalTextStyle.current.copy(color = LocalContentColor.current),
                    modifier = Modifier.semantics { heading() },
                )
            },
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = str(R.string.back)) }
                }
            },
            actions = actions,
        )
    }
}
