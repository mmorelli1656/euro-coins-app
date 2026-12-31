package com.michele.eurocoins.data

import com.michele.eurocoins.text.Texts
import com.michele.eurocoins.text.WithTexts
import java.io.File
import kotlin.random.Random
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** "Forse cercavi" e i nomi d'uso, sui dati veri. */
class SpellingSuggestionTest : WithTexts(Texts.ITALIAN) {

    private val json = Json { ignoreUnknownKeys = true }
    private fun asset(name: String) = File("src/main/assets/$name").readText().removePrefix("\uFEFF")

    private val coins = json.decodeFromString<List<CoinJson>>(asset("coins.json")).map { it.toEntity() }
    private val series = json.decodeFromString<List<RegularIssueSeriesJson>>(asset("regular_issues.json")).map { it.toEntity() }
    private val rows = allDenominationRows(denominationRows(series, emptyList()), RegularAllOrder())

    @Before
    fun load() = CoinTexts.install(mapOf(Texts.ITALIAN to CoinTexts.parse(asset("texts_it.json"))))

    @After
    fun unload() = CoinTexts.install(emptyMap())

    private fun finds(query: String): Boolean =
        findCoins(coins, searchQuery(query, withSeries = false)) { DescriptionIndexes.ofCoins(coins) }.all.isNotEmpty() ||
            findRows(rows, searchQuery(query)) { DescriptionIndexes.ofRegular(series) }.all.isNotEmpty()

    /** Come nei cataloghi: solo se la ricerca com'è scritta non trova niente. */
    private fun suggested(query: String): String? =
        if (finds(query)) null
        else SearchVocabularies.of(coins, series).suggest(query, searchQuery(query, withSeries = false).words, ::finds)?.text

    @Test
    fun aMisspelledWordIsCorrected() {
        assertEquals("Leonardo", suggested("leonrado"))
        assertEquals("Leonardo da Vinci", suggested("Lonardo da Vinci"))
        assertEquals("Germania 2019", suggested("germnia 2019"))
        assertEquals("Slovacchia", suggested("slovachia"))
        assertEquals("Carabinieri", suggested("carabineri")?.replaceFirstChar { it.uppercase() })
        assertEquals("cavallo", suggested("cavalllo"))
    }

    @Test
    fun inDoubtNothingIsSuggested() {
        // Trova già qualcosa, è troppo corta, è un numero, o non somiglia a niente.
        for (query in listOf("leonardo", "italia", "roam", "1987", "20199", "xyzzy", "supercalifragili", "", "  ")) assertNull(query, suggested(query))
        // Parole giuste che nel catalogo non ci sono: non se ne propongono altre.
        for (query in listOf("gatto", "tennis", "chitarra", "telefono", "computer", "cucina", "balena", "ombrello")) assertNull(query, suggested(query))
        // Tutte parole note, ma nessuna moneta le ha insieme: non è un errore di battitura.
        assertNull(suggested("dante lituania"))
    }

    @Test
    fun aSuggestionAlwaysFindsSomething() {
        val random = Random(7)
        val words = coins.flatMap { it.displayTema().searchWords() }.filter { it.length >= 6 && !it[0].isDigit() }.distinct()
        var asked = 0
        var given = 0
        var right = 0
        val wrong = mutableListOf<String>()
        repeat(1500) {
            val word = words.random(random)
            val at = random.nextInt(1, word.length - 1)
            val typo = when (random.nextInt(4)) {
                0 -> word.removeRange(at, at + 1)
                1 -> word.substring(0, at) + word[at] + word.substring(at)
                2 -> word.substring(0, at) + word[at + 1] + word[at] + word.substring(at + 2)
                else -> word.replaceRange(at, at + 1, ('a' + random.nextInt(26)).toString())
            }
            if (!finds(typo)) {
                asked++
                suggested(typo)?.let { text ->
                    given++
                    assertTrue("$typo -> $text", finds(text))
                    if (sameWord(text.forSearch(), word)) right++ else wrong += "$typo ($word) -> $text"
                }
            }
        }
        assertTrue("$right su $given: $wrong", right >= given * 0.97)
        assertTrue("$given su $asked", given >= asked * 0.85)
    }

    @Test
    fun theSuggestionIsInTheLanguageOfTheApp() {
        assertEquals("Germania", suggested("germnia"))
        // Vicino a "Lithuania", che l'app in italiano non mostra.
        assertTrue(suggested("lithuanai") != "Lithuania")
    }

    @Test
    fun everyCommonNameFindsItsCoin() {
        val byKey = coins.associateBy { it.naturalKey }
        for ((key, names) in COMMON_NAMES) {
            val coin = byKey[key]
            assertTrue("$key non c'è più", coin != null)
            val titles = listOf(coin!!.tema) + CoinTexts.titlesOf(coin)
            for (name in names.all) {
                assertTrue(name, coin in coins.filter { it.matchesQuery(name) })
                assertTrue("$name è già nel titolo di $key", !matchesWords(name.searchWords(), titles))
            }
        }
        assertEquals(listOf(2007), coins.filter { it.matchesQuery("grace kelly") }.map { it.anno })
    }

    @Test
    fun crossedLettersAreFoundWithTheNormalOnes() {
        assertEquals("hal wojtyla", "Ħal Wojtyła".forSearch())
        assertTrue(coins.any { it.paese == "Malta" && it.matchesQuery("hal saflieni") })
    }

    @Test
    fun theDistanceCountsWrongLetters() {
        assertEquals(1, editDistance("leonrado", "leonardo", 2))
        assertEquals(1, editDistance("slovachia", "slovacchia", 2))
        assertEquals(2, editDistance("casa", "cosi", 2))
        assertEquals(2, editDistance("casa", "ponte", 1))
    }
}
