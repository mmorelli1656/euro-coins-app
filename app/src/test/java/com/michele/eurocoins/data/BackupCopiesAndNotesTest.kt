package com.michele.eurocoins.data

import com.michele.eurocoins.data.backup.BackupFile
import com.michele.eurocoins.data.backup.BackupStatus
import com.michele.eurocoins.data.backup.backupStatus
import com.michele.eurocoins.data.backup.toCollectionItem
import com.michele.eurocoins.data.backup.toCollectionNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Copie e note nel backup: versione 8 solo quando servono, e i file di prima si leggono come "una copia, nessuna nota". */
class BackupCopiesAndNotesTest {

    private val item = CollectionItem("k", CoinQuality.STANDARD, anno = 2023, paese = "Germania", tema = "T", addedAt = 5L)
    private val regular = RegularCollectionItem("D|1", "1 euro", 2002, CoinQuality.STANDARD, paese = "Germania", addedAt = 5L)
    private val note = CollectionNote("k", "Found in Paris")
    private val regularNote = RegularCollectionNote("D|1", "1 euro", 2002, "", "First kit")

    private fun file(
        items: List<CollectionItem> = listOf(item),
        regularItems: List<RegularCollectionItem> = listOf(regular),
        notes: List<CollectionNote> = emptyList(),
        regularNotes: List<RegularCollectionNote> = emptyList(),
    ) = BackupFile.of(items, regularItems, emptyList(), notes, regularNotes, exportedAt = 1L)

    @Test
    fun version8IsWrittenOnlyWithMoreCopiesOrANote() {
        assertEquals(4, file().schemaVersion)
        assertEquals(7, file(items = listOf(item.copy(quality = CoinQuality.NO_FINISH))).schemaVersion)
        assertEquals(8, file(items = listOf(item.copy(copies = 2))).schemaVersion)
        assertEquals(8, file(regularItems = listOf(regular.copy(copies = 2))).schemaVersion)
        assertEquals(8, file(notes = listOf(note)).schemaVersion)
        assertEquals(8, file(regularNotes = listOf(regularNote)).schemaVersion)
    }

    @Test
    fun everyCoinSurvivesTheRoundTrip() {
        val others = listOf(CoinCopy(300, 20_000L, "Small scratch"), CoinCopy())
        val three = item.copy(priceCents = 100, copies = 3, coinNote = "Mine", others = others)
        val two = regular.copy(copies = 2, others = others.take(1))
        val back = BackupFile.decode(BackupFile.encode(file(listOf(three), listOf(two))))
        assertEquals(three, back.items.single().toCollectionItem())
        assertEquals(two, back.regularItems.single().toCollectionItem())
        assertEquals(BackupStatus.UpToDate, backupStatus(back, listOf(three), listOf(two)))
        assertEquals(BackupStatus.Pending(1), backupStatus(back, listOf(three.copy(others = others.reversed())), listOf(two)))
        // La nota di una moneta sola basta a volere la versione 8.
        assertEquals(8, file(items = listOf(item.copy(coinNote = "Mine"))).schemaVersion)
    }

    @Test
    fun anEarlyVersion8FileRepeatsPriceAndDateOnEveryCopy() {
        val old = BackupFile.decode(
            """{"schemaVersion":8,"exportedAt":1,"items":[{"coinKey":"k","quality":"STANDARD","anno":2023,"paese":"Germania",
            "tema":"T","addedAt":5,"copies":3,"priceCents":250,"purchasedOn":20000}]}""",
        )
        assertEquals(List(3) { CoinCopy(250, 20_000L) }, old.items.single().toCollectionItem()!!.coins())
    }

    @Test
    fun copiesAndNotesSurviveTheRoundTrip() {
        val back = BackupFile.decode(
            BackupFile.encode(file(listOf(item.copy(copies = 3)), listOf(regular.copy(copies = 4)), listOf(note), listOf(regularNote))),
        )
        assertTrue(back.includesNotes)
        assertEquals(item.copy(copies = 3, others = List(2) { CoinCopy() }), back.items.single().toCollectionItem())
        assertEquals(regular.copy(copies = 4, others = List(3) { CoinCopy() }), back.regularItems.single().toCollectionItem())
        assertEquals(note, back.notes.single().toCollectionNote())
        assertEquals(regularNote, back.regularNotes.single().toCollectionNote())
    }

    @Test
    fun aVersion7FileIsOneCopyEachAndSaysNothingAboutNotes() {
        val old = BackupFile.decode(
            """{"schemaVersion":7,"exportedAt":1,"items":[{"coinKey":"k","quality":"NO_FINISH","anno":2023,"paese":"Germania",
            "tema":"T","addedAt":5}],"regularItems":[{"seriesKey":"D|1","taglio":"1 euro","anno":2002,"quality":"STANDARD",
            "paese":"Germania","addedAt":5}]}""",
        )
        assertFalse(old.includesNotes)
        assertEquals(1, old.items.single().toCollectionItem()!!.copies)
        assertEquals(1, old.regularItems.single().toCollectionItem()!!.copies)
    }

    @Test
    fun anImpossibleNumberOfCopiesIsBroughtBackWithinTheLimits() {
        val back = file(items = listOf(item.copy(copies = 0), item.copy(quality = CoinQuality.BU, copies = 5000)))
        assertEquals(listOf(1, MAX_COPIES), back.items.map { it.toCollectionItem()!!.copies })
    }

    @Test
    fun theUpdateAloneIsNotAChangeToSave() {
        // L'istantanea scritta prima dell'aggiornamento non ha copie né note: senza toccare niente resta "aggiornato".
        val snapshot = file()
        assertEquals(BackupStatus.UpToDate, backupStatus(snapshot, listOf(item), listOf(regular)))
    }

    @Test
    fun copiesAndNotesCountAsChangesToSave() {
        val snapshot = file(notes = listOf(note))
        fun status(items: List<CollectionItem> = listOf(item), notes: List<CollectionNote> = listOf(note), regularNotes: List<RegularCollectionNote> = emptyList()) =
            backupStatus(snapshot, items, listOf(regular), emptyList(), notes, regularNotes)
        assertEquals(BackupStatus.UpToDate, status())
        assertEquals(BackupStatus.Pending(1), status(items = listOf(item.copy(copies = 2))))
        assertEquals(BackupStatus.Pending(1), status(notes = listOf(note.copy(note = "Other"))))
        assertEquals(BackupStatus.Pending(1), status(notes = emptyList()))
        assertEquals(BackupStatus.Pending(1), status(regularNotes = listOf(regularNote)))
    }
}
