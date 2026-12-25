package com.michele.eurocoins.data

/**
 * Migrazione 10 -> 11 del database: la zecca ([NO_MINT] = non indicata) entra nella CHIAVE delle due tabelle
 * di collezione. SQLite non cambia una chiave primaria con `ALTER`, quindi si ricostruiscono entrambe: tabella
 * `_new` con la chiave nuova, copia con `mint = ''`, `DROP`, `RENAME` (come la 8 -> 9).
 *
 * Stanno qui, e non dentro la migrazione, per poterle confrontare con lo schema che Room genera
 * ([CollectionMigrationTest]): se differiscono Room rifiuta il database all'apertura e l'app non parte per
 * nessuno. Si copiano TUTTE le colonne, `purchasedOn` compreso (la 8 -> 9 non lo conosceva: è arrivato con la
 * 9 -> 10).
 */
internal const val COLLECTION_ITEMS_CREATE_NEW_SQL =
    "CREATE TABLE `collection_items_new` (" +
        "`coinKey` TEXT NOT NULL, `quality` TEXT NOT NULL, `mint` TEXT NOT NULL, `priceCents` INTEGER, " +
        "`purchasedOn` INTEGER, `anno` INTEGER NOT NULL, `paese` TEXT NOT NULL, `tema` TEXT NOT NULL, " +
        "`addedAt` INTEGER NOT NULL, PRIMARY KEY(`coinKey`, `quality`, `mint`))"

internal const val REGULAR_COLLECTION_ITEMS_CREATE_NEW_SQL =
    "CREATE TABLE `regular_collection_items_new` (" +
        "`seriesKey` TEXT NOT NULL, `taglio` TEXT NOT NULL, `anno` INTEGER NOT NULL, `quality` TEXT NOT NULL, " +
        "`variety` TEXT NOT NULL, `mint` TEXT NOT NULL, `priceCents` INTEGER, `purchasedOn` INTEGER, " +
        "`paese` TEXT NOT NULL, `addedAt` INTEGER NOT NULL, " +
        "PRIMARY KEY(`seriesKey`, `taglio`, `anno`, `quality`, `variety`, `mint`))"

internal val MIGRATION_10_11_STATEMENTS: List<String> = listOf(
    COLLECTION_ITEMS_CREATE_NEW_SQL,
    "INSERT INTO `collection_items_new` " +
        "(`coinKey`, `quality`, `mint`, `priceCents`, `purchasedOn`, `anno`, `paese`, `tema`, `addedAt`) " +
        "SELECT `coinKey`, `quality`, '', `priceCents`, `purchasedOn`, `anno`, `paese`, `tema`, `addedAt` " +
        "FROM `collection_items`",
    "DROP TABLE `collection_items`",
    "ALTER TABLE `collection_items_new` RENAME TO `collection_items`",
    REGULAR_COLLECTION_ITEMS_CREATE_NEW_SQL,
    "INSERT INTO `regular_collection_items_new` " +
        "(`seriesKey`, `taglio`, `anno`, `quality`, `variety`, `mint`, `priceCents`, `purchasedOn`, `paese`, `addedAt`) " +
        "SELECT `seriesKey`, `taglio`, `anno`, `quality`, `variety`, '', `priceCents`, `purchasedOn`, `paese`, `addedAt` " +
        "FROM `regular_collection_items`",
    "DROP TABLE `regular_collection_items`",
    "ALTER TABLE `regular_collection_items_new` RENAME TO `regular_collection_items`",
)

/**
 * Migrazione 12 -> 13: numero di copie e note (2026-12-25). `copies` è una colonna nuova con DEFAULT 1 (dichiarato anche
 * nelle entity), quindi basta un `ALTER`: nessuna voce si riscrive e tutte quelle esistenti valgono una copia. Le note
 * stanno in due tabelle nuove. Provata su SQLite vero in [CollectionMigrationTest].
 */
internal const val COLLECTION_NOTES_CREATE_SQL =
    "CREATE TABLE IF NOT EXISTS `collection_notes` (`coinKey` TEXT NOT NULL, `note` TEXT NOT NULL, PRIMARY KEY(`coinKey`))"

internal const val REGULAR_COLLECTION_NOTES_CREATE_SQL =
    "CREATE TABLE IF NOT EXISTS `regular_collection_notes` (" +
        "`seriesKey` TEXT NOT NULL, `taglio` TEXT NOT NULL, `anno` INTEGER NOT NULL, `variety` TEXT NOT NULL, " +
        "`note` TEXT NOT NULL, PRIMARY KEY(`seriesKey`, `taglio`, `anno`, `variety`))"

internal val MIGRATION_12_13_STATEMENTS: List<String> = listOf(
    "ALTER TABLE `collection_items` ADD COLUMN `copies` INTEGER NOT NULL DEFAULT 1",
    "ALTER TABLE `regular_collection_items` ADD COLUMN `copies` INTEGER NOT NULL DEFAULT 1",
    COLLECTION_NOTES_CREATE_SQL,
    REGULAR_COLLECTION_NOTES_CREATE_SQL,
)

/** Il JSON di `copies` - 1 monete ([CoinCopy]) con il prezzo e la data della voce: SQLite non ha un "ripeti", lo fa `replace`. */
private const val OTHERS_FROM_COPIES =
    "'[' || substr(replace(hex(zeroblob(`copies` - 1)), '00', " +
        "',{\"priceCents\":' || ifnull(`priceCents`, 'null') || ',\"purchasedOn\":' || ifnull(`purchasedOn`, 'null') || '}'), 2) || ']'"

/**
 * Migrazione 13 -> 14: prezzo, data e nota di ogni singola moneta. Due colonne nuove con DEFAULT vuoto, nessuna riga
 * riscritta tranne quelle con più copie: prezzo e data valevano per ognuna, quindi si ripetono su tutte.
 */
internal val MIGRATION_13_14_STATEMENTS: List<String> = listOf("collection_items", "regular_collection_items").flatMap {
    listOf(
        "ALTER TABLE `$it` ADD COLUMN `coinNote` TEXT NOT NULL DEFAULT ''",
        "ALTER TABLE `$it` ADD COLUMN `others` TEXT NOT NULL DEFAULT ''",
        "UPDATE `$it` SET `others` = $OTHERS_FROM_COPIES WHERE `copies` > 1",
    )
}
