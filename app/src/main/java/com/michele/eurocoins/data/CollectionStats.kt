package com.michele.eurocoins.data

import java.time.LocalDate

/**
 * Il completamento di una serie Regular: [key] è `RegularIssueSeries.stableKey` (paese e ordine cronologico, stabile ai reseed),
 * [number] la posizione 1-based nel paese (come i chip della schermata), [label] già nel nome mostrato ("Spain, Series 3").
 */
data class SeriesStat(val key: String, val paese: String, val number: Int, val label: String, val progress: Progress)

/** Il completamento di un paese in un catalogo ([name] già nel nome mostrato in UI). */
data class CountryStat(val paese: String, val name: String, val progress: Progress)

/**
 * Il completamento di un anno delle commemorative. [joint] = la riga delle sole emissioni comuni di quell'anno (2007, 2009,
 * 2012, 2015, 2022), separata da quella delle monete dei singoli paesi come nella griglia Years della navigazione: così
 * il numero di una riga coincide con la lista che si apre toccandola.
 */
data class YearStat(val anno: Int, val progress: Progress, val joint: Boolean = false)

/** Il completamento di un taglio delle Regular Issues in tutti i paesi e le serie (una riga per serie: 41 per taglio). */
data class ValueStat(val taglio: String, val progress: Progress)

/** Quante monete commemorative hanno almeno una voce in ciascuna finitura (una moneta può averne più d'una). */
data class FinishCounts(val standard: Int, val bu: Int, val proof: Int)

/**
 * I traguardi: ciascuno è "completi / totali". [countries] e [years] contano le commemorative, [regularSeries] le serie
 * divisionali con tutti i loro tagli (8 per serie), [jointIssues] le cinque emissioni comuni con la moneta di ogni paese.
 */
data class Milestones(
    val countries: Progress,
    val years: Progress,
    val regularSeries: Progress,
    val jointIssues: Progress,
    /** Per ogni traguardo il candidato più vicino da completare (`null` = non c'è: già tutti completi o niente da contare). */
    val nextCountry: MilestoneNext? = null,
    val nextYear: MilestoneNext? = null,
    val nextSeries: MilestoneNext? = null,
    val nextJoint: MilestoneNext? = null,
)

/**
 * Il traguardo più vicino di un tipo ("Italy · 3 to go"): [label] già nel nome mostrato, [remaining] quante monete (o righe)
 * mancano, [target] dove porta il tocco.
 */
data class MilestoneNext(val label: String, val remaining: Int, val target: MilestoneTarget)

/** Dove porta il tocco su un traguardo più vicino: la lista già su "Missing", o la schermata del paese per le serie Regular. */
sealed interface MilestoneTarget {
    data class CommemorativeCountry(val paese: String) : MilestoneTarget
    data class Year(val anno: Int, val joint: Boolean) : MilestoneTarget
    /** [seriesNumber] = posizione 1-based della serie nel paese, come nei chip della schermata del paese. */
    data class RegularCountry(val paese: String, val seriesNumber: Int) : MilestoneTarget
}

/**
 * Quanto speso, solo da ciò che l'utente ha scritto (prezzo e data sono facoltativi). [itemsWithPrice] su [totalItems] è
 * la copertura che la schermata mostra accanto ai numeri: senza, un totale parziale si leggerebbe come completo.
 * [byYear] è la spesa per anno di acquisto delle sole voci che hanno SIA il prezzo SIA la data ([itemsInYears]).
 */
data class SpendingStats(
    val totalCents: Long,
    val itemsWithPrice: Int,
    val totalItems: Int,
    val byYear: List<Pair<Int, Long>>,
    val itemsInYears: Int,
    /** Tutte le voci con un prezzo, dalla più cara: il podio ne mostra tre, il pannello "See all" tutte. */
    val ranking: List<SpentItem> = emptyList(),
    /** Le monete con un prezzo contando le copie: il prezzo vale per una moneta, quindi la media si fa su queste. */
    val coinsWithPrice: Int = itemsWithPrice,
) {
    val averageCents: Long get() = if (coinsWithPrice == 0) 0 else totalCents / coinsWithPrice
}

/**
 * Una voce di collezione con un prezzo, già in forma da mostrare. Si classificano le VOCI (finitura, annata, zecca) e non
 * le monete: la stessa moneta in BU a 35 € e Standard a 5 € sono due righe, con la finitura che le distingue.
 * [what] è l'anno per le commemorative, "2 euro · 2005" per i tagli Regular; [finish] "BU", "Standard · D" (zecca)
 * o "Standard · EFS" (varietà). [imageUrl] è la foto del lato nazionale: null per le monete senza foto o fuori
 * catalogo (microstato nascosto dalle Impostazioni: la spesa le conta lo stesso, la foto non c'è).
 */
