package com.michele.eurocoins.data

/**
 * "Zecca non indicata" nella collezione: la voce di sempre (ce l'ho, di che zecca non lo dico), e anche quella
 * che crea il tocco semplice del Quick add. Sta in [CollectionItem.mint] e [RegularCollectionItem.mint] come
 * stringa vuota; le lettere vere ("A", "D", "F", "G", "J" per la Germania) sono quelle di [mintLettersFor].
 * Parallela a [NO_YEAR]: "il dato c'è ma non lo so dire", mai "nessuna zecca".
 */
const val NO_MINT = ""

/**
 * Una finitura di una moneta in una zecca: la chiave delle voci di UNA commemorativa (oggi, senza zecca, solo
 * la qualità). Ogni zecca è una moneta diversa, con prezzo e data propri.
 */
data class MintFinish(val mint: String = NO_MINT, val quality: CoinQuality)

/**
 * L'ordine delle righe nella card Collection dei due dettagli, lo stesso del pannello: prima la finitura, poi (nelle Regular)
 * l'anno, e in fondo la zecca, con la voce senza zecca ([NO_MINT], stringa vuota) davanti alle lettere.
 */
fun List<CollectionItem>.inCardOrder(): List<CollectionItem> = sortedWith(compareBy({ it.quality.ordinal }, { it.mint }))

/** Come [inCardOrder] per le voci di una riga Regular. */
fun List<RegularCollectionItem>.inRegularCardOrder(): List<RegularCollectionItem> =
    sortedWith(compareBy({ it.quality.ordinal }, { it.anno }, { it.variety }, { it.mint }))
