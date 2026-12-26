package com.michele.eurocoins.widget

import android.content.Context

private const val PREFS_NAME = "widget_styles"

/**
 * Lo stile di ogni widget, scelto nella sua schermata. Chi non ne ha uno usa quello predefinito.
 */
internal object WidgetStyles {
    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun get(context: Context, id: Int): WidgetStyle? {
        val prefs = prefs(context)
        val colors = prefs.getString("colors_$id", null) ?: return null
        return widgetStyleOf(colors, prefs.getInt("opacity_$id", 100))
    }

    fun set(context: Context, id: Int, style: WidgetStyle) {
        prefs(context).edit().putString("colors_$id", style.colors.name).putInt("opacity_$id", style.opacity).apply()
    }

    fun remove(context: Context, ids: IntArray) {
        val edit = prefs(context).edit()
        ids.forEach { edit.remove("colors_$it").remove("opacity_$it") }
        edit.apply()
    }
}
