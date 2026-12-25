package com.michele.eurocoins.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Build
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.ColorRes
import com.michele.eurocoins.MainActivity
import com.michele.eurocoins.R
import com.michele.eurocoins.data.Progress
import com.michele.eurocoins.ui.theme.ThemeMode

/** Uno dei due cataloghi di un widget: testi e cosa fa il tocco. */
/** Nel link di modifica di Xiaomi, quale widget. */
internal const val XIAOMI_ID_PARAMETER = "miuiWidgetId"

private enum class Catalog(
    val title: String,
    val open: WidgetRequest,
    val add: WidgetRequest,
    val addDescription: String,
) {
    COMMEMORATIVE("Commemorative", WidgetRequest.OPEN_COMMEMORATIVE, WidgetRequest.ADD_COMMEMORATIVE, "Add a Commemorative coin"),
    REGULAR("Regular Issues", WidgetRequest.OPEN_REGULAR, WidgetRequest.ADD_REGULAR, "Add a Regular Issues coin"),
}

/** I colori di un widget, come risorse: così il launcher le risolve con il suo tema (e il suo sfondo). */
private class Palette(
    @ColorRes val fill: Int,
    @ColorRes val onFill: Int,
    @ColorRes val ring: Int,
    @ColorRes val plusFill: Int,
    @ColorRes val plusInk: Int,
)

/** La tavolozza per i colori scelti e il tema dell'app; con System le risorse cambiano da sole con il telefono. */
private fun palette(colors: WidgetColors, theme: ThemeMode): Palette =
    if (colors == WidgetColors.PHONE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        when (theme) {
            ThemeMode.SYSTEM -> Palette(
                R.color.widget_phone_fill, R.color.widget_phone_on_fill, R.color.widget_phone_ring,
                R.color.widget_phone_plus_fill, R.color.widget_phone_plus_ink,
            )
            ThemeMode.LIGHT -> Palette(
                R.color.widget_phone_fill_light, R.color.widget_phone_on_fill_light, R.color.widget_phone_ring_light,
                R.color.widget_phone_plus_fill_light, R.color.widget_phone_plus_ink_light,
            )
            ThemeMode.DARK -> Palette(
                R.color.widget_phone_fill_dark, R.color.widget_phone_on_fill_dark, R.color.widget_phone_ring_dark,
                R.color.widget_phone_plus_fill_dark, R.color.widget_phone_plus_ink_dark,
            )
        }
    } else {
        // Anello e "+" di Euro Coins sono uguali nei due temi: cambiano solo fondo e testi.
        val fill = when (theme) {
            ThemeMode.SYSTEM -> R.color.widget_fill
            ThemeMode.LIGHT -> R.color.widget_fill_light
            ThemeMode.DARK -> R.color.widget_fill_dark
        }
        val onFill = when (theme) {
            ThemeMode.SYSTEM -> R.color.widget_on_fill
            ThemeMode.LIGHT -> R.color.widget_on_fill_light
            ThemeMode.DARK -> R.color.widget_on_fill_dark
        }
        Palette(fill, onFill, R.color.widget_ring, R.color.widget_plus_fill, R.color.widget_plus_ink)
    }

/** Misure di un widget senza informazioni dal launcher. */
private const val DEFAULT_WIDTH_DP = 170
private const val DEFAULT_HEIGHT_DP = 180

/** Disegna i tre widget (due piccoli e uno largo) con lo stato dell'app; [state] `null` = catalogo non ancora letto. */
object CollectionWidgets {

