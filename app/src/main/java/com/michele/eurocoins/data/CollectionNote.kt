package com.michele.eurocoins.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Il numero di copie più alto che si può registrare per una voce. */
const val MAX_COPIES = 99

/** La lunghezza massima di una nota. */
const val MAX_NOTE_LENGTH = 200

/**
 * La nota libera su una commemorativa posseduta (funzione Pro, 2026-12-25): UNA per moneta, non per finitura né per
 * zecca, perché di solito dice da dove viene o dove si tiene. Tabella a parte e non una colonna di [CollectionItem]: lì
 * una moneta ha più righe e la nota andrebbe ripetuta o messa su una riga a caso. Esiste solo finché la moneta ha
 * almeno una voce (vedi [CollectionDao.deleteOrphanNotes]).
 */
@Entity(tableName = "collection_notes")
data class CollectionNote(
    @PrimaryKey val coinKey: String,
    val note: String,
)

/**
 * La nota su una moneta Regular: una per anno (e varietà) di un taglio, perché ogni anno è una moneta diversa. Le chiavi
 * sono le stesse di [RegularCollectionItem], quindi anche qui la nota "senza anno" sta sotto la serie GUARDATA.
 */
@Entity(tableName = "regular_collection_notes", primaryKeys = ["seriesKey", "taglio", "anno", "variety"])
data class RegularCollectionNote(
    val seriesKey: String,
    val taglio: String,
    val anno: Int,
    val variety: String,
    val note: String,
)

/** Il testo da salvare: senza spazi ai bordi né a capo, al massimo [MAX_NOTE_LENGTH] caratteri. Vuoto = nessuna nota. */
fun cleanNote(text: String): String = text.replace(Regex("\\s+"), " ").trim().take(MAX_NOTE_LENGTH).trim()

/** Se [note] appartiene alla stessa moneta di [item] (stessa serie, taglio, anno e varietà). */
fun RegularCollectionItem.hasNote(note: RegularCollectionNote): Boolean =
    seriesKey == note.seriesKey && taglio == note.taglio && anno == note.anno && variety == note.variety

/**
 * Le note da scrivere per un taglio Regular, dal testo per anno del pannello: quelle senza anno vanno sotto la serie
 * GUARDATA ([viewedKey]), le altre sotto quella di origine ([seriesKey]), come le voci in [planRegularSave]. Un testo
 * vuoto resta nell'elenco: vuol dire "togli la nota".
 */
fun planRegularNotes(
    seriesKey: String,
    viewedKey: String,
    taglio: String,
    notes: Map<YearOption, String>,
): List<RegularCollectionNote> = notes.map { (year, text) ->
    RegularCollectionNote(
        seriesKey = if (year.year == NO_YEAR) viewedKey else seriesKey,
        taglio = taglio,
        anno = year.year,
        variety = year.variety,
        note = cleanNote(text),
    )
}

// Le note di monete che non sono più in collezione. Costanti per poterle provare su SQLite vero (CollectionMigrationTest).
internal const val DELETE_ORPHAN_NOTES_SQL =
    "DELETE FROM collection_notes WHERE coinKey NOT IN (SELECT coinKey FROM collection_items)"

internal const val DELETE_ORPHAN_REGULAR_NOTES_SQL =
    "DELETE FROM regular_collection_notes WHERE NOT EXISTS (SELECT 1 FROM regular_collection_items i " +
        "WHERE i.seriesKey = regular_collection_notes.seriesKey AND i.taglio = regular_collection_notes.taglio " +
        "AND i.anno = regular_collection_notes.anno AND i.variety = regular_collection_notes.variety)"
