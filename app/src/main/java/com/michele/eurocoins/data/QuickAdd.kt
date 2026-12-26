package com.michele.eurocoins.data

/**
 * "Anno non indicato" delle Regular Issues: la voce creata dal tocco semplice (Quick add) su una riga,
 * dove l'utente ha detto solo "ce l'ho" senza dire di che anno. Sta in [RegularCollectionItem.anno] come
 * `0` (nessuna annata vera lo è). A differenza delle annate, che appartengono alla serie di ORIGINE del
 * taglio e a una sua finestra di tempo, una voce senza anno appartiene alla riga GUARDATA: la chiave
 * della serie è quella guardata ([SeriesDenomination.viewed]), perché un taglio rimasto invariato è la
 * stessa moneta in più serie e senza anno non c'è modo di dire in quale finestra cada.
 */
const val NO_YEAR = 0

/** Cosa fa un tocco sulla casella con Quick add acceso. */
enum class QuickTap {
    /** Niente in collezione: si aggiunge la voce più semplice. */
    ADD,

    /** Solo la voce semplice: si toglie, senza perdere nulla. */
    REMOVE,

    /**
     * Ci sono dettagli (BU, Proof, prezzo, data, anno): si chiede conferma prima di toglierli, con il dialog "Remove"
     * dei pannelli. Il tocco NON apre il pannello: la casella vuol dire sempre "ce l'ho / non ce l'ho", e un gesto
     * che a volte alterna e a volte apre un pannello (secondo uno stato che non si vede) era incoerente.
     */
    CONFIRM_REMOVE,
}

/**
 * Finitura di una voce "semplice", che si toglie senza conferma: [CoinQuality.NO_FINISH] (il tocco della Simple
 * mode dal 2026-12-19) o Standard, quello che il tocco salvava prima: quelle voci restano Standard (non si
 * distinguono da una Standard scelta nel pannello) e toglierle non perde niente di scritto a mano.
 */
private fun CoinQuality.isSimpleFinish(): Boolean = this == CoinQuality.NO_FINISH || this == CoinQuality.STANDARD

/** Una voce commemorativa senza niente di scritto a mano: finitura semplice, una copia, senza zecca, prezzo né data. */
fun CollectionItem.isSimple(): Boolean =
    quality.isSimpleFinish() && mint == NO_MINT && priceCents == null && purchasedOn == null && copies == 1 && coinNote.isEmpty()

/** Come [CollectionItem.isSimple] per le Regular: in più senza anno né varietà. */
fun RegularCollectionItem.isSimple(): Boolean =
    anno == NO_YEAR && variety.isEmpty() && quality.isSimpleFinish() && mint == NO_MINT &&
        priceCents == null && purchasedOn == null && copies == 1 && coinNote.isEmpty()

/**
 * La moneta è stata segnata SOLO con il tocco della Simple mode ("No finish", e per le Regular senza anno): la card
 * COLLECTION del dettaglio dice soltanto "In your collection", senza "No finish · No year". Una voce Standard (anche
 * di un vecchio tocco) è un dettaglio e si mostra.
 */
fun List<CollectionItem>.isOnlyNoFinish(): Boolean = isNotEmpty() && all { it.quality == CoinQuality.NO_FINISH && it.isSimple() }

/** Come [isOnlyNoFinish] per le voci di una riga Regular. */
fun List<RegularCollectionItem>.isOnlyNoFinishRegular(): Boolean =
    isNotEmpty() && all { it.quality == CoinQuality.NO_FINISH && it.isSimple() }

/**
 * Tocco su una commemorativa: nulla → si aggiunge "No finish" ([CoinQuality.NO_FINISH]); solo voci semplici
 * ([CollectionItem.isSimple]) → si toglie; altrimenti si chiede conferma, perché togliere cancellerebbe ciò che
 * l'utente ha scritto (una zecca registrata è un dettaglio come il prezzo, e così più copie o una nota, [hasNote]).
 */
fun quickTapFor(items: List<CollectionItem>, hasNote: Boolean = false): QuickTap = when {
    items.isEmpty() -> QuickTap.ADD
    !hasNote && items.all { it.isSimple() } -> QuickTap.REMOVE
    else -> QuickTap.CONFIRM_REMOVE
}

/**
 * Come [quickTapFor] per una riga Regular: [items] sono quelle della riga ([rowItems]). La voce semplice è senza
 * finitura (o Standard) e senza anno, zecca, prezzo né data; un anno vero, la varietà EFS, una zecca, BU o Proof,
 * un prezzo o una data, più copie o una nota ([hasNote]: su una qualunque delle annate della riga) sono dettagli.
 */
fun quickTapForRegular(items: List<RegularCollectionItem>, hasNote: Boolean = false): QuickTap = when {
    items.isEmpty() -> QuickTap.ADD
    !hasNote && items.all { it.isSimple() } -> QuickTap.REMOVE
    else -> QuickTap.CONFIRM_REMOVE
}

/**
 * Le voci in collezione di UNA riga (un taglio in una serie guardata): le annate della serie di origine
 * dentro la finestra della riga, più le voci senza anno della serie guardata. [byKey] è la collezione
 * raggruppata per (serie, taglio).
 */
fun SeriesDenomination.rowItemsFrom(byKey: Map<Pair<String, String>, List<RegularCollectionItem>>): List<RegularCollectionItem> =
    byKey[series.stableKey to image.taglio].orEmpty().filter { it.anno != NO_YEAR && contains(it.anno) } +
        byKey[viewed.stableKey to image.taglio].orEmpty().filter { it.anno == NO_YEAR }

/** Come [rowItemsFrom], partendo dall'elenco intero della collezione. */
fun SeriesDenomination.rowItems(collection: List<RegularCollectionItem>): List<RegularCollectionItem> {
    val taglio = image.taglio
    return collection.filter {
        it.taglio == taglio &&
            if (it.anno == NO_YEAR) it.seriesKey == viewed.stableKey else it.seriesKey == series.stableKey && contains(it.anno)
    }
}

/** Annate vere distinte tra [items] (la voce senza anno non è un anno: "Owned", non "0 years owned"). */
fun ownedYearsOf(items: List<RegularCollectionItem>): Int = items.filter { it.anno != NO_YEAR }.map { it.anno }.distinct().size

/**
 * Le card del pannello di collezione per una zecca (e per le Regular un'annata): le tre finiture vere e, davanti,
 * "No finish" solo se la moneta l'ha già salvata (mockup approvato: non è una scelta da offrire a chi registra nel
 * pannello, è la voce del tocco della Simple mode che si ritrova qui).
 */
fun panelFinishes(hasNoFinish: Boolean): List<CoinQuality> =
    if (hasNoFinish) listOf(CoinQuality.NO_FINISH) + CoinQuality.FINISHES else CoinQuality.FINISHES

/**
 * Le spunte da togliere quando si spunta [quality]: "No finish" e le finiture vere si escludono, perché non ha senso
 * dire insieme "ce l'ho in BU" e "ce l'ho, finitura non indicata". Spuntare una finitura vera sostituisce "No finish".
 */
fun finishesExcludedBy(quality: CoinQuality): List<CoinQuality> =
    if (quality == CoinQuality.NO_FINISH) CoinQuality.FINISHES else listOf(CoinQuality.NO_FINISH)
