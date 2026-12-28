package com.michele.eurocoins.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WelcomeTest {

    @Test
    fun aNewInstallSeesTheWelcome() {
        assertEquals(Welcome.PENDING, resolveWelcome(stored = null, hasPriorData = false))
    }

    @Test
    fun anUpdateNeverSeesIt() {
        // Con o senza monete: a dire "installazione esistente" è il catalogo già seminato, non la collezione.
        assertEquals(Welcome.DONE, resolveWelcome(stored = null, hasPriorData = true))
        // Dalla versione 5: il valore c'è già, anche per chi ha lasciato a metà il percorso (lo salvava il primo tocco).
        assertEquals(Welcome.DONE, resolveWelcome(stored = "DONE", hasPriorData = true))
    }

    @Test
    fun closingTheAppWithTheSheetOpenShowsItAgain() {
        // Il seeding ha già lasciato l'hash, ma vince il valore salvato. Vale anche per chi si era fermato lì con la versione 5.
        assertEquals(Welcome.PENDING, resolveWelcome(stored = "PENDING", hasPriorData = true))
    }

    @Test
    fun anUnknownStoredValueFallsBackToTheHeuristic() {
        assertEquals(Welcome.PENDING, resolveWelcome(stored = "boh", hasPriorData = false))
        assertEquals(Welcome.DONE, resolveWelcome(stored = "", hasPriorData = true))
    }

    @Test
    fun simpleModeIsPreselectedOnlyWithoutASavedChoice() {
        assertTrue(welcomeSimpleMode(stored = null))
        assertTrue(welcomeSimpleMode(stored = true))
        assertFalse(welcomeSimpleMode(stored = false))
    }
}
