package com.michele.eurocoins.data.backup

import com.michele.eurocoins.R
import com.michele.eurocoins.data.CollectionDao
import com.michele.eurocoins.data.CollectionItem
import com.michele.eurocoins.data.GoalStore
import com.michele.eurocoins.data.RegularCollectionDao
import com.michele.eurocoins.data.RegularCollectionItem
import com.michele.eurocoins.text.str
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Messaggio quando non c'è niente da salvare: la collezione locale è vuota. */
val EMPTY_COLLECTION_MESSAGE: String get() = str(R.string.backup_empty_collection)

/** Data (ISO-8601) del backup attuale su Drive; null = non esiste. */
data class BackupInfo(val latest: String?)

/**
 * Orchestra backup e ripristino della collezione dell'utente su Drive: commemorative e Regular
 * Issues nello stesso file. Un solo backup attuale per account (ogni salvataggio lo sovrascrive,
 * tenendo come "versione precedente" la copia di almeno un giorno prima, vedi [DriveBackupClient]),
 * e il ripristino SOSTITUISCE la collezione locale.
 *
 * Tiene in [snapshots] una copia dell'ultimo file caricato o ripristinato: è il riferimento con
 * cui [observeStatus] dice se la collezione locale è aggiornata. Un caricamento di cui non si sa l'esito resta segnato lì
 * finché un backup non riesce ([BackupSnapshotStore.markUnconfirmed]). Backup manuale e automatico
 * passano da qui e si escludono a vicenda ([mutex]).
 */
