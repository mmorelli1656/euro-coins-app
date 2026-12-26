package com.michele.eurocoins.data

import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Le migrazioni delle tabelle dell'utente, confrontate con lo schema che Room genera e (dalla 12 -> 13) eseguite davvero
 * su SQLite, con `sqlite-jdbc`.
 *
 * La migrazione 10 -> 11 ricostruisce le due tabelle di collezione: se lo SQL differisce da quello che Room genera
 * dalle entity, Room rifiuta il database all'apertura e l'app non parte per NESSUNO.
 */
class CollectionMigrationTest {

    // Gradle esegue gli unit test con la cartella del modulo (app/) come directory corrente.
    private val generated: String =
        File("build/generated/ksp/debug/kotlin/com/michele/eurocoins/data/CoinDatabase_Impl.kt").readText()

    private fun roomCreateSql(table: String): String {
        val match = Regex("CREATE TABLE IF NOT EXISTS `$table` \\((.*?)\\)\"\\)").find(generated)
            ?: error("Room non ha generato la tabella $table")
        return "CREATE TABLE `${table}_new` (${match.groupValues[1]})"
    }

    /** Lo schema della versione 11: quello di oggi senza le colonne arrivate con la 12 -> 13 e la 13 -> 14. */
    private fun roomCreateSqlV11(table: String) = roomCreateSql(table).replace(
        "`copies` INTEGER NOT NULL DEFAULT 1, `coinNote` TEXT NOT NULL DEFAULT '', `others` TEXT NOT NULL DEFAULT '', ", "",
    )

    @Test
    fun theNewTablesAreExactlyWhatRoomExpects() {
        assertEquals(roomCreateSqlV11("collection_items"), COLLECTION_ITEMS_CREATE_NEW_SQL)
        assertEquals(roomCreateSqlV11("regular_collection_items"), REGULAR_COLLECTION_ITEMS_CREATE_NEW_SQL)
    }

    private fun columnsOf(createSql: String): List<String> =
        Regex("`(\\w+)` (?:TEXT|INTEGER)").findAll(createSql.substringBefore("PRIMARY KEY")).map { it.groupValues[1] }.toList()

    private fun checkCopy(table: String, createSql: String) {
        val insert = MIGRATION_10_11_STATEMENTS.single { it.startsWith("INSERT INTO `${table}_new`") }
        val target = Regex("\\((.*?)\\) SELECT").find(insert)!!.groupValues[1].split(", ").map { it.trim('`') }
        val source = Regex("SELECT (.*?) FROM").find(insert)!!.groupValues[1].split(", ")
        val columns = columnsOf(createSql)
        // Tutte le colonne della tabella nuova si copiano, nessuna in più, nello stesso ordine.
        assertEquals(columns, target)
        // La zecca parte vuota; le altre si copiano da sé: nessun dato dell'utente perso (purchasedOn compreso).
        assertEquals(columns.map { if (it == "mint") "''" else "`$it`" }, source)
    }

    @Test
    fun everyColumnIsCopiedAndTheMintStartsEmpty() {
        checkCopy("collection_items", COLLECTION_ITEMS_CREATE_NEW_SQL)
        checkCopy("regular_collection_items", REGULAR_COLLECTION_ITEMS_CREATE_NEW_SQL)
        assertTrue("purchasedOn" in columnsOf(COLLECTION_ITEMS_CREATE_NEW_SQL))
        assertTrue("purchasedOn" in columnsOf(REGULAR_COLLECTION_ITEMS_CREATE_NEW_SQL))
    }

    @Test
    fun eachTableIsRebuiltInTheRightOrder() {
        val sql = MIGRATION_10_11_STATEMENTS
        for (table in listOf("collection_items", "regular_collection_items")) {
            val create = sql.indexOfFirst { it.startsWith("CREATE TABLE `${table}_new`") }
            val insert = sql.indexOfFirst { it.startsWith("INSERT INTO `${table}_new`") }
            val drop = sql.indexOf("DROP TABLE `$table`")
            val rename = sql.indexOf("ALTER TABLE `${table}_new` RENAME TO `$table`")
            assertTrue("$table: $create $insert $drop $rename", create in 0 until insert && insert < drop && drop < rename)
        }
    }

    // --- 12 -> 13: copie e note, su SQLite vero ---

    /** Il database della versione 12: le due tabelle di collezione come le lasciava la 10 -> 11, con qualche voce. */
    private fun withV12(block: (Connection) -> Unit) = DriverManager.getConnection("jdbc:sqlite::memory:").use { db ->
        db.run(COLLECTION_ITEMS_CREATE_NEW_SQL.replace("_new`", "`"))
        db.run(REGULAR_COLLECTION_ITEMS_CREATE_NEW_SQL.replace("_new`", "`"))
        db.run("INSERT INTO collection_items VALUES ('a', 'STANDARD', '', 350, 20000, 2010, 'Italia', 'T', 11)")
        db.run("INSERT INTO collection_items VALUES ('a', 'BU', 'D', NULL, NULL, 2010, 'Italia', 'T', 12)")
        db.run("INSERT INTO collection_items VALUES ('b', 'NO_FINISH', '', NULL, NULL, 2011, 'Francia', 'U', 13)")
        db.run("INSERT INTO regular_collection_items VALUES ('G|1', '1 euro', 2002, 'STANDARD', 'EFS', '', 100, 20001, 'Grecia', 14)")
        db.run("INSERT INTO regular_collection_items VALUES ('G|1', '1 euro', 0, 'NO_FINISH', '', '', NULL, NULL, 'Grecia', 15)")
        block(db)
    }

