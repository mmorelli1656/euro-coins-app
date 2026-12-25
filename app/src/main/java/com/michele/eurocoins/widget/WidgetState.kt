package com.michele.eurocoins.widget

import com.michele.eurocoins.data.Coin
import com.michele.eurocoins.data.Progress
import com.michele.eurocoins.data.RegularCollectionItem
import com.michele.eurocoins.data.RegularIssueSeries
import com.michele.eurocoins.data.progress
import com.michele.eurocoins.data.regularProgress
import com.michele.eurocoins.ui.components.ringPercentLabel
import com.michele.eurocoins.ui.theme.ThemeMode

/** Ciò che i widget mostrano: l'avanzamento dei due cataloghi, il tema scelto nell'app e l'aspetto dei widget. */
data class WidgetState(
    val commemorative: Progress,
    val regular: Progress,
    val theme: ThemeMode,
    val style: WidgetStyle = WidgetStyle(),
) {
    /** Falso finché il catalogo non è stato letto: il widget non deve mostrare "0 of 0". */
    val loaded: Boolean get() = commemorative.total > 0 && regular.total > 0
}

/**
 * I conteggi sono quelli della Home: stesse funzioni ([progress], [regularProgress]) sugli stessi dati dei
 * repository (quindi anche con i microstati nascosti dalle Impostazioni), mai un secondo modo di contare.
 */
internal fun widgetState(
    coins: List<Coin>,
    ownedKeys: Set<String>,
    series: List<RegularIssueSeries>,
    regularCollection: List<RegularCollectionItem>,
    theme: ThemeMode,
): WidgetState = WidgetState(coins.progress(ownedKeys), series.regularProgress(regularCollection), theme)

/** La percentuale nell'anello, con le regole della Home (mai 100% se manca una moneta, mai 0% se ce n'è una). */
internal fun Progress.widgetPercent(): String = ringPercentLabel(owned.toFloat(), total)

/** Misure dell'anello e dei margini in un widget largo [widthDp] e alto [heightDp] (metà larghezza per quello largo). */
internal data class WidgetLayout(
    /** Lato dell'anello in dp. */
    val ringDp: Int,
    /** Falso nei widget così bassi che il titolo taglierebbe il resto. */
    val showTitle: Boolean,
)

/** Di quanto HyperOS comunica i widget più alti del vero: 183 dp detti, 160 veri (misurato il 2026-12-25). */
private const val XIAOMI_HEIGHT_EXTRA_DP = 24

/**
 * L'altezza su cui disegnare. Con `miuiWidget` (vedi il manifest) HyperOS fa i widget piccoli quadrati ma nelle
 * opzioni lascia l'altezza di prima: senza togliere la differenza, nome e numeri finiscono tagliati.
 */
internal fun usableHeightDp(reportedDp: Int, manufacturer: String): Int =
    if (manufacturer.equals("Xiaomi", ignoreCase = true)) reportedDp - XIAOMI_HEIGHT_EXTRA_DP else reportedDp

/** Sotto questa misura la percentuale non si legge; sopra, l'anello diventa troppo grande per il resto. */
internal const val MIN_RING_DP = 64
internal const val MAX_RING_DP = 112

/** Spazio occupato in altezza dal resto: titolo, riga dei numeri e margini del riquadro. */
private const val TITLE_DP = 26
private const val COUNT_AND_MARGINS_DP = 26 + 16

internal fun widgetLayout(widthDp: Int, heightDp: Int): WidgetLayout {
    val showTitle = heightDp >= TITLE_DP + COUNT_AND_MARGINS_DP + MIN_RING_DP
    val rows = COUNT_AND_MARGINS_DP + if (showTitle) TITLE_DP else 0
    val ring = minOf(widthDp - 32, heightDp - rows).coerceIn(MIN_RING_DP, MAX_RING_DP)
    return WidgetLayout(ringDp = ring, showTitle = showTitle)
}
