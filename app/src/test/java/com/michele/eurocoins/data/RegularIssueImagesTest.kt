package com.michele.eurocoins.data

import java.io.File
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class RegularIssueImagesTest {

    private val all: List<RegularIssueSeries> = Json { ignoreUnknownKeys = true }
        .decodeFromString<List<RegularIssueSeriesJson>>(File("src/main/assets/regular_issues.json").readText())
        .map { it.toEntity() }

    private val luxembourg2 get() = all.first { it.paese == "Lussemburgo" && it.ordineCronologico == 2 }.withUsableImages()

    @Test
    fun everyCoinOfTheNewLuxembourgSeriesHasItsOwnPhoto() {
        assertEquals(8, luxembourg2.immagini.size)
        assertEquals(8, luxembourg2.immagini.map { it.urlImmagineFonte }.toSet().size)
        for (image in luxembourg2.immagini) {
            assertEquals(image.taglio, LUXEMBOURG_2026_COINS.getValue(image.taglio), image.urlImmagineFonte)
            assertEquals("bcl", image.fonteDati)
            assertTrue(image.licenzaImmagine.isNotBlank())
        }
    }

    @Test
    fun theCreditsOpenThePageAndNotTheSixMegabyteFile() {
        assertTrue(luxembourg2.immagini.all { it.creditUrl()!!.endsWith("Les-pieces-en-euros-depuis-2026/index.html") })
        val italian = all.first { it.paese == "Italia" }.immagini.first()
        assertEquals(italian.urlImmagineFonte, italian.creditUrl())
    }

    /** Il giorno che la BCE pubblica le sue, vincono loro. */
    @Test
    fun aPhotoFromAnotherSourceIsNotReplaced() {
        val ecb = luxembourg2.immagini.first().copy(urlImmagineFonte = "https://www.ecb.europa.eu/lu.jpg", fonteDati = "ecb")
        assertSame(ecb, ecb.withUsableImage())
    }

    @Test
    fun onlyThoseEightImagesChangeInTheWholeCatalog() {
        val before = all.flatMap { it.immagini }
        val after = all.map { it.withUsableImages() }.flatMap { it.immagini }
        assertEquals(before.size, after.size)
        assertEquals(8, before.indices.count { before[it] != after[it] })
        assertEquals(0, after.count { it.urlImmagineFonte?.contains("nouvelles-faces") == true })
    }

    @Test
    fun theCollectionKeyDoesNotChange() {
        val raw = all.first { it.paese == "Lussemburgo" && it.ordineCronologico == 2 }
        assertEquals(raw.stableKey, luxembourg2.stableKey)
        assertEquals(raw.immagini.map { it.taglio to it.annoInizio }, luxembourg2.immagini.map { it.taglio to it.annoInizio })
    }

    @Test
    fun seriesWithoutUnusableImagesAreReturnedAsTheSameInstance() {
        val italy = all.first { it.paese == "Italia" }
        assertSame(italy, italy.withUsableImages())
        assertNotNull(luxembourg2)
    }

    @Test
    fun textAndMintagesOfTheCoinAreUntouched() {
        val raw = all.first { it.paese == "Lussemburgo" && it.ordineCronologico == 2 }.immagini.first { it.taglio == "2 euro" }
        val clean = luxembourg2.immagini.first { it.taglio == "2 euro" }
        assertEquals(raw.descrizione, clean.descrizione)
        assertEquals(raw.tirature, clean.tirature)
        assertEquals(raw.taglio, clean.taglio)
    }
}
