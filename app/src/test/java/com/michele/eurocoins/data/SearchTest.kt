package com.michele.eurocoins.data

import com.michele.eurocoins.text.Texts
import com.michele.eurocoins.text.WithTexts
import com.michele.eurocoins.text.XmlTexts
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** La ricerca sui dati veri: i casi sono gli esempi del disegno approvato il 2026-12-28. */
class SearchTest : WithTexts(Texts.ITALIAN) {

    private val json = Json { ignoreUnknownKeys = true }
    private fun asset(name: String) = File("src/main/assets/$name").readText().removePrefix("\uFEFF")

    private val coins = json.decodeFromString<List<CoinJson>>(asset("coins.json")).map { it.toEntity() }
    private val series = json.decodeFromString<List<RegularIssueSeriesJson>>(asset("regular_issues.json")).map { it.toEntity() }
    private val rows = allDenominationRows(denominationRows(series, emptyList()), RegularAllOrder())

    @Before
    fun load() = CoinTexts.install(mapOf(Texts.ITALIAN to CoinTexts.parse(asset("texts_it.json"))))

    @After
    fun unload() = CoinTexts.install(emptyMap())

    private fun coins(query: String) = coins.filter { it.matchesQuery(query) }
    private fun rows(query: String) = rows.filter { it.matchesAllQuery(query) }

    private fun commemorativeShortcuts(query: String) = searchShortcuts(
        searchQuery(query, withSeries = false),
        countries = coins.map { it.paese }.distinct(),
        years = coins.map { SearchShortcut.Year(it.anno, it.emissioneComune) }.toSet(),
    )

    private fun regularShortcuts(query: String) =
        searchShortcuts(searchQuery(query), countries = series.map { it.paese }.distinct(), tagli = REGULAR_DENOMINATIONS)

    @Test
    fun aCoinIsFoundByAWordOfItsTitle() {
        val found = coins("carabinieri").single()
        assertEquals("Italia" to 2014, found.paese to found.anno)
        assertEquals(emptyList<SearchShortcut>(), commemorativeShortcuts("carabinieri"))
        assertEquals(0, rows("carabinieri").size)
    }

    @Test
    fun aCountryOpensItsPageAndFindsItsCoins() {
        assertTrue(coins("italia").containsAll(coins.filter { it.paese == "Italia" }))
        assertEquals(listOf(SearchShortcut.Country("Italia")), commemorativeShortcuts("italia"))
        assertEquals(listOf(SearchShortcut.Country("Italia")), regularShortcuts("Italy "))
        assertEquals(8, rows("italia").size)
        assertEquals(listOf(SearchShortcut.Country("Città del Vaticano")), commemorativeShortcuts("citta vaticano"))
    }

    @Test
    fun aYearOpensItsPageAndItsJointIssue() {
        assertEquals(coins.filter { it.anno == 2014 }, coins("2014").filter { it.anno == 2014 })
        assertEquals(listOf(SearchShortcut.Year(2014, false)), commemorativeShortcuts("2014"))
        assertEquals(listOf(SearchShortcut.Year(2015, false), SearchShortcut.Year(2015, true)), commemorativeShortcuts("2015"))
        // Un anno scritto a metà trova già le monete, ma non è ancora una pagina.
        assertTrue(coins("201").containsAll(coins("2014")))
        assertEquals(emptyList<SearchShortcut>(), commemorativeShortcuts("201"))
    }

    @Test
    fun countryAndYearTogether() {
        assertEquals(coins.filter { it.paese == "Italia" && it.anno == 2014 }, coins("italia 2014"))
        assertEquals(2, coins("2014 italia").size)
        assertEquals(listOf(SearchShortcut.Country("Italia"), SearchShortcut.Year(2014, false)), commemorativeShortcuts("italia 2014"))
    }

    @Test
    fun aWholeValueIsOneThing() {
        assertEquals(setOf("1 cent"), rows("1 cent").map { it.denomination.image.taglio }.toSet())
        assertEquals(setOf("20 cent"), rows("20 centesimi").map { it.denomination.image.taglio }.toSet())
        assertEquals(listOf(SearchShortcut.Value("1 cent")), regularShortcuts("1cent"))
        assertEquals(listOf(SearchShortcut.Country("Italia"), SearchShortcut.Value("2 euro")), regularShortcuts("italia 2 euro"))
        assertEquals("2 euro", rows("italia 2 euro").single().denomination.image.taglio)
        // Le commemorative sono tutte da 2 euro: "1 cent" non trova i centenari.
        assertEquals(0, coins("1 cent").size)
        assertEquals(coins.size, coins("2 euro").size)
        assertTrue(coins("1 centenario").size < coins("centenario").size)
    }

