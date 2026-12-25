package com.michele.eurocoins.widget

import android.content.Context

private const val PREFS_NAME = "widget_styles"

/**
 * Lo stile scelto per un singolo widget (la sua schermata di scelta). Un widget che non ne ha segue quello delle
 * Impostazioni (`UserSettings.widgetStyle`).
 */
internal object WidgetStyles {
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun get(context: Context, id: Int): WidgetStyle? {
        val prefs = prefs(context)
        val colors = prefs.getString("colors_$id", null) ?: return null
        return widgetStyleOf(colors, prefs.getString("background_$id", null))
    }

    fun set(context: Context, id: Int, style: WidgetStyle) {
        prefs(context).edit().putString("colors_$id", style.colors.name).putString("background_$id", style.background.name).apply()
    }

    /** Si è cambiato lo stile dalle Impostazioni: vale per tutti, anche per chi ne aveva uno suo. */
    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }

    fun remove(context: Context, ids: IntArray) {
        val edit = prefs(context).edit()
        ids.forEach { edit.remove("colors_$it").remove("background_$it") }
        edit.apply()
    }
}
