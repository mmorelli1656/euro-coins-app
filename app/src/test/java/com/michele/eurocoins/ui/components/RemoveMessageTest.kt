package com.michele.eurocoins.ui.components

import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.MintFinish
import com.michele.eurocoins.data.NO_MINT
import com.michele.eurocoins.data.NO_YEAR
import com.michele.eurocoins.data.YearOption
import org.junit.Assert.assertEquals
import org.junit.Test

/** Testi di conferma del tasto "Remove": dicono cosa si perde, in modo esatto. */
class RemoveMessageTest {
    @Test
    fun commemorativeNamesTheSavedFinishes() {
        fun finishes(vararg q: CoinQuality) = q.map { MintFinish(NO_MINT, it) }
        assertEquals("This removes Standard for Yleisradio 100 years.", commemorativeRemovalMessageFor("Yleisradio 100 years", finishes(CoinQuality.STANDARD)))
        assertEquals("This removes Standard and BU for X.", commemorativeRemovalMessageFor("X", finishes(CoinQuality.BU, CoinQuality.STANDARD)))
        assertEquals("This removes Standard, BU and Proof for X.", commemorativeRemovalMessageFor("X", finishes(*CoinQuality.FINISHES.toTypedArray())))
        // La sola voce della Simple mode non si elenca per nome.
        assertEquals("This removes X from your collection.", commemorativeRemovalMessageFor("X", finishes(CoinQuality.NO_FINISH)))
    }

    @Test
    fun regularWithOneYearNamesThatYear() {
        assertEquals("This removes 2025 of 2 euro for Croatia · Series 1.", regularRemovalMessage("2 euro", "Croatia · Series 1", listOf(YearOption(2025))))
    }

    @Test
    fun regularWithSeveralYearsCountsAndListsThemInOrder() {
        val years = listOf(YearOption(2025), YearOption(2023), YearOption(2024), YearOption(2023))
        assertEquals(
            "This removes all 3 years of 2 euro for Croatia · Series 1: 2023, 2024 and 2025.",
            regularRemovalMessage("2 euro", "Croatia · Series 1", years),
        )
    }

    @Test
    fun theGreekEfsVarietyIsCountedAsItsOwnEntry() {
        val years = listOf(YearOption(2002), YearOption(2002, "EFS"))
        assertEquals(
            "This removes all 2 years of 1 euro for Greece · Series 1: 2002 and 2002 EFS.",
            regularRemovalMessage("1 euro", "Greece · Series 1", years),
        )
    }

    @Test
    fun aLongListIsAbbreviatedInsteadOfBecomingAWall() {
        val years = (2010..2021).map { YearOption(it) }
        assertEquals(
            "This removes all 12 years of 5 cent for Italy · Series 1: 2010, 2011, 2012, 2013, 2014, 2015…",
            regularRemovalMessage("5 cent", "Italy · Series 1", years),
        )
    }

    @Test
    fun commemorativeWithoutMintsReadsAsBefore() {
        val finishes = listOf(MintFinish(NO_MINT, CoinQuality.BU), MintFinish(NO_MINT, CoinQuality.STANDARD))
        assertEquals("This removes Standard and BU for X.", commemorativeRemovalMessageFor("X", finishes))
    }

    @Test
    fun commemorativeNamesTheMintOfEachFinish() {
        val finishes = listOf(
            MintFinish("D", CoinQuality.BU),
            MintFinish(NO_MINT, CoinQuality.STANDARD),
            MintFinish("D", CoinQuality.STANDARD),
            MintFinish("A", CoinQuality.STANDARD),
        )
        assertEquals(
            "This removes Standard, Standard (A), Standard (D) and BU (D) for Schleswig-Holstein.",
            commemorativeRemovalMessageFor("Schleswig-Holstein", finishes),
        )
    }

    @Test
    fun regularNamesTheMintsThatAreLost() {
        val years = listOf(YearOption(2005), YearOption(2007))
        assertEquals(
            "This removes all 2 years of 1 cent for Germany · Series 1: 2005 and 2007. Mint D is included.",
            regularRemovalMessage("1 cent", "Germany · Series 1", years, mints = listOf("D", NO_MINT, "D")),
        )
        assertEquals(
            "This removes 2005 of 1 cent for Germany · Series 1. Mints A and J are included.",
            regularRemovalMessage("1 cent", "Germany · Series 1", listOf(YearOption(2005)), mints = listOf("J", "A")),
        )
        // Senza zecche il testo è quello di sempre.
        assertEquals(
            "This removes 2005 of 1 cent for Germany · Series 1.",
            regularRemovalMessage("1 cent", "Germany · Series 1", listOf(YearOption(2005)), mints = listOf(NO_MINT)),
        )
    }

    @Test
    fun theEntryWithNoYearIsNotCountedAsAYear() {
        // Prima: "This removes all 2 years of 1 euro for Bulgaria · Series 1: no year and 2026."
        assertEquals(
            "This removes 2026 of 1 euro for Bulgaria · Series 1.",
            regularRemovalMessage("1 euro", "Bulgaria · Series 1", listOf(YearOption(NO_YEAR), YearOption(2026))),
        )
        assertEquals(
            "This removes all 2 years of 1 euro for X: 2025 and 2026.",
            regularRemovalMessage("1 euro", "X", listOf(YearOption(2026), YearOption(NO_YEAR), YearOption(2025))),
        )
        assertEquals("This removes 1 euro for X.", regularRemovalMessage("1 euro", "X", listOf(YearOption(NO_YEAR))))
    }

    @Test
    fun copiesAndNotesAreNamedBeforeTheyAreLost() {
        fun marks(vararg q: CoinQuality) = q.map { MintFinish(NO_MINT, it) }
        assertEquals(
            "This removes Standard and BU for X. That is 4 coins in all. Your note is removed too.",
            commemorativeRemovalMessageFor("X", marks(CoinQuality.STANDARD, CoinQuality.BU), copies = listOf(3, 1), hasNote = true),
        )
        assertEquals(
            "This removes X from your collection. That is 2 coins in all.",
            commemorativeRemovalMessageFor("X", marks(CoinQuality.NO_FINISH), copies = listOf(2)),
        )
        assertEquals("This removes Standard for X.", commemorativeRemovalMessageFor("X", marks(CoinQuality.STANDARD), copies = listOf(1)))
        assertEquals(
            "This removes 2025 of 2 euro for Croatia · Series 1. Your note is removed too.",
            regularRemovalMessage("2 euro", "Croatia · Series 1", listOf(YearOption(2025)), copies = listOf(1), notes = 1),
        )
    }
}
