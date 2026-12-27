package com.michele.eurocoins.data

import com.michele.eurocoins.text.WithTexts
import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** L'export CSV della collezione (Pro), sul catalogo vero. */
class CollectionCsvTest : WithTexts() {

    private val json = Json { ignoreUnknownKeys = true }
    private val coins: List<Coin> = json.decodeFromString<List<CoinJson>>(File("src/main/assets/coins.json").readText())
        .map { it.toEntity() }
    private val series: List<RegularIssueSeries> = json
        .decodeFromString<List<RegularIssueSeriesJson>>(File("src/main/assets/regular_issues.json").readText())
        .map { it.toEntity() }

    private fun rows(items: List<CollectionItem> = emptyList(), regular: List<RegularCollectionItem> = emptyList()) =
        collectionCsvRows(items, regular, coins, series, ZoneOffset.UTC).map { it.cells }

    private fun item(coin: Coin, quality: CoinQuality = CoinQuality.STANDARD, mint: String = NO_MINT, price: Int? = null) =
        CollectionItem(
            coinKey = coin.stableKey, quality = quality, mint = mint, priceCents = price,
            purchasedOn = LocalDate.of(2026, 3, 12).toEpochDay(),
            anno = coin.anno, paese = coin.paese, tema = coin.tema, addedAt = 86_400_000L,
        )

    private fun regularItem(s: RegularIssueSeries, taglio: String, anno: Int, variety: String = "") = RegularCollectionItem(
        seriesKey = s.stableKey, taglio = taglio, anno = anno, quality = CoinQuality.STANDARD, variety = variety,
        paese = s.paese, addedAt = 0L,
    )

    private fun seriesOf(paese: String) = series.filter { it.paese == paese }.sortedBy { it.ordineCronologico }

    @Test
    fun theHeaderComesFirstAfterTheBomWithCrlfLines() {
        val text = collectionCsv(emptyList())
        assertEquals("﻿" + csvHeader().joinToString(",") + "\r\n", text)
        assertEquals(14, csvHeader().size)
    }

    @Test
    fun aCommemorativeEntryUsesTheNamesShownInTheApp() {
        val coin = coins.first { it.paese == "Germania" && it.anno == 2023 }
        val row = rows(listOf(item(coin, CoinQuality.BU, mint = "D", price = 1250))).single()
        assertEquals(
            listOf(
                "Commemorative", coin.displayCountry(), "2023", coin.displayTema(), "", "BU", "D", "", "1",
                "12.50", "2026-03-12", "1970-01-02", "", "",
            ),
            row,
        )
    }

    @Test
    fun twoFinishesOfTheSameCoinAreTwoRowsInFinishOrder() {
        val coin = coins.first()
        val out = rows(listOf(item(coin, CoinQuality.PROOF), item(coin, CoinQuality.STANDARD)))
        assertEquals(listOf("Standard", "Proof"), out.map { it[5] })
    }

    @Test
    fun commemorativeRowsFollowTheCatalogOrder() {
        val a = coins[0]
        val b = coins[10]
        assertEquals(listOf(a.displayTema(), b.displayTema()), rows(listOf(item(b), item(a))).map { it[3] })
    }

    @Test
    fun aCoinThatLeftTheCatalogStillComesOutWithItsSavedData() {
        val gone = CollectionItem(
            coinKey = "gone", quality = CoinQuality.STANDARD, anno = 2004, paese = "Italia", tema = "Old theme",
            addedAt = 0L,
        )
        val row = rows(listOf(gone)).single()
        assertEquals(listOf("Commemorative", "Italia", "2004", "Old theme"), row.take(4))
        assertEquals("", row[11]) // nessuna data di aggiunta nota
    }

    @Test
    fun aRegularYearNamesTheViewedSeriesNotTheOneItWasSavedWith() {
        // Il 5 cent francese non è mai cambiato: salvato con la serie 1, l'annata 2023 cade nella finestra della 2.
        val france = seriesOf("Francia")
        val out = rows(regular = listOf(regularItem(france[0], "5 cent", 2023), regularItem(france[0], "5 cent", 2005)))
        assertEquals(listOf("Series 1", "Series 2"), out.map { it[4] })
        assertEquals(listOf("2005", "2023"), out.map { it[2] })
        assertTrue(out.all { it[0] == "Regular Issues" && it[1] == "France" && it[3] == "5 cent" })
    }

    @Test
    fun regularRowsGoFromTheLargestDenominationAndKeepVarietyAndNoYear() {
        val greece = seriesOf("Grecia").first()
        val out = rows(
            regular = listOf(
                regularItem(greece, "1 cent", NO_YEAR),
                regularItem(greece, "2 euro", 2002, variety = VARIETY_EFS),
                regularItem(greece, "2 euro", 2002),
            ),
        )
        assertEquals(listOf("2 euro", "2 euro", "1 cent"), out.map { it[3] })
        assertEquals(listOf("", "EFS", ""), out.map { it[7] })
        assertEquals("", out.last()[2]) // voce di Quick add senza anno
    }

