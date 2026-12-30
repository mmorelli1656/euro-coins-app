package com.michele.eurocoins.data

import com.michele.eurocoins.data.CoinQuality.BU
import com.michele.eurocoins.data.CoinQuality.PROOF
import com.michele.eurocoins.data.CoinQuality.STANDARD
import com.michele.eurocoins.text.WithTexts
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** "Non coniata" (simbolo) e "—" (dato assente) nelle tabelle per anno: il dato, le righe, la legenda. */
class NotStruckTest : WithTexts() {

    private val series = Json { ignoreUnknownKeys = true }
        .decodeFromString<List<RegularIssueSeriesJson>>(File("src/main/assets/regular_issues.json").readText()).map { it.toEntity() }
    private val letters = MintLetters.parse(File("src/main/assets/mint_letters.json").readText())

    private fun image(paese: String, taglio: String, ordine: Int = 1) =
        series.first { it.paese == paese && it.ordineCronologico == ordine }.immagini.first { it.taglio == taglio }

    private fun matrix(taglio: String, quality: CoinQuality): MintLetterTable {
        val image = image("Germania", taglio)
        val rows = mintageYearRows(image)
        val totals = rows.mapNotNull { r -> r.values[quality]?.let { r.year to it } }.toMap()
        return mintLetterTable(letters, "Germania", taglio, rows.map { it.year }, quality, totals, image.nonConiate)!!
    }

    @Test
    fun onlyTheCasesWithAnOfficialSource() {
        val cases = series.flatMap { s -> s.immagini.flatMap { i -> i.nonConiate.map { Triple(s.paese, it.quality, it.zecche.isNotEmpty()) } } }
        assertEquals(
            mapOf(
                Triple("Monaco", null, false) to 86, Triple("Estonia", null, false) to 71, Triple("Finlandia", null, false) to 6,
                Triple("Austria", STANDARD, false) to 5, Triple("Germania", STANDARD, false) to 68, Triple("Germania", STANDARD, true) to 9,
            ),
            cases.groupingBy { it }.eachCount(),
        )
    }

    @Test
    fun aCoinNeverHasBothANumberAndTheSign() {
        for (s in series) for (image in s.immagini) for (never in image.nonConiate) {
            val where = "${s.paese} ${image.taglio} $never"
            assertTrue(where, never.anno in image.annoInizio!!..(image.annoFine ?: 2025))
            if (never.zecche.isEmpty()) {
                assertTrue(where, image.tirature.none { never.covers(it.anno, it.quality) })
            } else {
                val struck = letters.forCirculation(s.paese, image.taglio, never.anno).filter { it.standard != null }.map { it.lettera }
                assertEquals(where, listOf("A", "D", "F", "G", "J") - never.zecche.toSet(), struck)
            }
        }
    }

    /** Nessun "—" tedesco sotto Standard fino al 2025: tutti i 62 anni vuoti (e i sei che non c'erano) sono spiegati, zecca per zecca. */
    @Test
    fun germanCirculationHasNoUnexplainedGapUpTo2025() {
        for (taglio in REGULAR_DENOMINATIONS) {
            val table = matrix(taglio, STANDARD)
            for (row in table.rows.filter { it.anno <= 2025 }) {
                assertTrue("$taglio ${row.anno}", table.letters.indices.all { (row.values[it] == null) == (table.letters[it] in row.notStruck) })
            }
        }
        val ten = matrix("10 cent", STANDARD).rows.associateBy { it.anno }
        assertEquals(setOf("A", "J"), ten.getValue(2004).notStruck)
        assertEquals(emptySet<String>(), ten.getValue(2026).notStruck)
        assertTrue(matrix("10 cent", BU).rows.all { it.notStruck.isEmpty() })
        assertEquals(MintageLegend(notStruck = false, noData = true), matrix("1 euro", BU).legend)
        assertTrue(matrix("1 euro", STANDARD).let { t -> t.noneStruck(t.rows.first { it.anno == 2010 }) && !t.noneStruck(t.rows.first { it.anno == 2005 }) })
        assertEquals(MintageLegend(notStruck = true, noData = false), matrix("1 euro", STANDARD).legend)
    }

    @Test
    fun aYearWithoutAnyNumberGetsItsRowButNotInTheTotals() {
        val image = image("Estonia", "20 cent")
        val rows = mintageYearRows(image)
        assertEquals((2011..2025).toList(), rows.map { it.year })
        assertEquals(setOf(STANDARD, BU, PROOF), rows.first { it.year == 2013 }.notStruck)
        assertTrue(rows.first { it.year == 2013 }.values.isEmpty())
        assertEquals(emptySet<CoinQuality>(), rows.first { it.year == 2017 }.notStruck)
        assertFalse(groupMintagesByYear(image.tirature).any { it.first == 2013 })
        assertEquals(summarizeMintages(image.tirature, STANDARD), summarizeMintages(image.copy(nonConiate = emptyList()).tirature, STANDARD))
    }

    @Test
    fun aNumberWinsOverTheSignAndTheLegendSaysOnlyWhatIsThere() {
        fun rows(vararg never: RegularIssueNotStruck, numbers: List<RegularIssueMintage>) =
            mintageYearRows(image("Italia", "1 cent").copy(tirature = numbers, nonConiate = never.toList()))
        val all = CoinQuality.FINISHES.map { RegularIssueMintage(2010, it, 5) }

        assertEquals(setOf(BU, PROOF), rows(RegularIssueNotStruck(2010), numbers = all.take(1)).single().notStruck)
        assertNull(mintageLegend(rows(numbers = all)))
        assertEquals(MintageLegend(false, true), mintageLegend(rows(numbers = all.take(1))))
        assertEquals(MintageLegend(true, false), mintageLegend(rows(RegularIssueNotStruck(2011), numbers = all)))
        assertEquals(MintageLegend(true, true), mintageLegend(rows(RegularIssueNotStruck(2011, STANDARD), numbers = all)))
        assertEquals(1, rows(RegularIssueNotStruck(2011, STANDARD, listOf("A")), numbers = all).size)
    }

    /** Monaco 2: la serie finisce nel 2024, e un taglio ereditato mostra solo gli anni della serie guardata. */
    @Test
    fun theSignStaysInsideTheYearsOfTheSeries() {
        for (country in series.groupBy { it.paese }.values) for (s in country) for (d in denominationsOf(country, s)) {
            assertTrue(d.image.nonConiate.all { d.contains(it.anno) })
        }
    }

    /** [RegularIssueImage] è salvata come JSON in Room, e l'asset di prima non ha il campo: devono aprirsi tutti e due. */
    @Test
    fun oldDataWithoutTheFieldStillOpens() {
        val converters = RegularIssueConverters()
        val image = image("Estonia", "20 cent")
        val old = converters.immaginiToString(listOf(image)).replace(Regex(",\"nonConiate\":\\[.*?](?=[,}])"), "")
        assertFalse("nonConiate" in old)
        assertEquals(listOf(image.copy(nonConiate = emptyList())), converters.immaginiFromString(old))
        val json = """{"taglio":"1 cent","taglio_raw":"1 cent","licenza_immagine":""}"""
        assertTrue(Json.decodeFromString<RegularIssueImageJson>(json).nonConiate.isEmpty())
    }
}
