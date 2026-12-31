package com.michele.eurocoins.data

import com.michele.eurocoins.text.Texts
import com.michele.eurocoins.text.WithTexts
import com.michele.eurocoins.text.XmlTexts
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** I testi italiani delle monete coprono tutto il catalogo e non toccano né le chiavi né l'inglese. */
class TranslatedTextsTest : WithTexts(Texts.ITALIAN) {

    private val json = Json { ignoreUnknownKeys = true }
    private fun asset(name: String) = File("src/main/assets/$name").readText().removePrefix("\uFEFF")

    private val coins = json.decodeFromString<List<CoinJson>>(asset("coins.json")).map { it.toEntity() }
    private val series = json.decodeFromString<List<RegularIssueSeriesJson>>(asset("regular_issues.json")).map { it.toEntity() }
    private val italian = CoinTexts.parse(asset("texts_it.json"))

    @Before
    fun load() = CoinTexts.install(mapOf(Texts.ITALIAN to italian))

    @After
    fun backToEnglish() {
        CoinTexts.install(emptyMap())
        Texts.install(XmlTexts(Texts.ENGLISH))
    }

    @Test
    fun everyCommemorativeHasAnItalianTitleAndNotesWhereEnglishHasThem() {
        assertEquals(emptyList<String>(), coins.filter { it.displayTema().isBlank() || CoinTexts.of(it) == null }.map { it.naturalKey })
        assertEquals(emptyList<String>(), coins.filter { it.noteStoriche != null && CoinTexts.of(it)?.notes.isNullOrBlank() }.map { it.naturalKey })
        // Nessuna riga orfana: una chiave cambiata nel catalogo lascerebbe la moneta in inglese senza dirlo.
        assertEquals(coins.map { it.naturalKey }.toSet(), italian.coins.keys)
    }

    @Test
    fun everySeriesAndEveryDescribedDenominationHasAnItalianText() {
        assertEquals(emptyList<String>(), series.filter { CoinTexts.of(it) == null }.map { it.stableKey })
        val missing = series.flatMap { s -> s.immagini.filter { it.descrizione != null && CoinTexts.of(s, it.taglio) == null }.map { "${s.stableKey} ${it.taglio}" } }
        assertEquals(emptyList<String>(), missing)
        assertEquals(series.size, italian.series.size)
        val shown = series.flatMap { s -> s.immagini.map { "${s.paese}|${s.ordineCronologico}|${it.taglio}" } }.toSet()
        assertEquals(emptySet<String>(), italian.regularCoins.keys - shown)
    }

    /**
     * I testi che la BCE non ha in italiano, tradotti da noi. Se la BCE pubblica la pagina si rifà l'asset e la riga va tolta da qui.
     */
    @Test
    fun onlyTheseTextsAreTranslatedByHand() {
        fun shortKey(key: String) = key.split("|").drop(1).joinToString("|")
        assertEquals(MANUAL_COINS, italian.coins.filterValues { it.source != "ecb" }.keys.map(::shortKey).toSet())
        assertEquals(MANUAL_SERIES, italian.series.filterValues { it.source != "ecb" }.keys)
        assertEquals(MANUAL_REGULAR_COINS, italian.regularCoins.filterValues { it.source != "ecb" }.keys)
    }

    @Test
    fun theCollectionKeysDoNotDependOnTheLanguage() {
        val inItalian = coins.map { it.stableKey } + series.map { it.stableKey }
        Texts.install(XmlTexts(Texts.ENGLISH))
        assertEquals(inItalian, coins.map { it.stableKey } + series.map { it.stableKey })
        // Le chiavi già pubblicate le controlla PublishedCoinKeysTest.
    }

    @Test
    fun inEnglishNothingIsTranslated() {
        val coin = coins.first { it.paese == "Italia" && it.anno == 2011 }
        assertNotEquals(coin.tema, coin.displayTema())
        assertEquals("Italia", coin.displayCountry())
        Texts.install(XmlTexts(Texts.ENGLISH))
        assertEquals(coin.noteStoriche, coin.displayNotes())
        assertEquals("Italy", coin.displayCountry())
        assertEquals(null, CoinTexts.of(coin))
    }

    @Test
    fun countryNamesAreTheOnesThePagesUse() {
        Texts.install(XmlTexts(Texts.ENGLISH))
        // Il nome in tabella è quello di `zeccaRaw`, salvo i modi diversi di scrivere Vaticano, Paesi Bassi e Irlanda.
        val odd = setOf("Città del Vaticano", "Paesi Bassi", "Irlanda")
        for (c in coins.filter { it.paese !in odd }) assertEquals(c.zeccaRaw.lowercase(), c.displayCountry().lowercase())
        assertEquals(setOf("Vatican City", "Netherlands", "Ireland"), coins.filter { it.paese in odd }.map { it.displayCountry() }.toSet())
        assertTrue(series.all { countryNameOrNull(it.paese) != null })
    }

