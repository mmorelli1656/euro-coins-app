package com.michele.eurocoins.data

import com.michele.eurocoins.text.WithTexts
import java.io.File
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * L'elenco degli anni del pannello di collezione, sull'asset vero (che porta `anno_inizio`/
 * `anno_fine` anche nell'export senza dati Numista: non vengono da Numista).
 */
class RegularYearOptionsTest : WithTexts() {

    // Gradle esegue gli unit test con la cartella del modulo (app/) come directory corrente.
    private val series: List<RegularIssueSeries> = Json { ignoreUnknownKeys = true }
        .decodeFromString<List<RegularIssueSeriesJson>>(File("src/main/assets/regular_issues.json").readText())
        .map { it.toEntity() }

    private fun series(paese: String, ordine: Int) = series.first { it.paese == paese && it.ordineCronologico == ordine }
    private fun image(paese: String, ordine: Int, taglio: String) = series(paese, ordine).immagini.first { it.taglio == taglio }
    private fun years(paese: String, ordine: Int, taglio: String, owned: List<YearOption> = emptyList(), now: Int = 2026) =
        regularYearOptions(series(paese, ordine), image(paese, ordine, taglio), owned, now)

    @Test
    fun everyTaglioHasItsYearRange() {
        assertTrue(series.flatMap { it.immagini }.all { it.annoInizio != null })
    }

    @Test
    fun closedSeriesEndsWhereTheNextOneStarts() {
        val belgium = years("Belgio", 1, "1 cent").map { it.year }
        assertEquals((1999..2007).toList(), belgium)
        assertEquals((2008..2013).toList(), years("Belgio", 2, "1 cent").map { it.year })
    }

    @Test
    fun openSeriesRunsUntilThisYear() {
        assertEquals((2014..2026).toList(), years("Belgio", 3, "2 euro").map { it.year })
        assertEquals(listOf(2026), years("Bulgaria", 1, "1 euro").map { it.year })
    }

    @Test
    fun seriesThatChangeOnlySomeTaglioHaveTheirOwnRange() {
        // Francia 2022 cambia solo 1 e 2 euro, 2024 i 10-50 cent: la serie 1 dura quanto il taglio.
        assertEquals(2021, years("Francia", 1, "1 euro").last().year)
        assertEquals(2023, years("Francia", 1, "10 cent").last().year)
        assertEquals(2024, years("Francia", 3, "10 cent").first().year)
    }

    @Test
    fun vaticanJohnPaulCoinsDatedTwoThousandFiveAreInTheList() {
        val vatican = "Città del Vaticano"
        assertEquals((2002..2005).toList(), years(vatican, 1, "1 cent").map { it.year })
        assertEquals(listOf(2005), years(vatican, 2, "1 cent").map { it.year })
    }

    @Test
    fun greekTwoThousandTwoOffersTheEfsVarietyRightAfterTheNormalCoin() {
        val list = years("Grecia", 1, "2 euro")
        val index = list.indexOf(YearOption(2002))
        assertEquals(YearOption(2002, VARIETY_EFS), list[index + 1])
        assertEquals("2002 · EFS variety", list[index + 1].label)
        // il 2003 non ha varietà
        assertEquals(1, list.count { it.year == 2003 })
    }

    /** Gli anni non dipendono dalle tirature: Monaco 2025 si sceglie nella serie 3 (mai stato nella 2), e una voce vecchia nella 2 resta. */
    @Test
    fun monaco2025BelongsToTheThirdSeriesAndAnOldEntryIsKept() {
        assertEquals((2006..2024).toList(), years("Monaco", 2, "1 cent").map { it.year })
        assertEquals(listOf(2025, 2026), years("Monaco", 3, "1 cent").map { it.year })
        assertEquals(YearOption(2025), years("Monaco", 2, "1 cent", owned = listOf(YearOption(2025))).last())
        val item = RegularCollectionItem(
            seriesKey = series("Monaco", 2).stableKey, taglio = "1 cent", anno = 2025, quality = CoinQuality.STANDARD,
            priceCents = null, purchasedOn = null, paese = "Monaco", addedAt = 1L,
        )
        // Salvare un altro anno dal pannello della serie 2 non tocca quella voce.
        val writes = planRegularSave(
            seriesKey = item.seriesKey, viewedKey = item.seriesKey, taglio = "1 cent", paese = "Monaco",
            entries = listOf(RegularCollectionEntry(anno = 2010, quality = CoinQuality.STANDARD, priceCents = null)),
            atOrigin = listOf(item), atViewed = emptyList(), inWindow = { it in 2006..2024 }, editableMints = null, now = 2L,
        )
        assertEquals(setOf(2010, 2025), writes.single().items.map { it.anno }.toSet())
    }

    @Test
    fun yearsAlreadyInTheCollectionNeverDisappear() {
        val legacy = YearOption(1995)
        assertEquals(legacy, years("Germania", 1, "2 euro", owned = listOf(legacy)).first())
    }

    @Test
    fun withNothingInTheCollectionNoYearIsChosen() {
        for (s in series) for (image in s.immagini) {
            assertEquals(null, openingYear(regularYearOptions(s, image, emptyList(), 2026), null, emptyList()))
        }
    }

    @Test
    fun opensOnTheFirstOwnedYearWhenThereIsOne() {
        val owned = listOf(YearOption(2011), YearOption(2005))
        assertEquals(YearOption(2005), openingYear(years("Germania", 1, "1 euro", owned = owned), null, owned))
    }

    @Test
    fun theYearChosenInTheCoinPageComesFirst() {
        val owned = listOf(YearOption(2005))
        val options = years("Germania", 1, "1 euro", owned = owned)
        assertEquals(YearOption(2010), openingYear(options, YearOption(2010), owned))
        // Un anno che il taglio non ha non si apre: si torna a quello in collezione.
        assertEquals(YearOption(2005), openingYear(options, YearOption(1980), owned))
        assertEquals(null, openingYear(options, YearOption(1980), emptyList()))
    }
}
