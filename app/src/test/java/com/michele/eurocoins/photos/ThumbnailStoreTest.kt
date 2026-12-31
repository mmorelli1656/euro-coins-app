package com.michele.eurocoins.photos

import com.michele.eurocoins.ui.components.prefetchWindow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

class ThumbnailStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val coin = CoinThumbnail("https://www.ecb.europa.eu/a.jpg", 208, ThumbnailStyle.COMMEMORATIVE)

    @Test
    fun `chiave diversa se cambia la foto, la misura o la preparazione`() {
        val others = listOf(coin.copy(url = "https://www.ecb.europa.eu/b.jpg"), coin.copy(sizePx = 168), coin.copy(style = ThumbnailStyle.REGULAR))
        others.forEach {
            assertNotEquals(coin.key, it.key)
            assertNotEquals(coin.fileName, it.fileName)
        }
        assertEquals(coin.fileName, coin.copy().fileName)
        assertTrue("l'intensità della nitidezza è nella chiave", coin.key.contains("ThumbnailSharpen-0.9"))
    }

    @Test
    fun `le foto CFN hanno il loro ritaglio, le altre la chiave di sempre`() {
        assertEquals("https://www.ecb.europa.eu/a.jpg|208|ThumbnailSharpen-0.9", coin.key)
        assertEquals("https://www.ecb.europa.eu/a.jpg|208|RegularIssueImageTrim:dark-background|ThumbnailSharpen-0.9", coin.copy(style = ThumbnailStyle.REGULAR).key)
        val cfn = coin.copy(url = "https://www.cfn.va/1.jpg")
        assertEquals("https://www.cfn.va/1.jpg|208|PaperPhotoFrame-208|ThumbnailSharpen-0.9", cfn.key)
        assertEquals(cfn.key, cfn.copy(style = ThumbnailStyle.REGULAR).key)
        assertEquals("https://www.cfn.va/1.jpg|540|PaperPhotoFrame-540", cfn.copy(sizePx = 540, style = ThumbnailStyle.HOME_REGULAR).key)
    }

    @Test
    fun `il riordino toglie le versioni vecchie e i file a metà`() {
        val root = folder.root
        val old = File(root, "v${THUMBNAILS_VERSION - 1}/x.webp").apply { parentFile!!.mkdirs(); writeText("x") }
        val good = File(root, "v$THUMBNAILS_VERSION/${coin.fileName}").apply { parentFile!!.mkdirs(); writeText("foto") }
        val half = File(root, "v$THUMBNAILS_VERSION/y.webp.1.tmp").apply { writeText("y") }
        val store = ThumbnailStore(root)
        store.tidy(listOf(coin))
        assertFalse(old.exists())
        assertFalse(half.exists())
        assertTrue(good.exists())
        assertTrue(store.has(coin))
        assertFalse(store.has(coin.copy(sizePx = 100)))
    }

    @Test
    fun `oltre il tetto si tolgono le più vecchie, quanto basta`() {
        val files = listOf(StoredFile("c", 40, 3), StoredFile("a", 40, 1), StoredFile("b", 40, 2))
        assertEquals(emptyList<String>(), filesToDrop(files, 120))
        assertEquals(listOf("a"), filesToDrop(files, 100))
        assertEquals(listOf("a", "b"), filesToDrop(files, 50))
    }

    @Test
    fun `il tetto vale per le foto della Home, mai per le miniature del catalogo`() {
        val list = File(folder.root, "v$THUMBNAILS_VERSION/${coin.fileName}").apply { parentFile!!.mkdirs(); writeText("catalogo"); setLastModified(1_000) }
        val home = (1..3).map { day ->
            File(folder.root, "v$THUMBNAILS_VERSION/${coin.copy(url = "https://x/$day", sizePx = 540, style = ThumbnailStyle.HOME).fileName}").apply { writeText("0123456789"); setLastModified(day * 10_000L) }
        }
        ThumbnailStore(folder.root).tidy(listOf(coin), maxOtherBytes = 20)
        assertTrue("la più vecchia di tutte, ma è del catalogo", list.exists())
        assertEquals(listOf(false, true, true), home.map { it.exists() })
    }

    @Test
    fun `una scrittura fallita non lascia niente e non fa errore`() {
        val target = File(folder.root, "v$THUMBNAILS_VERSION/z.webp")
        writeAtomically(target) { throw IOException("disco pieno") }
        writeAtomically(target) { false }
        assertFalse(target.exists())
        assertEquals(0, target.parentFile!!.listFiles()!!.size)
        writeAtomically(target) { it.write(1); true }
        assertEquals(1L, target.length())
    }

    @Test
    fun `due richieste della stessa foto vanno una alla volta, foto diverse no`() = runBlocking {
        val locks = KeyedLocks()
        val inside = AtomicInteger()
        var most = 0
        repeat(5) {
            launch(Dispatchers.Default) {
                locks.withLock("a") {
                    most = maxOf(most, inside.incrementAndGet())
                    delay(5)
                    inside.decrementAndGet()
                }
            }
        }
        locks.withLock("b") { locks.withLock("c") { } }
        coroutineContext[kotlinx.coroutines.Job]!!.children.forEach { it.join() }
        assertEquals(1, most)
        assertEquals("nessun lucchetto dimenticato", 0, locks.size)
    }

    @Test
    fun `il precaricamento parte dalle righe visibili e resta nell'elenco`() {
        assertEquals((0..33).toList(), prefetchWindow(0, 9, 600))
        assertEquals((300..333) + (299 downTo 292), prefetchWindow(300, 309, 600))
        assertEquals((590..599) + (589 downTo 582), prefetchWindow(590, 599, 600))
        assertEquals("intestazione visibile", (0..32).toList(), prefetchWindow(-1, 8, 600))
        assertEquals(emptyList<Int>(), prefetchWindow(-1, -1, 0))
    }
}
