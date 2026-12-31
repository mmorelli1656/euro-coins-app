package com.michele.eurocoins.photos

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import java.io.File
import java.io.IOException

/**
 * Alza questo numero se cambia il modo di preparare le miniature senza che cambi la `cacheKey` di una trasformazione: le
 * vecchie si cancellano da sole al primo avvio e si rifanno dalle foto grandi ([LargePhotoStore]), senza riscaricare niente.
 * 2 (2026-12-31): da 64 a 84 dp. La misura è già nella chiave, ma senza alzarlo quelle vecchie restavano fino a [MAX_OTHER_BYTES].
 */
internal const val THUMBNAILS_VERSION = 2

/**
 * Quanto spazio lasciare a ciò che non è una miniatura degli elenchi: le monete della Home (8 nuove al giorno, una settimana
 * abbondante) e le foto di un catalogo passato.
 */
private const val MAX_OTHER_BYTES = 4L * 1024 * 1024

/** Dal 2026-12-26, prima 92: a questa misura non si distinguono. Quelle già fatte a 92 restano, non vale rifarle. */
private const val WEBP_QUALITY = 85

/**
 * Le miniature già ridotte e nitide, un file WebP l'una. Stanno in [root] (dentro `noBackupFilesDir`) e non nella cache
 * dell'app: la cache è la prima cosa che Android svuota quando manca spazio, e con lei tornerebbero i cerchi vuoti.
 */
class ThumbnailStore(private val root: File) {
    private val dir = File(root, "v$THUMBNAILS_VERSION")

    private fun file(thumbnail: CoinThumbnail) = File(dir, thumbnail.fileName)

    fun has(thumbnail: CoinThumbnail): Boolean = file(thumbnail).length() > 0

    /** `null` se non c'è, o se il file è rovinato (allora si cancella e si rifà). */
    fun read(thumbnail: CoinThumbnail): Bitmap? {
        val file = file(thumbnail)
        if (!file.exists()) return null
        return BitmapFactory.decodeFile(file.path) ?: run {
            file.delete()
            null
        }
    }

    /** Scrive su un file temporaneo e poi lo rinomina: un'app chiusa a metà non lascia una miniatura tagliata. */
    fun write(thumbnail: CoinThumbnail, bitmap: Bitmap) = writeAtomically(file(thumbnail)) { out ->
        bitmap.compress(lossyWebp, WEBP_QUALITY, out)
    }

    /**
     * Toglie le versioni passate e, oltre il tetto, le più vecchie tra quelle che non sono in [catalog] (le miniature degli
     * elenchi, mai toccate). Fuori dal thread principale.
     */
    fun tidy(catalog: Collection<CoinThumbnail>, maxOtherBytes: Long = MAX_OTHER_BYTES) {
        root.listFiles()?.filter { it != dir }?.forEach { it.deleteRecursively() }
        val names = catalog.mapTo(HashSet()) { it.fileName }
        val others = dir.listFiles().orEmpty().filter { it.name !in names }
        filesToDrop(others.map { StoredFile(it.name, it.length(), it.lastModified()) }, maxOtherBytes).forEach { File(dir, it).delete() }
    }
}

@Suppress("DEPRECATION")
internal val lossyWebp: Bitmap.CompressFormat
    get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP

/** Lo spazio finito o un disco che non scrive non devono togliere la foto dallo schermo: si resta senza la copia pronta. */
internal fun writeAtomically(target: File, write: (java.io.OutputStream) -> Boolean) {
    val temp = File(target.parentFile, "${target.name}.${System.nanoTime()}.tmp")
    try {
        target.parentFile?.mkdirs()
        val written = temp.outputStream().use(write)
        if (!written || !temp.renameTo(target)) temp.delete()
    } catch (_: IOException) {
        temp.delete()
    }
}

internal data class StoredFile(val name: String, val bytes: Long, val modified: Long)

/** I file da cancellare per tornare sotto [maxBytes], dal più vecchio; i temporanei lasciati da una chiusura brusca sempre. */
internal fun filesToDrop(files: List<StoredFile>, maxBytes: Long): List<String> {
    val (temporary, thumbnails) = files.partition { it.name.endsWith(".tmp") }
    var total = thumbnails.sumOf { it.bytes }
    val old = thumbnails.sortedBy { it.modified }.takeWhile { file ->
        (total > maxBytes).also { if (it) total -= file.bytes }
    }
    return (temporary + old).map { it.name }
}
