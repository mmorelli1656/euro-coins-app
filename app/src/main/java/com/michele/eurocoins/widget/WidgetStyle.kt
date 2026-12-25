package com.michele.eurocoins.widget

import android.os.Build

/** I colori dei widget: il verde delle schede della Home, o quelli che Android ricava dallo sfondo del telefono. */
enum class WidgetColors(val label: String) {
    EURO_COINS("Euro Coins"),
    PHONE("Phone"),
    ;

    companion object {
        /** I colori del telefono esistono solo da Android 12: sotto la scelta non si mostra. */
        val phoneAvailable: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    }
}

/** Quanto è pieno il fondo del widget. Tre scalini e nessun cursore: sotto il 60% i numeri si leggono male. */
enum class WidgetBackground(val label: String, val alpha: Int) {
    SOLID("Solid", 255),
    MOSTLY("80%", 204),
    HALF("60%", 153),
}

/** L'aspetto scelto nelle Impostazioni, uguale per tutti i widget. */
data class WidgetStyle(
    val colors: WidgetColors = WidgetColors.EURO_COINS,
    val background: WidgetBackground = WidgetBackground.SOLID,
)

/** Lo stile salvato come nomi: ciò che manca o non si riconosce vale il predefinito. */
fun widgetStyleOf(colors: String?, background: String?): WidgetStyle = WidgetStyle(
    colors = WidgetColors.entries.firstOrNull { it.name == colors } ?: WidgetColors.EURO_COINS,
    background = WidgetBackground.entries.firstOrNull { it.name == background } ?: WidgetBackground.SOLID,
)
