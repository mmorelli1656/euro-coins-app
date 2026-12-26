package com.michele.eurocoins.data.backup

import com.michele.eurocoins.R
import com.michele.eurocoins.data.CoinCopy
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.CollectionItem
import com.michele.eurocoins.data.CollectionNote
import com.michele.eurocoins.data.Goal
import com.michele.eurocoins.data.GoalKind
import com.michele.eurocoins.data.MAX_COPIES
import com.michele.eurocoins.data.NO_MINT
import com.michele.eurocoins.data.OwnedCoins
import com.michele.eurocoins.data.RegularCollectionItem
import com.michele.eurocoins.data.RegularCollectionNote
import com.michele.eurocoins.data.coins
import com.michele.eurocoins.data.padded
import com.michele.eurocoins.text.str
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Formato del backup della collezione: un unico file JSON versionato.
 *
 * Contiene SOLO i dati dell'utente (cosa possiede, in che qualità, a che
 * prezzo), mai il catalogo: quello viaggia con l'app. Le monete sono
 * identificate da `coinKey` (= `Coin.stableKey`), non da `Coin.id`, che viene
 * rigenerato a ogni ripopolamento del dataset. Anno/paese/tema restano nella
 * voce per poter riconoscere e ricollegare un "orfano" se la chiave cambiasse.
 *
 * Si usa JSON e non CSV perché il file deve poter crescere (note, data di
 * acquisto...) senza rompere i backup vecchi: [schemaVersion] serve a questo.
 */
@Serializable
data class BackupFile(
    val schemaVersion: Int = SCHEMA_VERSION,
    val exportedAt: Long,
    val items: List<BackupItem>,
    /**
     * Collezione di Regular Issues (dalla versione 2). Default vuoto: un file della versione 1 si
     * legge ancora, ma NON contiene questi dati, quindi il ripristino non deve toccare la
     * collezione Regular locale (vedi [includesRegularIssues]).
     */
    val regularItems: List<RegularBackupItem> = emptyList(),
    /**
     * Gli obiettivi personali di Milestones (dalla versione 6; vedi [Goal]). Default vuoto: un file precedente non li porta, quindi
     * ripristinarlo NON deve toccare quelli del telefono (vedi [includesGoals]).
     */
    val goals: List<BackupGoal> = emptyList(),
    /**
     * Le note libere (dalla versione 8), una per commemorativa e una per anno e varietà di un taglio Regular. Default vuoto:
     * un file precedente non le porta, e ripristinarlo non tocca quelle del telefono (vedi [includesNotes]).
     */
    val notes: List<BackupNote> = emptyList(),
    val regularNotes: List<RegularBackupNote> = emptyList(),
) {
    /** I backup della versione 1 non sanno nulla di Regular Issues: ripristinarli non deve azzerarla. */
    val includesRegularIssues: Boolean get() = schemaVersion >= 2

    /** I backup precedenti alla versione 6 non sanno nulla di obiettivi: ripristinarli non deve cancellare quelli locali. */
    val includesGoals: Boolean get() = schemaVersion >= 6

    /** I backup precedenti alla versione 8 non sanno nulla di note: ripristinarli lascia quelle delle monete che restano. */
    val includesNotes: Boolean get() = schemaVersion >= 8

    companion object {
        /**
         * 8 = una voce ha più di una copia (`copies`, con i dati di ognuna in `others`) o c'è almeno una nota (`coinNote`,
         * `notes`, `regularNotes`); un'app più vecchia le
         * perderebbe in silenzio al prossimo backup, quindi rifiuta il file come "più nuovo".
         * 7 = una voce ha la finitura "No finish" (`NO_FINISH`, il tocco della Simple mode); un'app più vecchia non la conosce e
         * salterebbe quelle voci in silenzio (vedi `toItem`), quindi rifiuta il file come "più nuovo".
         * 6 = ci sono gli obiettivi personali (`goals`); un'app più vecchia li perderebbe in silenzio al prossimo backup, quindi rifiuta il
         * file come "più nuovo". 5 = le voci hanno una zecca (`mint`, vuota = non indicata: vedi `NO_MINT`); un'app più vecchia la
         * perderebbe in silenzio e confonderebbe due zecche della stessa moneta, quindi la rifiuta come "più
         * nuova". 4 = le voci Regular possono avere `anno` 0 ("anno non indicato", Quick add: vedi `NO_YEAR`).
         */
        const val SCHEMA_VERSION = 8

        /** L'ultima versione che non sa niente di zecche: la si scrive ancora quando nessuna voce ne ha una. */
        const val SCHEMA_VERSION_WITHOUT_MINTS = 4

        /** La versione delle zecche, senza obiettivi. */
        const val SCHEMA_VERSION_WITH_MINTS = 5

        /** La versione degli obiettivi, senza "No finish". */
        const val SCHEMA_VERSION_WITH_GOALS = 6

        /** La versione di "No finish", senza copie né note. */
        const val SCHEMA_VERSION_WITH_NO_FINISH = 7

        /**
         * La versione da scrivere: 8 solo se c'è una voce con più copie o una nota, 7 solo se almeno una voce è "No finish", 6 solo se c'è almeno un obiettivo, 5 solo se almeno una
         * voce ha una zecca, altrimenti 4. Chi non usa queste cose non obbliga un secondo telefono ad aggiornare l'app per ripristinare.
         */
        fun versionFor(
            hasMints: Boolean,
            hasGoals: Boolean = false,
            hasNoFinish: Boolean = false,
            hasCopiesOrNotes: Boolean = false,
        ): Int = when {
            hasCopiesOrNotes -> SCHEMA_VERSION
            hasNoFinish -> SCHEMA_VERSION_WITH_NO_FINISH
            hasGoals -> SCHEMA_VERSION_WITH_GOALS
            hasMints -> SCHEMA_VERSION_WITH_MINTS
            else -> SCHEMA_VERSION_WITHOUT_MINTS
        }

        /** Il file da caricare per questa collezione, con la versione più bassa che la contiene tutta ([versionFor]). */
        fun of(
            items: List<CollectionItem>,
            regularItems: List<RegularCollectionItem>,
            goals: List<Goal>,
            notes: List<CollectionNote>,
            regularNotes: List<RegularCollectionNote>,
            exportedAt: Long,
        ) = BackupFile(
            schemaVersion = versionFor(
                hasMints = items.any { it.mint != NO_MINT } || regularItems.any { it.mint != NO_MINT },
                hasGoals = goals.isNotEmpty(),
                hasNoFinish = items.any { it.quality == CoinQuality.NO_FINISH } || regularItems.any { it.quality == CoinQuality.NO_FINISH },
                hasCopiesOrNotes = (items + regularItems).any { it.copies > 1 || it.coinNote.isNotEmpty() } ||
                    notes.isNotEmpty() || regularNotes.isNotEmpty(),
            ),
            exportedAt = exportedAt,
            items = items.map { it.toBackupItem() },
            regularItems = regularItems.map { it.toBackupItem() },
            goals = goals.map { it.toBackupGoal() },
            notes = notes.map { it.toBackupNote() },
            regularNotes = regularNotes.map { it.toBackupNote() },
        )

        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun encode(file: BackupFile): String = json.encodeToString(serializer(), file)

        /** @throws BackupException se il file non è JSON valido o è di una versione più nuova dell'app. */
        fun decode(text: String): BackupFile {
            val file = try {
                json.decodeFromString(serializer(), text)
            } catch (e: Exception) {
                throw BackupException(str(R.string.error_backup_corrupted), e)
            }
            if (file.schemaVersion > SCHEMA_VERSION) {
                throw BackupException(str(R.string.error_backup_newer))
            }
            return file
        }
    }
}

