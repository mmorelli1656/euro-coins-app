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
    fun theEnteredCoinsAreSavedWithinTheLimits() {
        fun copies(others: Int?) = save(
            listOf(item(copies = 3)),
            mapOf(MintFinish(NO_MINT, CoinQuality.STANDARD) to FinishEntry(null, null, others = others?.let { n -> List(n) { CoinCopy() } })),
            null,
        ).single().also { assertEquals(it.copies - 1, it.others.size) }.copies
        assertEquals(listOf(2, 1, MAX_COPIES, 3), listOf(1, 0, 500, null).map(::copies))
    }

    @Test
    fun everyCoinKeepsItsOwnPriceDateAndNote() {
        val second = CoinCopy(300, 20_000L, "Small  scratch\n")
        val saved = save(
            emptyList(),
            mapOf(MintFinish(NO_MINT, CoinQuality.STANDARD) to FinishEntry(null, 19_000L, " Found in Lisbon ", listOf(second, CoinCopy()))),
            null,
        ).single()
        val coins = listOf(CoinCopy(null, 19_000L, "Found in Lisbon"), CoinCopy(300, 20_000L, "Small scratch"), CoinCopy())
        assertEquals(coins, saved.coins())
        assertEquals(3, saved.copies)
        // Un salvataggio che non dice niente delle altre monete (e della nota) non le tocca: cambia solo la prima.
        val again = save(listOf(saved), mapOf(MintFinish(NO_MINT, CoinQuality.STANDARD) to FinishEntry(100, null)), null).single()
        assertEquals(listOf(coins[0].copy(priceCents = 100, purchasedOn = null)) + coins.drop(1), again.coins())

        val regular = saveRegular(
            entries = listOf(RegularCollectionEntry(2002, CoinQuality.STANDARD, 100, coinNote = "Mine", others = listOf(second))),
            atOrigin = emptyList(),
        ).single().items.single()
        assertEquals(listOf(CoinCopy(100, null, "Mine"), CoinCopy(300, 20_000L, "Small scratch")), regular.coins())
    }

    @Test
    fun coinsAreAlwaysAsManyAsTheCopies() {
        assertEquals(List(3) { CoinCopy() }, item(copies = 3).coins())
        assertEquals(1, item().copy(others = listOf(CoinCopy(5))).coins().size)
        assertEquals(null, item(copies = 3).coins().totalCents())
        assertEquals(700L, item(copies = 3).copy(priceCents = 500, others = listOf(CoinCopy(200), CoinCopy(0))).coins().totalCents())
    }

    @Test
    fun theOtherCoinsSurviveTheDatabaseColumn() {
        val converters = CoinCopyConverters()
        val others = listOf(CoinCopy(300, 20_000L, "Say \"hi\", è mia"), CoinCopy())
        assertEquals(others, converters.othersFromString(converters.othersToString(others)))
        assertEquals("", converters.othersToString(emptyList()))
        assertEquals(emptyList<CoinCopy>(), converters.othersFromString(""))
    }

    @Test
    fun aNewEntryIsOneCopy() {
        assertEquals(1, save(emptyList(), mapOf(MintFinish(NO_MINT, CoinQuality.BU) to FinishEntry(null, null)), null).single().copies)
    }

    @Test
    fun copiesAndNotesAreDetailsToConfirmBeforeRemoving() {
        assertTrue(item().isSimple())
        assertFalse(item(copies = 2).isSimple())
        assertFalse(item().copy(coinNote = "Mine").isSimple())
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
            items = listOf(item(copies = 3, mint = "D").copy(others = listOf(CoinCopy(300), CoinCopy())), item(CoinQuality.BU)),
            series = emptyList(),
            regularItems = listOf(regular(2003, copies = 2), regular(2002, copies = 4), regular(NO_YEAR, copies = 2), regular(2005)),
        )
        // Fuori catalogo (microstato nascosto) la riga c'è lo stesso, con i dati salvati e senza dettaglio da aprire.
        assertEquals(listOf(DuplicateItem("Germania · 2023", "T", "Standard · D", null, 3, 300L, null)), d.commemorative)
        assertEquals(listOf("Germania" to 2, "Germania · 2002" to 4, "Germania · 2003" to 2), d.regular.map { it.where to it.copies })
        assertEquals(2 + 1 + 3 + 1, d.spare)
        assertTrue(duplicatesOf(emptyList(), listOf(item()), emptyList(), emptyList()).isEmpty)
    }

    @Test
    fun spendingCountsEveryCoinWithItsOwnPriceAndDate() {
        val three = item(copies = 3).copy(priceCents = 200, purchasedOn = 0L, others = listOf(CoinCopy(1200, 400L), CoinCopy()))
        val s = spendingOf(listOf(three, item(CoinQuality.BU).copy(priceCents = 1000)), listOf(regular(2002, copies = 9)))!!
        assertEquals(2400L, s.totalCents)
        assertEquals(800L, s.averageCents) // 24 euro per 3 monete con un prezzo
        assertEquals(listOf(1200, 1000, 200), s.ranking.map { it.priceCents })
        assertEquals(3, s.itemsWithPrice)
        assertEquals(3 + 1 + 9, s.totalItems)
        assertEquals(listOf(1970 to 200L, 1971 to 1200L), s.byYear)
    }
}
