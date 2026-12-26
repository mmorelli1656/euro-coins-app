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

    private val _snapshot = MutableStateFlow(load(file))
    val snapshot: StateFlow<BackupFile?> = _snapshot.asStateFlow()

    private val _unconfirmed = MutableStateFlow(load(unconfirmedFile))

    /** Il file di un caricamento partito e mai confermato (risposta persa, app chiusa a metà); null = nessun dubbio. */
    val unconfirmed: StateFlow<BackupFile?> = _unconfirmed.asStateFlow()

    /** [backup] è ciò che c'è su Drive, con certezza: un dubbio precedente non conta più. */
    fun save(backup: BackupFile) {
        write(file, backup)
        _snapshot.value = backup
        // Solo dopo l'istantanea: un'interruzione tra le due lascia un dubbio di troppo, mai un "Up to date" falso.
        unconfirmedFile.delete()
        _unconfirmed.value = null
    }

    /**
     * Da chiamare PRIMA di mandare [backup] a Drive; lo toglie [save] a caricamento confermato. Se c'è già un dubbio con
     * un contenuto diverso dall'istantanea resta quello: basta lui a non dire mai "Up to date", mentre il tentativo nuovo
     * può essere uguale all'istantanea e, se non arriva, nasconderebbe ciò che è rimasto su Drive.
     */
    fun markUnconfirmed(backup: BackupFile) {
        val reference = _snapshot.value
        val earlier = _unconfirmed.value
        if (reference != null && earlier != null && changesSince(reference, earlier) > 0) return
        write(unconfirmedFile, backup)
        _unconfirmed.value = backup
    }

    /** Si dimentica tutto (disconnessione dall'account, ripristino della versione precedente): lo stato torna "non verificabile". */
    fun clear() {
        file.delete()
        unconfirmedFile.delete()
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
    }
}
