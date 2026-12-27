package com.michele.eurocoins.data

import com.michele.eurocoins.data.backup.BackupFile
import com.michele.eurocoins.data.backup.BackupStatus
import com.michele.eurocoins.data.backup.backupStatus
import com.michele.eurocoins.data.backup.toBackupItem
import com.michele.eurocoins.data.backup.toCollectionItem
import java.io.File
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Una chiave già arrivata agli utenti non deve sparire mai: la moneta segnata resterebbe orfana, nel database e nei
 * backup su Drive. `published_coin_keys.txt` sono le chiavi del catalogo di `versionCode` 5 (616: le 613 del 4, di cui 29 del 2026 con la chiave dell'emittente nazionale, e 3 nuove del 2026).
 * Quando esce un .aab con monete nuove si AGGIUNGONO le loro chiavi, non se ne toglie nessuna. Se questo test fallisce
 * manca una riga in [FROZEN_COIN_KEYS].
 */
class PublishedCoinKeysTest {

    private val coins: List<Coin> = Json { ignoreUnknownKeys = true }
        .decodeFromString<List<CoinJson>>(File("src/main/assets/coins.json").readText())
        .map { it.toEntity() }

    private val published: List<String> = File("src/test/resources/published_coin_keys.txt").readLines().filter { it.isNotBlank() }

    @Test
    fun everyPublishedKeyStillLeadsToExactlyOneCoin() {
        assertEquals(616, published.toSet().size)
        val byKey = coins.groupBy { it.stableKey }
        val lost = published.filter { byKey[it]?.size != 1 }
        assertTrue("Chiavi pubblicate senza (o con più di) una moneta:\n" + lost.joinToString("\n"), lost.isEmpty())
    }

    /** Le 29 chiavi del 2026 dell'emittente nazionale portano alla moneta giusta: stesso paese e stesso anno. */
    @Test
    fun the29NationalIssuerKeysOf2026LeadToA2026CoinOfTheSameCountry() {
        val old = published.filter { it.startsWith("emittente_nazionale|2026|") }
        assertEquals(29, old.size)
        old.forEach { key ->
            val coin = coins.single { it.stableKey == key }
            assertEquals(2026, coin.anno)
            assertEquals(key.split("|")[2], coin.paese)
        }
    }

    @Test
    fun everyFrozenKeyIsInUseAndNeverMapsTwoCoinsToTheSameKey() {
        val natural = coins.map { it.naturalKey }.toSet()
        assertTrue(FROZEN_COIN_KEYS.keys.all { it in natural })
        assertEquals(FROZEN_COIN_KEYS.size, FROZEN_COIN_KEYS.values.toSet().size)
        assertTrue(FROZEN_COIN_KEYS.values.all { it in published })
        // Le chiavi nuove non sono mai state pubblicate: nessuno può averle nel database.
        assertTrue(FROZEN_COIN_KEYS.keys.none { it in published })
    }

    /** Un paese con due monete 2026 non deve averle scambiate: si controllano tutte e quattro le coppie più Spagna e Slovacchia. */
    @Test
    fun coinsOfTheSameCountryAreNotSwapped() {
        fun tema(keyPart: String) = coins.single { it.stableKey.startsWith("emittente_nazionale|2026|") && keyPart in it.stableKey }.tema
        assertTrue("Poblet" in tema("monastery-of-poblet"))
        assertTrue("article 49" in tema("spain-and-disability"))
        assertTrue("Football" in tema("czechoslovak-footballers"))
        assertTrue("Trenčín" in tema("tren-n-european-capital"))
        assertTrue("Adenauer" in tema("konrad-adenauer"))
        assertTrue("Bremen" in tema("bremen-klimahaus"))
        assertTrue("Little Prince" in tema("the-little-prince"))
        assertTrue("Navy" in tema("marine-nationale"))
        assertTrue("Valletta" in tema("maltese-walled-cities"))
        assertTrue("tal-fenek" in tema("il-kelb-tal-fenek"))
        assertTrue("Francis" in tema("Italia|800th-anniversary"))
        assertTrue("Collodi" in tema("carlo-collodi"))
        assertTrue("accession" in tema("accession-to-the-throne"))
        assertTrue("Charlemagne" in tema("charlemagne-prize"))
        assertTrue("Yle" in tema("yleisradio"))
        assertTrue("Pietilä" in tema("raili-and-reima"))
        assertTrue("Rotarians" in tema("Portogallo|rotary"))
        assertTrue("Gulbenkian" in tema("calouste-gulbenkian"))
    }

    /** Un backup scritto dalla versione 4 (chiave dell'emittente nazionale) si ripristina sulla moneta BCE, senza modifiche in sospeso. */
    @Test
    fun aBackupMadeBeforeTheEcbPageRestoresOnTheEcbCoin() {
        val text = """
            {"schemaVersion":4,"exportedAt":1,"items":[{"coinKey":"emittente_nazionale|2026|Estonia|sipsik","quality":"BU",
            "priceCents":850,"anno":2026,"paese":"Estonia","tema":"Sipsik","addedAt":7}]}
        """.trimIndent()
        val file = BackupFile.decode(text)
        val restored = file.items.mapNotNull { it.toCollectionItem() }
        val coin = coins.singleOrNull { it.stableKey == restored.single().coinKey }
        assertNotNull(coin)
        assertEquals("ecb", coin!!.fonteDati)
        assertNotNull(coin.urlImmagineFonte)
        assertEquals(850, restored.single().priceCents)
        assertEquals(BackupStatus.UpToDate, backupStatus(file, restored, emptyList()))
        // E il contrario: un backup di oggi usa ancora la chiave che l'app vecchia conosce.
        assertEquals("emittente_nazionale|2026|Estonia|sipsik", restored.single().copy(coinKey = coin.stableKey).toBackupItem().coinKey)
        assertNull(FROZEN_COIN_KEYS[coin.stableKey])
    }

    /** Lussemburgo 2023: il titolo sbagliato ("Luxembourg") è nella chiave di chi ha già la moneta, e ci resta. */
    @Test
    fun theLuxembourg2023CoinWithTheWrongTitleIsStillOwned() {
        val old = "ecb|2023|Lussemburgo|luxembourg"
        assertTrue(old in published)
        val text = """
            {"schemaVersion":4,"exportedAt":1,"items":[{"coinKey":"$old","quality":"BU","priceCents":1200,"anno":2023,
            "paese":"Lussemburgo","tema":"Luxembourg","addedAt":7}]}
        """.trimIndent()
        val file = BackupFile.decode(text)
        val restored = file.items.mapNotNull { it.toCollectionItem() }
        val coin = coins.single { it.stableKey == restored.single().coinKey }
        assertEquals("The 25th anniversary of the membership of Grand Duke Henri to the International Olympic Committee", coin.tema)
        assertEquals(360804, coin.numistaId)
        assertEquals(BackupStatus.UpToDate, backupStatus(file, restored, emptyList()))
        // L'altra del 2023 non c'entra, e nessuna moneta ha più per titolo il nome del suo paese.
        assertEquals(2, coins.count { it.paese == "Lussemburgo" && it.anno == 2023 })
        assertTrue(coins.none { it.tema == it.zeccaRaw })
    }
}
