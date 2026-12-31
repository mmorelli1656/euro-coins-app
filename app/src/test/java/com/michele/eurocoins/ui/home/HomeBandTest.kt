package com.michele.eurocoins.ui.home

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Le monete della Home si stringono con la loro fascia, senza salti, e la riga dei dati va a capo tra un dato e l'altro. */
class HomeBandTest {
    private val wide = 200.dp

    @Test
    fun aComfortableBandKeepsTheFullCoins() {
        listOf(153.dp, 170.dp).forEach {
            assertEquals(113.dp, bandCoin(it, wide))
            assertEquals(0.dp, bandDrop(it))
        }
    }

    /** Le misure approvate il 2026-12-28 per la Home con il promemoria di backup. */
    @Test
    fun theBandUnderTheReminderStaysAsApproved() {
        assertEquals(96.dp, bandCoin(126.dp, wide))
        assertEquals(6.dp, bandDrop(126.dp))
    }

    @Test
    fun coinsShrinkWithoutJumpsAndNeverTouchTheEdge() {
        (MinBandHeight.value.toInt()..BandHeight.value.toInt()).map { it.dp }.zipWithNext { low, high ->
            assertTrue(bandCoin(high, wide) - bandCoin(low, wide) in 0.dp..1.01.dp)
            // Aria sopra le monete centrali, rialzate di 6 dp.
            val air = (low - bandCoin(low, wide)) / 2 - 6.dp + bandDrop(low)
            assertTrue("$low: $air", air >= 14.dp)
        }
    }

    @Test
    fun aNarrowScreenLimitsTheCoins() = assertEquals(90.dp, bandCoin(153.dp, 90.dp))

    @Test
    fun theLineBreaksBetweenTheData() {
        val line = "**328** coins · **25** countries · **41** series"
        assertEquals(line, wrapAtDots(line) { true })
        assertEquals("**328** coins · **25** countries\n**41** series", wrapAtDots(line) { it.length < 40 })
        assertEquals("**328** coins\n**25** countries\n**41** series", wrapAtDots(line) { false })
    }
}
