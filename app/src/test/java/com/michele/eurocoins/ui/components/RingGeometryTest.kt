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
}
