package com.michele.eurocoins.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class RingGeometryTest {

    @Test
    fun `vuoto e pieno sono cerchi senza onda`() {
        assertEquals(RingKind.EMPTY, ringShape(0f, 64f, 1f).kind)
        assertEquals(RingKind.FULL, ringShape(1f, 64f, 1f).kind)
    }

    @Test
    fun `il raggio lascia posto al tratto e all'onda, in scala`() {
        // 64/2 - 4/2 - 1.9
        assertEquals(28.1f, ringRadius(64f, 1f), 0.001f)
        assertEquals(56.2f, ringRadius(128f, 2f), 0.001f)
    }

    @Test
    fun `parte in alto e l'onda resta entro l'ampiezza attorno al raggio`() {
        val shape = ringShape(0.25f, 64f, 1f)
        assertEquals(RingKind.PARTIAL, shape.kind)
        val points = mutableListOf<Pair<Float, Float>>()
        shape.forEachWavePoint(32f, 32f, wavePhase = 0f) { x, y, first ->
            assertEquals(points.isEmpty(), first)
            points += x to y
        }
        assertEquals(32f, points.first().first, 0.001f)
        assertEquals(32f - shape.radius, points.first().second, 0.001f)
        points.forEach { (x, y) -> assertEquals(shape.radius, hypot(x - 32f, y - 32f), shape.amplitude + 0.001f) }
        // La traccia riprende dopo il tratto fatto e finisce prima della cima: il resto del giro.
        assertTrue(shape.trackStartDeg > 0f)
        assertTrue(shape.trackStartDeg + shape.trackSweepDeg < 270f)
    }

    @Test
    fun `in Home e nei widget le onde restano 12`() {
        assertEquals(12, ringShape(0.5f, 64f, 1f).waves)
        assertEquals(12, ringShape(0.5f, 300f, 300f / 64f).waves)
    }

    @Test
    fun `attorno alle monete ci sono 16 onde e il tratto finisce a un'onda intera`() {
        for (diameter in listOf(100f, 135f, 163f)) for (owned in 1..7) {
            val shape = ringShape(owned / 8f, diameter, 0.8f, wave = CoinWave)
            assertEquals(16, shape.waves)
            var last = 0f
            shape.forEachWavePoint(0f, 0f, wavePhase = 0f) { x, y, _ -> last = hypot(x, y) }
            assertEquals(shape.radius, last, 0.01f)
        }
    }

    @Test
    fun `anche agitata l'onda delle monete resta nel riquadro e non tocca la foto`() {
        val shape = ringShape(0.5f, 106f, 0.7f, agitation = 1f, wave = CoinWave)
        val halfStroke = RING_STROKE_DP * 0.7f / 2f
        assertTrue(shape.radius + shape.amplitude + halfStroke <= 53f + 0.001f)
        // La moneta è l'80% dell'anello (SeriesShowcase).
        assertTrue(shape.radius - shape.amplitude - halfStroke > 53f * 0.8f)
    }

    @Test
    fun `l'anellino di Milestones ha 8 onde e non esce dal suo quadrato`() {
        val shape = ringShape(0.6f, 48f, 1f, wave = GoalWave)
        assertEquals(8, shape.waves)
        assertTrue(shape.radius + shape.amplitude + RING_STROKE_DP / 2f <= 24.001f)
    }
}