    @Test
    fun shortNumbersAreWhole() {
        assertEquals(setOf("5 cent"), rows("5").filter { it.seriesNumber != 5 }.map { it.denomination.image.taglio }.toSet())
        assertTrue(coins("10 anniversario").all { coin -> (CoinTexts.titlesOf(coin) + coin.tema).any { "10" in it.searchWords() } })
    }

    @Test
    fun wordsStartWhereTheyStart() {
        assertTrue(coins("dell'arma").isNotEmpty())
        assertTrue(coins("unita").isNotEmpty())
        // Una parola si trova dal suo inizio, non dal mezzo.
        assertEquals(0, coins("rabinieri").size)
    }

    @Test
    fun vagueSearchesShowAtMostFourPages() {
        assertEquals(emptyList<SearchShortcut>(), regularShortcuts("s"))
        assertTrue(regularShortcuts("s 2").isEmpty())
        for (query in listOf("ma", "la", "be", "lu", "cent")) assertTrue(query, regularShortcuts(query).size <= 4)
    }

    @Test
    fun seriesAreFoundInBothLanguages() {
        assertEquals(rows("france series 2"), rows("francia serie 2"))
        assertTrue(rows("francia serie 2").all { it.paese == "Francia" && it.seriesNumber == 2 })
        assertEquals(0, rows("serie 99999999999").size)
    }

    private fun foundCoins(query: String, among: List<Coin> = coins) =
        findCoins(among, searchQuery(query, withSeries = false)) { DescriptionIndexes.ofCoins(coins) }

    private fun foundRows(query: String) = findRows(rows, searchQuery(query)) { DescriptionIndexes.ofRegular(series) }

    @Test
    fun whatIsOnACoinIsFoundAfterItsTitles() {
        val horses = foundCoins("cavallo")
        assertEquals(listOf("Slovacchia" to 2023), horses.named.map { it.paese to it.anno })
        assertEquals(6, horses.described.size)
        assertTrue(horses.described.any { it.paese == "Croazia" && it.anno == 2025 })
        // Solo nella lingua dell'app, che è quella della frase mostrata: "horse" vale con l'app in inglese. Insieme al paese e all'anno.
        assertEquals(emptyList<Coin>(), foundCoins("horse").described)
        assertEquals(listOf("Italia"), foundCoins("cavallo italia 2024").all.map { it.paese })
        // Dentro un elenco si cerca solo lì.
        assertEquals(1, foundCoins("cavallo", coins.filter { it.paese == "Italia" }).all.size)
    }

    @Test
    fun namedResultsDoNotChange() {
        for (query in listOf("italia 2014", "bandiera", "1 cent", "")) {
            assertEquals(query, coins(query), foundCoins(query).named)
        }
        for (query in listOf("aquila", "italia", "2 euro", "serie 2")) assertEquals(query, rows(query), foundRows(query).named)
    }

    @Test
    fun countriesYearsAndCommonWordsAreNotLookedForInDescriptions() {
        val quiet = listOf("italia", "2015", "di", "moneta", "stelle", "zecca")
        for (query in quiet) assertEquals(query, emptyList<Coin>(), foundCoins(query).described)
        for (query in listOf("italia", "2 euro", "moneta", "stelle")) {
            assertEquals(query, emptyList<DenominationRow>(), foundRows(query).described)
        }
        assertEquals(2, foundCoins("italia 2014").all.size)
        // Le parole vaghe accanto a una buona non impediscono di trovarla; una che non esiste sì.
        assertEquals(foundCoins("cavallo").described, foundCoins("moneta con cavallo").described)
        assertEquals(0, foundCoins("cavallo xyzxyz").all.size)
    }

    @Test
    fun aRegularCoinIsFoundByWhatIsOnIt() {
        assertEquals(setOf("Andorra", "Germania"), foundRows("aquila").all.map { it.paese }.toSet())
        assertEquals("5 cent", foundRows("colosseo").all.single().denomination.image.taglio)
        assertEquals(8, foundRows("arpa").all.size)
        assertEquals(2, foundRows("aquila germania").all.size)
        assertEquals(listOf("1 euro"), foundRows("aquila germania 1 euro").all.map { it.denomination.image.taglio })
    }

    private fun inEnglish() = Texts.install(XmlTexts.of(Texts.ENGLISH))

