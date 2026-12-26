package com.michele.eurocoins.data

import com.michele.eurocoins.R
import com.michele.eurocoins.text.Texts
import com.michele.eurocoins.text.WithTexts
import com.michele.eurocoins.text.XmlTexts
import com.michele.eurocoins.text.str
import java.io.File
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** La frase nostra sul Belgio sta dentro la descrizione, tra la seconda e la terza serie, in inglese e in italiano. */
class SeriesOwnNoteTest : WithTexts() {

    private val series: List<RegularIssueSeries> = Json { ignoreUnknownKeys = true }
        .decodeFromString<List<RegularIssueSeriesJson>>(File("src/main/assets/regular_issues.json").readText())
        .map { it.toEntity() }
    private val belgium = series.filter { it.paese == "Belgio" }

    @After
    fun backToEnglish() {
        Texts.install(XmlTexts(Texts.ENGLISH))
        CoinTexts.install(emptyMap())
    }

    private fun assertNoteBefore(sentence: String) {
        val note = str(R.string.belgium_series_note)
        assertEquals(3, belgium.size)
        for (s in belgium) assertTrue(s.stableKey, s.displayDescription().contains(". $note $sentence"))
        assertEquals(belgium, series.filter { note in it.displayDescription() })
        assertEquals(belgium, series.filter { it.hasOwnNote })
    }

    @Test
    fun itComesRightBeforeTheThirdSeriesInEnglish() = assertNoteBefore("As of 2014")

    @Test
    fun itComesRightBeforeTheThirdSeriesInItalian() {
        Texts.install(XmlTexts("it"))
        CoinTexts.install(mapOf("it" to CoinTexts.parse(File("src/main/assets/texts_it.json").readText())))
        assertNoteBefore("Nel 2014")
    }

    @Test
    fun theThreeSeriesStillShareOneDescription() {
        for (s in belgium) assertEquals(str(R.string.about_series_range, 1, 3), seriesTextLabel(belgium, s))
    }
}