data class SpentItem(
    val country: String,
    val what: String,
    val finish: String,
    val imageUrl: String?,
    val isRegular: Boolean,
    val priceCents: Int,
    val purchasedOn: Long?,
    /** Dove aprire il dettaglio; `null` se la moneta non è nel catalogo mostrato (microstato nascosto). */
    val target: SpentTarget? = null,
)

/** La schermata di dettaglio di una [SpentItem]: una moneta commemorativa, o il taglio di una serie Regular guardata. */
sealed interface SpentTarget {
    data class Commemorative(val coinId: Long) : SpentTarget

    /** [ordine] = `ordineCronologico` della serie GUARDATA (come nella rotta del dettaglio), non per forza quella di origine. */
    data class Denomination(val paese: String, val ordine: Int, val taglio: String) : SpentTarget
}

/** Tutti i numeri della scheda Statistics di Insights, calcolati in un colpo solo da catalogo e collezione. */
data class CollectionStats(
    val commemorative: Progress,
    val regular: Progress,
    val commemorativeCountries: List<CountryStat>,
    val regularCountries: List<CountryStat>,
    val years: List<YearStat>,
    /** Gli anni come righe della card Progress: una per anno, più una per le emissioni comuni dove ci sono. */
    val yearRows: List<YearStat>,
    /** I tagli Regular come righe della card Progress. */
    val values: List<ValueStat>,
    val milestones: Milestones,
    val finishes: FinishCounts,
    val spending: SpendingStats?,
    /** Le voci con più copie: una pagina a sé, aperta dalla card "Duplicates". I totali qui sopra contano le monete diverse. */
    val duplicates: Duplicates = Duplicates(emptyList(), emptyList()),
    /** Una riga per serie Regular (un taglio vale se ha qualcosa), per gli obiettivi personali: vedi [goalRows]. */
    val seriesStats: List<SeriesStat> = emptyList(),
    /** Le medaglie, derivate da tutto il resto (vedi [badgesOf]); vuote finché non sono calcolate. */
    val badges: List<Badge> = emptyList(),
) {
    /** Le due barre insieme: 93 / 613 e 195 / 328 fanno 288 / 941. */
    val total: Progress get() = Progress(commemorative.owned + regular.owned, commemorative.total + regular.total)
}

/**
 * Calcola [CollectionStats]. Una moneta commemorativa vale se ha almeno una finitura; una riga Regular (un taglio di
 * una serie) se ha almeno un'annata dentro la finestra della serie: gli stessi criteri della Home e delle barre dei paesi,
 * quindi i totali coincidono con quelli già visibili (93 / 613 e 195 / 328). Il catalogo arriva già senza i
 * microstati nascosti dalle Impostazioni; la spesa invece conta TUTTE le voci, perché i soldi spesi sono spesi anche per
 * una moneta che si è scelto di non vedere.
 */
