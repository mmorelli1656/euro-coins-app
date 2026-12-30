package com.michele.eurocoins.data

import java.io.File
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Controlla `assets/mint_letters.json` (prodotto da `scripts/export-mint-letters.ps1`) con le stesse
 * classi dell'app e lo incrocia con gli altri due asset: la somma delle lettere deve dare i totali
 * già mostrati, altrimenti l'app direbbe due numeri diversi per la stessa moneta. Nei set tedeschi 2016-2025 Numista
 * scriveva il totale su ogni zecca: lì il totale è quello ufficiale, e le lettere ci sono solo dal 2021, quando la
 * statistica ufficiale le dà una per una (2026-12-30).
 */
class MintLettersAssetTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val letters = MintLetters.parse(File("src/main/assets/mint_letters.json").readText())

    private val series: List<RegularIssueSeries> = json
        .decodeFromString<List<RegularIssueSeriesJson>>(File("src/main/assets/regular_issues.json").readText())
        .map { it.toEntity() }

    private val coins: List<CoinJson> = json.decodeFromString(File("src/main/assets/coins.json").readText())

    private val germanLetters = listOf("A", "D", "F", "G", "J")

    @Test
    fun everyGermanYearHasAllFiveLettersInOrder() {
        val raw = json.decodeFromString<MintLettersJson>(File("src/main/assets/mint_letters.json").readText())
        // Erano 191: in 6 (10 cent 2016, 50 cent 2016-2020) c'erano solo i set, con i numeri sbagliati.
        assertEquals(185, raw.circolanti.size)
        assertEquals(35, raw.commemorative.size) // le 33 fino al 2025 più Adenauer e Bremen 2026
        assertTrue(raw.circolanti.all { it.paese == "Germania" && it.zecche.map { z -> z.lettera } == germanLetters })
        assertTrue(raw.commemorative.all { it.zecche.map { z -> z.lettera } == germanLetters })
    }

    @Test
    fun circulationLookupUsesPaeseTaglioAnno() {
        val shares = letters.forCirculation("Germania", "1 cent", 2005)
        assertEquals(germanLetters, shares.map { it.lettera })
        assertEquals(120_000_000L, shares.first { it.lettera == "A" }.standard)
        assertEquals(84_000_000L, shares.first { it.lettera == "G" }.standard)
        // Anni senza lettere nel dato (2 euro 2007 non è su Numista): vuoto, non un'eccezione.
        assertTrue(letters.forCirculation("Germania", "2 euro", 2007).isEmpty())
        assertTrue(letters.forCirculation("Francia", "1 cent", 2005).isEmpty())
    }

    @Test
    fun commemorativeLookupUsesNumistaIdAndYear() {
        val shares = letters.forCommemorative(2169, 2006) // Schleswig-Holstein
        assertEquals(30_110_000L, shares.sumOf { it.standard ?: 0L })
        assertEquals(7_250_000L, shares.first { it.lettera == "F" }.standard)
        assertEquals(85_000L, shares.first { it.lettera == "A" }.bu)
        assertEquals(75_000L, shares.first { it.lettera == "A" }.proof)
        assertTrue(letters.forCommemorative(null, 2006).isEmpty())
        assertTrue(letters.forCommemorative(2169, 2007).isEmpty())
    }

    @Test
    fun commemorativeLettersAddUpToTheCoinTotals() {
        val german = coins.filter { it.paese == "Germania" && it.numistaId != null }
        assertEquals(35, german.size)
        for (coin in german) {
            val shares = letters.forCommemorative(coin.numistaId, coin.anno)
            assertEquals("${coin.anno} ${coin.tema}", germanLetters, shares.map { it.lettera })
            fun total(q: CoinQuality) = shares.sumOf { it.mintageFor(q) ?: 0L }
            assertEquals(coin.tema, (coin.tiraturaNumistaStandard ?: 0).toLong(), total(CoinQuality.STANDARD))
            assertEquals(coin.tema, (coin.tiraturaNumistaBu ?: 0).toLong(), total(CoinQuality.BU))
            assertEquals(coin.tema, (coin.tiraturaNumistaProof ?: 0).toLong(), total(CoinQuality.PROOF))
        }
    }

    @Test
    fun circulationLettersAddUpToTheYearTotalsShownByTheRegularCatalog() {
        val images = series.first { it.paese == "Germania" }.immagini
        var checked = 0
        val onlyTotal = mutableListOf<Pair<Int, CoinQuality>>()
        for (image in images) {
            for (year in image.tirature.map { it.anno }.distinct()) {
                val shares = letters.forCirculation("Germania", image.taglio, year)
                if (shares.isEmpty()) continue
                for (quality in CoinQuality.values()) {
                    val shown = image.tirature.filter { it.anno == year && it.quality == quality }.sumOf { it.tiratura }
                    val known = shares.mapNotNull { it.mintageFor(quality) }
                    if (known.isEmpty() && shown > 0) onlyTotal += year to quality
                    else assertEquals("${image.taglio} $year $quality", shown, known.sum())
                }
                checked++
            }
        }
        assertEquals(185, checked)
        // Il totale senza lettere resta solo nei set 2016-2020, dove la statistica dà D, F, G e J insieme.
        assertEquals((2016..2020).toSet(), onlyTotal.map { it.first }.toSet())
        assertTrue(onlyTotal.none { it.second == CoinQuality.STANDARD })
        val sets2025 = letters.forCirculation("Germania", "10 cent", 2025)
        assertEquals(listOf<Long?>(9_600L, 8_100L, 8_100L, 8_100L, 8_100L), sets2025.map { it.bu })
        assertEquals(listOf<Long?>(9_900L, 7_800L, 7_400L, 7_600L, 7_500L), sets2025.map { it.proof })
        // Set 2002-2015: Numista scrive "In Sets" su molti tagli e BU sul 10 cent dello stesso set. Il 1 cent 2015 contava solo una zecca.
        val ten = images.first { it.taglio == "10 cent" }
        for (taglio in listOf("1 cent", "2 cent", "5 cent", "20 cent", "50 cent", "1 euro")) {
            val bu = images.first { it.taglio == taglio }.tirature.first { it.anno == 2015 && it.quality == CoinQuality.BU }.tiratura
            assertEquals(taglio, ten.tirature.first { it.anno == 2015 && it.quality == CoinQuality.BU }.tiratura, bu)
        }
        // Dove Numista non concorda con il 10 cent non si scrive niente.
        assertTrue(images.first { it.taglio == "20 cent" }.tirature.none { it.anno == 2012 && it.quality == CoinQuality.BU })
        // Dove le lettere di Numista danno il totale ufficiale restano.
        assertEquals(68_800L, letters.forCirculation("Germania", "1 cent", 2022).sumOf { it.proof ?: 0L })
    }
}
