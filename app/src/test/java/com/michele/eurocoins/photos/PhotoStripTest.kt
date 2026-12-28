package com.michele.eurocoins.photos

import com.michele.eurocoins.data.LUXEMBOURG_2026_COINS
import com.michele.eurocoins.data.LUXEMBOURG_2026_PHOTO
import com.michele.eurocoins.data.LUXEMBOURG_2026_PHOTO_SIZE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Il taglio vero (`BitmapRegionDecoder`) non gira in JVM: qui indirizzi e riquadri. */
class PhotoStripTest {
    private val coins = LUXEMBOURG_2026_COINS.values.toList()

    @Test
    fun `le otto monete hanno un file solo e otto copie salvate diverse`() {
        assertEquals(setOf(LUXEMBOURG_2026_PHOTO), coins.map(::fileUrlOf).toSet())
        assertEquals(8, coins.map(::webpName).toSet().size)
        for (coin in coins) assertEquals(coins.toSet(), coinsInSameFile(coin).toSet())
    }

    @Test
    fun `una foto normale resta com'è`() {
        val url = "https://www.ecb.europa.eu/a.jpg"
        assertNull(boxOf(url))
        assertEquals(url, fileUrlOf(url))
        assertEquals(listOf(url), coinsInSameFile(url))
    }

    @Test
    fun `i riquadri stanno nella foto, sono quasi quadrati, non si toccano e seguono l'ordine della fila`() {
        val boxes = LUXEMBOURG_2026_COINS.mapValues { boxOf(it.value)!! }
        val (width, height) = LUXEMBOURG_2026_PHOTO_SIZE
        for ((taglio, box) in boxes) {
            assertTrue(taglio, box.x >= 0 && box.y >= 0 && box.x + box.width <= width && box.y + box.height <= height)
            assertTrue(taglio, box.width.toFloat() / box.height in 0.99f..1.01f)
        }
        boxes.values.sortedBy { it.x }.zipWithNext { a, b -> assertTrue(a.x + a.width < b.x) }
        // L'ordine della fila, da sinistra: un riquadro scambiato con un altro si vede da qui.
        assertEquals(
            listOf("2 euro", "1 euro", "50 cent", "20 cent", "10 cent", "5 cent", "2 cent", "1 cent"),
            boxes.entries.sortedBy { it.value.x }.map { it.key },
        )
    }
}