fun collectionStats(
    coins: List<Coin>,
    items: List<CollectionItem>,
    series: List<RegularIssueSeries>,
    regularItems: List<RegularCollectionItem>,
): CollectionStats {
    val owned = items.map { it.coinKey }.toSet()
    val visibleKeys = coins.map { it.stableKey }.toSet()

    val countries = coins.groupBy { it.paese }.map { (paese, list) ->
        CountryStat(paese, list.first().displayCountry(), list.progress(owned))
    }
    val years = coins.groupBy { it.anno }.toSortedMap().map { (anno, list) -> YearStat(anno, list.progress(owned)) }
    val yearRows = coins.groupBy { it.anno to it.emissioneComune }.map { (key, list) ->
        YearStat(key.first, list.progress(owned), joint = key.second)
    }
    val denominationRows = denominationRows(series, regularItems)
    val values = REGULAR_DENOMINATIONS.map { taglio -> ValueStat(taglio, denominationRows[taglio].orEmpty().denominationProgress()) }
    val joint = coins.filter { it.emissioneComune }.groupBy { it.anno }.values.map { it.progress(owned) }

    val regularCountries = series.groupBy { it.paese }.map { (paese, list) ->
        CountryStat(paese, list.first().displayCountry(), list.regularProgress(regularItems))
    }
    val byRow = regularItems.groupBy { it.seriesKey to it.taglio }
    // Per ogni serie le righe (tagli) ancora senza nulla: serve sia a contare le serie complete sia a trovare la più vicina.
    val seriesMissing: List<SeriesGap> = series.groupBy { it.paese }.values.flatMap { country ->
        val ordered = country.sortedBy { it.ordineCronologico }
        ordered.mapIndexedNotNull { index, s ->
            val rows = denominationsOf(ordered, s)
            if (rows.isEmpty()) null else SeriesGap(s, index + 1, rows.count { it.rowItemsFrom(byRow).isEmpty() }, rows.size)
        }
    }
    val seriesComplete = seriesMissing.map { it.missing == 0 }
    val seriesPerCountry = series.groupBy { it.paese }.mapValues { it.value.size }
    // Un paese con una sola serie si nomina senza "Series 1".
    fun seriesLabel(s: RegularIssueSeries, number: Int) =
        if ((seriesPerCountry[s.paese] ?: 1) > 1) "${s.displayCountry()}, ${seriesTitle(number)}" else s.displayCountry()
    val closestSeries = seriesMissing.filter { it.missing > 0 }.minWithOrNull(
        compareBy({ it.missing }, { it.series.displayCountry() }, { it.number }),
    )
    val nextSeries = closestSeries?.let { MilestoneNext(seriesLabel(it.series, it.number), it.missing, MilestoneTarget.RegularCountry(it.series.paese, it.number)) }
    val nextCountry = countries.filter { it.progress.owned < it.progress.total }
        .minWithOrNull(compareBy({ it.progress.total - it.progress.owned }, { it.name }))
        ?.let { MilestoneNext(it.name, it.progress.total - it.progress.owned, MilestoneTarget.CommemorativeCountry(it.paese)) }
    // L'anno si conta con tutte le sue monete (anche quelle dell'emissione comune), ma il tocco apre la lista che ha ancora
    // monete mancanti: quella dei singoli paesi, o quella dell'emissione comune se è l'unica rimasta.
    val nextYear = years.filter { it.progress.owned < it.progress.total }
        .minWithOrNull(compareBy({ it.progress.total - it.progress.owned }, { -it.anno }))
        ?.let { y ->
            val single = yearRows.firstOrNull { it.anno == y.anno && !it.joint }
            val jointOnly = single == null || single.progress.owned == single.progress.total
            MilestoneNext(y.anno.toString(), y.progress.total - y.progress.owned, MilestoneTarget.Year(y.anno, joint = jointOnly))
        }
    val nextJoint = yearRows.filter { it.joint && it.progress.owned < it.progress.total }
        .minWithOrNull(compareBy({ it.progress.total - it.progress.owned }, { -it.anno }))
        ?.let { MilestoneNext(it.anno.toString(), it.progress.total - it.progress.owned, MilestoneTarget.Year(it.anno, joint = true)) }

    val finishItems = items.filter { it.coinKey in visibleKeys }
    fun finish(quality: CoinQuality) = finishItems.filter { it.quality == quality }.map { it.coinKey }.toSet().size

    val base = CollectionStats(
        commemorative = coins.progress(owned),
        regular = series.regularProgress(regularItems),
        commemorativeCountries = countries,
        regularCountries = regularCountries,
        years = years,
        yearRows = yearRows,
        values = values,
        milestones = Milestones(
            countries = completeOf(countries.map { it.progress }),
            years = completeOf(years.map { it.progress }),
            regularSeries = Progress(seriesComplete.count { it }, seriesComplete.size),
            jointIssues = completeOf(joint),
            nextCountry = nextCountry,
            nextYear = nextYear,
            nextSeries = nextSeries,
            nextJoint = nextJoint,
        ),
        finishes = FinishCounts(finish(CoinQuality.STANDARD), finish(CoinQuality.BU), finish(CoinQuality.PROOF)),
        spending = spendingOf(items, regularItems, coins, series),
        duplicates = duplicatesOf(coins, items, series, regularItems),
        seriesStats = seriesMissing.map {
            SeriesStat(it.series.stableKey, it.series.paese, it.number, seriesLabel(it.series, it.number), Progress(it.rows - it.missing, it.rows))
        },
    )
    val seriesInfo = BadgeSeriesInfo(
        completed = seriesMissing.filter { it.missing == 0 }.map { seriesLabel(it.series, it.number) },
        closest = closestSeries?.let { Progress(it.rows - it.missing, it.rows) },
    )
    return base.copy(badges = badgesOf(base, coins, items, regularItems, series, seriesInfo))
}

/** Una serie con quante delle sue righe (tagli) sono ancora vuote e quante ne ha in tutto. */
private class SeriesGap(val series: RegularIssueSeries, val number: Int, val missing: Int, val rows: Int)

/** Quanti gruppi sono completi su quanti sono (un gruppo vuoto non conta come completo). */
private fun completeOf(groups: List<Progress>): Progress =
    Progress(owned = groups.count { it.total > 0 && it.owned == it.total }, total = groups.size)