    fun update(context: Context, state: WidgetState?) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        for (kind in Kind.entries) {
            val ids = manager.getAppWidgetIds(ComponentName(context, kind.provider))
            ids.forEach { id ->
                setXiaomiEditLink(manager, id)
                manager.updateAppWidget(id, build(context, manager, id, kind, state))
            }
        }
    }

    /**
     * HyperOS e MIUI non usano il tasto di modifica di Android: mostrano il loro, tenendo premuto, se il widget ha
     * `miuiWidget` nel manifest e questo link nelle opzioni. Si scrive solo se manca: scriverlo richiama
     * `onAppWidgetOptionsChanged`, che ridisegna. Gli altri launcher lo ignorano.
     */
    private fun setXiaomiEditLink(manager: AppWidgetManager, id: Int) {
        val options = manager.getAppWidgetOptions(id)
        val link = "eurocoins://widget/edit?$XIAOMI_ID_PARAMETER=$id"
        if (options.getString("miuiEditUri") != link) {
            options.putString("miuiEditUri", link)
            manager.updateAppWidgetOptions(id, options)
        }
    }

    /** Vero se [id] è un widget di Euro Coins. */
    fun isOurs(context: Context, id: Int): Boolean = kindOf(context, id) != null

    fun updateOne(context: Context, id: Int, state: WidgetState?) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val kind = kindOf(context, id) ?: return
        setXiaomiEditLink(manager, id)
        manager.updateAppWidget(id, build(context, manager, id, kind, state))
    }

    /** Il widget [id] con lo stile [style] non ancora salvato, per la sua schermata di scelta. */
    fun preview(context: Context, id: Int, state: WidgetState?, style: WidgetStyle): RemoteViews? {
        val manager = AppWidgetManager.getInstance(context) ?: return null
        val kind = kindOf(context, id) ?: return null
        return build(context, manager, id, kind, state, style)
    }

    /** Larghezza e altezza in dp del widget [id] sulla schermata del telefono, per l'anteprima. */
    fun previewSize(context: Context, id: Int): Pair<Int, Int> {
        val manager = AppWidgetManager.getInstance(context)
        val kind = kindOf(context, id)
        if (manager == null || kind == null) return DEFAULT_WIDTH_DP to DEFAULT_HEIGHT_DP
        val (width, height) = size(manager, id, kind)
        // Il riquadro dell'anteprima ha 16 dp di margine per parte, dentro altri 16 della pagina.
        return minOf(width, context.resources.configuration.screenWidthDp - 64) to height
    }

    private fun kindOf(context: Context, id: Int): Kind? {
        val provider = AppWidgetManager.getInstance(context)?.getAppWidgetInfo(id)?.provider ?: return null
        return Kind.entries.firstOrNull { provider.packageName == context.packageName && provider.className == it.provider.name }
    }

    /** Il launcher tiene le misure in verticale come "larghezza minima" e "altezza massima". */
    private fun size(manager: AppWidgetManager, id: Int, kind: Kind): Pair<Int, Int> {
        val options = manager.getAppWidgetOptions(id)
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 }
            ?: (DEFAULT_WIDTH_DP * kind.catalogs.size)
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 } ?: DEFAULT_HEIGHT_DP
        return width to usableHeightDp(height, Build.MANUFACTURER)
    }

    private enum class Kind(val provider: Class<*>, val catalogs: List<Catalog>) {
        COMMEMORATIVE(CommemorativeWidgetProvider::class.java, listOf(Catalog.COMMEMORATIVE)),
        REGULAR(RegularIssuesWidgetProvider::class.java, listOf(Catalog.REGULAR)),
        BOTH(BothCatalogsWidgetProvider::class.java, listOf(Catalog.COMMEMORATIVE, Catalog.REGULAR)),
    }

    private fun build(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        kind: Kind,
        state: WidgetState?,
        chosen: WidgetStyle? = null,
    ): RemoteViews {
        val (width, height) = size(manager, id, kind)
        val layout = widgetLayout(width / kind.catalogs.size, height)
        val theme = state?.theme ?: ThemeMode.SYSTEM
        val style = chosen ?: WidgetStyles.get(context, id) ?: state?.style ?: WidgetStyle()
        val colors = palette(style.colors, theme)

        val frame = RemoteViews(context.packageName, R.layout.widget_frame)
        frame.tint(context, R.id.widget_background, colors.fill, theme)
        frame.setInt(R.id.widget_background, "setImageAlpha", style.background.alpha)
        val both = kind.catalogs.size == 2
        frame.setViewVisibility(R.id.widget_divider, if (both) View.VISIBLE else View.GONE)
        frame.setViewVisibility(R.id.widget_slot_b, if (both) View.VISIBLE else View.GONE)
        frame.color(context, R.id.widget_divider, "setBackgroundColor", colors.onFill, theme)
        val slots = listOf(R.id.widget_slot_a, R.id.widget_slot_b)
        kind.catalogs.forEachIndexed { i, catalog ->
            val progress = state?.takeIf { it.loaded }?.let { if (catalog == Catalog.COMMEMORATIVE) it.commemorative else it.regular }
            // Ogni volta si ricrea la metà da capo: riapplicando sulla stessa vista, i colori forzati resterebbero
            // anche tornando a "System".
            frame.removeAllViews(slots[i])
            frame.addView(slots[i], half(context, catalog, progress, layout, colors, theme))
        }
        return frame
    }

    private fun half(
        context: Context,
        catalog: Catalog,
        progress: Progress?,
        layout: WidgetLayout,
        colors: Palette,
        theme: ThemeMode,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_half)
        views.setTextViewText(R.id.widget_title, catalog.title)
        views.setViewVisibility(R.id.widget_title, if (layout.showTitle) View.VISIBLE else View.GONE)
        views.setTextViewText(R.id.widget_count, progress?.let(::countText) ?: "—")
        val masks = ringMasks(context.resources, layout.ringDp, progress, layout.plusCenterDp)
        views.setImageViewBitmap(R.id.widget_ring_ink, masks.ink)
        views.setImageViewBitmap(R.id.widget_ring_wave, masks.wave)
        val padding = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, layout.plusPaddingDp, context.resources.displayMetrics).toInt()
        views.setViewPadding(R.id.widget_ring_box, padding, 0, padding, padding)

        views.color(context, R.id.widget_title, "setTextColor", colors.onFill, theme)
        views.color(context, R.id.widget_count, "setTextColor", colors.onFill, theme)
        views.tint(context, R.id.widget_ring_ink, colors.onFill, theme)
        views.tint(context, R.id.widget_ring_wave, colors.ring, theme)
        views.tint(context, R.id.widget_add_circle, colors.plusFill, theme)
        views.tint(context, R.id.widget_add_cross, colors.plusInk, theme)

        views.setContentDescription(
            R.id.widget_half,
            if (progress == null) {
                "${catalog.title}. Open"
            } else {
                "${catalog.title}: ${progress.owned} of ${progress.total} collected, ${progress.widgetPercent()}. Open"
            },
        )
        views.setContentDescription(R.id.widget_add, catalog.addDescription)

        views.setOnClickPendingIntent(R.id.widget_half, openApp(context, catalog.open))
        views.setOnClickPendingIntent(R.id.widget_add, openApp(context, catalog.add))
        return views
    }

    private fun RemoteViews.tint(context: Context, viewId: Int, @ColorRes color: Int, theme: ThemeMode) =
        color(context, viewId, "setColorFilter", color, theme)

    /**
     * Da Android 12 il launcher risolve la risorsa da sé, quindi con System segue il telefono. Prima si può solo
     * passare un colore fisso: lo si fa quando il tema è forzato, con System restano quelli scritti nel layout.
     */
    private fun RemoteViews.color(context: Context, viewId: Int, method: String, @ColorRes color: Int, theme: ThemeMode) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setColor(viewId, method, color)
        } else if (theme != ThemeMode.SYSTEM) {
            setInt(viewId, method, context.getColor(color))
        }
    }

    /** "94 of 616", con il primo numero più grande e in grassetto. */
    private fun countText(progress: Progress): CharSequence {
        val owned = progress.owned.toString()
        return SpannableStringBuilder("$owned of ${progress.total}").apply {
            setSpan(StyleSpan(Typeface.BOLD), 0, owned.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(RelativeSizeSpan(1.3f), 0, owned.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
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
