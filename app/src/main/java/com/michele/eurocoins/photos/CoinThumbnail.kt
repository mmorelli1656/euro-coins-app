package com.michele.eurocoins.photos

import coil3.transform.Transformation
import com.michele.eurocoins.data.isCfnPhoto
import com.michele.eurocoins.ui.components.ThumbnailSharpen
import com.michele.eurocoins.ui.regular.RegularIssueImageTrim
import java.security.MessageDigest

/** Come si prepara la miniatura di una foto. L'ordine delle trasformazioni conta: prima il ritaglio, poi la nitidezza. */
enum class ThumbnailStyle(val transformations: List<Transformation>) {
    COMMEMORATIVE(listOf(ThumbnailSharpen)),
    REGULAR(listOf(RegularIssueImageTrim, ThumbnailSharpen)),

    /** Le monete grandi della Home: la foto com'è, senza nitidezza; per le Regular solo il ritaglio del margine. */
    HOME(emptyList()),
    HOME_REGULAR(listOf(RegularIssueImageTrim)),
}

/**
 * Una miniatura pronta: la foto [url] preparata come dice [style], a [sizePx] pixel di lato. È il dato delle richieste
 * Coil delle miniature: lo risolve [CoinThumbnailFetcher], che prima guarda sul telefono ([ThumbnailStore]).
 */
data class CoinThumbnail(val url: String, val sizePx: Int, val style: ThumbnailStyle) {
    /** Quelle dello stile; le foto CFN hanno un ritaglio tutto loro ([PaperPhotoFrame]), al posto di quello delle Regular. */
    val transformations: List<Transformation>
        get() = if (isCfnPhoto(url)) listOf(PaperPhotoFrame(sizePx)) + (style.transformations - RegularIssueImageTrim) else style.transformations

    /**
     * Identità della miniatura, in memoria e su disco. Contiene le trasformazioni (con l'intensità della nitidezza):
     * se cambiano loro, o l'URL della foto, la miniatura vecchia non si trova più e si rifà.
     */
    val key: String get() = "$url|$sizePx|${transformations.joinToString("|") { it.cacheKey }}"

    val fileName: String
        get() = webpName(key)
}

/** Nome del file di una foto salvata, dalla sua identità. */
internal fun webpName(key: String): String =
    MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).take(16).joinToString("") { "%02x".format(it) } + ".webp"