/** Le monete oltre la prima; `null` (come nei file di sempre) per la voce di una moneta sola. */
private fun OwnedCoins.othersToBackup(): List<CoinCopy>? = coins().drop(1).ifEmpty { null }

/**
 * Le monete oltre la prima, tante quante dice [copies]. `null` con più copie = un file dei primi giorni della versione 8,
 * quando prezzo e data valevano per ognuna: si ripetono su tutte.
 */
private fun othersToRestore(copies: Int, others: List<CoinCopy>?, priceCents: Int?, purchasedOn: Long?): List<CoinCopy> {
    val size = copies.coerceIn(1, MAX_COPIES) - 1
    return others?.padded(size) ?: List(size) { CoinCopy(priceCents, purchasedOn) }
}

@Serializable
data class BackupItem(
    val coinKey: String,
    /** Nome dell'enum [CoinQuality] (`STANDARD`, `BU`, `PROOF`). */
    val quality: String,
    /** Zecca (dalla versione 5); vuota = non indicata, anche in tutti i file precedenti. */
    val mint: String = "",
    val priceCents: Int? = null,
    val purchasedOn: Long? = null,
    val anno: Int,
    val paese: String,
    val tema: String,
    val addedAt: Long,
    /** Numero di copie (dalla versione 8); 1 in tutti i file precedenti. */
    val copies: Int = 1,
    /** La nota della prima moneta e i dati delle altre: vedi [othersToRestore] per `null` con più copie. */
    val coinNote: String = "",
    val others: List<CoinCopy>? = null,
)

