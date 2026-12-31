package com.michele.eurocoins.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** L'ordine e le card nascoste di Statistics: preferenza di visualizzazione, salvata come testo. */
class StatsLayoutTest {

    @Test
    fun theDefaultShowsEverythingInTheOriginalOrder() {
        val layout = StatsLayout()
        assertEquals(StatsCard.entries.toList(), layout.visible)
        assertTrue(layout.isDefault)
    }

    @Test
    fun hiddenCardsLeaveTheVisibleList() {
        val layout = StatsLayout().toggle(StatsCard.SHINE).toggle(StatsCard.PROGRESS)
        assertEquals(listOf(StatsCard.COLLECTION, StatsCard.DUPLICATES, StatsCard.MILESTONES, StatsCard.EXPENSES), layout.visible)
        assertFalse(layout.isDefault)
        // Un secondo tocco la riaccende.
        assertTrue(StatsCard.SHINE in layout.toggle(StatsCard.SHINE).visible)
    }

    @Test
    fun everyCardCanBeHiddenIncludingTheCollectionSummary() {
        assertTrue(StatsCard.COLLECTION !in StatsLayout().toggle(StatsCard.COLLECTION).visible)
        assertTrue(StatsCard.COLLECTION in StatsLayout.decode("collection,progress;collection").hidden)
        // Anche tutte insieme: la pagina resta vuota e lo dice, non è un errore.
        val none = StatsCard.entries.fold(StatsLayout()) { layout, card -> layout.toggle(card) }
        assertTrue(none.visible.isEmpty())
        assertEquals(none, StatsLayout.decode(none.encode()))
    }

    @Test
    fun movingACardReordersTheOthers() {
        val layout = StatsLayout().move(StatsCard.SHINE, 1)
        assertEquals(
            listOf(StatsCard.COLLECTION, StatsCard.SHINE, StatsCard.DUPLICATES, StatsCard.PROGRESS, StatsCard.MILESTONES, StatsCard.EXPENSES),
            layout.order,
        )
        // Fuori dai limiti si ferma sul bordo, e spostare dove già sta non cambia niente.
        assertEquals(StatsCard.COLLECTION, StatsLayout().move(StatsCard.COLLECTION, 99).order.last())
        assertEquals(StatsLayout(), StatsLayout().move(StatsCard.DUPLICATES, 1))
    }

    @Test
    fun savingAndLoadingKeepsOrderAndHiddenCards() {
        val layout = StatsLayout().move(StatsCard.EXPENSES, 0).toggle(StatsCard.SHINE).toggle(StatsCard.MILESTONES)
        assertEquals(layout, StatsLayout.decode(layout.encode()))
        assertEquals(StatsLayout(), StatsLayout.decode(StatsLayout().encode()))
    }

    @Test
    fun nothingSavedOrGarbageGivesTheDefault() {
        assertEquals(StatsLayout(), StatsLayout.decode(null))
        assertEquals(StatsLayout(), StatsLayout.decode(""))
        assertEquals(StatsLayout(), StatsLayout.decode("???;!!!"))
    }

    @Test
    fun aLayoutSavedWhenBadgesWasACardStillLoads() {
        // Dal 2026-12-31 le medaglie hanno una pagina loro: chi aveva spostato o spento la card non perde il resto.
        val layout = StatsLayout.decode("collection,badges,shine,progress,milestones,duplicates,expenses;badges,expenses")
        assertEquals(
            listOf(StatsCard.COLLECTION, StatsCard.SHINE, StatsCard.PROGRESS, StatsCard.MILESTONES, StatsCard.DUPLICATES, StatsCard.EXPENSES),
            layout.order,
        )
        assertEquals(setOf(StatsCard.EXPENSES), layout.hidden)
    }

    @Test
    fun unknownNamesAreIgnoredAndMissingCardsGoLast() {
        // "futuro" non esiste più o non esiste ancora; DUPLICATES, SHINE ed EXPENSES mancano dal salvataggio (card nuove).
        val layout = StatsLayout.decode("progress,futuro,collection,progress,milestones;futuro,shine")
        assertEquals(
            listOf(StatsCard.PROGRESS, StatsCard.COLLECTION, StatsCard.MILESTONES, StatsCard.DUPLICATES, StatsCard.SHINE, StatsCard.EXPENSES),
            layout.order,
        )
        assertEquals(setOf(StatsCard.SHINE), layout.hidden)
    }
}
