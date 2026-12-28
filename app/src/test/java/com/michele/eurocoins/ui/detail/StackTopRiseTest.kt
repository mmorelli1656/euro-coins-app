package com.michele.eurocoins.ui.detail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** La pagina del dettaglio, mentre si sfoglia, non deve mai finire sotto la barra del titolo. */
class StackTopRiseTest {

    @Test
    fun aStillPageDoesNotMove() = assertEquals(0f, stackTopRise(1080f, 2000f, tiltDegrees = 0f, scale = 1f), 0.01f)

    @Test
    fun theHighestCornerStaysAtTheTopEdgeInBothDirections() {
        val right = stackTopRise(1080f, 2000f, tiltDegrees = 5f, scale = 1.012f)
        assertEquals(right, stackTopRise(1080f, 2000f, tiltDegrees = -5f, scale = 1.012f), 0.01f)
        // 540 px di mezza larghezza inclinati di 5 gradi (47), più la crescita (24), meno quanto si accorcia l'altezza (8).
        assertEquals(64f, right, 1.5f)
        assertTrue(right > stackTopRise(1080f, 2000f, tiltDegrees = 2f, scale = 1.012f))
    }
}