fun CollectionItem.toBackupItem() = BackupItem(
    coinKey = coinKey,
    quality = quality.name,
    mint = mint,
    priceCents = priceCents,
    purchasedOn = purchasedOn,
    anno = anno,
    paese = paese,
    tema = tema,
    addedAt = addedAt,
    copies = copies,
    coinNote = coinNote,
    others = othersToBackup(),
)

/** Null se la qualità non è più riconosciuta (backup di una versione futura): la voce viene saltata. */
fun BackupItem.toCollectionItem(): CollectionItem? {
    val parsed = CoinQuality.entries.firstOrNull { it.name == quality } ?: return null
    return CollectionItem(
        coinKey = coinKey,
        quality = parsed,
        mint = mint,
        priceCents = priceCents,
        purchasedOn = purchasedOn,
        anno = anno,
        paese = paese,
        tema = tema,
        addedAt = addedAt,
        copies = copies.coerceIn(1, MAX_COPIES),
        coinNote = coinNote,
        others = othersToRestore(copies, others, priceCents, purchasedOn),
    )
}

/**
 * Una voce della collezione Regular Issues: (serie, taglio, anno, qualità, varietà), agganciata a
 * `RegularIssueSeries.stableKey` (paese + ordine cronologico), mai a `RegularIssueSeries.id`.
 */
@Serializable
data class RegularBackupItem(
    val seriesKey: String,
    val taglio: String,
    val anno: Int,
    /** Nome dell'enum [CoinQuality] (`STANDARD`, `BU`, `PROOF`). */
    val quality: String,
    val variety: String = "",
    /** Zecca (dalla versione 5); vuota = non indicata, anche in tutti i file precedenti. */
    val mint: String = "",
    val priceCents: Int? = null,
    val purchasedOn: Long? = null,
    val paese: String,
    val addedAt: Long,
    /** Numero di copie (dalla versione 8); 1 in tutti i file precedenti. */
    val copies: Int = 1,
    /** La nota della prima moneta e i dati delle altre: vedi [othersToRestore] per `null` con più copie. */
    val coinNote: String = "",
    val others: List<CoinCopy>? = null,
)

fun RegularCollectionItem.toBackupItem() = RegularBackupItem(
    seriesKey = seriesKey,
    taglio = taglio,
    anno = anno,
    quality = quality.name,
    variety = variety,
    mint = mint,
    priceCents = priceCents,
    purchasedOn = purchasedOn,
    paese = paese,
    addedAt = addedAt,
    copies = copies,
    coinNote = coinNote,
    others = othersToBackup(),
)

/** Null se la qualità non è più riconosciuta (backup di una versione futura): la voce viene saltata. */
fun RegularBackupItem.toCollectionItem(): RegularCollectionItem? {
    val parsed = CoinQuality.entries.firstOrNull { it.name == quality } ?: return null
    return RegularCollectionItem(
        seriesKey = seriesKey,
        taglio = taglio,
        anno = anno,
        quality = parsed,
        variety = variety,
        mint = mint,
        priceCents = priceCents,
        purchasedOn = purchasedOn,
        paese = paese,
        addedAt = addedAt,
        copies = copies.coerceIn(1, MAX_COPIES),
        coinNote = coinNote,
        others = othersToRestore(copies, others, priceCents, purchasedOn),
    )
}

/**
 * Un obiettivo personale nel backup: la chiave NATURALE (paese stabile, anno, `RegularIssueSeries.stableKey`, numero di monete), mai un
 * id. [kind] è il nome dell'enum `GoalKind` come stringa: un tipo che un'app futura aggiungesse non rompe la lettura, la voce si salta.
 */
@Serializable
data class BackupGoal(val kind: String, val key: String, val doneAt: Long? = null)

fun Goal.toBackupGoal() = BackupGoal(kind = kind.name, key = key, doneAt = doneAt)

/** Null se il tipo non è più riconosciuto: la voce viene saltata. */
fun BackupGoal.toGoal(): Goal? {
    val parsed = GoalKind.entries.firstOrNull { it.name == kind } ?: return null
    return Goal(parsed, key, doneAt)
}

/** La nota di una commemorativa ([CollectionNote]). */
@Serializable
data class BackupNote(val coinKey: String, val note: String)

/** La nota di un anno (e varietà) di un taglio Regular ([RegularCollectionNote]). */
@Serializable
data class RegularBackupNote(val seriesKey: String, val taglio: String, val anno: Int, val variety: String = "", val note: String)

fun CollectionNote.toBackupNote() = BackupNote(coinKey, note)

fun BackupNote.toCollectionNote() = CollectionNote(coinKey, note)

fun RegularCollectionNote.toBackupNote() = RegularBackupNote(seriesKey, taglio, anno, variety, note)

fun RegularBackupNote.toCollectionNote() = RegularCollectionNote(seriesKey, taglio, anno, variety, note)

class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)