/** `null` se nessuna voce ha un prezzo: la card della spesa non deve comparire senza dati. */
internal fun spendingOf(
    items: List<CollectionItem>,
    regularItems: List<RegularCollectionItem>,
    coins: List<Coin> = emptyList(),
    series: List<RegularIssueSeries> = emptyList(),
): SpendingStats? {
    // Un prezzo a 0 vale "non indicato", come altrove nell'app. Il prezzo è di UNA moneta: la spesa è prezzo per copie.
    val entries = items.map { SpentEntry(it.priceCents, it.copies, it.purchasedOn) } +
        regularItems.map { SpentEntry(it.priceCents, it.copies, it.purchasedOn) }
    val priced = entries.filter { it.totalCents > 0 }
    if (priced.isEmpty()) return null
    val dated = priced.filter { it.day != null }
    val byYear = dated
        .groupBy { LocalDate.ofEpochDay(it.day!!).year }
        .map { (year, list) -> year to list.sumOf { it.totalCents } }
        .sortedBy { it.first }
    return SpendingStats(
        totalCents = priced.sumOf { it.totalCents },
        itemsWithPrice = priced.size,
        totalItems = entries.size,
        byYear = byYear,
        itemsInYears = dated.size,
        ranking = spentRanking(items, regularItems, coins, series),
        coinsWithPrice = priced.sumOf { it.copies },
    )
}

/** Prezzo di una moneta, copie e giorno di acquisto di una voce. */
private class SpentEntry(price: Int?, val copies: Int, val day: Long?) {
    val totalCents: Long = (price ?: 0).coerceAtLeast(0).toLong() * copies
}

/**
 * La riga in cui si vede una voce Regular. La voce è salvata con la serie di ORIGINE del taglio, ma un taglio rimasto
 * invariato compare in più serie (il 5 cent francese in tre) e ogni annata cade nella finestra di UNA sola: si apre la
 * serie guardata che la contiene, altrimenti il dettaglio non la mostrerebbe nella card COLLECTION. Una voce senza anno
 * appartiene già alla serie guardata (è salvata con la sua chiave).
 */
internal fun viewedDenomination(
    allSeries: List<RegularIssueSeries>,
    owner: RegularIssueSeries,
    item: RegularCollectionItem,
): SpentTarget.Denomination {
    val country = allSeries.filter { it.paese == owner.paese }
    val viewed = if (item.anno == NO_YEAR) {
        owner
    } else {
        country.firstOrNull { selected ->
            denominationsOf(country, selected).any {
                it.series.stableKey == owner.stableKey && it.image.taglio == item.taglio && it.contains(item.anno)
            }
        } ?: owner
    }
    return SpentTarget.Denomination(owner.paese, viewed.ordineCronologico, item.taglio)
}

internal fun mintSuffix(mint: String) = if (mint == NO_MINT) "" else " · $mint"

/** Le voci con prezzo, dalla più cara; a pari prezzo la più recente (data di acquisto) e poi il nome, per un ordine stabile. */
private fun spentRanking(
    items: List<CollectionItem>,
    regularItems: List<RegularCollectionItem>,
    coins: List<Coin>,
    series: List<RegularIssueSeries>,
): List<SpentItem> {
    val coinByKey = coins.associateBy { it.stableKey }
    val seriesByKey = series.associateBy { it.stableKey }
    val commemorative = items.filter { (it.priceCents ?: 0) > 0 }.map { item ->
        val coin = coinByKey[item.coinKey]
        SpentItem(
            country = coin?.displayCountry() ?: item.paese,
            what = (coin?.anno ?: item.anno).toString(),
            finish = item.quality.label + mintSuffix(item.mint),
            imageUrl = coin?.takeIf { !it.immaginePlaceholder }?.urlImmagineFonte,
            isRegular = false,
            priceCents = item.priceCents!!,
            purchasedOn = item.purchasedOn,
            target = coin?.let { SpentTarget.Commemorative(it.id) },
        )
    }
    val regular = regularItems.filter { (it.priceCents ?: 0) > 0 }.map { item ->
        val owner = seriesByKey[item.seriesKey]
        val year = if (item.anno == NO_YEAR) "" else " · ${item.anno}"
        SpentItem(
            country = owner?.displayCountry() ?: item.paese,
            what = item.taglio + year,
            finish = item.quality.label + (if (item.variety.isEmpty()) "" else " · ${item.variety}") + mintSuffix(item.mint),
            imageUrl = owner?.immagini?.firstOrNull { it.taglio == item.taglio }?.urlImmagineFonte,
            isRegular = true,
            priceCents = item.priceCents!!,
            purchasedOn = item.purchasedOn,
            target = owner?.let { viewedDenomination(series, it, item) },
        )
    }
    return (commemorative + regular).sortedWith(
        compareByDescending<SpentItem> { it.priceCents }.thenByDescending { it.purchasedOn ?: Long.MIN_VALUE }.thenBy { it.country },
    )
}