    private fun List<Coin>.countries() = map { it.paese to it.anno }

    @Test
    fun shipsInItalian() {
        val ships = foundCoins("nave")
        assertEquals(emptyList<Coin>(), ships.named)
        // Le monete con una nave davvero, poi le diciotto dell'emissione comune del 2012. Non il Portogallo 2019 ("navegação").
        assertEquals(setOf("Grecia" to 2025, "Italia" to 2025, "Germania" to 2026), ships.described.take(3).countries().toSet())
        assertTrue(ships.described.drop(3).all { it.emissioneComune && it.anno == 2012 })
        assertEquals(21, ships.described.size)
        assertEquals(ships.described, foundCoins("navi").described)
        assertEquals(
            setOf("Cipro 10 cent", "Cipro 20 cent", "Cipro 50 cent", "Grecia 1 cent"),
            foundRows("nave").all.map { "${it.paese} ${it.denomination.image.taglio}" }.toSet(),
        )
        assertEquals(0, foundCoins("ship").all.size)
    }

    @Test
    fun shipsInEnglish() {
        foundCoins("nave")
        // L'indice si rifà da solo al cambio di lingua.
        inEnglish()
        val ships = foundCoins("ship")
        assertEquals(23, ships.described.size)
        assertEquals(5, ships.described.count { !it.emissioneComune })
        assertTrue(ships.described.take(5).none { it.emissioneComune })
        assertEquals(ships.described, foundCoins("ships").described)
        // Il 5 cent greco ha solo "shipping"; l'1 cent, in inglese, non nomina una nave.
        assertEquals(setOf("2 cent"), foundRows("ship").all.filter { it.paese == "Grecia" }.map { it.denomination.image.taglio }.toSet())
        assertEquals(emptyList<Coin>(), foundCoins("cavallo").described)
        // I titoli restano nelle due lingue.
        assertEquals(1, foundCoins("cavallo").named.size)
    }

    @Test
    fun aWordStillBeingWrittenIsLookedForFromItsStart() {
        for (query in listOf("cava", "caval", "cavall")) {
            assertTrue(query, foundCoins(query).described.containsAll(foundCoins("cavallo").described))
        }
    }

    @Test
    fun singularAndPluralAreTheSameWord() {
        val same = listOf(
            "nave" to "navi", "cavallo" to "cavalli", "barca" to "barche", "lago" to "laghi", "edificio" to "edifici",
            "spiaggia" to "spiagge", "stemma" to "stemmi", "ship" to "ships", "church" to "churches", "city" to "cities", "horse" to "horses",
        )
        for ((one, many) in same) assertTrue("$one $many", sameWord(one, many) && sameWord(many, one))
        val different = listOf("nave" to "navegacao", "nave" to "navata", "ship" to "shipping", "colomba" to "colombo", "porta" to "porto", "arco" to "arcobaleno")
        for ((one, other) in different) assertTrue("$one $other", !sameWord(one, other) && !sameWord(other, one))
    }

    @Test
    fun theSentenceShownIsWhereTheWordIs() {
        for (query in listOf("nave", "cavallo", "colomba", "leone", "ponte", "stemma", "navegação", "cava")) {
            val found = foundCoins(query)
            assertEquals(query, found.described.toSet(), found.excerpts().keys)
            for ((coin, excerpt) in found.excerpts()) {
                assertTrue(coin.displayNotes()!!.replace(Regex("""\s+"""), " ").contains(excerpt.text))
                for (shown in listOf(excerpt, excerpt.startingNear(25, 40))) {
                    assertTrue(shown.marks.isNotEmpty())
                    for (mark in shown.marks) assertTrue(shown.text, shown.text.substring(mark).forSearch().startsWith(query.forSearch().dropLast(1)))
                    if (shown !== excerpt) assertTrue(shown.text, shown.marks.first().first <= 41)
                }
            }
            val rows = foundRows(query)
            assertEquals(query, rows.described.toSet(), rows.excerpts().keys)
        }
        val greece = foundCoins("nave").excerpts().entries.first { it.key.paese == "Grecia" && it.key.anno == 2025 }.value
        assertEquals("…e il sartiame stilizzati di una nave.", greece.startingNear(25, 40).text)
        // La parola del paese non è il motivo: in evidenza c'è solo il cavallo.
        assertEquals(listOf("cavallo"), foundCoins("cavallo italia").excerpts().values.single().let { e -> e.marks.map { e.text.substring(it) } })
    }
}
