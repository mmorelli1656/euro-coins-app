package com.michele.eurocoins.data

import com.michele.eurocoins.text.Texts
import com.michele.eurocoins.text.WithTexts
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Una descrizione che dice quante serie ci sono deve dire quante ne mostra l'app (Vaticano: "cinque" sopra una vetrina di sei). */
class SeriesCountTextTest : WithTexts(Texts.ITALIAN) {

    private val series: List<RegularIssueSeries> = Json { ignoreUnknownKeys = true }
        .decodeFromString<List<RegularIssueSeriesJson>>(File("src/main/assets/regular_issues.json").readText())
        .map { it.toEntity() }

    private val numbers = listOf("due", "tre", "quattro", "cinque", "sei", "sette", "otto").withIndex().associate { it.value to it.index + 2 }

    @After
    fun unload() = CoinTexts.install(emptyMap())

    @Test
    fun noDescriptionCountsSeriesWrong() {
        CoinTexts.install(mapOf(Texts.ITALIAN to CoinTexts.parse(File("src/main/assets/texts_it.json").readText())))
        val count = Regex("""(?:circolano|circolazione) (\p{L}+) serie""")
        var found = 0
        for ((paese, all) in series.groupBy { it.paese }) for (s in all) {
            val said = count.find(s.displayDescription())?.let { numbers[it.groupValues[1]] } ?: continue
            assertEquals("$paese ${s.ordineCronologico}", all.size, said)
            found++
        }
        // Spagna e Paesi Bassi lo dicono, e giusto: se il testo cambia forma il controllo non deve passare a vuoto.
        assertTrue(found >= 5)
        val vatican = series.first { it.paese == "Città del Vaticano" }.displayDescription()
        assertTrue(vatican, vatican.startsWith("La prima serie, che reca"))
    }
}
