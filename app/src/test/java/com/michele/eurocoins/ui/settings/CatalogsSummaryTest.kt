package com.michele.eurocoins.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * La riga "Catalogs" delle Impostazioni: il sottotitolo dice cosa c'è dentro e, SOLO se
 * qualcosa è nascosto, dice quello (cambia ciò che si vede e i totali).
 */
class CatalogsSummaryTest {

    @Test
    fun theSubtitleNamesWhatIsInsideAndIsTheSameForFreeAndPro() {
        // Le zecche si nominano anche da Free (bloccate): è l'unico posto dove si scopre che esistono.
        assertEquals("Microstates, start tab, mints", CATALOGS_ROW_TEXT)
    }

    @Test
    fun nothingIsSaidWhenNothingIsHidden() {
        assertNull(catalogsHiddenNote(hideCommemorative = false, hideRegular = false, germanMintsHidden = false))
    }

    @Test
    fun hiddenMicrostatesNameTheCatalogs() {
        assertEquals("Microstates hidden in Commemorative", catalogsHiddenNote(true, false, false))
        assertEquals("Microstates hidden in Regular Issues", catalogsHiddenNote(false, true, false))
        assertEquals("Microstates hidden in both", catalogsHiddenNote(true, true, false))
    }

    @Test
    fun hiddenGermanMintsAreNamedAfterTheMicrostates() {
        assertEquals("German mints hidden", catalogsHiddenNote(false, false, true))
        assertEquals("Microstates hidden in both\nGerman mints hidden", catalogsHiddenNote(true, true, true))
    }
}
