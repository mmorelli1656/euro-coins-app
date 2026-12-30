package com.michele.eurocoins.data

import com.michele.eurocoins.text.WithTexts
import java.io.File
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Controlla `assets/regular_issues.json` (prodotto da `scripts/export-regular-issues.ps1`) con le
 * stesse classi che lo leggono a runtime: se lo script cambia forma, o un campo nuovo non ha un
 * default, il test lo segnala prima che lo faccia il telefono (che andrebbe in crash all'avvio).
 *
 * L'asset COMMITTATO è l'export `-ExcludeNumista` (il repo è pubblico, vedi STORIA.md § Backlog):
 * i test sui dati Numista (tirature, zecca, abbinamento per anni) si saltano se non ci sono, e
 * girano sull'export completo che si genera in locale per provare l'app sul telefono.
 */
class RegularIssuesAssetTest : WithTexts() {

    // Gradle esegue gli unit test con la cartella del modulo (app/) come directory corrente.
    private val series: List<RegularIssueSeries> = Json { ignoreUnknownKeys = true }
        .decodeFromString<List<RegularIssueSeriesJson>>(File("src/main/assets/regular_issues.json").readText())
        .map { it.toEntity() }

    private val hasNumista = series.any { s -> s.immagini.any { it.numistaId != null } }

    private fun image(paese: String, ordine: Int, taglio: String): RegularIssueImage =
        series.first { it.paese == paese && it.ordineCronologico == ordine }.immagini.first { it.taglio == taglio }

    @Test
    fun everyTaglioHasATextExceptWhereNoSourceIsCurrentEnough() {
        val images = series.flatMap { it.immagini }
        assertEquals(311, images.size)
        assertTrue(images.all { it.descrizioneFonte in listOf("ecb", "numista", "bcl") })
        // Numista mette "(fr)", "(de)"... davanti ai testi non inglesi: sono da riscrivere in $ManualTexts dello script.
        assertEquals(emptyList<String>(), images.mapNotNull { it.descrizione }.filter { Regex("^\\s*\\([a-z]{2}\\)").containsMatchIn(it) })
    }

    @Test
    fun luxembourg2026HasOneTextPerDesignAndMonaco2025OnlyItsOwn() {
        fun texts(paese: String, ordine: Int) = series.first { it.paese == paese && it.ordineCronologico == ordine }.immagini.groupBy({ it.descrizione!! }, { it.taglio })
        assertEquals(
            setOf(setOf("1 cent", "2 cent", "5 cent"), setOf("10 cent", "20 cent", "50 cent"), setOf("1 euro", "2 euro")),
            texts("Lussemburgo", 2).values.map { it.toSet() }.toSet(),
        )
        assertTrue(texts("Monaco", 3).keys.none { "first series" in it || "Rainier" in it })
    }

    @Test
    fun onlyCoinsStillInProductionKeepTheYearUnderASingleMintage() {
        fun image(paese: String, ordine: Int) = series.first { it.paese == paese && it.ordineCronologico == ordine }.immagini.first { it.taglio == "1 euro" }
        assertTrue(image("Lussemburgo", 2).isSingleYear(2026))
        assertFalse(image("Lussemburgo", 2).isSingleYear(2027))
        assertTrue(image("Città del Vaticano", 2).isSingleYear(2026))
        assertFalse(image("Monaco", 3).isSingleYear(2026))
        assertFalse(image("Lussemburgo", 1).isSingleYear(2026))
    }

    /**
     * Disegnatore consolidato (ottobre 2026): tabella ufficiale EC/BCE/BSI e banche centrali, poi Numista
     * designers; dal 2026-10-18 anche il "probabile" (l'incisore usato come ipotesi), marcato da
     * `disegnatoreProbabile`. Con `-ExcludeNumista` non ci sono i type e la colonna resta vuota, quindi il test salta.
     */
    @Test
    fun designersComeFromTheConsolidatedField() {
        assumeTrue(hasNumista)
        val images = series.flatMap { it.immagini }
        val designers = images.filter { it.disegnatoreRaw != null }
        // 295 tagli dal 2026-12-26, con gli 8 del Vaticano 2026 (certi); 287 al 2026-10-18: 257 certi + 30 probabili (erano 176 il 2026-10-15, 25 col solo campo grezzo Numista)
        assertEquals(295, designers.size)
        assertEquals(30, designers.count { it.disegnatoreProbabile })
        // il flag senza nome non ha senso
        assertTrue(images.none { it.disegnatoreProbabile && it.disegnatoreRaw == null })
        // Croazia 10/20/50 cent: la BCE nomina Ivan Domagoj Račić, Numista dava un altro nome
        assertEquals("Ivan Domagoj Račić", image("Croazia", 1, "10 cent").disegnatoreRaw)
        assertEquals(false, image("Croazia", 1, "10 cent").disegnatoreProbabile)
        // Francia 2024 10/50 cent: nessuna fonte, nemmeno l'incisore
        assertTrue(images.any { it.disegnatoreRaw == null })
    }
    @Test
    fun numistaDataComesWithItsAttribution() {
        assumeTrue(hasNumista)
        val images = series.flatMap { it.immagini }
        // 0 dal dataset del 2026-10-04: il Lussemburgo 2026 2 euro ha ora il suo type (N#585823)
        assertEquals(0, images.count { it.descrizione == null })
        // Monaco 2025, centesimi: nessuna scheda della serie 3, ma il numero viene da Numista e la scheda è tra le fonti.
        assertTrue(images.all { it.numistaId != null || it.tirature.isEmpty() || it.fontiTirature.any { s -> numistaCardOf(s) != null } })
    }

    /** Tirature corrette o aggiunte dai registri della pipeline (2026-12-30): qualche numero per paese, e chi li ha pubblicati. */
    @Test
    fun officialMintagesReplaceTheWrongOnes() {
        assumeTrue(hasNumista)
        fun mintage(image: RegularIssueImage, year: Int, quality: CoinQuality) =
            image.tirature.singleOrNull { it.anno == year && it.quality == quality }?.tiratura
        val germany = image("Germania", 1, "10 cent")
        assertEquals(42_000L, mintage(germany, 2025, CoinQuality.BU))
        assertEquals(40_200L, mintage(germany, 2025, CoinQuality.PROOF))
        // 2026: la circolante sì, i set no (42.000 e 41.000 sono massimi annunciati).
        assertEquals(10_350_000L, mintage(germany, 2026, CoinQuality.STANDARD))
        assertEquals(null, mintage(germany, 2026, CoinQuality.BU))
        assertEquals(listOf("muenze_deutschland", "bundesbank"), germany.fontiTirature)
        assertEquals(40_000_000L, mintage(image("Italia", 1, "5 cent"), 2014, CoinQuality.STANDARD))
        assertEquals(45_000L, mintage(image("Città del Vaticano", 5, "1 euro"), 2024, CoinQuality.BU))
        assertEquals(setOf<Long?>(7_000L), REGULAR_DENOMINATIONS.map { mintage(image("Finlandia", 1, it), 2023, CoinQuality.BU) }.toSet())
        // Dove tutto viene da Numista la lista è vuota.
        assertTrue(image("Finlandia", 1, "1 cent").fontiTirature.isEmpty())
    }

    @Test
    fun everyMintageSourceHasANameAndALink() {
        val sources = series.flatMap { it.immagini }.flatMap { it.fontiTirature }.distinct()
        assumeTrue(sources.isNotEmpty())
        val official = sources.filter { numistaCardOf(it) == null }
        assertTrue(official.size >= 9)
        for (source in official) {
            assertTrue(source, displaySourceName(source) != source.uppercase() || source in listOf("ipzs", "incm"))
            assertTrue(source, mintageSourceUrl(source)!!.startsWith("https://"))
        }
        assertEquals(5028, numistaCardOf("numista:5028"))
    }

    /** Monaco 2025, centesimi: spostati dalla serie 2 alla 3. L'elenco degli anni della 2 finiva già al 2024. */
    @Test
    fun monaco2025CentsMovedToTheThirdSeries() {
        assumeTrue(hasNumista)
        for (taglio in listOf("1 cent", "2 cent", "5 cent", "10 cent", "20 cent", "50 cent")) {
            val old = image("Monaco", 2, taglio)
            assertEquals(2024, old.annoFine)
            assertTrue(old.tirature.none { it.anno == 2025 } && old.zecchePerAnno.none { it.anno == 2025 })
            val new = image("Monaco", 3, taglio)
            assertEquals(listOf(RegularIssueMintage(2025, CoinQuality.BU, 7_000L)), new.tirature)
        }
    }

    /** [RegularIssueImage] è salvata come JSON in Room: una riga scritta dalla versione di prima deve leggersi ancora. */
    @Test
    fun aRowSavedBeforeTheSourcesFieldStillOpens() {
        val converters = RegularIssueConverters()
        val image = image("Germania", 1, "10 cent")
        val old = converters.immaginiToString(listOf(image)).replace(Regex(",\"fontiTirature\":\\[[^]]*]"), "")
        assertFalse("fontiTirature" in old)
        assertEquals(listOf(image.copy(fontiTirature = emptyList())), converters.immaginiFromString(old))
    }

    @Test
    fun coinsWithTheSameDesignShareTheSameText() {
        assumeTrue(hasNumista)
        fun text(paese: String, ordine: Int, taglio: String) = image(paese, ordine, taglio).descrizione
        // Belgio: un solo ritratto per tutti e otto i tagli (prima 4 testi diversi da 72 a 340 caratteri).
        val belgium = listOf("1 cent", "2 cent", "5 cent", "10 cent", "20 cent", "50 cent", "1 euro", "2 euro")
            .map { text("Belgio", 3, it) }
        assertEquals(1, belgium.distinct().size)
        assertTrue(belgium.first()!!.length > 300)
        // Cipro: i tre centesimi col muflone hanno la descrizione più ricca (due mufloni, due lingue).
        assertEquals(text("Cipro", 1, "1 cent"), text("Cipro", 1, "5 cent"))
        // Il Portogallo ha TRE sigilli diversi: 1-2-5 cent condividono il testo, ma non con 10-20-50 cent né con gli euro.
        assertEquals(text("Portogallo", 1, "1 cent"), text("Portogallo", 1, "5 cent"))
        assertTrue(text("Portogallo", 1, "1 cent") != text("Portogallo", 1, "10 cent"))
        assertTrue(text("Portogallo", 1, "10 cent") != text("Portogallo", 1, "2 euro"))
        // Monaco 2025: il testo francese di 1 euro cede a quello inglese del 2 euro.
        assertEquals(text("Monaco", 3, "2 euro"), text("Monaco", 3, "1 euro"))
        // Disegni diversi nella stessa famiglia non si toccano: Croazia 2 euro (mappa) e 50 cent (Tesla).
        assertTrue(text("Croazia", 1, "2 euro") != text("Croazia", 1, "50 cent"))
    }

    /** Vaticano 2026 (Leone XIV): foto CFN, una per disegno. Tiratura: le due serie BU del CFN, 43.774 + 6.226. */
    @Test
    fun theVatican2026SeriesHasItsEightCoinsWithCfnPhotos() {
        val serie = series.single { it.paese == "Città del Vaticano" && it.ordineCronologico == 6 }
        assertEquals("Città del Vaticano|6", serie.stableKey)
        assertEquals(REGULAR_DENOMINATIONS.toSet(), serie.immagini.map { it.taglio }.toSet())
        assertTrue(serie.immagini.all { isCfnPhoto(it.urlImmagineFonte) && it.fonteDati == "vaticanstate_cfn" })
        val groups = serie.immagini.groupBy { it.urlImmagineFonte }.values.map { g -> g.map { it.taglio }.toSet() }.toSet()
        assertEquals(setOf(setOf("1 cent", "2 cent", "5 cent"), setOf("10 cent", "20 cent", "50 cent"), setOf("1 euro"), setOf("2 euro")), groups)
        assertTrue(serie.immagini.all { it.annoInizio == 2026 && it.annoFine == null })
        assumeTrue(hasNumista)
        assertTrue(serie.immagini.all { it.tirature == listOf(RegularIssueMintage(2026, CoinQuality.BU, 50_000L)) })
        assertTrue(serie.immagini.all { it.numistaId != null && it.disegnatoreRaw == "Daniela Longo" && !it.disegnatoreProbabile })
        // Nessun'altra serie usa foto CFN: l'eccezione è solo questa.
        assertEquals(8, series.sumOf { s -> s.immagini.count { isCfnPhoto(it.urlImmagineFonte) } })
    }

    @Test
    fun billionsFitAndSurviveTheRoundTrip() {
        assumeTrue(hasNumista)
        val germany = image("Germania", 1, "1 cent")
        val first = germany.tirature.first { it.anno == 2002 && it.quality == CoinQuality.STANDARD }
        assertEquals(4_000_000_000L, first.tiratura)
    }

    @Test
    fun designsThatChangeAreSplitAcrossSeriesByYear() {
        assumeTrue(hasNumista)
        // Vaticano 2005: esiste sia come Giovanni Paolo II (serie 1) sia come Sede Vacante (serie 2).
        val vatican = "Città del Vaticano"
        assertEquals(listOf(2002, 2003, 2004, 2005), image(vatican, 1, "2 euro").tirature.map { it.anno }.distinct())
        assertEquals(listOf(2005), image(vatican, 2, "2 euro").tirature.map { it.anno }.distinct())
        // Belgio: tre serie, tre intervalli senza sovrapposizioni.
        val ranges = (1..3).map { n -> image("Belgio", n, "1 euro").tirature.map { it.anno } }
        assertTrue(ranges[0].max() < ranges[1].min() && ranges[1].max() < ranges[2].min())
    }

    @Test
    fun mintsAreShownAsCountryWithoutDuplicates() {
        assumeTrue(hasNumista)
        // 5 zecche regionali tedesche → un solo "Germany"
        assertEquals("Germany", image("Germania", 1, "1 euro").displayMint())
        assertEquals("Italy", image("Italia", 1, "2 euro").displayMint())
        // "Mint of Finland; Mint of Finland; Royal Dutch Mint" nel dataset grezzo: un solo Finland.
        assertEquals("Finland, Netherlands", image("Finlandia", 1, "1 cent").displayMint())
        // il dato grezzo non si tocca
        assertTrue(image("Germania", 1, "1 euro").zeccaFisicaRaw!!.contains("Berlin"))
    }

    /** I Dettagli e la tabella "by year" devono dire le stesse zecche: l'Irlanda ne elencava sei, cinque mai viste negli anni. */
    @Test
    fun detailsNeverNameAMintThatTheYearsDoNotShow() {
        assumeTrue(hasNumista)
        for (s in series) for (image in s.immagini) {
            val name = "${s.paese} ${s.ordineCronologico} ${image.taglio}"
            val shown = image.displayMint()?.split(", ").orEmpty().map { it.removeSuffix(" ?") }
            val inYears = image.zecchePerAnno.flatMap { it.zecche + it.probabili }.toCountries()
            assertTrue("$name: negli anni ma non nei Dettagli ${inYears - shown.toSet()}", shown.containsAll(inYears))
            val known = image.zecchePerAnno.map { it.anno }.toSet()
            if (known.isNotEmpty() && image.tirature.all { it.anno in known }) assertEquals(name, inYears.toSet(), shown.toSet())
        }
        assertEquals("Ireland", image("Irlanda", 1, "2 euro").displayMint())
        assertEquals("Greece, Finland", image("Grecia", 1, "1 euro").displayMint())
        // Lettonia: per quasi tutti gli anni la zecca non è nota, quindi l'elenco resta intero.
        assertEquals("Italy, Netherlands, Germany", image("Lettonia", 1, "2 euro").displayMint())
        // Lussemburgo 2026: Utrecht i set, Parigi la circolazione. Finlandia: dal 2025 non conia più la zecca finlandese.
        assertEquals("France, Netherlands", image("Lussemburgo", 2, "2 euro").displayMint())
        assertEquals("Netherlands", labelsFor("Finlandia", 1, "2 euro").getValue(2025).text)
    }

    private fun commemoratives(): List<Coin> = Json { ignoreUnknownKeys = true }
        .decodeFromString<List<CoinJson>>(File("src/main/assets/coins.json").readText())
        .map { it.toEntity() }

    /** Due commemorative lussemburghesi avevano i dati Numista di un'altra moneta: 35 milioni di pezzi per il 2004. */
    @Test
    fun noTwoCommemorativesShareANumistaPage() {
        val shared = commemoratives().filter { it.numistaId != null }.groupBy { it.numistaId }.filterValues { it.size > 1 }
        assertTrue(shared.values.map { g -> g.map { "${it.paese} ${it.anno} ${it.tema}" } }.toString(), shared.isEmpty())
        assertTrue(commemoratives().none { it.numistaId == 144 })
    }

    private fun labelsFor(paese: String, ordine: Int, taglio: String): Map<Int, YearMintLabel> {
        val image = image(paese, ordine, taglio)
        return yearMintLabels(image.zecchePerAnno, groupMintagesByYear(image.tirature).map { it.first })
    }

    @Test
    fun mintPerYearIsLabelledOnlyWhereItVaries() {
        assumeTrue(hasNumista)
        // Lussemburgo 1 euro: Royal Dutch Mint 2002-2004, poi Mint of Finland (lettera S → F, marchio)
        val lux = labelsFor("Lussemburgo", 1, "1 euro")
        assertEquals("Netherlands", lux.getValue(2002).text)
        assertEquals("Finland", lux.getValue(2005).text)
        // Slovenia: il 2007 è certo, gli anni senza circolazione solo probabili (mai uguali al certo)
        val slovenia = labelsFor("Slovenia", 1, "1 euro")
        assertEquals(MintLevel.CERTAIN, slovenia.getValue(2007).level)
        assertEquals(MintLevel.PROBABLE, slovenia.getValue(2008).level)
        // zecca fissa (anche Germania con 5 lettere, Irlanda per regola nazionale): niente etichette
        for ((paese, taglio) in listOf("Italia" to "2 euro", "Germania" to "1 euro", "Austria" to "2 euro", "Francia" to "1 euro")) {
            assertTrue("$paese $taglio", labelsFor(paese, 1, taglio).isEmpty())
        }
    }

    @Test
    fun greece2002IsSplitBetweenTheNationalMintAndTheHelpingOnes() {
        assumeTrue(hasNumista)
        val image = image("Grecia", 1, "1 euro")
        val parts = yearMintParts(image.zecchePerAnno.first { it.anno == 2002 })
        assertEquals(listOf("Finland", "Greece"), parts.map { it.country })
        // la divisione somma esattamente il totale dell'anno mostrato nella riga
        val total = image.tirature.first { it.anno == 2002 && it.quality == CoinQuality.STANDARD }.tiratura
        assertEquals(total, parts.sumOf { it.values.getValue(CoinQuality.STANDARD) })
        val bu = image.tirature.first { it.anno == 2002 && it.quality == CoinQuality.BU }.tiratura
        assertEquals(bu, parts.sumOf { it.values[CoinQuality.BU] ?: 0L })
        // 20 cent: la zecca estera è Madrid; il solo 2002 greco si divide, nessun altro paese/anno
        assertEquals(listOf("Spain", "Greece"), yearMintParts(image("Grecia", 1, "20 cent").zecchePerAnno.first { it.anno == 2002 }).map { it.country })
        val split = series.flatMap { s -> s.immagini.map { s.paese to it } }
            .flatMap { (paese, img) -> img.zecchePerAnno.filter { yearMintParts(it).isNotEmpty() }.map { paese to it.anno } }
        assertTrue("Divisi solo Grecia 2002: $split", split.all { it == ("Grecia" to 2002) })
        assertEquals(8, split.size)
    }

    @Test
    fun everyYearMintInTheAssetHasACountry() {
        val unknown = series.flatMap { it.immagini }.flatMap { it.zecchePerAnno }
            .flatMap { it.zecche + it.probabili }.filter { !isKnownMint(it) }.toSet()
        assertTrue("Zecche per anno senza paese in MintNames.kt: $unknown", unknown.isEmpty())
    }

    @Test
    fun everyMintInTheAssetHasACountry() {
        val unknown = series.flatMap { it.immagini }
            .flatMap { it.zeccaFisicaRaw?.split("; ").orEmpty() }
            .map { it.trim() }.filter { it.isNotEmpty() && !isKnownMint(it) }.toSet()
        assertTrue("Zecche senza paese in MintNames.kt: $unknown", unknown.isEmpty())
    }
}
