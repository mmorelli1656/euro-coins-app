package com.michele.eurocoins.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.michele.eurocoins.MainActivity
import com.michele.eurocoins.R
import com.michele.eurocoins.data.Progress
import com.michele.eurocoins.ui.theme.ThemeMode

/** Uno dei due cataloghi di un widget: testi e cosa fa il tocco. */
private enum class Catalog(
    val title: String,
    val open: WidgetRequest,
    val add: WidgetRequest,
    val addDescription: String,
) {
    COMMEMORATIVE("Commemorative", WidgetRequest.OPEN_COMMEMORATIVE, WidgetRequest.ADD_COMMEMORATIVE, "Add a Commemorative coin"),
    REGULAR("Regular Issues", WidgetRequest.OPEN_REGULAR, WidgetRequest.ADD_REGULAR, "Add a Regular Issues coin"),
}

/** Il colore dei testi del widget quando il tema è forzato dall'app (con System decidono le risorse, chiare e scure). */
private const val ON_FILL_LIGHT = 0xFFFFFFFF.toInt()
private const val ON_FILL_DARK = 0xFFE6ECE8.toInt()

/** Misure di un widget senza informazioni dal launcher. */
private const val DEFAULT_WIDTH_DP = 170
private const val DEFAULT_HEIGHT_DP = 180

/** Disegna i tre widget (due piccoli e uno largo) con lo stato dell'app; [state] `null` = catalogo non ancora letto. */
object CollectionWidgets {

    fun update(context: Context, state: WidgetState?) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        for (kind in Kind.entries) {
            val ids = manager.getAppWidgetIds(ComponentName(context, kind.provider))
            ids.forEach { id -> manager.updateAppWidget(id, build(context, manager, id, kind, state)) }
        }
    }

    private enum class Kind(val provider: Class<*>, val catalogs: List<Catalog>) {
        COMMEMORATIVE(CommemorativeWidgetProvider::class.java, listOf(Catalog.COMMEMORATIVE)),
        REGULAR(RegularIssuesWidgetProvider::class.java, listOf(Catalog.REGULAR)),
        BOTH(BothCatalogsWidgetProvider::class.java, listOf(Catalog.COMMEMORATIVE, Catalog.REGULAR)),
    }

    private fun build(context: Context, manager: AppWidgetManager, id: Int, kind: Kind, state: WidgetState?): RemoteViews {
        // Il launcher tiene le misure in verticale come "larghezza minima" e "altezza massima".
        val options = manager.getAppWidgetOptions(id)
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 }
            ?: (DEFAULT_WIDTH_DP * kind.catalogs.size)
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: DEFAULT_HEIGHT_DP
        val layout = widgetLayout(width / kind.catalogs.size, height)
        val theme = state?.theme ?: ThemeMode.SYSTEM

        val frame = RemoteViews(context.packageName, R.layout.widget_frame)
        frame.setInt(android.R.id.background, "setBackgroundResource", background(theme))
        val both = kind.catalogs.size == 2
        frame.setViewVisibility(R.id.widget_divider, if (both) View.VISIBLE else View.GONE)
        frame.setViewVisibility(R.id.widget_slot_b, if (both) View.VISIBLE else View.GONE)
        frame.setInt(R.id.widget_divider, "setBackgroundResource", divider(theme))
        val slots = listOf(R.id.widget_slot_a, R.id.widget_slot_b)
        kind.catalogs.forEachIndexed { i, catalog ->
            val progress = state?.takeIf { it.loaded }?.let { if (catalog == Catalog.COMMEMORATIVE) it.commemorative else it.regular }
            // Ogni volta si ricrea la metà da capo: riapplicando sulla stessa vista, i colori forzati resterebbero
            // anche tornando a "System".
            frame.removeAllViews(slots[i])
            frame.addView(slots[i], half(context, catalog, progress, layout, theme))
        }
        return frame
    }

    private fun half(context: Context, catalog: Catalog, progress: Progress?, layout: WidgetLayout, theme: ThemeMode): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_half)
        views.setTextViewText(R.id.widget_title, catalog.title)
        views.setViewVisibility(R.id.widget_title, if (layout.showTitle) View.VISIBLE else View.GONE)
        views.setTextViewText(R.id.widget_count, progress?.let(::countText) ?: "—")
        views.setImageViewBitmap(R.id.widget_ring, ringBitmap(context.resources, layout.ringDp, progress))
        val padding = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, layout.plusPaddingDp, context.resources.displayMetrics).toInt()
        views.setViewPadding(R.id.widget_ring_box, padding, 0, padding, padding)

        views.setContentDescription(
            R.id.widget_half,
            if (progress == null) {
                "${catalog.title}. Open"
            } else {
                "${catalog.title}: ${progress.owned} of ${progress.total} collected, ${progress.widgetPercent()}. Open"
            },
        )
        views.setContentDescription(R.id.widget_add, catalog.addDescription)

        if (theme != ThemeMode.SYSTEM) {
            val onFill = if (theme == ThemeMode.DARK) ON_FILL_DARK else ON_FILL_LIGHT
            views.setTextColor(R.id.widget_title, onFill)
            views.setTextColor(R.id.widget_count, onFill)
            views.setImageViewResource(R.id.widget_add, if (theme == ThemeMode.DARK) R.drawable.widget_plus_dark else R.drawable.widget_plus_light)
        }

        views.setOnClickPendingIntent(R.id.widget_half, openApp(context, catalog.open))
        views.setOnClickPendingIntent(R.id.widget_add, openApp(context, catalog.add))
        return views
    }

    /** "94 of 616", con il primo numero più grande e in grassetto. */
    private fun countText(progress: Progress): CharSequence {
        val owned = progress.owned.toString()
        return SpannableStringBuilder("$owned of ${progress.total}").apply {
            setSpan(StyleSpan(Typeface.BOLD), 0, owned.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(RelativeSizeSpan(1.3f), 0, owned.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private fun background(theme: ThemeMode): Int = when (theme) {
        ThemeMode.SYSTEM -> R.drawable.widget_bg
        ThemeMode.LIGHT -> R.drawable.widget_bg_light
        ThemeMode.DARK -> R.drawable.widget_bg_dark
    }

    private fun divider(theme: ThemeMode): Int = when (theme) {
        ThemeMode.SYSTEM -> R.color.widget_line
        ThemeMode.LIGHT -> R.color.widget_line_light
        ThemeMode.DARK -> R.color.widget_line_dark
    }

    private fun openApp(context: Context, request: WidgetRequest): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .setAction(request.action)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(
            context,
            request.ordinal,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
