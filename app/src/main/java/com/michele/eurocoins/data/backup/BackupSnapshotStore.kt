package com.michele.eurocoins.data.backup

import android.content.Context
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Copia locale dell'ultimo backup caricato su Drive (o ripristinato): è ciò che permette di dire
 * "aggiornato" o "12 modifiche non salvate" senza collegarsi a Drive ([backupStatus]). Un solo
 * file JSON nel formato del backup, in `filesDir`: non è una preferenza dell'utente e non contiene
 * niente che non sia già su Drive (sono le stesse voci).
 *
 * `exportedAt` dell'istantanea è anche la data dell'ultimo backup da questo telefono.
 *
 * Accanto c'è [unconfirmed], il file di un caricamento di cui non si è saputo l'esito: finché c'è, su Drive può esserci
 * quello oppure l'istantanea, e lo stato tiene conto di tutti e due.
 */
class BackupSnapshotStore internal constructor(private val directory: File) {
    constructor(context: Context) : this(context.applicationContext.filesDir)

    private val file = File(directory, FILE_NAME)
    private val unconfirmedFile = File(directory, UNCONFIRMED_FILE_NAME)

    private val sentFile = File(directory, SENT_FILE_NAME)

    private val _snapshot = MutableStateFlow(load(file))
    val snapshot: StateFlow<BackupFile?> = _snapshot.asStateFlow()

    private val _unconfirmed = MutableStateFlow(load(unconfirmedFile))

    /** Il file di un caricamento partito e mai confermato (risposta persa, app chiusa a metà); null = nessun dubbio. */
    val unconfirmed: StateFlow<BackupFile?> = _unconfirmed.asStateFlow()

    private val everSavedFile = File(directory, EVER_SAVED_FILE_NAME)

    // Chi aggiorna l'app con un'istantanea già sul telefono un backup l'ha fatto: il segno per lui non c'è ancora.
    private val _everSaved = MutableStateFlow(everSavedFile.exists() || _snapshot.value != null)

    /**
     * Vero se la collezione di questo telefono è già stata su Drive (salvata o ripristinata). A differenza di [snapshot] resta
     * vero uscendo dall'account e dopo il ripristino della versione precedente: serve solo al promemoria della Home, che a chi
     * ha un backup non si mostra ([needsBackupReminder]). Lo toglie solo "Azzera", che fa cominciare una collezione nuova.
     */
    val everSaved: StateFlow<Boolean> = _everSaved.asStateFlow()

    fun markEverSaved() {
        everSavedFile.writeText("")
        _everSaved.value = true
    }

    /** [backup] è ciò che c'è su Drive, con certezza: un dubbio precedente non conta più. */
    fun save(backup: BackupFile) {
        write(file, backup)
        _snapshot.value = backup
        markEverSaved()
        // Solo dopo l'istantanea: un'interruzione tra le due lascia un dubbio di troppo, mai un "Up to date" falso.
        unconfirmedFile.delete()
        sentFile.delete()
        _unconfirmed.value = null
    }

    /**
     * Vero se [content], il file che c'è ora su Drive, viene da questo telefono: l'ultimo backup riuscito o ripristinato, o
     * uno partito senza sapere se è arrivato. Si riconosce dal momento in cui è stato fatto. Un file che non si legge (di una
     * versione più nuova) non è nostro.
     */
    fun isOwn(content: String): Boolean {
        val made = runCatching { BackupFile.decode(content).exportedAt }.getOrNull() ?: return false
        val sent = runCatching { if (sentFile.exists()) sentFile.readLines() else emptyList() }.getOrDefault(emptyList())
        return made == _snapshot.value?.exportedAt || made == _unconfirmed.value?.exportedAt || made.toString() in sent
    }

    /**
     * Da chiamare PRIMA di mandare [backup] a Drive; lo toglie [save] a caricamento confermato. Se c'è già un dubbio con
     * un contenuto diverso dall'istantanea resta quello: basta lui a non dire mai "Up to date", mentre il tentativo nuovo
     * può essere uguale all'istantanea e, se non arriva, nasconderebbe ciò che è rimasto su Drive.
     */
    fun markUnconfirmed(backup: BackupFile) {
        // Tutti i tentativi, anche quelli che sotto non diventano [unconfirmed]: su Drive può esserci uno qualunque di loro.
        sentFile.appendText("${backup.exportedAt}\n")
        val reference = _snapshot.value
        val earlier = _unconfirmed.value
        if (reference != null && earlier != null && changesSince(reference, earlier) > 0) return
        write(unconfirmedFile, backup)
        _unconfirmed.value = backup
    }

    /**
     * Si dimentica l'ultimo backup (disconnessione dall'account, collezione azzerata, ripristino della versione precedente): lo
     * stato torna "non verificabile". Con [newCollection] (solo "Azzera") si dimentica anche [everSaved].
     */
    fun clear(newCollection: Boolean = false) {
        if (newCollection) {
            everSavedFile.delete()
            _everSaved.value = false
        } else if (_everSaved.value) {
            // Chi ha aggiornato l'app ha il segno solo in memoria: va scritto prima di togliere l'istantanea da cui viene.
            markEverSaved()
        }
        file.delete()
        unconfirmedFile.delete()
        sentFile.delete()
        _snapshot.value = null
        _unconfirmed.value = null
    }

    /** Scrittura atomica: un'interruzione a metà lascia il file precedente, non uno troncato. */
    private fun write(target: File, backup: BackupFile) {
        val temp = File(directory, "${target.name}.tmp")
        temp.writeText(BackupFile.encode(backup))
        if (!temp.renameTo(target)) {
            target.writeText(BackupFile.encode(backup))
            temp.delete()
        }
    }

    private fun load(source: File): BackupFile? =
        runCatching { if (source.exists()) BackupFile.decode(source.readText()) else null }.getOrNull()

    private companion object {
        const val FILE_NAME = "backup_snapshot.json"
        const val UNCONFIRMED_FILE_NAME = "backup_unconfirmed.json"
        const val SENT_FILE_NAME = "backup_sent.txt"
        const val EVER_SAVED_FILE_NAME = "backup_ever_saved"
    }
}