    /**
     * Oltre, un titolo finisce con "…" nelle righe degli elenchi: con i caratteri normali il più corto tagliato era di 104. Un titolo
     * nuovo più lungo si accorcia nella pipeline (`titoli_corti` in `manual_it.json`), senza toccare `tema`.
     */
    @Test
    fun everyItalianTitleFitsInTheLists() {
        Texts.install(XmlTexts(Texts.ITALIAN))
        assertEquals(emptyList<String>(), coins.map { it.displayTema() }.filter { it.length > 100 })
    }

    /** In italiano la cifra viene prima: "2 €", non "€2" come nella pagina della BCE. */
    @Test
    fun theItalianTextsWriteEurosAfterTheNumber() {
        assertFalse(Regex("""€ ?\d""").containsMatchIn(File("src/main/assets/texts_it.json").readText()))
    }

    @Test
    fun theSearchFindsACoinInBothLanguagesWhateverTheAppLanguage() {
        val rome = coins.first { it.paese == "Italia" && it.anno == 2007 }
        for (language in listOf(Texts.ITALIAN, Texts.ENGLISH)) {
            Texts.install(XmlTexts(language))
            for (query in listOf("italy", "ITALIA", "treaty of rome", "trattati di roma", "2007")) assertTrue("$language $query", rome.matchesQuery(query))
            assertFalse(rome.matchesQuery("germany"))
            assertTrue(matchesWords(" germany ".searchWords(), countrySearchNames("Germania")))
            assertTrue(matchesWords("germania".searchWords(), countrySearchNames("Germania")))
            // Accenti e apostrofi curvi non servono.
            assertTrue(matchesWords("citta".searchWords(), countrySearchNames("Città del Vaticano")))
            assertFalse(matchesWords("france".searchWords(), countrySearchNames("Germania")))
        }
        assertTrue(coins.any { it.matchesQuery("unita d'italia") })
        // Lo spazio che la tastiera aggiunge da sola, e paese e anno insieme (2026-12-27: davano zero monete).
        val german = coins.filter { it.matchesQuery("Germania") }
        assertTrue(german.isNotEmpty())
        assertEquals(german, coins.filter { it.matchesQuery("Germania ") })
        val year = coins.filter { it.matchesQuery("germany 2024") }
        assertTrue(year.isNotEmpty())
        assertTrue(year.all { it.anno == 2024 })
        assertTrue(year.containsAll(coins.filter { it.paese == "Germania" && it.anno == 2024 }))
        assertEquals(coins.size, coins.count { it.matchesQuery("  ") })
    }

    private companion object {
        val MANUAL_COINS = setOf(
            "2025|Germania|35-years-of-german-unity",
            "2025|Lettonia|s-lija",
            "2026|Città del Vaticano|400th-anniversary-of-st-peter-s-basilica",
            "2026|Città del Vaticano|magisterium-of-pope-leo-xiv",
            "2026|Croazia|100-years-of-the-croatian-radio-and-television",
            "2026|Croazia|city-of-vukovar",
            "2026|Finlandia|raili-and-reima-pietil",
            "2026|Irlanda|irish-presidency-of-the-council-of-the-european-union",
            "2026|Irlanda|u2-50-years-since-the-band-formed",
            "2026|Portogallo|calouste-gulbenkian-foundation-art-charity-science-education",
            "2026|San Marino|450th-anniversary-of-the-death-of-titian",
            "2026|San Marino|800th-anniversary-of-the-death-of-francis-of-assisi",
        )
        val MANUAL_SERIES = setOf(
            "Città del Vaticano|6",
            "Lussemburgo|2",
            "Monaco|3",
            "San Marino|1",
            "San Marino|2",
        )
        val MANUAL_REGULAR_COINS = setOf(
            "Città del Vaticano|6|1 cent",
            "Città del Vaticano|6|1 euro",
            "Città del Vaticano|6|10 cent",
            "Città del Vaticano|6|2 cent",
            "Città del Vaticano|6|2 euro",
            "Città del Vaticano|6|20 cent",
            "Città del Vaticano|6|5 cent",
            "Città del Vaticano|6|50 cent",
            "Lussemburgo|2|1 cent",
            "Lussemburgo|2|1 euro",
            "Lussemburgo|2|10 cent",
            "Lussemburgo|2|2 cent",
            "Lussemburgo|2|2 euro",
            "Lussemburgo|2|20 cent",
            "Lussemburgo|2|5 cent",
            "Lussemburgo|2|50 cent",
        )
    }
}
