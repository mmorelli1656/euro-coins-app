package com.michele.eurocoins.data

import com.michele.eurocoins.text.WithTexts
import java.io.File
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** La nota nostra sul Belgio: solo sulla serie 2008-2013, e mai mescolata al testo della fonte. */
class SeriesOwnNoteTest : WithTexts() {

    private val series: List<RegularIssueSeries> = Json { ignoreUnknownKeys = true }
        .decodeFromString<List<RegularIssueSeriesJson>>(File("src/main/assets/regular_issues.json").readText())
        .map { it.toEntity() }

    @Test
    fun onlyTheSecondBelgianSeriesHasIt() {
        val noted = series.filter { it.ownNote() != null }
        assertEquals(listOf("Belgio|2"), noted.map { it.stableKey })
        assertEquals(SeriesPeriod(2008, 2013), seriesPeriod(series.filter { it.paese == "Belgio" }, noted.single()))
    }

    @Test
    fun itIsNotPartOfTheSourceText() {
        val belgium = series.first { it.stableKey == "Belgio|2" }
        assertFalse(belgium.displayDescription().contains(belgium.ownNote()!!))
    }
}
