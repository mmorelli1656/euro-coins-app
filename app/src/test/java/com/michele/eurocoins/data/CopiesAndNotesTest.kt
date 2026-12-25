package com.michele.eurocoins.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Copie e note (Pro, 2026-12-25): nessun salvataggio che non le conosce deve azzerarle. */
class CopiesAndNotesTest {

    private fun item(quality: CoinQuality = CoinQuality.STANDARD, mint: String = NO_MINT, copies: Int = 1) =
        CollectionItem("k", quality, mint, anno = 2023, paese = "Germania", tema = "T", addedAt = 5L, copies = copies)

    private fun regular(anno: Int, quality: CoinQuality = CoinQuality.STANDARD, mint: String = NO_MINT, copies: Int = 1, key: String = "D|1") =
        RegularCollectionItem(key, "1 euro", anno, quality, mint = mint, paese = "Germania", addedAt = 5L, copies = copies)

    private fun save(existing: List<CollectionItem>, entries: Map<MintFinish, FinishEntry>, mints: Set<String>?) =
        planCommemorativeSave(existing, entries, mints, "k", 2023, "Germania", "T", now = 99L)

    private fun saveRegular(
        entries: List<RegularCollectionEntry>,
        atOrigin: List<RegularCollectionItem>,
        atViewed: List<RegularCollectionItem> = emptyList(),
        viewedKey: String = "D|1",
        mints: Set<String>? = setOf(NO_MINT),
        inWindow: ((Int) -> Boolean)? = null,
    ) = planRegularSave("D|1", viewedKey, "1 euro", "Germania", entries, atOrigin, atViewed, inWindow, mints, now = 99L)

    @Test
    fun savingWithoutProKeepsTheCopies() {
        // Senza Pro il pannello vede solo "No mint" e non dice niente delle copie: prezzo nuovo, copie di prima.
        val saved = save(
            existing = listOf(item(copies = 3), item(mint = "D", copies = 2)),
            entries = mapOf(MintFinish(NO_MINT, CoinQuality.STANDARD) to FinishEntry(500, null)),
            mints = setOf(NO_MINT),
        )
        assertEquals(mapOf(NO_MINT to 3, "D" to 2), saved.associate { it.mint to it.copies })
        assertEquals(500, saved.single { it.mint == NO_MINT }.priceCents)
    }

    @Test
    fun savingARegularWithoutProKeepsTheCopies() {
        val saved = saveRegular(
            entries = listOf(RegularCollectionEntry(2002, CoinQuality.STANDARD, 100), RegularCollectionEntry(2003, CoinQuality.STANDARD, null)),
            atOrigin = listOf(regular(2002, copies = 4), regular(2002, mint = "A", copies = 2)),
        ).single().items
        assertEquals(setOf(Triple(2002, "", 4), Triple(2002, "A", 2), Triple(2003, "", 1)), saved.map { Triple(it.anno, it.mint, it.copies) }.toSet())
    }

    @Test
    fun savingFromAnotherSeriesKeepsTheCopiesOutsideTheWindowAndWithoutYear() {
        val writes = saveRegular(
            entries = listOf(RegularCollectionEntry(NO_YEAR, CoinQuality.NO_FINISH, null)),
            atOrigin = listOf(regular(2002, copies = 4)),
            atViewed = listOf(regular(NO_YEAR, CoinQuality.NO_FINISH, copies = 5, key = "D|2")),
            viewedKey = "D|2",
            inWindow = { it >= 2007 },
        ).associate { it.seriesKey to it.items.single().copies }
        assertEquals(mapOf("D|1" to 4, "D|2" to 5), writes)
    }

    @Test
    fun theEnteredNumberOfCopiesIsSavedWithinTheLimits() {
        fun copies(entered: Int?) = save(
            listOf(item(copies = 3)),
            mapOf(MintFinish(NO_MINT, CoinQuality.STANDARD) to FinishEntry(null, null, entered)),
            null,
        ).single().copies
        assertEquals(listOf(2, 1, 1, MAX_COPIES, 3), listOf(2, 1, 0, 500, null).map(::copies))
    }

    @Test
    fun aNewEntryIsOneCopy() {
        assertEquals(1, save(emptyList(), mapOf(MintFinish(NO_MINT, CoinQuality.BU) to FinishEntry(null, null)), null).single().copies)
    }

