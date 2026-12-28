package com.michele.eurocoins.ui.components

import com.michele.eurocoins.data.CoinCopy
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.CollectionItem
import com.michele.eurocoins.data.MAX_COPIES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** La bozza delle singole monete nei pannelli: togliere, aggiungere e cambiare finitura non deve mischiare i dati. */
class CoinDraftsTest {

    private val item = CollectionItem(
        "k", CoinQuality.STANDARD, priceCents = 100, anno = 2023, paese = "Andorra", tema = "T", addedAt = 5L,
        copies = 3, coinNote = "First", others = listOf(CoinCopy(300, 20_000L, "Second"), CoinCopy(500)),
    )

    @Test
    fun removingTheFirstCoinPutsTheSecondInItsPlaceWithItsData() {
        val drafts = item.toDrafts()
        assertEquals(listOf(CoinCopy(300, 20_000L, "Second"), CoinCopy(500)), (drafts - drafts[0]).toCoins())
    }

    @Test
    fun anUntouchedDraftSavesTheSameCoins() {
        assertEquals(listOf(CoinCopy(100, null, "First")) + item.others, item.toDrafts().toCoins())
    }

    @Test
    fun aNewCoinIsBlankAndNeverReusesAnIdOnScreen() {
        val drafts = item.toDrafts()
        val more = (drafts - drafts[1]).withNewCoin()
        assertEquals(CoinCopy(), more.toCoins().last())
        assertEquals(more.size, more.map { it.id }.distinct().size)
        assertEquals(MAX_COPIES, (1..200).fold(OneBlankCoin) { list, _ -> list.withNewCoin() }.size)
    }

    @Test
    fun aChangeTouchesOnlyItsCoin() {
        val drafts = item.toDrafts()
        val changed = drafts.replacing(drafts[1].copy(price = "4.00"))
        assertEquals(listOf(100, 400, 500), changed.toCoins().map { it.priceCents })
    }

    @Test
    fun theCoinsOfNoFinishBecomeBlankCoinsOfTheFinishThatReplacesIt() {
        assertEquals(3, coinsWhenTicked(OneBlankCoin, noFinishTicked = true, noFinishCopies = 3).size)
        assertEquals(1, coinsWhenTicked(OneBlankCoin, noFinishTicked = false, noFinishCopies = 3).size)
        // Ripensandoci con meno monete si tolgono solo quelle vuote: i dati già scritti restano.
        assertEquals(2, coinsWhenTicked(OneBlankCoin.withCount(5), noFinishTicked = true, noFinishCopies = 2).size)
        assertEquals(item.toDrafts(), coinsWhenTicked(item.toDrafts(), noFinishTicked = true, noFinishCopies = 1))
    }

    @Test
    fun thePageIsNeededOnlyWithMoreCoinsOrANoteOfTheirOwn() {
        assertFalse(listOf(CoinDraft(price = "2.00", date = 1L)).needsPage)
        assertTrue(listOf(CoinDraft(note = "Mine")).needsPage)
        assertTrue(OneBlankCoin.withNewCoin().needsPage)
    }

    @Test
    fun onlyWrittenDataNeedsAConfirmationWhenTheFinishIsUnticked() {
        assertTrue(item.hasCoinDetails)
        assertTrue(item.copy(copies = 1, others = emptyList()).hasCoinDetails)
        // Un prezzo o una data da soli bastano: toglierli in silenzio era una perdita (2026-12-28).
        val bare = item.copy(copies = 1, coinNote = "", others = emptyList(), priceCents = null)
        assertFalse(bare.hasCoinDetails)
        assertTrue(bare.copy(priceCents = 250).hasCoinDetails)
        assertTrue(bare.copy(purchasedOn = 20_000L).hasCoinDetails)
        assertFalse(item.copy(quality = CoinQuality.NO_FINISH, coinNote = "").hasCoinDetails)
    }
}
