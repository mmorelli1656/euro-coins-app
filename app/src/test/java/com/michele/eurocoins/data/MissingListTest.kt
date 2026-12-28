package com.michele.eurocoins.data

import com.michele.eurocoins.text.Texts
import com.michele.eurocoins.text.WithTexts
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Il testo della lista delle mancanti, sui dati veri. */
class MissingListTest : WithTexts(Texts.ITALIAN) {

    private val json = Json { ignoreUnknownKeys = true }
    private fun asset(name: String) = File("src/main/assets/$name").readText().removePrefix("\uFEFF")
    private val coins = json.decodeFromString<List<CoinJson>>(asset("coins.json")).map { it.toEntity() }
    private val rows = allDenominationRows(
        denominationRows(json.decodeFromString<List<RegularIssueSeriesJson>>(asset("regular_issues.json")).map { it.toEntity() }, emptyList()),
        RegularAllOrder(),
    )

    @Before
    fun load() = CoinTexts.install(mapOf(Texts.ITALIAN to CoinTexts.parse(asset("texts_it.json"))))

    @After
    fun unload() = CoinTexts.install(emptyMap())

    @Test
    fun coinsByCountryAndByYear() {
        val italy = coins.filter { it.paese == "Italia" && it.anno == 2014 }
        val titles = italy.map { it.displayTema() }
        assertEquals(
            "Monete che mi mancano: 2\n2 euro commemorative\n\nItalia (2)\n• 2014, ${titles[0]}\n• 2014, ${titles[1]}",
            missingCoinsText(italy, byCountry = true),
        )
        assertEquals(
            "Monete che mi mancano: 2\n2 euro commemorative · “italia 2014”\n\n2014 (2)\n• Italia, ${titles[0]}\n• Italia, ${titles[1]}",
            missingCoinsText(italy, byCountry = false, query = " italia 2014 "),
        )
    }

    @Test
    fun rowsAreGroupedBySeries() {
        val text = missingRowsText(rows.filter { it.paese == "Austria" && it.denomination.image.taglio in setOf("2 euro", "1 cent") })
        assertTrue(text, text.startsWith("Monete che mi mancano: 2\nEmissioni ordinarie\n\nAustria (2)\n• Serie 1"))
        assertTrue(text, text.endsWith(": 2 euro, 1 cent"))
    }

    @Test
    fun theWholeCatalogFitsInAMessage() {
        // WhatsApp accetta 65.536 caratteri.
        val all = missingCoinsText(coins, byCountry = false)
        assertEquals(coins.size, all.lines().count { it.startsWith("• ") })
        assertTrue("${all.length}", all.length < 60_000)
        assertEquals(rows.size, missingRowsText(rows).lines().filter { it.startsWith("• ") }.sumOf { it.split(", ").size })
    }
}
