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

/**
 * Sotto ogni descrizione di serie c'è la fonte con il link alla pagina da cui viene QUEL testo, nella lingua mostrata. Il test non
 * va in rete: gli indirizzi sono stati aperti e confrontati con i testi il 2026-12-28. Una serie nuova senza link fa fallire
 * [everyTextHasItsPage]: si cerca la pagina, e se non c'è si aggiunge la serie a [WITHOUT_PAGE].
 */
class SeriesTextSourceTest : WithTexts() {

    private val series: List<RegularIssueSeries> = Json { ignoreUnknownKeys = true }
        .decodeFromString<List<RegularIssueSeriesJson>>(File("src/main/assets/regular_issues.json").readText())
        .map { it.toEntity() }

    @After
    fun backToEnglish() {
        Texts.install(XmlTexts(Texts.ENGLISH))
        CoinTexts.install(emptyMap())
    }

    private fun italian() {
        Texts.install(XmlTexts(Texts.ITALIAN))
        CoinTexts.install(mapOf(Texts.ITALIAN to CoinTexts.parse(File("src/main/assets/texts_it.json").readText())))
    }

    private fun one(paese: String, ordine: Int) = series.single { it.paese == paese && it.ordineCronologico == ordine }

    private fun assertEveryTextHasItsPage() {
        val missing = series.filter { it.displayDescription().isNotBlank() && it.textSourceUrl() == null }
        assertEquals(WITHOUT_PAGE, missing.map { "${it.paese} ${it.ordineCronologico}" }.toSet())
        assertTrue(series.mapNotNull { it.textSourceUrl() }.all { it.startsWith("https://") })
        // Una pagina parla di un paese solo: due paesi con lo stesso indirizzo sono un errore di copiatura.
        for ((url, shared) in series.filter { it.textSourceUrl() != null }.groupBy { it.textSourceUrl() }) {
            assertEquals(url, 1, shared.map { it.paese }.distinct().size)
        }
    }

    @Test
    fun everyTextHasItsPage() {
        assertEveryTextHasItsPage()
        italian()
        assertEveryTextHasItsPage()
    }

    @Test
    fun englishTextsComeFromTheCommission() {
        val belgium = one("Belgio", 2)
        assertEquals("European Commission", belgium.displayTextSource())
        assertEquals("$COMMISSION/belgium_en", belgium.textSourceUrl())
        assertEquals("$COMMISSION/vatican-city_en", one("Città del Vaticano", 1).textSourceUrl())
        assertEquals(38, series.count { it.textSourceUrl().orEmpty().startsWith(COMMISSION) })
    }

    @Test
    fun italianTextsComeFromTheEcbInItalian() {
        italian()
        val belgium = one("Belgio", 2)
        assertEquals("BCE", belgium.displayTextSource())
        assertEquals("https://www.ecb.europa.eu/euro/coins/html/be.it.html", belgium.textSourceUrl())
        // I codici che non sono quelli del paese.
        assertEquals("https://www.ecb.europa.eu/euro/coins/html/et.it.html", one("Estonia", 1).textSourceUrl())
        assertEquals("https://www.ecb.europa.eu/euro/coins/html/sl.it.html", one("Slovenia", 1).textSourceUrl())
        assertEquals("https://www.ecb.europa.eu/euro/coins/html/mo.it.html", one("Monaco", 1).textSourceUrl())
        // San Marino l'abbiamo tradotto noi dal testo della Commissione: la fonte resta quella.
        assertEquals("Commissione europea", one("San Marino", 1).displayTextSource())
        assertEquals("$COMMISSION/san-marino_en", one("San Marino", 1).textSourceUrl())
    }

    @Test
    fun theLatestSeriesKeepTheirOwnSourceInBothLanguages() {
        fun hosts() = listOf(one("Città del Vaticano", 6), one("Lussemburgo", 2), one("Monaco", 3))
            .map { it.textSourceUrl()!!.removePrefix("https://www.").substringBefore('/') }
        val expected = listOf("cfn.va", "bcl.lu", "monaco-tribune.com")
        assertEquals(expected, hosts())
        italian()
        assertEquals(expected, hosts())
    }

    /** Nella pagina del paese ogni testo compare una volta sola, e insieme coprono tutte le serie. */
    @Test
    fun aSharedTextIsShownOnce() {
        fun shown(paese: String) = seriesWithDistinctTexts(series.filter { it.paese == paese }).map { it.ordineCronologico }
        assertEquals(listOf(1), shown("Belgio"))
        assertEquals(listOf(1, 6), shown("Città del Vaticano"))
        assertEquals(listOf(1, 3), shown("Monaco"))
        assertEquals(listOf(1, 2), shown("Lussemburgo"))
        assertEquals(listOf(1, 2), shown("San Marino"))
        italian()
        assertEquals(listOf(1, 6), shown("Città del Vaticano"))
        assertEquals(listOf(1, 2), shown("San Marino"))
    }

    /** Le fonti stanno tutte in fondo: con più di una, ognuna dice di quali serie parla. */
    @Test
    fun severalSourcesSayWhichSeriesTheyCover() {
        fun credits(paese: String) = seriesTextCredits(series.filter { it.paese == paese }).map { "${it.label}: ${it.source}" }
        assertEquals(listOf("Series 1–5: European Commission", "Series 6: Vatican City State (CFN)"), credits("Città del Vaticano"))
        assertEquals(listOf("Text: European Commission"), credits("Belgio"))
        // Due testi diversi dalla stessa pagina: una fonte sola.
        assertEquals(listOf("Text: European Commission"), credits("San Marino"))
        italian()
        assertEquals(listOf("Serie 1–5: BCE", "Serie 6: Città del Vaticano (CFN)"), credits("Città del Vaticano"))
        assertEquals(listOf("Serie 1: BCE", "Serie 2: BCL"), credits("Lussemburgo"))
        assertEquals(listOf("Serie 1–2: BCE", "Serie 3: Monaco Tribune"), credits("Monaco"))
        assertEquals(listOf("Testo: Commissione europea"), credits("San Marino"))
        assertEquals(listOf("Testo: BCE"), credits("Austria"))
    }

    private companion object {
        const val COMMISSION = "https://economy-finance.ec.europa.eu/euro/euro-coins-and-notes/euro-coins/national-sides-euro-coins"

        /** Serie con un testo di cui non si conosce la pagina ("Paese ordine"): oggi nessuna. */
        val WITHOUT_PAGE = emptySet<String>()
    }
}
