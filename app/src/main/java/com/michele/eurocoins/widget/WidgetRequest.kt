package com.michele.eurocoins.widget

/**
 * Cosa ha chiesto il tocco su un widget. Viaggia come `action` dell'Intent verso `MainActivity`: azioni diverse =
 * `PendingIntent` distinti (gli extra da soli non bastano a distinguerli).
 */
enum class WidgetRequest {
    OPEN_COMMEMORATIVE,
    ADD_COMMEMORATIVE,
    OPEN_REGULAR,
    ADD_REGULAR;

    val action: String get() = "com.michele.eurocoins.widget.$name"

    companion object {
        fun fromAction(action: String?): WidgetRequest? = entries.firstOrNull { it.action == action }
    }
}
