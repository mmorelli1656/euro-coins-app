package com.michele.eurocoins.data.pro

import com.michele.eurocoins.text.WithTexts
import org.junit.Assert.assertEquals
import org.junit.Test

class ProStateTest : WithTexts() {
    private val pro = "euro_coins_pro"

    private fun purchase(vararg ids: String, purchased: Boolean = false, pending: Boolean = false) =
        PurchaseSnapshot(ids.toList(), purchased, pending)

    @Test
    fun noPurchasesMeansNotOwned() {
        assertEquals(Ownership.NONE, resolveOwnership(emptyList(), pro))
    }

    @Test
    fun completedPurchaseOfTheProProductIsOwned() {
        assertEquals(Ownership.OWNED, resolveOwnership(listOf(purchase(pro, purchased = true)), pro))
    }

    @Test
    fun otherProductsAreIgnored() {
        assertEquals(Ownership.NONE, resolveOwnership(listOf(purchase("other", purchased = true)), pro))
    }

    @Test
    fun pendingPaymentDoesNotUnlock() {
        assertEquals(Ownership.PENDING, resolveOwnership(listOf(purchase(pro, pending = true)), pro))
    }

    @Test
    fun completedWinsOverPending() {
        val both = listOf(purchase(pro, pending = true), purchase(pro, purchased = true))
        assertEquals(Ownership.OWNED, resolveOwnership(both, pro))
    }

    @Test
    fun failedVerificationKeepsTheStoredValue() {
        assertEquals(true, resolveCachedPro(previous = true, ownership = null))
        assertEquals(false, resolveCachedPro(previous = false, ownership = null))
    }

    @Test
    fun certainAnswerReplacesTheStoredValue() {
        assertEquals(true, resolveCachedPro(previous = false, ownership = Ownership.OWNED))
        // Rimborso: nessun acquisto, Play ha risposto con certezza.
        assertEquals(false, resolveCachedPro(previous = true, ownership = Ownership.NONE))
        assertEquals(false, resolveCachedPro(previous = true, ownership = Ownership.PENDING))
    }

    @Test
    fun debugProSourceOverridesPlayOnlyWhenChosen() {
        // Release (nessun override) e "Play": conta l'esito di Play.
        assertEquals(true, effectivePro(playPro = true, mode = null))
        assertEquals(false, effectivePro(playPro = false, mode = DebugProMode.PLAY))
        // "Pro" sblocca senza acquisto, "Free" blocca anche con l'acquisto vero.
        assertEquals(true, effectivePro(playPro = false, mode = DebugProMode.PRO))
        assertEquals(false, effectivePro(playPro = true, mode = DebugProMode.FREE))
    }

    @Test
    fun unlockButtonShowsThePlayPriceOrNoPriceAtAll() {
        assertEquals("Unlock for €2.99", unlockLabel("€2.99"))
        assertEquals("Unlock", unlockLabel(null))
        assertEquals("Unlock", unlockLabel(""))
    }

    @Test
    fun unlockIsOffWhileBusyPendingOrAlreadyPro() {
        assertEquals(true, ProState().canUnlock)
        assertEquals(false, ProState(busy = true).canUnlock)
        assertEquals(false, ProState(pending = true).canUnlock)
        assertEquals(false, ProState(isPro = true).canUnlock)
    }

    @Test
    fun pendingPaymentIsStillSaidAfterTheMessageIsCleared() {
        assertEquals(null, ProState().note)
        assertEquals("No connection", ProState(message = "No connection").note)
        assertEquals("No connection", ProState(message = "No connection", pending = true).note)
        assertEquals(PENDING_MESSAGE, ProState(pending = true).note)
        // Con il Pro attivo non c'è più niente da dire accanto all'acquisto.
        assertEquals(null, ProState(isPro = true, message = "Thank you for your support!").note)
    }
}
