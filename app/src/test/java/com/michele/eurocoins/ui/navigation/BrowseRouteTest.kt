package com.michele.eurocoins.ui.navigation

import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.ui.list.CoinListOptions
import com.michele.eurocoins.ui.list.OwnershipFilter
import com.michele.eurocoins.ui.list.startOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Da Statistics si apre il catalogo vero, sulla scheda All già filtrata. */
class BrowseRouteTest {

    @Test
    fun theRouteIsAlwaysTheCatalogWithAtMostOneFilter() {
        assertEquals("browse", browseRoute())
        assertEquals("browse?owned=true", browseRoute(owned = true))
        assertEquals("browse?quality=PROOF", browseRoute(quality = CoinQuality.PROOF))
        assertEquals("browse?missing=true", browseRoute(missing = true))
    }

    @Test
    fun theFilterIsActiveOnlyWhenSomethingWasAsked() {
        // Con un filtro il catalogo si apre su All, senza sulla scheda scelta nelle Impostazioni.
        assertFalse(startOptions().isActive)
        assertTrue(startOptions(missing = true).isActive)
        assertEquals(CoinListOptions(ownership = OwnershipFilter.OWNED), startOptions(owned = true))
        assertEquals(CoinListOptions(ownership = OwnershipFilter.OWNED, qualities = setOf(CoinQuality.BU)), startOptions(quality = CoinQuality.BU))
    }
}