class BackupService(
    private val collectionDao: CollectionDao,
    private val regularCollectionDao: RegularCollectionDao,
    private val goalStore: GoalStore,
    private val drive: DriveBackupClient,
    val snapshots: BackupSnapshotStore,
) {
    private val mutex = Mutex()

    /**
     * Carica la collezione locale su Drive; restituisce quante voci ha salvato (commemorative + Regular Issues).
     *
     * [onlyOverOwn] (salvataggio automatico): sovrascrive solo un backup che questo telefono ha fatto o ripristinato. Se su
     * Drive ce n'è un altro (un secondo telefono con lo stesso account) non tocca niente e lancia [BackupException]: prima il
     * telefono vecchio cancellava in silenzio il backup del nuovo (2026-12-27).
     */
    suspend fun backup(token: String, onlyOverOwn: Boolean = false): Int = mutex.withLock {
        val items = collectionDao.getAll()
        val regularItems = regularCollectionDao.getAll()
        val goals = goalStore.goals.value
        // Un backup vuoto non serve a niente e sovrascriverebbe quello buono: vale per il manuale come per l'automatico.
        if (items.isEmpty() && regularItems.isEmpty()) throw BackupException(EMPTY_COLLECTION_MESSAGE)
        // La versione è la più bassa che contiene tutto: chi non usa le funzioni nuove può ancora ripristinare lo stesso file
        // su un altro telefono non aggiornato.
        val file = BackupFile.of(
            items = items,
            regularItems = regularItems,
            goals = goals,
            notes = collectionDao.getAllNotes(),
            regularNotes = regularCollectionDao.getAllNotes(),
            exportedAt = System.currentTimeMillis(),
        )
        // Chi chiama può sparire a metà (il ViewModel muore con la schermata Impostazioni): il file arriverebbe su Drive senza
        // che il telefono lo sappia. Una volta partito, il backup si finisce.
        withContext(NonCancellable) {
            drive.upload(
                token, BackupFile.encode(file),
                mayReplace = if (onlyOverOwn) snapshots::isOwn else null,
                beforeWrite = { snapshots.markUnconfirmed(file) },
            )
            snapshots.save(file)
        }
        items.size + regularItems.size
    }

    /**
     * Scarica il backup e sostituisce la collezione locale; restituisce quante voci ha ripristinato.
     * Un backup della versione 1 (precedente a Regular Issues) non ha quei dati: la collezione
     * Regular locale resta com'è invece di essere azzerata.
     *
     * [usePrevious]: ripristina la versione precedente invece dell'attuale (la rete di sicurezza
     * contro un backup sovrascritto da una collezione sbagliata). Dopo questo ripristino lo stato
     * torna "non verificabile": la collezione locale non coincide con il backup attuale su Drive.
     */
    suspend fun restore(token: String, usePrevious: Boolean = false): Int = mutex.withLock {
        val info = (if (usePrevious) drive.findPrevious(token) else drive.find(token))
            ?: throw BackupException(if (usePrevious) str(R.string.error_no_previous) else str(R.string.error_no_backup))
        val file = BackupFile.decode(drive.download(token, info.id))
        val items = file.items.mapNotNull { it.toCollectionItem() }
        // Sostituire la collezione sono più scritture: chi esce dalla schermata non deve lasciarla a metà.
        withContext(NonCancellable) {
            // Prima si dimentica il riferimento: se l'app viene chiusa a metà lo stato è "non verificabile", quindi né un "Up to
            // date" falso né un salvataggio automatico di una collezione ripristinata a pezzi.
            snapshots.clear()
            // Il backup esiste, anche quando si ripristina la versione precedente: niente promemoria nella Home.
            snapshots.markEverSaved()
            // Un file precedente alla versione 8 non sa niente di note: quelle delle monete che restano non si toccano.
            collectionDao.replaceAll(items, notes = if (file.includesNotes) file.notes.map { it.toCollectionNote() } else null)
            var restored = items.size
            if (file.includesRegularIssues) {
                val regularItems = file.regularItems.mapNotNull { it.toCollectionItem() }
                regularCollectionDao.replaceAll(regularItems, notes = if (file.includesNotes) file.regularNotes.map { it.toCollectionNote() } else null)
                restored += regularItems.size
            }
            // Gli obiettivi si sostituiscono solo se il file li porta (versione 6): un backup più vecchio non deve cancellare quelli del telefono.
            if (file.includesGoals) goalStore.replaceAll(file.goals.mapNotNull { it.toGoal() })
            if (!usePrevious) snapshots.save(file)
            restored
        }
    }

    /**
     * Monete distinte nella collezione locale (quelle che un backup salverebbe): commemorative più
     * tagli di Regular Issues, dove un taglio con più annate conta una volta sola.
     */
    suspend fun localCoinCount(): Int = distinctCoins(collectionDao.getAll(), regularCollectionDao.getAll())

    /** Come [localCoinCount] ma aggiornato a ogni modifica della collezione. */
    fun observeCoinCount(): Flow<Int> = combine(collectionDao.observeAll(), regularCollectionDao.observeAll(), ::distinctCoins)

    private fun distinctCoins(items: List<CollectionItem>, regularItems: List<RegularCollectionItem>): Int =
        items.map { it.coinKey }.distinct().size + regularItems.map { it.seriesKey to it.taglio }.distinct().size

    /** True se non c'è niente da salvare: il salvataggio automatico non carica mai una collezione vuota. */
    suspend fun isLocalEmpty(): Boolean = collectionDao.getAll().isEmpty() && regularCollectionDao.getAll().isEmpty()

    /** Come [isLocalEmpty] ma aggiornato a ogni modifica della collezione. */
    fun observeIsEmpty(): Flow<Boolean> = combine(
        collectionDao.observeAll(),
        regularCollectionDao.observeAll(),
    ) { items, regularItems -> items.isEmpty() && regularItems.isEmpty() }

    /** Rapporto attuale tra collezione locale e ultimo backup, calcolato una volta. */
    suspend fun currentStatus(): BackupStatus =
        backupStatus(
            snapshots.snapshot.value, collectionDao.getAll(), regularCollectionDao.getAll(), goalStore.goals.value,
            collectionDao.getAllNotes(), regularCollectionDao.getAllNotes(), snapshots.unconfirmed.value,
        )

    /** Come [currentStatus] ma aggiornato a ogni modifica della collezione o del backup. */
    fun observeStatus(): Flow<BackupStatus> = combine(
        collectionDao.observeAll(),
        regularCollectionDao.observeAll(),
        // `combine` accetta al massimo cinque flussi diversi: i due file e le due note viaggiano insieme.
        combine(snapshots.snapshot, snapshots.unconfirmed, ::Pair),
        goalStore.goals,
        combine(collectionDao.observeNotes(), regularCollectionDao.observeNotes(), ::Pair),
    ) { items, regularItems, (snapshot, unconfirmed), goals, (notes, regularNotes) ->
        backupStatus(snapshot, items, regularItems, goals, notes, regularNotes, unconfirmed)
    }

    /**
     * Si dimentica l'ultimo backup noto (cambio di account, collezione azzerata): lo stato torna "non verificabile" e il
     * salvataggio automatico si ferma fino al prossimo backup a mano o ripristino. Aspetta un backup in corso, che altrimenti
     * riscriverebbe l'istantanea subito dopo. [newCollection] = "Azzera": vedi [BackupSnapshotStore.clear].
     */
    suspend fun forgetSnapshot(newCollection: Boolean = false) =
        withContext(NonCancellable) { mutex.withLock { snapshots.clear(newCollection) } }

    /** Data del backup attuale su Drive. */
    suspend fun backupInfo(token: String): BackupInfo = BackupInfo(latest = drive.find(token)?.modifiedTime)

    /**
     * Cosa ripristinerebbero l'ultimo backup e la versione precedente: scarica i due file (pochi KB) e conta le monete,
     * per dirlo nel dialog di conferma prima di sostituire la collezione. La versione precedente è solo un aiuto: se
     * non si legge (assente, rete, file rovinato) il dialog non la offre, ma l'ultimo backup deve leggersi.
     */
    suspend fun restorePreview(token: String): RestorePreview {
        val latestInfo = drive.find(token) ?: throw BackupException(str(R.string.error_no_backup))
        val latest = RestoreCopy(latestInfo.modifiedTime, BackupFile.decode(drive.download(token, latestInfo.id)).contents())
        val previous = try {
            drive.findPrevious(token)?.let { info ->
                RestoreCopy(info.modifiedTime, BackupFile.decode(drive.download(token, info.id)).contents())
            }
        } catch (e: BackupException) {
            null
        } catch (e: java.io.IOException) {
            null
        }
        return RestorePreview(latest, previous)
    }

    /** Data dell'ultimo backup (ISO-8601), null se non ne esiste uno. */
    suspend fun lastBackupTime(token: String): String? = drive.find(token)?.modifiedTime
}
