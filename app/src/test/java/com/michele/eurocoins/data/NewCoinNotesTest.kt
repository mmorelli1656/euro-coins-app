package com.michele.eurocoins.data

import java.io.File
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Le commemorative 2026, l'anno ancora in corso: 22 dalla pagina BCE (dicembre 2026), con foto e tiratura, e 10 che la BCE
 * non ha ancora, dagli emittenti nazionali, senza tiratura e senza foto (solo le due vaticane l'hanno, dal CFN). Quando una delle 10 passa alla BCE cambiano questi
 * numeri, e serve una riga in [FROZEN_COIN_KEYS].
 */
class NewCoinNotesTest {

    private val coins: List<Coin> = Json { ignoreUnknownKeys = true }
        .decodeFromString<List<CoinJson>>(File("src/main/assets/coins.json").readText())
        .map { it.toEntity() }
    private val coins2026 = coins.filter { it.anno == 2026 }
    private val official = coins2026.filter { it.fonteDati != NATIONAL_ISSUER }
    private val national = coins2026.filter { it.fonteDati == NATIONAL_ISSUER }

    @Test
    fun the2026CoinsAreInTheCatalog() {
        assertEquals(616, coins.size)
        assertEquals(32, coins2026.size)
        assertEquals(22, official.size)
        assertTrue(official.all { it.fonteDati == "ecb" })
        // Nessun doppione con la stessa moneta presa dalle due fonti: è l'elenco esatto di chi manca alla BCE.
        assertEquals(
            listOf(
                "Città del Vaticano", "Città del Vaticano", "Croazia", "Croazia", "Finlandia", "Irlanda", "Irlanda",
                "Portogallo", "San Marino", "San Marino",
            ),
            national.map { it.paese }.sorted(),
        )
        // Le tre che prima mancavano del tutto.
        listOf("Monaco" to "Valentinois", "Belgio" to "NMBS/SNCB", "Lituania" to "energy independence").forEach { (paese, word) ->
            assertEquals(1, official.count { it.paese == paese && word in it.tema })
        }
    }

    @Test
    fun only2026ComesFromNationalIssuers() {
        assertTrue(coins.filter { it.fonteDati == NATIONAL_ISSUER }.all { it.anno == 2026 })
    }

    @Test
    fun every2026NoteIsAnEnglishSentence() {
        assertTrue(official.none { it.noteStoriche.isNullOrBlank() })
        val notes = coins2026.mapNotNull { it.noteStoriche }
        assertEquals(30, notes.size) // senza nota solo le due del Vaticano
        // Iniziale maiuscola, punto finale (anche prima di una chiusura di virgolette), niente "[es]"/"Sintesi…".
        assertTrue(notes.all { it.first().isUpperCase() })
        assertTrue(notes.all { it.trimEnd('"', '”', '’', ')').last() in ".!?" })
        assertTrue(notes.none { it.startsWith("[") || it.contains("Sintesi") })
        // Niente segni editoriali ("[...]", "[from …]") rimasti dalla traduzione dei testi.
        assertTrue(notes.none { it.contains('[') || it.contains(']') })
    }

    /**
     * Senza una fonte UE la tiratura non si mostra: quello degli emittenti nazionali è un volume annunciato o un
     * contingente, e i numeri per finitura di Numista ne sono la divisione. Meglio "—" (scelta del proprietario,
     * 2026-10-09). Ci pensa `scripts/update-commemorative-year.ps1`.
     */
    @Test
    fun coinsWithoutAnEuSourceShowNoMintageAndOnlyTheVaticanOnesAPhoto() {
        assertTrue(national.none { it.tiratura != null })
        assertTrue(national.none { it.tiraturaNumistaStandard != null || it.tiraturaNumistaBu != null || it.tiraturaNumistaProof != null })
        val withPhoto = national.filter { it.urlImmagineFonte != null }
        assertEquals(listOf("Città del Vaticano", "Città del Vaticano"), withPhoto.map { it.paese })
        assertTrue(withPhoto.all { isCfnPhoto(it.urlImmagineFonte) && !it.immaginePlaceholder })
    }

    /** Il valore BCE invece si usa, come per tutti gli altri anni, e ogni foto viene dalla sua pagina 2026. */
    @Test
    fun ecbCoinsHaveMintageAndPhoto() {
        assertTrue(official.all { (it.tiratura ?: 0) > 0 })
        assertTrue(official.all { it.urlImmagineFonte!!.startsWith("https://www.ecb.europa.eu/euro/coins/comm/html/comm_2026/") })
        assertTrue(official.none { it.immaginePlaceholder })
        fun mintage(paese: String, word: String) = official.single { it.paese == paese && word in it.tema }.tiratura
        assertEquals(315_000, mintage("Francia", "Little Prince"))
        assertEquals(20_000_000, mintage("Francia", "Navy"))
        // Non i numeri annunciati a ottobre: Finlandia 180 000, Portogallo 515 000, Slovenia 994 000.
        assertEquals(204_000, mintage("Finlandia", "Yle"))
        assertEquals(500_000, mintage("Portogallo", "Rotarians"))
        assertEquals(1_000_000, mintage("Slovenia", "Cankar"))
        assertFalse(official.any { it.numistaId == null })
    }

    private companion object {
        const val NATIONAL_ISSUER = "emittente_nazionale"
    }
}
