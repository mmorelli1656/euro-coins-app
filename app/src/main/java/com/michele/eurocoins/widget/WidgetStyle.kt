package com.michele.eurocoins.widget

import android.os.Build
import androidx.annotation.StringRes
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str

/** I colori dei widget: il verde delle schede della Home, o quelli che Android ricava dallo sfondo del telefono. */
enum class WidgetColors(@param:StringRes private val labelRes: Int) {
    EURO_COINS(R.string.app_name),
    PHONE(R.string.widget_colors_phone),
    ;

    val label: String get() = str(labelRes)

    companion object {
        /** I colori del telefono esistono solo da Android 12: sotto la scelta non si mostra. */
        val phoneAvailable: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    }
}

/** L'aspetto di un widget, scelto nella sua schermata ([WidgetConfigActivity]). */
data class WidgetStyle(
    val colors: WidgetColors = WidgetColors.EURO_COINS,
    /** Quanto è pieno il fondo, in percentuale: da 0 a 100. Allo 0 le scritte stanno direttamente sullo sfondo del telefono (scelta del proprietario). */
    val opacity: Int = 100,
) {
    /** Lo stesso valore come alpha di Android (0-255). */
    val alpha: Int get() = opacity * 255 / 100
}

/** Lo stile salvato: ciò che manca o non si riconosce vale il predefinito, il fondo resta nei limiti. */
fun widgetStyleOf(colors: String?, opacity: Int): WidgetStyle = WidgetStyle(
    colors = WidgetColors.entries.firstOrNull { it.name == colors } ?: WidgetColors.EURO_COINS,
    opacity = opacity.coerceIn(0, 100),
)
