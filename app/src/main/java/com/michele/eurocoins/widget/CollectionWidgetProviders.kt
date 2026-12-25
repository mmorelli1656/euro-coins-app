package com.michele.eurocoins.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import com.michele.eurocoins.EuroCoinsApplication
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Il sistema concede a un receiver circa 10 secondi. */
private const val LOAD_TIMEOUT_MS = 8_000L

/**
 * Il sistema chiede di ridisegnare: widget appena aggiunto o ridimensionato, telefono riavviato, app aggiornata.
 * L'app può essere chiusa, quindi si legge dal database (popolandolo se serve). Tutto il resto (collezione che
 * cambia, tema) lo segue `EuroCoinsApplication` mentre il processo è vivo: nessun aggiornamento periodico.
 */
abstract class CollectionWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) = refresh(context)

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) = refresh(context)

    override fun onDeleted(context: Context, appWidgetIds: IntArray) = WidgetStyles.remove(context, appWidgetIds)

    private fun refresh(context: Context) {
        val app = context.applicationContext as EuroCoinsApplication
        val pending = goAsync()
        app.scope.launch {
            try {
                CollectionWidgets.update(app, withTimeoutOrNull(LOAD_TIMEOUT_MS) { app.loadedWidgetState() })
            } finally {
                pending.finish()
            }
        }
    }
}

class CommemorativeWidgetProvider : CollectionWidgetProvider()

class RegularIssuesWidgetProvider : CollectionWidgetProvider()

class BothCatalogsWidgetProvider : CollectionWidgetProvider()
