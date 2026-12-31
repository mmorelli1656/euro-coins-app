package com.michele.eurocoins.data

import com.michele.eurocoins.text.Texts
import com.michele.eurocoins.text.WithTexts
import com.michele.eurocoins.text.XmlTexts
import java.io.File
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gli a capo delle descrizioni delle serie ([SERIES_PARAGRAPH_STARTS]) sui testi veri, nelle due lingue. */
class SeriesParagraphsTest : WithTexts() {

    private val series: List<RegularIssueSeries> = Json { ignoreUnknownKeys = true }
        .decodeFromString<List<RegularIssueSeriesJson>>(File("src/main/assets/regular_issues.json").readText())
        .map { it.toEntity() }

    @After
    fun backToEnglish() {
        Texts.install(XmlTexts(Texts.ENGLISH))
        CoinTexts.install(emptyMap())
    }

    private val problems = mutableListOf<String>()

    private fun expect(ok: Boolean, problem: () -> String) {
        if (!ok) problems += problem()
    }

    /** Controlla i testi della lingua installata e restituisce gli inizi trovati ("paese|inizio"). */
    private fun check(): Set<String> {
        val used = mutableSetOf<String>()
        for (s in series) {
            val text = s.displayDescription()
            val paragraphs = s.displayParagraphs().split("\n")
            val name = "${Texts.locale.language} ${s.paese} ${s.ordineCronologico}"
            // Cambiano solo gli spazi: le parole delle fonti restano quelle.
            assertEquals(name, text, paragraphs.joinToString(" "))
            for (p in paragraphs.dropLast(1)) expect(p.last() in ".;") { "$name: a capo a metà frase dopo «${p.takeLast(30)}»" }
            // Un muro: un testo lungo in un pezzo solo, o un pezzo troppo lungo.
            if (text.length > 520) expect(paragraphs.size > 1) { "$name: ${text.length} caratteri senza a capo" }
            expect(paragraphs.all { it.length <= 780 }) { "$name: paragrafo di ${paragraphs.maxOf { it.length }}" }
            // Chiusa, la card mostra le prime righe del testo di seguito (2 se il paese ha più serie, 4 se ne ha una): se il primo
            // paragrafo finisse prima, aprendola il testo si sposterebbe.
            val firstLines = if (series.count { it.paese == s.paese } > 1) 95 else 180
            if (paragraphs.size > 1) expect(paragraphs.first().length >= firstLines) { "$name: primo paragrafo di ${paragraphs.first().length}" }
            for (start in SERIES_PARAGRAPH_STARTS[s.paese].orEmpty()) {
                if (paragraphs.any { it.startsWith(start) }) used += "${s.paese}|$start"
            }
        }
        return used
    }

    @Test
    fun longTextsAreSplitAndEveryStartIsFound() {
        val english = check()
        Texts.install(XmlTexts(Texts.ITALIAN))
        CoinTexts.install(mapOf(Texts.ITALIAN to CoinTexts.parse(File("src/main/assets/texts_it.json").readText())))
        val italian = check()
        assertEquals(problems.joinToString("\n"), 0, problems.size)
        val all = SERIES_PARAGRAPH_STARTS.flatMap { (paese, starts) -> starts.map { "$paese|$it" } }.toSet()
        assertEquals("inizi che nessun testo ha più", emptySet<String>(), all - english - italian)
    }

    /** L'Austria aveva 50, 20 e 10 cent uno per uno e poi 5, 2 e 1 insieme: un gruppo di tagli è un paragrafo solo. */
    @Test
    fun oneParagraphPerGroupOfCoins() {
        Texts.install(XmlTexts(Texts.ITALIAN))
        CoinTexts.install(mapOf(Texts.ITALIAN to CoinTexts.parse(File("src/main/assets/texts_it.json").readText())))
        fun starts(paese: String) = series.first { it.paese == paese }.displayParagraphs().split("\n").map { it.substringBefore(" cent").take(22) }
        assertEquals(listOf("L’Austria ha scelto di", "La moneta da 2\u00A0€ reca ", "La moneta da 50", "Sulla moneta da 5"), starts("Austria"))
        assertEquals(4, starts("Grecia").size)
        assertEquals(3, starts("Slovenia").size)
    }

    @Test
    fun aNewSeriesOpensAParagraph() {
        val vatican = series.first { it.paese == "Città del Vaticano" }.displayParagraphs().split("\n")
        assertEquals(5, vatican.size)
        assertTrue(vatican[1].startsWith("During the interregnum"))
    }
}