    @Test
    fun copiesAndNotesAreDetailsToConfirmBeforeRemoving() {
        assertTrue(item().isSimple())
        assertFalse(item(copies = 2).isSimple())
        assertEquals(QuickTap.CONFIRM_REMOVE, quickTapFor(listOf(item(copies = 2))))
        assertEquals(QuickTap.CONFIRM_REMOVE, quickTapFor(listOf(item()), hasNote = true))
        assertEquals(QuickTap.REMOVE, quickTapFor(listOf(item()), hasNote = false))
        assertEquals(QuickTap.CONFIRM_REMOVE, quickTapForRegular(listOf(regular(NO_YEAR, copies = 2))))
        assertEquals(QuickTap.CONFIRM_REMOVE, quickTapForRegular(listOf(regular(NO_YEAR)), hasNote = true))
        assertEquals(QuickTap.REMOVE, quickTapForRegular(listOf(regular(NO_YEAR))))
    }

    @Test
    fun aNoteIsOneShortLine() {
        assertEquals("Found in Paris, page 4", cleanNote("  Found in\nParis,   page 4 "))
        assertEquals("", cleanNote(" \n "))
        assertEquals(MAX_NOTE_LENGTH, cleanNote("x".repeat(500)).length)
    }

    @Test
    fun regularNotesFollowTheSameKeysAsTheEntries() {
        val notes = planRegularNotes(
            seriesKey = "G|1",
            viewedKey = "G|2",
            taglio = "1 euro",
            notes = mapOf(YearOption(NO_YEAR) to "a", YearOption(2002, VARIETY_EFS) to " b ", YearOption(2003) to " "),
        )
        assertEquals(
            listOf(
                RegularCollectionNote("G|2", "1 euro", NO_YEAR, "", "a"),
                RegularCollectionNote("G|1", "1 euro", 2002, VARIETY_EFS, "b"),
                RegularCollectionNote("G|1", "1 euro", 2003, "", ""),
            ),
            notes,
        )
        val efs = regular(2002, key = "G|1").copy(variety = VARIETY_EFS)
        assertTrue(efs.hasNote(notes[1]))
        assertFalse(regular(2002, key = "G|1").hasNote(notes[1]))
    }

    @Test
    fun theListBadgeAddsOnlyTheEntriesWithMoreCopies() {
        assertEquals(0, duplicateCount(emptyList()))
        assertEquals(0, duplicateCount(listOf(1, 1)))
        assertEquals(2, duplicateCount(listOf(2, 1, 1)))
        assertEquals(5, duplicateCount(listOf(3, 2)))
    }

    @Test
    fun theCopiesOfNoFinishMoveToTheFinishThatReplacesIt() {
        assertEquals(3, copiesWhenTicked(own = 1, noFinishTicked = true, noFinishCopies = 3))
        assertEquals(2, copiesWhenTicked(own = 2, noFinishTicked = false, noFinishCopies = 3))
    }

    @Test
    fun duplicatesAreOneRowPerEntryAndSpareCountsBeyondTheFirst() {
        val d = duplicatesOf(
            coins = emptyList(),
            items = listOf(item(copies = 3, mint = "D"), item(CoinQuality.BU)),
            series = emptyList(),
            regularItems = listOf(regular(2003, copies = 2), regular(2002, copies = 4), regular(NO_YEAR, copies = 2), regular(2005)),
        )
        // Fuori catalogo (microstato nascosto) la riga c'è lo stesso, con i dati salvati e senza dettaglio da aprire.
        assertEquals(listOf(DuplicateItem("Germania · 2023", "T", "Standard · D", null, 3, null)), d.commemorative)
        assertEquals(listOf("Germania" to 2, "Germania · 2002" to 4, "Germania · 2003" to 2), d.regular.map { it.where to it.copies })
        assertEquals(2 + 1 + 3 + 1, d.spare)
        assertTrue(duplicatesOf(emptyList(), listOf(item()), emptyList(), emptyList()).isEmpty)
    }

    @Test
    fun thePriceIsForOneCoinSoSpendingMultipliesByTheCopies() {
        val s = spendingOf(listOf(item(copies = 3).copy(priceCents = 200), item(CoinQuality.BU).copy(priceCents = 1000)), listOf(regular(2002, copies = 9)))!!
        assertEquals(1600L, s.totalCents)
        assertEquals(400L, s.averageCents) // 16 euro per 4 monete
        assertEquals(listOf(1000, 200), s.ranking.map { it.priceCents })
        assertEquals(2, s.itemsWithPrice)
    }
}
