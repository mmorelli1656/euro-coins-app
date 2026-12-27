package com.michele.eurocoins.ui.detail

import androidx.lifecycle.SavedStateHandle
import com.michele.eurocoins.ui.regular.RegularPageKey
import com.michele.eurocoins.ui.regular.RegularPagerSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Il crash del 2026-12-27: Android chiude l'app in sottofondo sulla quarta moneta di una lista, e alla riapertura il pager
 * ricorda "pagina 4" mentre l'elenco era tornato di una sola moneta.
 */
class PagerSessionTest {

    @Test
    fun theRememberedPageNeverLeavesTheList() {
        assertEquals(3, pageIn(listOf(1, 2, 3, 4), 3))
        assertEquals(0, pageIn(listOf(1), 3))
        assertEquals(0, pageIn(emptyList<Int>(), 3))
        assertEquals(0, pageIn(listOf(1, 2), -1))
    }

    @Test
    fun theCoinListSurvivesAClosedApp() {
        val saved = SavedStateHandle(mapOf("ids" to longArrayOf(7L, 8L, 9L)))
        assertEquals(listOf(7L, 8L, 9L), CoinPagerSession(saved).idsFor(8L))
        assertEquals("una moneta fuori dall'elenco sta da sola", listOf(5L), CoinPagerSession(saved).idsFor(5L))
        val session = CoinPagerSession(saved)
        session.openSingle()
        assertEquals(listOf(8L), session.idsFor(8L))
    }

    @Test
    fun theRegularListSurvivesAClosedApp() {
        val pages = listOf(RegularPageKey("Città del Vaticano", 2, "2 euro"), RegularPageKey("Italia", 1, "50 cent"))
        val saved = SavedStateHandle()
        RegularPagerSession(saved).open(pages, onShown = {})
        assertEquals(pages, RegularPagerSession(saved).pagesFor(pages[1]))
    }

    @Test
    fun aPageKeyComesBackFromItsId() {
        val key = RegularPageKey("Paesi Bassi", 3, "1 cent")
        assertEquals(key, RegularPageKey.fromId(key.id))
        assertNull(RegularPageKey.fromId("rotto"))
        assertNull(RegularPageKey.fromId("Italia|x|1 cent"))
    }
}
