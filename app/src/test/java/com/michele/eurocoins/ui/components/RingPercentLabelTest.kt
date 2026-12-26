package com.michele.eurocoins.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

/** Percentuale dentro l'anello della Home: arrotondata, ma mai 100% con monete mancanti né 0% con monete possedute. */
class RingPercentLabelTest {

    @Test
    fun arrotondaAlPercentoIntero() {
        assertEquals("15%", ringPercentLabel(94f, 613))
        assertEquals("59%", ringPercentLabel(195f, 328))
    }

    @Test
    fun nonDice100SeMancaUnaMoneta() {
        assertEquals("99%", ringPercentLabel(612f, 613))
        assertEquals("100%", ringPercentLabel(613f, 613))
    }

    @Test
    fun nonDice0SeCeNeAlmenoUna() {
        assertEquals("1%", ringPercentLabel(1f, 613))
        assertEquals("0%", ringPercentLabel(0f, 613))
    }

    @Test
    fun catalogoVuoto() {
        assertEquals("0%", ringPercentLabel(0f, 0))
    }
}
