package com.michele.eurocoins.photos

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Collections

class PhotoDownloadRulesTest {
    private val wifi = NetworkState(notMetered = true, cellular = false, validated = true)

    @Test
    fun `solo con una rete che funziona e non a consumo`() {
        assertTrue(mayDownloadAhead(wifi))
        assertFalse(mayDownloadAhead(null))
        assertFalse("hotspot a consumo", mayDownloadAhead(wifi.copy(notMetered = false)))
        assertFalse("Wi-Fi senza Internet", mayDownloadAhead(wifi.copy(validated = false)))
    }

    @Test
    fun `mai con i dati mobili, nemmeno dichiarati illimitati`() {
        assertFalse(mayDownloadAhead(wifi.copy(cellular = true)))
        assertFalse(mayDownloadAhead(wifi.copy(cellular = true, notMetered = false)))
    }

    @Test
    fun `gli errori del sito`() {
        assertEquals(PhotoOutcome.MISSING, outcomeOfHttpError(404))
        assertEquals(PhotoOutcome.REFUSED, outcomeOfHttpError(429))
        assertEquals(PhotoOutcome.REFUSED, outcomeOfHttpError(503))
        assertEquals(PhotoOutcome.FAILED, outcomeOfHttpError(500))
        assertEquals("nessuna risposta", PhotoOutcome.FAILED, outcomeOfHttpError(null))
    }

    @Test
    fun `salta le foto pronte e riprende da quelle che mancano`() = runBlocking {
        val ready = Collections.synchronizedSet(mutableSetOf(1, 2, 5))
        val asked = Collections.synchronizedList(mutableListOf<Int>())
        val complete = downloadEach((1..8).toList(), { it in ready }, { true }) { asked += it; ready += it; PhotoOutcome.READY }
        assertTrue(complete)
        assertEquals(listOf(3, 4, 6, 7, 8), asked.sorted())
    }

    @Test
    fun `si ferma ai primi errori di fila e non si dice finito`() = runBlocking {
        val asked = Collections.synchronizedList(mutableListOf<Int>())
        val complete = downloadEach((1..100).toList(), { false }, { true }) { asked += it; yield(); PhotoOutcome.FAILED }
        assertFalse(complete)
        assertTrue("${asked.size} richieste", asked.size <= MAX_FAILURES_IN_A_ROW + PARALLEL_AHEAD)
    }

    @Test
    fun `errori sparsi non fermano, ma le foto perse restano da fare`() = runBlocking {
        val asked = Collections.synchronizedList(mutableListOf<Int>())
        val complete = downloadEach((1..30).toList(), { false }, { true }) {
            asked += it
            if (it % 5 == 0) PhotoOutcome.FAILED else PhotoOutcome.READY
        }
        assertEquals(30, asked.size)
        assertFalse(complete)
    }

    @Test
    fun `una foto che non esiste non impedisce di finire`() = runBlocking {
        assertTrue(downloadEach((1..10).toList(), { false }, { true }) { PhotoOutcome.MISSING })
    }

    @Test
    fun `il sito che rifiuta ferma subito`() = runBlocking {
        val asked = Collections.synchronizedList(mutableListOf<Int>())
        assertFalse(downloadEach((1..100).toList(), { false }, { true }) { asked += it; yield(); PhotoOutcome.REFUSED })
        assertTrue(asked.size <= PARALLEL_AHEAD)
    }

    @Test
    fun `un sito che rifiuta non ferma gli altri`() = runBlocking {
        val asked = Collections.synchronizedList(mutableListOf<String>())
        val photos = (1..10).flatMap { listOf("https://www.cfn.va/$it.jpg", "https://$ECB_SITE/$it.jpg") }
        val complete = downloadEach(photos, { false }, { true }, ::siteOf) {
            asked += it
            yield()
            if (siteOf(it) == ECB_SITE) PhotoOutcome.READY else PhotoOutcome.REFUSED
        }
        assertFalse("le foto rifiutate restano da fare", complete)
        assertEquals(10, asked.count { siteOf(it) == ECB_SITE })
        assertTrue(asked.count { siteOf(it) == "www.cfn.va" } <= PARALLEL_AHEAD)
    }

    @Test
    fun `poco spazio ferma prima di scaricare`() = runBlocking {
        val asked = Collections.synchronizedList(mutableListOf<Int>())
        assertFalse(downloadEach((1..10).toList(), { false }, { false }) { asked += it; PhotoOutcome.READY })
        assertTrue(asked.isEmpty())
    }

    @Test
    fun `annullato (rete cambiata, app chiusa) si interrompe`() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val job = async { downloadEach((1..10).toList(), { false }, { true }) { started.complete(Unit); CompletableDeferred<PhotoOutcome>().await() } }
        started.await()
        job.cancelAndJoin()
        assertTrue(runCatching { job.await() }.exceptionOrNull() is CancellationException)
    }

    @Test
    fun `l'impronta di chi aveva solo le miniature non vale più`() {
        val a = CoinThumbnail("https://x/a.jpg", 208, ThumbnailStyle.COMMEMORATIVE)
        val before = java.security.MessageDigest.getInstance("SHA-256").digest(a.key.toByteArray()).joinToString("") { "%02x".format(it) }
        assertNotEquals("le foto grandi mancano ancora", before, fingerprint(listOf(a)))
    }

    @Test
    fun `l'impronta non dipende dall'ordine ma dalle foto`() {
        val a = CoinThumbnail("https://x/a.jpg", 208, ThumbnailStyle.COMMEMORATIVE)
        val b = CoinThumbnail("https://x/b.jpg", 208, ThumbnailStyle.COMMEMORATIVE)
        assertEquals(fingerprint(listOf(a, b)), fingerprint(listOf(b, a)))
        assertNotEquals(fingerprint(listOf(a, b)), fingerprint(listOf(a)))
        assertNotEquals(fingerprint(listOf(a, b)), fingerprint(listOf(a, b.copy(url = "https://x/b2.jpg"))))
    }
}
