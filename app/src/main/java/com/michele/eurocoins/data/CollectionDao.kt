package com.michele.eurocoins.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class CollectionDao {

    @Query("SELECT * FROM collection_items")
    abstract fun observeAll(): Flow<List<CollectionItem>>

    @Query("SELECT * FROM collection_items WHERE coinKey = :coinKey")
    abstract suspend fun itemsFor(coinKey: String): List<CollectionItem>

    @Query("SELECT * FROM collection_items")
    abstract suspend fun getAll(): List<CollectionItem>

    @Query("SELECT * FROM collection_notes")
    abstract fun observeNotes(): Flow<List<CollectionNote>>

    @Query("SELECT * FROM collection_notes")
    abstract suspend fun getAllNotes(): List<CollectionNote>

    @Query("SELECT * FROM collection_notes WHERE coinKey = :coinKey")
    abstract suspend fun noteFor(coinKey: String): CollectionNote?

    @Query("DELETE FROM collection_items")
    protected abstract suspend fun deleteAllItems()

    @Query("DELETE FROM collection_notes")
    protected abstract suspend fun deleteAllNotes()

    @Query("DELETE FROM collection_notes WHERE coinKey = :coinKey")
    protected abstract suspend fun deleteNoteFor(coinKey: String)

    /** Una nota senza nessuna voce della sua moneta non si vedrebbe più: si toglie a ogni scrittura, nella stessa transazione. */
    @Query(DELETE_ORPHAN_NOTES_SQL)
    protected abstract suspend fun deleteOrphanNotes()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insertNotes(notes: List<CollectionNote>)

    /** Svuota la collezione, note comprese. */
    @Transaction
    open suspend fun deleteAll() {
        deleteAllItems()
        deleteAllNotes()
    }

    /**
     * Sostituisce l'intera collezione (ripristino da backup) in un'unica transazione. [notes] `null` = il backup non sa
     * niente di note: quelle del telefono restano, tranne quelle di monete che non ci sono più.
     */
    @Transaction
    open suspend fun replaceAll(items: List<CollectionItem>, notes: List<CollectionNote>?) {
        deleteAllItems()
        insertAll(items)
        if (notes != null) {
            deleteAllNotes()
            insertNotes(notes)
        }
        deleteOrphanNotes()
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(items: List<CollectionItem>)

    @Query("DELETE FROM collection_items WHERE coinKey = :coinKey")
    abstract suspend fun deleteForCoin(coinKey: String)

    /**
     * Sostituisce in un'unica transazione tutte le qualità possedute di una moneta. [note]: `null` = non la tocca, vuota =
     * la toglie. Se della moneta non resta niente se ne va anche la nota.
     */
    @Transaction
    open suspend fun replaceForCoin(coinKey: String, items: List<CollectionItem>, note: String?) {
        deleteForCoin(coinKey)
        insertAll(items)
        if (note != null) {
            deleteNoteFor(coinKey)
            if (note.isNotEmpty()) insertNotes(listOf(CollectionNote(coinKey, note)))
        }
        deleteOrphanNotes()
    }
}
