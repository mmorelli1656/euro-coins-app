package com.michele.eurocoins.photos

import android.graphics.Bitmap
import java.io.File
import java.io.IOException

/**
 * Lato massimo della foto grande. Il riquadro del dettaglio è di 1038 px sul telefono del proprietario; quasi tutte le foto
 * sono di 270 o 540 px e restano della loro misura (mai ingrandite): il limite tocca solo una quindicina di file.
 */
internal const val LARGE_PHOTO_PX = 1080

/** Scelta con un confronto affiancato (2026-12-26): a 80 i volti più fini cominciano a lisciarsi, a 90 pesa un terzo in più. */
private const val LARGE_WEBP_QUALITY = 85

/**
 * Alzarlo costa caro: le foto grandi si cancellano e ogni telefono riscarica l'intero catalogo (159 MB, solo in Wi-Fi). Serve
 * solo se cambia ciò che si salva QUI. Miniature, ritagli e nitidezza si rifanno da queste foto, senza rete.
 */
private const val LARGE_PHOTOS_VERSION = 1

/**
 * La foto grande di ogni moneta, al posto dell'originale: intera e senza ritagli né nitidezza, solo compressa meglio (WebP).
 * I ritagli restano a chi la legge: la stessa foto può servire a più monete, e se cambiano non si riscarica niente. Sta in
 * `noBackupFilesDir` come le miniature ([ThumbnailStore]): la cache Android la svuota, e il dettaglio tornerebbe ad aspettare.
 */
class LargePhotoStore(private val root: File) {
    private val dir = File(root, "v$LARGE_PHOTOS_VERSION")

    private fun file(url: String) = File(dir, webpName(url))

    /** `null` se non c'è, o se il file è rovinato: allora è come se mancasse, e la prossima copia lo sostituisce. */
    fun find(url: String): File? = file(url).takeIf(::isWholeWebp)

    /** Falso se non è riuscito (disco pieno): l'originale allora va tenuto. */
    fun write(url: String, bitmap: Bitmap): Boolean {
        writeAtomically(file(url)) { out -> bitmap.compress(lossyWebp, LARGE_WEBP_QUALITY, out) }
        return find(url) != null
    }

    /** Toglie versioni passate, file a metà e foto che nel catalogo non ci sono più ([urls] = tutte quelle che ci sono). */
    fun tidy(urls: Collection<String>) {
        root.listFiles()?.filter { it != dir }?.forEach { it.deleteRecursively() }
        val wanted = urls.mapTo(HashSet(), ::webpName)
        dir.listFiles()?.filter { it.name !in wanted }?.forEach { it.delete() }
    }

    companion object {
        /** Entra nell'impronta del catalogo scaricato ([fingerprint]). */
        internal const val ID = "large-v$LARGE_PHOTOS_VERSION"
    }
}

/** Un WebP dice nell'intestazione quanto è lungo: basta a scoprire un file vuoto o tagliato, senza decodificarlo. */
internal fun isWholeWebp(file: File): Boolean {
    val length = file.length()
    if (length < 12) return false
    val head = ByteArray(12)
    try {
        file.inputStream().use { if (it.read(head) != head.size) return false }
    } catch (_: IOException) {
        return false
    }
    val declared = (0..3).fold(0L) { sum, i -> sum or ((head[4 + i].toLong() and 0xFF) shl (8 * i)) }
    return String(head, 0, 4, Charsets.US_ASCII) == "RIFF" && String(head, 8, 4, Charsets.US_ASCII) == "WEBP" && declared + 8 == length
}
