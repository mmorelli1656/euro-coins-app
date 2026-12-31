package com.michele.eurocoins.ui.components

import kotlin.math.PI
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** La barra a onda delle card: 0%, valore minimo, metà, quasi piena e 100%. Misure con 1 px = 1 dp. */
class WaveBarGeometryTest {

    private val width = 150f
    private val start = BAR_STROKE_DP / 2f
    private val end = width - BAR_STROKE_DP / 2f

    /** Distanza tra i cappucci: 4 dp visibili più un tratto. */
    private val gap = 8f

    private fun shape(fraction: Float) = waveBarShape(fraction, width, unit = 1f)

    private fun offsets(fraction: Float, phase: Float = 0f): List<Float> {
        val points = mutableListOf<Float>()
        shape(fraction).forEachWavePoint(centerY = 0f, wavePhase = phase) { _, y, _ -> points += y }
        return points
    }

    @Test
    fun `a zero c'e solo la traccia intera`() {
        val shape = shape(0f)
        assertEquals(RingKind.EMPTY, shape.kind)
        assertEquals(start, shape.trackStart, 0.001f)
        assertEquals(end, shape.trackEnd, 0.001f)
    }

    @Test
    fun `al valore minimo resta un punto pieno quasi liscio e la traccia dopo lo spazio`() {
        val shape = shape(1f / 616f)
        assertEquals(RingKind.PARTIAL, shape.kind)
        assertTrue(shape.end > shape.start)
        assertEquals(shape.end + gap, shape.trackStart, 0.001f)
        assertTrue(shape.amplitude < 0.1f)
    }

    @Test
    fun `a meta l'onda e piena e si spegne alle due estremita`() {
        val shape = shape(0.5f)
        assertEquals(start + (end - start) / 2f, shape.end, 0.001f)
        assertEquals(shape.end + gap, shape.trackStart, 0.001f)
        assertEquals(1.7f, shape.amplitude, 0.001f)
        val points = offsets(0.5f)
        assertEquals(0f, points.first(), 0.001f)
        assertEquals(0f, points.last(), 0.001f)
        assertTrue(points.maxOf { abs(it) } > 1.5f)
    }

    @Test
    fun `un giro intero di fase riporta l'onda ferma`() {
        val still = offsets(0.5f)
        offsets(0.5f, phase = 4f * PI.toFloat()).forEachIndexed { i, y -> assertEquals(still[i], y, 0.001f) }
    }

    @Test
    fun `finche manca una moneta restano spazio e punto di traccia`() {
        val shape = shape(615f / 616f)
        assertEquals(RingKind.PARTIAL, shape.kind)
        assertEquals(end - gap, shape.end, 0.001f)
        assertEquals(end, shape.trackStart, 0.001f)
        assertTrue(shape.trackEnd > shape.trackStart)
    }

    @Test
    fun `salendo al cento arriva in fondo senza scatti`() {
        var previous = waveBarShape(0.001f, width, unit = 1f, completing = 0.001f)
        for (i in 2..1000) {
            val shape = waveBarShape(i / 1000f, width, unit = 1f, completing = i / 1000f)
            if (i > 100) assertTrue(abs(shape.amplitude - previous.amplitude) < 0.02f)
            assertTrue(abs(shape.end - previous.end) < 0.5f)
            assertTrue(abs(shape.trackStart - previous.trackStart) < 0.5f)
            previous = shape
        }
        assertEquals(end, previous.end, 0.001f)
    }

    @Test
    fun `a cento e intera e liscia`() {
        val shape = shape(1f)
        assertEquals(RingKind.FULL, shape.kind)
        assertEquals(start, shape.start, 0.001f)
        assertEquals(end, shape.end, 0.001f)
        assertEquals(0f, shape.amplitude, 0f)
    }

    /** Big spender al 79% su 311 dp: 12 onde invece di 17, e l'onda più alta resta dentro la barra. */
    @Test
    fun `in Statistics le onde sono meno fitte e non escono dalla barra`() {
        fun crests(wave: BarWave): Int {
            val points = mutableListOf<Float>()
            waveBarShape(0.79f, 311f, unit = 1f, wave = wave).forEachWavePoint(centerY = 0f, wavePhase = 0f) { _, y, _ -> points += y }
            assertTrue(points.all { abs(it) + BAR_STROKE_DP / 2f <= BAR_HEIGHT_DP / 2f })
            return points.zipWithNext().count { (a, b) -> a < 0f && b >= 0f }
        }
        assertTrue(crests(CardWave) in 16..18)
        assertTrue(crests(PageWave) in 11..13)
    }
}