    @Test
    fun commemorativeRowsComeBeforeRegularOnes() {
        val out = rows(listOf(item(coins.first())), listOf(regularItem(seriesOf("Austria").first(), "1 euro", 2010)))
        assertEquals(listOf("Commemorative", "Regular Issues"), out.map { it[0] })
    }

    @Test
    fun cellsWithCommasOrQuotesAreQuoted() {
        assertEquals("plain", csvCell("plain"))
        // Una nota che Excel leggerebbe come una formula resta testo.
        assertEquals("'=1+1", csvNote("=1+1"))
        assertEquals("'-5 euro", csvNote("-5 euro"))
        assertEquals("Mercato, 2019", csvNote("Mercato, 2019"))
        assertEquals("", csvNote(""))
        assertEquals("\"a, b\"", csvCell("a, b"))
        assertEquals("\"say \"\"hi\"\"\"", csvCell("say \"hi\""))
        assertEquals("\"two\nlines\"", csvCell("two\nlines"))
    }

    @Test
    fun noPriceAndAZeroPriceAreBothEmpty() {
        val coin = coins.first()
        assertEquals("", rows(listOf(item(coin, price = null))).single()[9])
        assertEquals("", rows(listOf(item(coin, price = 0))).single()[9])
        assertEquals("0.05", rows(listOf(item(coin, price = 5))).single()[9])
    }

    @Test
    fun theFormatFollowsHowThePhoneWritesDecimals() {
        // La regola di Excel: decimali con la virgola -> punto e virgola tra le colonne.
        listOf(Locale.ITALY, Locale.GERMANY, Locale.FRANCE, Locale.forLanguageTag("es-ES"), Locale.forLanguageTag("nl-NL"))
            .forEach { assertEquals(it.toString(), CsvFormat.SEMICOLON, CsvFormat.forLocale(it)) }
        listOf(Locale.US, Locale.UK, Locale.forLanguageTag("en-IE"), Locale.forLanguageTag("mt-MT"))
            .forEach { assertEquals(it.toString(), CsvFormat.COMMA, CsvFormat.forLocale(it)) }
    }

    @Test
    fun theSemicolonFormatWritesCommaDecimalsAndQuotesOnlyAroundSemicolons() {
        val coin = coins.first()
        val rows = collectionCsvRows(listOf(item(coin, price = 1250)), emptyList(), coins, series, ZoneOffset.UTC, CsvFormat.SEMICOLON)
        assertEquals("12,50", rows.single().cells[9])
        val text = collectionCsv(listOf(CsvRow(listOf("Germany", "a, b", "x;y", "12,50"))), CsvFormat.SEMICOLON)
        assertTrue(text.startsWith("﻿Catalog;Country;Year;"))
        // Una virgola nel titolo non serve più racchiuderla; un punto e virgola sì. Il prezzo "12,50" resta una cella.
        assertTrue(text.endsWith("\r\nGermany;a, b;\"x;y\";12,50\r\n"))
    }

    @Test
    fun theFileNameCarriesTheDate() {
        assertEquals("euro-coins-collection-2026-12-19.csv", collectionCsvFileName(LocalDate.of(2026, 12, 19)))
    }

    @Test
    fun everyCopyIsARowWithItsOwnPriceDateAndNote() {
        val coin = coins.first()
        val s = seriesOf("Austria").first()
        val out = collectionCsvRows(
            items = listOf(
                item(coin, price = 100).copy(copies = 3, coinNote = "Mine", others = listOf(CoinCopy(250, null, "Small scratch"), CoinCopy())),
                item(coin, CoinQuality.BU),
            ),
            regularItems = listOf(regularItem(s, "1 euro", 2010).copy(copies = 2), regularItem(s, "1 euro", 2011)),
            coins = coins,
            allSeries = series,
            notes = mapOf(coin.stableKey to "Paris, page 4"),
            regularNotes = listOf(RegularCollectionNote(s.stableKey, "1 euro", 2010, "", "From a friend")),
        ).map { it.cells }
        assertTrue(out.all { it.size == csvHeader().size })
        fun column(name: String) = out.map { it[csvHeader().indexOf(name)] }
        assertEquals(listOf("1", "2", "3", "1", "1", "2", "1"), column("Copy"))
        assertEquals(listOf("1.00", "2.50", "", "", "", "", ""), column("Price (EUR)"))
        assertEquals(listOf("2026-03-12", "", "", "2026-03-12", "", "", ""), column("Date"))
        assertEquals(listOf("Mine", "Small scratch", "", "", "", "", ""), column("Coin note"))
        // La nota generale è della moneta: si ripete su ogni finitura e copia; nelle Regular è dell'anno.
        assertEquals(List(4) { "Paris, page 4" } + listOf("From a friend", "From a friend", ""), column("Note"))
    }
}
