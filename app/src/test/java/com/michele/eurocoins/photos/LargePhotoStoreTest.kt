package com.michele.eurocoins.photos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LargePhotoStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val a = "https://www.ecb.europa.eu/a.jpg"
    private val b = "https://www.ecb.europa.eu/b.jpg"

    /** Un WebP con l'intestazione giusta e [payload] byte dopo i primi 12. */
    private fun webp(payload: Int): ByteArray {
        val declared = payload + 4
        return "RIFF".toByteArray() + ByteArray(4) { (declared ushr (8 * it)).toByte() } + "WEBP".toByteArray() + ByteArray(payload) { 7 }
    }

    private fun put(url: String, bytes: ByteArray) =
        File(folder.root, "v1/${webpName(url)}").apply { parentFile!!.mkdirs(); writeBytes(bytes) }

    @Test
    fun `una foto intera si trova, una mancante no`() {
        val file = put(a, webp(70_000))
        val store = LargePhotoStore(folder.root)
        assertEquals(file, store.find(a))
        assertNull(store.find(b))
    }

    @Test
    fun `un file vuoto, tagliato o di un altro formato vale come mancante`() {
        val whole = webp(1_000)
        assertTrue(isWholeWebp(put(a, whole)))
        assertFalse(isWholeWebp(put(a, ByteArray(0))))
        assertFalse(isWholeWebp(put(a, whole.copyOf(600))))
        assertFalse(isWholeWebp(put(a, ByteArray(1_012) { 1 })))
        assertFalse(isWholeWebp(File(folder.root, "v1/manca.webp")))
    }

    @Test
    fun `la pulizia tiene solo le foto del catalogo`() {
        val old = File(folder.root, "v0/x.webp").apply { parentFile!!.mkdirs(); writeText("x") }
        val half = File(folder.root, "v1/${webpName(a)}.1.tmp").apply { parentFile!!.mkdirs(); writeText("y") }
        put(a, webp(10))
        put(b, webp(10))
        val store = LargePhotoStore(folder.root)
        store.tidy(listOf(a))
        assertNotNull(store.find(a))
        assertNull("sostituita alla fonte con un altro indirizzo", store.find(b))
        assertFalse(old.exists())
        assertFalse(half.exists())
    }
}
