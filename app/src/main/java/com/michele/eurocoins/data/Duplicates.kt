package com.michele.eurocoins.data

/**
 * Una voce di collezione con più di una copia, già in forma da mostrare nella pagina "Duplicates" (Pro). Una riga per VOCE
 * (finitura, zecca, anno, varietà) e non per moneta, così "×N" dice esattamente di che cosa si hanno più copie.
 */
data class DuplicateItem(
    /** Il catalogo paese e anno, "Germany · 2023"; solo il paese per una Regular senza anno. */
    val where: String,
    /** Il titolo della commemorativa, o il taglio. */
    val title: String,
    /** "Standard", "BU · D" (zecca), "Standard · EFS" (varietà). */
    val finish: String,
    val imageUrl: String?,
    val copies: Int,
    /** Quanto sono costate in tutto; `null` se nessuna ha un prezzo. */
    val totalCents: Long?,
    /** Il dettaglio da aprire; `null` se la moneta non è nel catalogo mostrato (microstato nascosto). */
    val target: SpentTarget?,
)

/** I doppioni dei due cataloghi. [spare] = le copie OLTRE la prima, cioè quante monete si potrebbero dare via. */
data class Duplicates(val commemorative: List<DuplicateItem>, val regular: List<DuplicateItem>) {
    val spare: Int get() = (commemorative + regular).sumOf { it.copies - 1 }
    val isEmpty: Boolean get() = commemorative.isEmpty() && regular.isEmpty()
}

/** Commemorative nell'ordine del catalogo; Regular per paese, taglio dal più grande e anno. */
fun duplicatesOf(
    coins: List<Coin>,
    items: List<CollectionItem>,
    series: List<RegularIssueSeries>,
    regularItems: List<RegularCollectionItem>,
): Duplicates {
    val order = coins.withIndex().associate { (i, coin) -> coin.stableKey to (i to coin) }
    val commemorative = items.filter { it.copies > 1 }
        .sortedWith(
            compareBy<CollectionItem> { order[it.coinKey]?.first ?: Int.MAX_VALUE }
                .thenBy { it.coinKey }.thenBy { it.mint }.thenBy { it.quality.ordinal },
        )
        .map { item ->
            val coin = order[item.coinKey]?.second
            DuplicateItem(
                where = "${coin?.displayCountry() ?: item.paese} · ${coin?.anno ?: item.anno}",
                title = coin?.displayTema() ?: item.tema,
                finish = item.quality.label + mintSuffix(item.mint),
                imageUrl = coin?.takeIf { !it.immaginePlaceholder }?.urlImmagineFonte,
                copies = item.copies,
                totalCents = item.coins().totalCents(),
                target = coin?.let { SpentTarget.Commemorative(it.id) },
            )
        }
    val seriesByKey = series.associateBy { it.stableKey }
    val regular = regularItems.filter { it.copies > 1 }
        .sortedWith(
            compareBy<RegularCollectionItem> { seriesByKey[it.seriesKey]?.displayCountry() ?: it.paese }
                .thenByDescending { REGULAR_DENOMINATIONS.indexOf(it.taglio) }
                .thenBy { it.anno }.thenBy { it.variety }.thenBy { it.mint }.thenBy { it.quality.ordinal },
        )
        .map { item ->
            val owner = seriesByKey[item.seriesKey]
            DuplicateItem(
                where = (owner?.displayCountry() ?: item.paese) + if (item.anno == NO_YEAR) "" else " · ${item.anno}",
                title = item.taglio,
                finish = item.quality.label + (if (item.variety.isEmpty()) "" else " · ${item.variety}") + mintSuffix(item.mint),
                imageUrl = owner?.immagini?.firstOrNull { it.taglio == item.taglio }?.urlImmagineFonte,
                copies = item.copies,
                totalCents = item.coins().totalCents(),
                target = owner?.let { viewedDenomination(series, it, item) },
            )
        }
    return Duplicates(commemorative, regular)
}

/**
 * Il "×N" sull'angolo della foto nelle liste, 0 = niente da mostrare: somma SOLO le voci doppie. Un taglio con 2002 ×2, 2003
 * e 2004 dice ×2 e non ×4, che farebbe credere a quattro copie della stessa moneta.
 */
fun duplicateCount(copies: List<Int>): Int = copies.filter { it > 1 }.sum()

/**
 * Le copie di una finitura vera appena spuntata: se nella stessa zecca (e anno) era spuntato "No finish", ne prende il
 * numero, perché sono le stesse monete di cui ora si dice la finitura. Altrimenti resta [own].
 */
fun copiesWhenTicked(own: Int, noFinishTicked: Boolean, noFinishCopies: Int): Int = if (noFinishTicked) noFinishCopies else own