    private fun Connection.run(sql: String) = createStatement().use { it.execute(sql); Unit }

    private fun Connection.rows(sql: String): List<List<Any?>> = createStatement().use { st ->
        st.executeQuery(sql).use { rs ->
            buildList { while (rs.next()) add((1..rs.metaData.columnCount).map { rs.getObject(it) }) }
        }
    }

    /** Nome, tipo, NOT NULL, default e posizione nella chiave di ogni colonna: ciò che Room confronta all'apertura. */
    private fun Connection.schema(table: String): Set<List<Any?>> =
        rows("PRAGMA table_info(`$table`)").map { it.drop(1) }.toSet()

    @Test
    fun migration12To13KeepsEveryEntryAndGivesItOneCopy() = withV12 { db ->
        val items = db.rows("SELECT * FROM collection_items ORDER BY addedAt")
        val regular = db.rows("SELECT * FROM regular_collection_items ORDER BY addedAt")
        MIGRATION_12_13_STATEMENTS.forEach { db.run(it) }
        assertEquals(items.map { it + 1 }, db.rows("SELECT * FROM collection_items ORDER BY addedAt"))
        assertEquals(regular.map { it + 1 }, db.rows("SELECT * FROM regular_collection_items ORDER BY addedAt"))
        assertEquals(emptyList<Any>(), db.rows("SELECT * FROM collection_notes"))
        assertEquals(emptyList<Any>(), db.rows("SELECT * FROM regular_collection_notes"))
    }

    @Test
    fun migration13To14GivesEveryCopyThePriceAndDateOfItsEntry() = withV12 { db ->
        MIGRATION_12_13_STATEMENTS.forEach { db.run(it) }
        db.run("UPDATE collection_items SET copies = 3 WHERE coinKey = 'a' AND quality = 'STANDARD'")
        db.run("UPDATE collection_items SET copies = 2 WHERE coinKey = 'b'")
        db.run("UPDATE regular_collection_items SET copies = 99 WHERE variety = 'EFS'")
        val items = db.rows("SELECT * FROM collection_items ORDER BY addedAt")
        val regular = db.rows("SELECT * FROM regular_collection_items ORDER BY addedAt")
        MIGRATION_13_14_STATEMENTS.forEach { db.run(it) }

        // Le colonne di prima non cambiano e nessuna moneta ha già una nota sua.
        val itemsAfter = db.rows("SELECT * FROM collection_items ORDER BY addedAt")
        val regularAfter = db.rows("SELECT * FROM regular_collection_items ORDER BY addedAt")
        assertEquals(items.map { it + "" }, itemsAfter.map { it.dropLast(1) })
        assertEquals(regular.map { it + "" }, regularAfter.map { it.dropLast(1) })
        val converters = CoinCopyConverters()
        assertEquals(
            listOf(List(2) { CoinCopy(350, 20_000L) }, emptyList(), listOf(CoinCopy())),
            itemsAfter.map { converters.othersFromString(it.last() as String) },
        )
        assertEquals(
            listOf(List(98) { CoinCopy(100, 20_001L) }, emptyList()),
            regularAfter.map { converters.othersFromString(it.last() as String) },
        )
    }

    @Test
    fun theMigrationsUpToTodayGiveTheSchemaRoomExpects() = withV12 { migrated ->
        (MIGRATION_12_13_STATEMENTS + MIGRATION_13_14_STATEMENTS).forEach { migrated.run(it) }
        DriverManager.getConnection("jdbc:sqlite::memory:").use { fresh ->
            for (table in listOf("collection_items", "regular_collection_items", "collection_notes", "regular_collection_notes")) {
                fresh.run(roomCreateSql(table).replace("`${table}_new`", "`$table`"))
                assertEquals(table, fresh.schema(table), migrated.schema(table))
            }
        }
        assertEquals(roomCreateSql("collection_notes"), COLLECTION_NOTES_CREATE_SQL.asNew("collection_notes"))
        assertEquals(roomCreateSql("regular_collection_notes"), REGULAR_COLLECTION_NOTES_CREATE_SQL.asNew("regular_collection_notes"))
    }

    private fun String.asNew(table: String) = replace("CREATE TABLE IF NOT EXISTS `$table`", "CREATE TABLE `${table}_new`")

    @Test
    fun onlyTheNotesOfCoinsNoLongerOwnedAreDeleted() = withV12 { db ->
        MIGRATION_12_13_STATEMENTS.forEach { db.run(it) }
        db.run("INSERT INTO collection_notes VALUES ('a', 'tenuta'), ('z', 'orfana')")
        db.run(
            "INSERT INTO regular_collection_notes VALUES ('G|1', '1 euro', 2002, 'EFS', 'tenuta'), " +
                "('G|1', '1 euro', 2002, '', 'orfana'), ('G|1', '1 euro', 0, '', 'tenuta'), ('G|1', '2 euro', 0, '', 'orfana')",
        )
        db.run(DELETE_ORPHAN_NOTES_SQL)
        db.run(DELETE_ORPHAN_REGULAR_NOTES_SQL)
        assertEquals(listOf(listOf("a", "tenuta")), db.rows("SELECT * FROM collection_notes"))
        assertEquals(listOf(listOf("EFS"), listOf("")), db.rows("SELECT variety FROM regular_collection_notes ORDER BY anno DESC"))
    }
}
