package com.michele.eurocoins.data.backup

import com.michele.eurocoins.data.CollectionItem
import com.michele.eurocoins.data.CollectionNote
import com.michele.eurocoins.data.Goal
import com.michele.eurocoins.data.RegularCollectionItem
import com.michele.eurocoins.data.RegularCollectionNote

/**
 * Rapporto tra la collezione locale e l'ultimo backup eseguito (o ripristinato) da questo telefono.
 * Si calcola in locale, senza interrogare Drive: l'app tiene l'istantanea dell'ultimo file
 * caricato/scaricato ([BackupSnapshotStore]) e la confronta con le voci attuali.
 */
sealed interface BackupStatus {
    /** Nessuna istantanea: non si può dire se il backup su Drive sia aggiornato (mai fatto un backup da questa versione). */
    data object Unknown : BackupStatus

    /** La collezione locale coincide con l'ultimo backup. */
    data object UpToDate : BackupStatus

    /** [changes] voci aggiunte, tolte o modificate dall'ultimo backup (una voce = una finitura, o un anno+finitura nelle Regular; un obiettivo aggiunto, tolto o raggiunto conta come una, e così una nota). */
    data class Pending(val changes: Int) : BackupStatus
}

/**
 * Stato del backup: confronta le voci locali con [snapshot], l'ultimo file caricato su Drive o
 * ripristinato. Un'istantanea della versione 1 non conteneva Regular Issues, quindi tutte le voci
 * Regular locali risultano "non salvate": dire "aggiornato" sarebbe falso, su Drive non ci sono.
 *
 * [unconfirmed] è un caricamento di cui non si è saputo l'esito ([BackupSnapshotStore.unconfirmed]): su Drive può esserci
 * quel file o l'istantanea, quindi si confronta con tutti e due e vale il caso peggiore. "Up to date" resta possibile solo
 * se è vero in ogni caso.
 */
fun backupStatus(
    snapshot: BackupFile?,
    items: List<CollectionItem>,
    regularItems: List<RegularCollectionItem>,
    goals: List<Goal> = emptyList(),
    notes: List<CollectionNote> = emptyList(),
    regularNotes: List<RegularCollectionNote> = emptyList(),
    unconfirmed: BackupFile? = null,
): BackupStatus {
    snapshot ?: return BackupStatus.Unknown
    val local = BackupFile.of(items, regularItems, goals, notes, regularNotes, exportedAt = 0L)
    val total = maxOf(changesSince(snapshot, local), unconfirmed?.let { changesSince(it, local) } ?: 0)
    return if (total == 0) BackupStatus.UpToDate else BackupStatus.Pending(total)
}

/** Quante voci di [local] (la collezione del telefono, come file) sono aggiunte, tolte o diverse rispetto al backup [reference]. */
internal fun changesSince(reference: BackupFile, local: BackupFile): Int {
    val commemorative = countChanges(
        // La zecca è nella chiave: le istantanee di prima l'hanno vuota, quindi dopo l'aggiornamento non risulta
        // nessuna modifica che non ci sia.
        old = reference.items.associateBy { Triple(it.coinKey, it.quality, it.mint) },
        new = local.items.associateBy { Triple(it.coinKey, it.quality, it.mint) },
    )
    val regular = if (reference.includesRegularIssues) {
        countChanges(
            old = reference.regularItems.associateBy { listOf(it.seriesKey, it.taglio, it.anno, it.quality, it.variety, it.mint) },
            new = local.regularItems.associateBy { listOf(it.seriesKey, it.taglio, it.anno, it.quality, it.variety, it.mint) },
        )
    } else {
        local.regularItems.size
    }
    // Gli obiettivi: aggiunti, tolti o raggiunti dall'ultimo backup. Un'istantanea precedente alla versione 6 non li portava, quindi quelli
    // locali risultano "non salvati" (come le Regular per la versione 1): dire "aggiornato" sarebbe falso.
    val goalChanges = if (reference.includesGoals) {
        countChanges(
            old = reference.goals.mapNotNull { it.toGoal() }.associateBy { it.id },
            new = local.goals.mapNotNull { it.toGoal() }.associateBy { it.id },
        )
    } else {
        local.goals.size
    }
    // Le note: aggiunte, tolte o cambiate. Un'istantanea precedente alla versione 8 non ne ha, quindi quelle locali risultano non salvate.
    val noteChanges = countChanges(
        old = reference.notes.associateBy { it.coinKey },
        new = local.notes.associateBy { it.coinKey },
    ) + countChanges(
        old = reference.regularNotes.associateBy { listOf(it.seriesKey, it.taglio, it.anno, it.variety) },
        new = local.regularNotes.associateBy { listOf(it.seriesKey, it.taglio, it.anno, it.variety) },
    )
    return commemorative + regular + goalChanges + noteChanges
}

/** Voci presenti solo in uno dei due insiemi, o presenti in entrambi ma diverse. */
private fun <K, V> countChanges(old: Map<K, V>, new: Map<K, V>): Int =
    (old.keys + new.keys).count { old[it] != new[it] }
