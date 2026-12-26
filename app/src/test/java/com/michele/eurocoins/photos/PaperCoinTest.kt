package com.michele.eurocoins.photos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

/** Foto sintetiche con le misure vere di quelle del CFN (450x559): le originali non si copiano nel repo. */
class PaperCoinTest {
    private val w = 450
    private val h = 559
    private val gold = 0xFFD8C27A.toInt()

    private fun photo(cx: Float, cy: Float, rx: Float, ry: Float = rx, background: (Int, Int) -> Int = { _, _ -> -1 }) = IntArray(w * h) { i ->
        val x = i % w
        val y = i / w
        if (hypot((x + 0.5f - cx) / rx, (y + 0.5f - cy) / ry) <= 1f) gold else background(x, y)
    }

    private fun gray(v: Int) = (0xFF shl 24) or (v shl 16) or (v shl 8) or v

    @Test
    fun `la moneta sul foglio si ritaglia intera, anche se è un po' più alta che larga`() {
        val coin = findPaperCoin(photo(225f, 279f, 167f, 170f), w, h)!!
        assertFalse(coin.disc)
        assertEquals(58f, coin.left.toFloat(), 1f)
        assertEquals(109f, coin.top.toFloat(), 1f)
        assertEquals(334f, coin.width.toFloat(), 2f)
        assertEquals(340f, coin.height.toFloat(), 2f)
    }

    @Test
    fun `il riquadro quasi bianco e il rumore non contano`() {
        val p = photo(225f, 279f, 167f) { x, y -> if (x in 40..410 && y in 90..470) gray(250) else -1 }
        for (i in 0 until 12) p[(20 + i * 40) * w + 7] = gray(200)
        val coin = findPaperCoin(p, w, h)!!
        assertFalse(coin.disc)
        assertEquals(334f, coin.width.toFloat(), 2f)
        assertEquals(334f, coin.height.toFloat(), 2f)
    }

    /** Marconi 2024: moneta di 321 px dalla riga 102, pavimento grigio dalla 341 in giù con il riflesso. */
    @Test
    fun `con il pavimento e il riflesso si tiene solo il disco`() {
        val coin = findPaperCoin(photo(217f, 262.5f, 160.5f) { _, y -> if (y in 341..503) gray(244 - (y - 341) / 2) else -1 }, w, h)!!
        assertTrue(coin.disc)
        assertEquals(coin.width, coin.height)
        assertEquals(321f, coin.width.toFloat(), 2f)
        assertEquals(56.5f, coin.left.toFloat(), 1.5f)
        assertEquals(102f, coin.top.toFloat(), 1f)
    }

    @Test
    fun `senza una moneta intera non si tocca niente`() {
        assertNull(findPaperCoin(IntArray(w * h) { -1 }, w, h))
        assertNull(findPaperCoin(photo(225f, 540f, 167f), w, h))
    }
}
