package com.michele.eurocoins.photos

import com.michele.eurocoins.data.CoinJson
import com.michele.eurocoins.data.RegularIssueSeriesJson
import com.michele.eurocoins.data.toEntity
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Legge gli asset veri: le foto da scaricare in anticipo sono tutte e sole quelle del catalogo. */
class CatalogThumbnailsTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val coins = json.decodeFromString<List<CoinJson>>(File("src/main/assets/coins.json").readText()).map { it.toEntity() }
    private val series =
        json.decodeFromString<List<RegularIssueSeriesJson>>(File("src/main/assets/regular_issues.json").readText()).map { it.toEntity() }

    @Test
    fun `una miniatura per foto, senza doppioni né segnaposto`() {
        val all = catalogThumbnails(coins, series, 208)
        assertEquals(all.size, all.map { it.fileName }.toSet().size)
        val urls = (coins.filter { !it.immaginePlaceholder }.mapNotNull { it.urlImmagineFonte } +
            series.flatMap { it.immagini }.mapNotNull { it.urlImmagineFonte }).toSet()
        assertEquals(urls, all.map { it.url }.toSet())
        assertTrue("${urls.size} foto", urls.size in 850..1100)
    }

    @Test
    fun `prima le commemorative, che sono le più guardate`() {
        val styles = catalogThumbnails(coins, series, 208).map { it.style }
        assertEquals(styles.sortedBy { it.ordinal }, styles)
    }
}
