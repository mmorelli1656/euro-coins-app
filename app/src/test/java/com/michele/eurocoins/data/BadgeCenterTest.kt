package com.michele.eurocoins.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Quando una medaglia si annuncia: solo se è arrivata salvando una moneta a mano, e una volta sola. */
class BadgeCenterTest {

    private var saved: String? = null
    private var now = 100_000L

    private fun center() = BadgeCenter(saved, save = { saved = it }, clock = { now })

    private fun badges(vararg earned: BadgeId) = BadgeId.entries.map { Badge(it, it in earned, 0, 1) }

    /** Salva una moneta a mano; il conto arriva poco dopo. */
    private fun BadgeCenter.addCoin(vararg earned: BadgeId, isPro: Boolean = false) {
        onHandSave()
        now += 80
        onBadges(badges(*earned), isPro)
    }

    @Test
    fun aBadgeEarnedByAddingACoinIsAnnounced() {
        val center = center()
        center.onBadges(badges(), isPro = false)
        center.addCoin(BadgeId.FIRST_COIN)
        assertEquals(listOf(BadgeId.FIRST_COIN), center.notice.value)
        center.noticeShown()
        assertTrue(center.notice.value.isEmpty())
        // Un conto rifatto uguale (si apre un'altra pagina) non lo ripete.
        center.onBadges(badges(BadgeId.FIRST_COIN), isPro = false)
        assertTrue(center.notice.value.isEmpty())
    }

    @Test
    fun theFirstCountAfterAnUpdateIsSilent() {
        val center = center()
        // L'elenco non esiste ancora, e le medaglie di chi aveva già la collezione non sono una novità.
        center.addCoin(BadgeId.FIRST_COIN, BadgeId.COINS_100)
        assertTrue(center.notice.value.isEmpty())
        center.addCoin(BadgeId.FIRST_COIN, BadgeId.COINS_100, BadgeId.FIRST_BU)
        assertEquals(listOf(BadgeId.FIRST_BU), center.notice.value)
    }

    @Test
    fun aRestoreIsSilentAndItsBadgesAreNotNewsLater() {
        val center = center()
        center.onBadges(badges(), isPro = false)
        // Il ripristino scrive in due volte: prima le commemorative, poi le Regular.
        center.onBadges(badges(BadgeId.FIRST_COIN, BadgeId.COINS_100), isPro = false)
        center.onBadges(badges(BadgeId.FIRST_COIN, BadgeId.COINS_100, BadgeId.FIRST_SERIES), isPro = false)
        assertTrue(center.notice.value.isEmpty())
        center.addCoin(BadgeId.FIRST_COIN, BadgeId.COINS_100, BadgeId.FIRST_SERIES)
        assertTrue(center.notice.value.isEmpty())
    }

    @Test
    fun aHandSaveLongAgoDoesNotMakeALaterRestoreLoud() {
        val center = center()
        center.onBadges(badges(), isPro = false)
        center.addCoin(BadgeId.FIRST_COIN)
        center.noticeShown()
        now += BadgeCenter.HAND_SAVE_WINDOW_MS
        center.onBadges(badges(BadgeId.FIRST_COIN, BadgeId.COINS_100), isPro = false)
        assertTrue(center.notice.value.isEmpty())
    }

    @Test
    fun aCoinRemovedAndAddedAgainIsSilent() {
        val center = center()
        center.onBadges(badges(), isPro = false)
        center.addCoin(BadgeId.FIRST_COIN)
        center.noticeShown()
        center.addCoin()
        center.addCoin(BadgeId.FIRST_COIN)
        assertTrue(center.notice.value.isEmpty())
        // Nemmeno dopo aver riaperto l'app.
        val reopened = center()
        reopened.addCoin(BadgeId.FIRST_COIN)
        assertTrue(reopened.notice.value.isEmpty())
    }

    @Test
    fun badgesEarnedTogetherShareOneNotice() {
        val center = center()
        center.onBadges(badges(), isPro = false)
        center.addCoin(BadgeId.FIRST_COIN, BadgeId.FIRST_BU)
        assertEquals(listOf(BadgeId.FIRST_COIN, BadgeId.FIRST_BU), center.notice.value)
        // Una terza mentre l'avviso è ancora in vista si aggiunge a quello.
        center.addCoin(BadgeId.FIRST_COIN, BadgeId.FIRST_BU, BadgeId.FIRST_PROOF)
        assertEquals(listOf(BadgeId.FIRST_COIN, BadgeId.FIRST_BU, BadgeId.FIRST_PROOF), center.notice.value)
    }

    @Test
    fun proBadgesAreNeverAnnouncedWithoutPro() {
        val center = center()
        center.onBadges(badges(), isPro = false)
        center.addCoin(BadgeId.FIRST_COIN, BadgeId.FIVE_MINTS)
        assertEquals(listOf(BadgeId.FIRST_COIN), center.notice.value)
        center.noticeShown()
        // Comprato il Pro, quella che c'era già entra in silenzio; una nuova si annuncia.
        now += BadgeCenter.HAND_SAVE_WINDOW_MS + 1
        center.onBadges(badges(BadgeId.FIRST_COIN, BadgeId.FIVE_MINTS), isPro = true)
        assertTrue(center.notice.value.isEmpty())
        center.addCoin(BadgeId.FIRST_COIN, BadgeId.FIVE_MINTS, BadgeId.DIARY, isPro = true)
        assertEquals(listOf(BadgeId.DIARY), center.notice.value)
    }

    @Test
    fun afterAResetTheBadgesAreEarnedAgain() {
        val center = center()
        center.addCoin(BadgeId.FIRST_COIN, BadgeId.FIRST_SERIES)
        center.onReset()
        // Un conto ancora in viaggio, fatto prima che la collezione fosse vuota, non deve rimettere le medaglie nell'elenco.
        center.onBadges(badges(BadgeId.FIRST_COIN, BadgeId.FIRST_SERIES), isPro = false)
        center.onBadges(badges(BadgeId.FIRST_COIN), isPro = false)
        center.onBadges(badges(), isPro = false)
        center.addCoin(BadgeId.FIRST_COIN)
        assertEquals(listOf(BadgeId.FIRST_COIN), center.notice.value)
    }

    @Test
    fun aResetOfAnAlreadyEmptyCollectionDoesNotStopTheNotices() {
        val center = center()
        center.onBadges(badges(), isPro = false)
        // Nessun conto nuovo dopo: il database non cambia.
        center.onReset()
        center.addCoin(BadgeId.FIRST_COIN)
        assertEquals(listOf(BadgeId.FIRST_COIN), center.notice.value)
    }

    @Test
    fun theListOnlyGrowsAndSurvivesNamesItDoesNotKnow() {
        saved = "FIRST_COIN,UNA_FUTURA"
        val center = center()
        center.addCoin(BadgeId.COINS_100)
        assertEquals(setOf("FIRST_COIN", "UNA_FUTURA", "COINS_100"), saved!!.split(",").toSet())
    }
}
