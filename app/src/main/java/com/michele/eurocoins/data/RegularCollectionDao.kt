package com.michele.eurocoins.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RegularCollectionDao {

    @Query("SELECT * FROM regular_collection_items")
    abstract fun observeAll(): Flow<List<RegularCollectionItem>>

    @Query("SELECT * FROM regular_collection_items WHERE seriesKey = :seriesKey AND taglio = :taglio")
    abstract suspend fun itemsFor(seriesKey: String, taglio: String): List<RegularCollectionItem>

    @Query("SELECT * FROM regular_collection_items")
    abstract suspend fun getAll(): List<RegularCollectionItem>

    @Query("SELECT * FROM regular_collection_notes")
    abstract fun observeNotes(): Flow<List<RegularCollectionNote>>

    @Query("SELECT * FROM regular_collection_notes")
    abstract suspend fun getAllNotes(): List<RegularCollectionNote>

    @Query("DELETE FROM regular_collection_items")
    protected abstract suspend fun deleteAllItems()

    @Query("DELETE FROM regular_collection_notes")
    protected abstract suspend fun deleteAllNotes()

    @Query("DELETE FROM regular_collection_notes WHERE seriesKey = :seriesKey AND taglio = :taglio AND anno = :anno AND variety = :variety")
    protected abstract suspend fun deleteNote(seriesKey: String, taglio: String, anno: Int, variety: String)

    /** Come `CollectionDao.deleteOrphanNotes`: via le note degli anni che non hanno più nessuna voce. */
    @Query(DELETE_ORPHAN_REGULAR_NOTES_SQL)
    protected abstract suspend fun deleteOrphanNotes()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertNotes(notes: List<RegularCollectionNote>)

    /** Svuota la collezione, note comprese. */
    @Transaction
    open suspend fun deleteAll() {
        deleteAllItems()
        deleteAllNotes()
    }

    /** Sostituisce l'intera collezione (ripristino da backup); [notes] `null` come in `CollectionDao.replaceAll`. */
    @Transaction
    open suspend fun replaceAll(items: List<RegularCollectionItem>, notes: List<RegularCollectionNote>?) {
        deleteAllItems()
        insertAll(items)
        if (notes != null) {
            deleteAllNotes()
            insertNotes(notes)
        }
        deleteOrphanNotes()
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(items: List<RegularCollectionItem>)

    @Query("DELETE FROM regular_collection_items WHERE seriesKey = :seriesKey AND taglio = :taglio")
    abstract suspend fun deleteForDenomination(seriesKey: String, taglio: String)

    /**
     * Sostituisce le annate/qualità possedute di un taglio, tutte le [writes] in UNA transazione (un taglio ereditato
     * scrive sotto due serie), poi le [notes]: una nota vuota si toglie, un anno assente resta com'è.
     */
    @Transaction
    open suspend fun save(taglio: String, writes: List<RegularSaveWrite>, notes: List<RegularCollectionNote>) {
        writes.forEach {
            deleteForDenomination(it.seriesKey, taglio)
            insertAll(it.items)
        }
        notes.forEach { deleteNote(it.seriesKey, it.taglio, it.anno, it.variety) }
        insertNotes(notes.filter { it.note.isNotEmpty() })
        deleteOrphanNotes()
    }
}
