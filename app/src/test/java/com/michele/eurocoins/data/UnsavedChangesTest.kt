package com.michele.eurocoins.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Quando i pannelli della collezione chiedono conferma prima di chiudersi. */
class UnsavedChangesTest {

    /** Una casella delle Regular: anno, zecca e finitura. */
    private data class Box(val year: Int, val finish: CoinQuality, val mint: String = NO_MINT)

    private val standard = Box(2015, CoinQuality.STANDARD)
    private val proof = Box(2015, CoinQuality.PROOF)
    private val nextYear = Box(2016, CoinQuality.STANDARD)
    private val blank = listOf(CoinCopy())
    private val paid = listOf(CoinCopy(priceCents = 300, purchasedOn = 20_000, note = "Roma"))

    private fun unsaved(
        saved: Map<Box, List<CoinCopy>> = emptyMap(),
        draft: Map<Box, List<CoinCopy>> = saved,
        savedNotes: Map<Int, String> = emptyMap(),
        notes: Map<Int, String> = savedNotes,
    ) = hasUnsavedChanges(saved, draft, savedNotes, notes) { it.year }

    @Test
    fun nothingTouchedLeavesWithoutAsking() {
        assertFalse(unsaved())
        assertFalse(unsaved(saved = mapOf(standard to paid, proof to blank), savedNotes = mapOf(2015 to "Bella")))
    }

    @Test
    fun oneNewTickIsNotEnough() {
        assertFalse(unsaved(draft = mapOf(standard to blank)))
        // Anche se si hanno già altre annate dello stesso taglio: è un'altra moneta.
        assertFalse(unsaved(saved = mapOf(standard to paid), draft = mapOf(standard to paid, nextYear to blank)))
    }

    @Test
    fun severalNewTicksAreWork() {
        assertTrue(unsaved(draft = mapOf(standard to blank, nextYear to blank)))
    }

    @Test
    fun anythingWrittenAsks() {
        assertTrue(unsaved(draft = mapOf(standard to listOf(CoinCopy(priceCents = 200)))))
        assertTrue(unsaved(draft = mapOf(standard to listOf(CoinCopy(purchasedOn = 20_000)))))
        assertTrue(unsaved(draft = mapOf(standard to listOf(CoinCopy(note = "Roma")))))
        assertTrue(unsaved(draft = mapOf(standard to blank + blank)))
        assertTrue(unsaved(draft = mapOf(standard to blank), notes = mapOf(2015 to "Bella")))
    }

    @Test
    fun aChangeToWhatIsSavedAsks() {
        val saved = mapOf(standard to paid)
        assertTrue(unsaved(saved, draft = mapOf(standard to listOf(paid[0].copy(priceCents = 400)))))
        assertTrue(unsaved(saved, draft = mapOf(standard to listOf(paid[0].copy(purchasedOn = null)))))
        assertTrue(unsaved(saved, draft = mapOf(standard to listOf(paid[0].copy(note = "")))))
        assertTrue(unsaved(saved, draft = mapOf(standard to paid + blank)))
        assertTrue(unsaved(saved, savedNotes = mapOf(2015 to "Bella"), notes = mapOf(2015 to "")))
    }

    @Test
    fun finishesOfAnOwnedCoinAsk() {
        val saved = mapOf(standard to blank)
        assertTrue(unsaved(saved, draft = emptyMap()))
        assertTrue(unsaved(saved, draft = mapOf(standard to blank, proof to blank)))
        assertTrue(unsaved(saved, draft = mapOf(standard to blank, standard.copy(mint = "D") to blank)))
        // "No finish" sostituita da una finitura vera.
        assertTrue(unsaved(mapOf(Box(2015, CoinQuality.NO_FINISH) to blank), draft = mapOf(standard to blank)))
    }

    @Test
    fun whatWouldBeSavedTheSameDoesNotAsk() {
        val saved = mapOf(standard to paid)
        assertFalse(unsaved(saved, draft = mapOf(standard to listOf(paid[0].copy(note = " Roma ")))))
        assertFalse(unsaved(mapOf(standard to blank), draft = mapOf(standard to listOf(CoinCopy(priceCents = 0)))))
        assertFalse(unsaved(draft = mapOf(standard to blank), notes = mapOf(2015 to "  ")))
        // Tolta e rimessa la spunta: tutto è come prima.
        assertFalse(unsaved(saved, draft = saved.toMap()))
    }
}
