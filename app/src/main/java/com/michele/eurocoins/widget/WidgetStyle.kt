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

/** Sotto il 40% il fondo quasi non c'è più e su uno sfondo chiaro le scritte si perdono. */
const val MIN_WIDGET_OPACITY = 40

/** L'aspetto scelto nelle Impostazioni, uguale per tutti i widget. */
data class WidgetStyle(
    val colors: WidgetColors = WidgetColors.EURO_COINS,
    /** Quanto è pieno il fondo, in percentuale: da [MIN_WIDGET_OPACITY] a 100. */
    val opacity: Int = 100,
) {
    /** Lo stesso valore come alpha di Android (0-255). */
    val alpha: Int get() = opacity * 255 / 100
}

/** Lo stile salvato: ciò che manca o non si riconosce vale il predefinito, il fondo resta nei limiti. */
fun widgetStyleOf(colors: String?, opacity: Int): WidgetStyle = WidgetStyle(
    colors = WidgetColors.entries.firstOrNull { it.name == colors } ?: WidgetColors.EURO_COINS,
    opacity = opacity.coerceIn(MIN_WIDGET_OPACITY, 100),
)
