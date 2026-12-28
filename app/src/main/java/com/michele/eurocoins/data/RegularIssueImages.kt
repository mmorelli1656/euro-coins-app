package com.michele.eurocoins.data

/**
 * Le foto vere della serie 2026 del Lussemburgo (Granduca Guglielmo). La banca centrale (BCL) le ha pubblicate in UNA foto sola,
 * con le otto monete in fila: ogni taglio ha lo stesso file e il suo riquadro, scritto nell'indirizzo con la sintassi standard
 * `#xywh=x,y,larghezza,altezza` (Media Fragments del W3C), in pixel del file. Così ogni moneta ha un indirizzo suo, e copie
 * salvate, miniature e pulizia funzionano come per tutte le altre; il file si scarica una volta sola (`photos/PhotoStrip.kt`).
 *
 * Prima c'erano tre disegni digitali del 2025, che la pipeline (e quindi l'asset) ha ancora: uno per 1, 2 e 5 cent, uno per 10,
 * 20 e 50, e uno con le DUE monete da 1 e 2 euro affiancate, che non si poteva usare. Si sostituiscono in lettura e solo loro:
 * quando la BCE pubblicherà le sue foto (oggi mostra ancora Enrico) l'indirizzo nell'asset sarà un altro e vincerà quello.
 */
private const val OLD_LUXEMBOURG_DRAWINGS = "https://www.bcl.lu/fr/media_actualites/communiques/2025/09/nouvelles-faces/"

private const val LUXEMBOURG_PAGES = "https://www.bcl.lu/fr/Billets-et-pieces/billets_pieces/car_pieces/"

/** 6,2 MB, controllata il 2026-12-28: la BCL non ha le monete in file singoli né in uno più leggero. */
const val LUXEMBOURG_2026_PHOTO = LUXEMBOURG_PAGES + "Pieces-BCL-range_e-WebFile-01.jpg"

/** Larghezza e altezza del file: se la BCL lo cambia tenendo l'indirizzo, i riquadri non valgono più. */
val LUXEMBOURG_2026_PHOTO_SIZE = 9430 to 2831

/** Il riquadro di ogni moneta nella foto, misurato sul file originale. */
val LUXEMBOURG_2026_COINS: Map<String, String> = mapOf(
    "2 euro" to "518,813,1192,1193",
    "1 euro" to "1856,873,1083,1086",
    "50 cent" to "3064,886,1052,1054",
    "20 cent" to "4239,915,994,994",
    "10 cent" to "5356,950,923,926",
    "5 cent" to "6391,983,854,856",
    "2 cent" to "7362,1018,784,787",
    "1 cent" to "8253,1071,679,682",
).mapValues { (_, box) -> "$LUXEMBOURG_2026_PHOTO#xywh=$box" }

/** L'immagine com'è o, al posto di uno dei disegni del 2025, la foto vera di quel taglio. Il resto non cambia. */
fun RegularIssueImage.withUsableImage(): RegularIssueImage =
    if (urlImmagineFonte?.startsWith(OLD_LUXEMBOURG_DRAWINGS) == true) copy(urlImmagineFonte = LUXEMBOURG_2026_COINS[taglio]) else this

/** La serie con [withUsableImage] su ogni immagine; la stessa istanza se non cambia niente. */
fun RegularIssueSeries.withUsableImages(): RegularIssueSeries {
    val cleaned = immagini.map { it.withUsableImage() }
    return if (cleaned == immagini) this else copy(immagini = cleaned)
}

/** L'indirizzo da aprire dai crediti: la foto o, dove sarebbe un file da 6 MB con otto monete, la pagina che la mostra. */
fun RegularIssueImage.creditUrl(): String? =
    if (urlImmagineFonte?.startsWith(LUXEMBOURG_2026_PHOTO) == true) LUXEMBOURG_PAGES + "Les-pieces-en-euros-depuis-2026/index.html" else urlImmagineFonte
