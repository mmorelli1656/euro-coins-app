package com.michele.eurocoins.widget

import com.michele.eurocoins.data.Coin
import com.michele.eurocoins.data.Progress
import com.michele.eurocoins.data.RegularCollectionItem
import com.michele.eurocoins.data.RegularIssueSeries
import com.michele.eurocoins.data.progress
import com.michele.eurocoins.data.stableKey
import com.michele.eurocoins.data.toEntity
import com.michele.eurocoins.data.CoinJson
import com.michele.eurocoins.data.RegularIssueSeriesJson
import com.michele.eurocoins.data.regularProgress
import com.michele.eurocoins.ui.theme.ThemeMode
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WidgetStateTest {

    private val json = Json { ignoreUnknownKeys = true }

    private val coins: List<Coin> by lazy {
        json.decodeFromString<List<CoinJson>>(File("src/main/assets/coins.json").readText()).map { it.toEntity() }
    }

    private val series: List<RegularIssueSeries> by lazy {
        json.decodeFromString<List<RegularIssueSeriesJson>>(File("src/main/assets/regular_issues.json").readText()).map { it.toEntity() }
    }

    @Test
    fun `i conteggi sono quelli della Home sul catalogo vero`() {
        val owned = coins.take(3).map { it.stableKey }.toSet()
        val first = series.first()
        val collection = listOf(
            RegularCollectionItem(
                seriesKey = first.stableKey,
                taglio = "2 euro",
                anno = 0,
                quality = com.michele.eurocoins.data.CoinQuality.NO_FINISH,
                paese = first.paese,
                priceCents = null,
                addedAt = 0L,
            ),
        )
        val state = widgetState(coins, owned, series, collection, ThemeMode.DARK)

        assertTrue(state.loaded)
        assertEquals(coins.progress(owned), state.commemorative)
        assertEquals(series.regularProgress(collection), state.regular)
        assertEquals(3, state.commemorative.owned)
        assertEquals(coins.size, state.commemorative.total)
        assertEquals(1, state.regular.owned)
        assertEquals(ThemeMode.DARK, state.theme)
    }

    @Test
    fun `senza catalogo il widget non ha numeri da mostrare`() {
        assertFalse(widgetState(emptyList(), emptySet(), emptyList(), emptyList(), ThemeMode.SYSTEM).loaded)
        assertFalse(widgetState(coins, emptySet(), emptyList(), emptyList(), ThemeMode.SYSTEM).loaded)
    }

    @Test
    fun `la percentuale non dice mai completo ne' vuoto quando non lo e'`() {
        assertEquals("0%", Progress(0, 616).widgetPercent())
        assertEquals("1%", Progress(1, 616).widgetPercent())
        assertEquals("15%", Progress(94, 616).widgetPercent())
        assertEquals("99%", Progress(615, 616).widgetPercent())
        assertEquals("100%", Progress(616, 616).widgetPercent())
    }

    @Test
    fun `l'anello sta nel riquadro`() {
        for ((width, height) in listOf(170 to 190, 171 to 180, 140 to 160, 110 to 110, 250 to 260)) {
            assertTrue(widgetLayout(width, height).ringDp in MIN_RING_DP..MAX_RING_DP)
        }
        assertFalse(widgetLayout(150, 130).showTitle)
        assertTrue(widgetLayout(170, 180).showTitle)
    }

    @Test
    fun `su Xiaomi nome, anello e numeri stanno nel widget quadrato`() {
        val layout = widgetLayout(159, usableHeightDp(183, "Xiaomi"))
        assertTrue(layout.showTitle)
        // Margini 8 + 8, titolo e numeri 26 ciascuno, anello: tutto nei 160 dp veri.
        assertTrue(16 + 26 + 26 + layout.ringDp <= 160)
        assertEquals(183, usableHeightDp(183, "Google"))
    }

    @Test
    fun `lo sfondo salvato resta nei limiti dello slider`() {
        assertEquals(MIN_WIDGET_OPACITY, widgetStyleOf(null, 0).opacity)
        assertEquals(100, widgetStyleOf(null, 250).opacity)
        assertEquals(WidgetStyle(WidgetColors.PHONE, 70), widgetStyleOf("PHONE", 70))
        assertEquals(255, WidgetStyle().alpha)
    }

    @Test
    fun `ogni tocco ha la sua azione`() {
        val actions = WidgetRequest.entries.map { it.action }
        assertEquals(actions.size, actions.toSet().size)
        WidgetRequest.entries.forEach { assertEquals(it, WidgetRequest.fromAction(it.action)) }
        assertEquals(null, WidgetRequest.fromAction("android.intent.action.MAIN"))
        assertNotEquals(WidgetRequest.OPEN_REGULAR.action, WidgetRequest.OPEN_COMMEMORATIVE.action)
    }
}
