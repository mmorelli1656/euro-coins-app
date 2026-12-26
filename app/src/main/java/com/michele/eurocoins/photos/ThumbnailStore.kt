package com.michele.eurocoins.photos

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import java.io.File
import java.io.IOException

/**
 * Alza questo numero se cambia il modo di preparare le miniature senza che cambi la `cacheKey` di una trasformazione
 * (per esempio la qualità del WebP): le vecchie si cancellano da sole al primo avvio.
 */
private const val THUMBNAILS_VERSION = 1

/** Tetto della cartella: le 899 miniature di oggi pesano molto meno, il resto è margine per foto cambiate e altre misure. */
private const val MAX_BYTES = 40L * 1024 * 1024

private const val WEBP_QUALITY = 92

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
        bitmap.compress(webp, WEBP_QUALITY, out)
    }

    /** Toglie le versioni passate e, oltre il tetto, le miniature più vecchie. Una volta per avvio, fuori dal thread principale. */
    fun tidy(maxBytes: Long = MAX_BYTES) {
        root.listFiles()?.filter { it != dir }?.forEach { it.deleteRecursively() }
        val files = dir.listFiles().orEmpty()
        filesToDrop(files.map { StoredFile(it.name, it.length(), it.lastModified()) }, maxBytes).forEach { File(dir, it).delete() }
    }

    @Suppress("DEPRECATION")
    private val webp: Bitmap.CompressFormat
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
}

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
