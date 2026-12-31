package com.michele.eurocoins.data

import androidx.annotation.PluralsRes
import com.michele.eurocoins.R
import com.michele.eurocoins.text.formatEuro
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.text.str

/**
 * Le medaglie (2026-11-01, mockup approvato; gratis e con una pagina loro dal 2026-12-31): sedici per tutti e quattro solo
 * con il Pro. Si DERIVANO dalla collezione ogni volta, senza salvare niente: non vanno nel backup, non si perdono
 * ripristinando, non servono migrazioni. Il telefono ricorda solo quali ha già annunciato ([BadgeCenter]), con il nome di
 * qui: un nome pubblicato non si cambia.
 */
enum class BadgeId(
    /** Premia un gesto e non una soglia: si disegna a quadrato morbido. */
    val isFun: Boolean = false,
    /** Chiede finiture, prezzi, varietà, copie o note: in Simple mode non si può scrivere niente di tutto questo. */
    val needsDetails: Boolean = false,
    /** Si guadagna solo con funzioni del Pro (doppioni, note, zecche). */
    val isPro: Boolean = false,
) {
    // L'ordine della griglia, quattro per riga: monete commemorative, set commemorativi, Regular, finiture e soldi, Pro.
    FIRST_COIN, COINS_100, COINS_250, COINS_500,
    FAVORITE_COUNTRY, EUROPE_TOUR, JOINT_ISSUE, FIRST_DECADE,
    FIRST_SERIES, TEN_SERIES, LETTER_HUNTER(isFun = true, needsDetails = true), SMALL_CHANGE(isFun = true),
    FIRST_BU(needsDetails = true), FIRST_PROOF(needsDetails = true),
    TRIPLE_THREAT(isFun = true, needsDetails = true), BIG_SPENDER(isFun = true, needsDetails = true),
    TEN_SPARES(needsDetails = true, isPro = true), DIARY(needsDetails = true, isPro = true),
    SAME_MINT(needsDetails = true, isPro = true), FIVE_MINTS(needsDetails = true, isPro = true),
}

/** Dove porta il tasto di una medaglia non ancora conquistata: le stesse destinazioni di Milestones e di "Most expensive". */
sealed interface BadgeTarget {
    data class Milestone(val target: MilestoneTarget) : BadgeTarget
    data class Spent(val target: SpentTarget) : BadgeTarget

    /** La lista di tutte le commemorative, già su "Missing". */
    data object AllMissing : BadgeTarget

    /** Un taglio Regular in tutti i paesi, già su "Missing". */
    data class MissingDenomination(val taglio: String) : BadgeTarget
}

/**
 * Una medaglia. [progress] su [target] è quanto manca alla barra (per i soldi sono centesimi); [note] è la riga dinamica sotto
 * la descrizione ("You own 288 coins.", "Italy is the closest: 3 to go."); [go]/[goLabel] il tasto, `null` dove non c'è
 * niente da aprire (BU, Proof, i soldi spesi).
 */
data class Badge(
    val id: BadgeId,
    val earned: Boolean,
    val progress: Int,
    val target: Int,
    val note: String? = null,
    val go: BadgeTarget? = null,
    val goLabel: String? = null,
)

/** "4 su 16": senza Pro le quattro del Pro non si contano, né tra le ottenute né nel totale. */
fun List<Badge>.badgeProgress(isPro: Boolean): Progress = filter { isPro || !it.id.isPro }.let { Progress(it.count(Badge::earned), it.size) }

private const val BIG_SPENDER_CENTS = 10_000

/**
 * Le commemorative escono ogni anno: "tutte quelle di un paese" si allontanava da sola, e una medaglia già ottenuta si spegneva.
 * Paesi e anni hanno quindi traguardi che un'uscita nuova non sposta (2026-12-31).
 */
private const val FAVORITE_COUNTRY_GOAL = 10
private const val EUROPE_TOUR_GOAL = 15
private val FIRST_DECADE = 2004..2013

/** Lo stesso taglio, il più piccolo, da tanti paesi. */
private const val SMALL_CHANGE_GOAL = 10
private const val SMALL_CHANGE_TAGLIO = "1 cent"

/** Monete in più, note e monete della stessa zecca: le tre medaglie Pro con lo stesso passo. */
private const val PRO_GOAL = 10

/** Le serie Regular per le medaglie: i nomi di quelle complete e il progresso (righe con qualcosa su righe) della più vicina. */
internal class BadgeSeriesInfo(val completed: List<String>, val closest: Progress?)

private fun nameList(names: List<String>, shown: Int = 3): String {
    val head = names.take(shown).joinToString(", ")
    return if (names.size > shown) "$head +${names.size - shown}" else head
}

/**
 * Le medaglie nell'ordine di [BadgeId], SEMPRE tutte, anche quelle del Pro (chi le mostra decide come) e quelle
 * che dipendono da dati facoltativi (prezzi, lettere di zecca) restano visibili, con una nota che dice come arrivarci. Prima
 * comparivano solo dopo il primo uso (2026-11-01), ma il proprietario ne contava 15 invece di 16 e nasconderle toglieva anche
 * la scoperta della funzione.
 */
internal fun badgesOf(
    stats: CollectionStats,
    coins: List<Coin>,
    items: List<CollectionItem>,
    regularItems: List<RegularCollectionItem>,
    series: List<RegularIssueSeries>,
    seriesInfo: BadgeSeriesInfo,
    /** Le note delle commemorative per chiave della moneta, e quelle delle Regular. */
    notes: Map<String, String> = emptyMap(),
    regularNotes: List<RegularCollectionNote> = emptyList(),
): List<Badge> {
    val owned = stats.total.owned
    // Le soglie contano solo le commemorative (100, 250, 500 su 616): le Regular hanno il loro catalogo e non entrano in queste.
    val commemorativeOwned = stats.commemorative.owned
    val m = stats.milestones
    val out = mutableListOf<Badge>()

    fun count(id: BadgeId, have: Int, goal: Int, @PluralsRes ownNote: Int) {
        val earned = have >= goal
        out += Badge(
            id, earned, have.coerceAtMost(goal), goal,
            note = if (earned) plural(ownNote, have) else plural(R.plurals.badge_more_to_go, goal - have),
            go = if (earned) null else BadgeTarget.AllMissing,
            goLabel = if (earned) null else str(R.string.badge_browse_missing),
        )
    }
    count(BadgeId.FIRST_COIN, owned, 1, R.plurals.badge_own_coins)
    count(BadgeId.COINS_100, commemorativeOwned, 100, R.plurals.badge_own_commemorative)
    count(BadgeId.COINS_250, commemorativeOwned, 250, R.plurals.badge_own_commemorative)
    count(BadgeId.COINS_500, commemorativeOwned, 500, R.plurals.badge_own_commemorative)

    out += Badge(BadgeId.FIRST_BU, stats.finishes.bu >= 1, stats.finishes.bu.coerceAtMost(1), 1, note = finishNote(stats.finishes.bu, CoinQuality.BU.label))
    out += Badge(BadgeId.FIRST_PROOF, stats.finishes.proof >= 1, stats.finishes.proof.coerceAtMost(1), 1, note = finishNote(stats.finishes.proof, CoinQuality.PROOF.label))

    // "Completa il primo X": la barra segue il candidato più vicino (37 / 40), non un vuoto 0 / 1.
    fun firstOf(
        id: BadgeId,
        completed: List<String>,
        closest: Progress?,
        next: MilestoneNext?,
    ) {
        val earned = completed.isNotEmpty()
        out += Badge(
            id, earned,
            progress = if (earned) 1 else closest?.owned ?: 0,
            target = if (earned) 1 else closest?.total?.takeIf { it > 0 } ?: 1,
            note = if (earned) str(R.string.badge_completed, nameList(completed)) else next?.let { plural(R.plurals.badge_closest, it.remaining, it.remaining, it.label) },
            go = if (earned) null else next?.let { BadgeTarget.Milestone(it.target) },
            goLabel = if (earned) null else next?.let { str(R.string.badge_show_missing, it.label) },
        )
    }

    val completedJoint = stats.yearRows.filter { it.joint && it.progress.total > 0 && it.progress.owned == it.progress.total }.map { it.anno.toString() }
    val closestJoint = stats.yearRows.filter { it.joint && it.progress.owned < it.progress.total }
        .minWithOrNull(compareBy({ it.progress.total - it.progress.owned }, { -it.anno }))?.progress

    firstOf(BadgeId.JOINT_ISSUE, completedJoint, closestJoint, m.nextJoint)
    out += favoriteCountry(stats)
    out += europeTour(stats)
    out += firstDecade(stats)

    firstOf(BadgeId.FIRST_SERIES, seriesInfo.completed, seriesInfo.closest, m.nextSeries)

    run {
        val earned = seriesInfo.completed.size >= 10
        out += Badge(
            BadgeId.TEN_SERIES, earned, seriesInfo.completed.size.coerceAtMost(10), 10,
            note = if (earned) str(R.string.badge_series_completed, seriesInfo.completed.size) else str(R.string.badge_completed_of, seriesInfo.completed.size, 10),
            go = if (earned) null else m.nextSeries?.let { BadgeTarget.Milestone(it.target) },
            goLabel = if (earned) null else m.nextSeries?.let { str(R.string.badge_show_missing, it.label) },
        )
    }

    // Solo con il Pro. Doppioni, note e zecche contano tutta la collezione, anche i microstati nascosti: come la spesa.
    fun proCount(id: BadgeId, have: Int, note: String, go: BadgeTarget? = null, goLabel: String? = null) {
        val earned = have >= PRO_GOAL
        out += Badge(id, earned, have.coerceAtMost(PRO_GOAL), PRO_GOAL, note = note, go = go.takeIf { !earned }, goLabel = goLabel.takeIf { !earned })
    }
    val spare = stats.duplicates.spare
    proCount(BadgeId.TEN_SPARES, spare, note = if (spare < PRO_GOAL) plural(R.plurals.badge_more_to_go, PRO_GOAL - spare) else plural(R.plurals.spare_count, spare))
    val noted = notedCoins(items, regularItems, notes, regularNotes)
    proCount(BadgeId.DIARY, noted, note = if (noted < PRO_GOAL) plural(R.plurals.badge_more_to_go, PRO_GOAL - noted) else plural(R.plurals.badge_noted_coins, noted))
    val sameMint = coinsPerMint(items, regularItems).maxWithOrNull(compareBy<Map.Entry<String, Int>> { it.value }.thenByDescending { it.key })
    proCount(
        BadgeId.SAME_MINT, sameMint?.value ?: 0,
        note = if (sameMint == null) str(R.string.badge_mints_none) else plural(R.plurals.badge_same_mint_have, sameMint.value, sameMint.value, sameMint.key),
        go = BadgeTarget.Milestone(MilestoneTarget.CommemorativeCountry("Germania")),
        goLabel = str(R.string.badge_show_german),
    )
    out += fiveMints(coins, items, regularItems, series)

    // Just for fun.
    val spent = stats.spending?.totalCents ?: 0L
    val bigSpender = spent >= BIG_SPENDER_CENTS
    out += Badge(
        BadgeId.BIG_SPENDER, bigSpender, spent.coerceAtMost(BIG_SPENDER_CENTS.toLong()).toInt(), BIG_SPENDER_CENTS,
        note = when {
            bigSpender -> str(R.string.badge_spent, formatEuro(spent))
            stats.spending == null -> str(R.string.badge_add_prices)
            else -> str(R.string.badge_spent_so_far, formatEuro(spent), formatEuro(BIG_SPENDER_CENTS.toLong()))
        },
    )
    out += tripleThreat(coins, items)
    out += smallChange(regularItems)
    // La serie EFS intera: gli otto tagli della Grecia 2002 con la lettera nella stella (E, F, S), non una moneta sola.
    val efsCoins = greekEfsLetterGroups().sumOf { it.taglios.size }
    val efsHave = regularItems.filter { it.variety == VARIETY_EFS && it.paese == "Grecia" }.map { it.taglio }.toSet()
    val efsMissing = greekEfsLetterGroups().flatMap { it.taglios }.filter { it !in efsHave }
    val efsOwned = efsCoins - efsMissing.size
    val hunted = efsOwned >= efsCoins
    out += Badge(
        BadgeId.LETTER_HUNTER, hunted, efsOwned, efsCoins,
        note = if (hunted) str(R.string.badge_efs_all, efsCoins) else str(R.string.badge_efs_missing, efsMissing.joinToString(", ")),
        go = if (hunted) null else BadgeTarget.Milestone(MilestoneTarget.RegularCountry("Grecia", 1)),
        goLabel = if (hunted) null else str(R.string.badge_show_greek),
    )
    // L'ordine lo decide [BadgeId], non quello in cui si calcolano.
    return BadgeId.entries.mapNotNull { id -> out.firstOrNull { it.id == id } }
}

private fun finishNote(count: Int, label: String) =
    if (count >= 1) plural(R.plurals.badge_own_finish, count, count, label) else null

private fun missingFrom(country: CountryStat) =
    BadgeTarget.Milestone(MilestoneTarget.CommemorativeCountry(country.paese)) to str(R.string.badge_show_missing, country.name)

/**
 * Dieci commemorative dello stesso paese. Conta solo chi ne ha emesse almeno dieci: con le sette della Croazia la barra
 * resterebbe ferma a un passo dalla fine.
 */
private fun favoriteCountry(stats: CollectionStats): Badge {
    val best = stats.commemorativeCountries.filter { it.progress.total >= FAVORITE_COUNTRY_GOAL && it.progress.owned > 0 }
        .minWithOrNull(compareBy({ -it.progress.owned }, { it.name }))
    val have = best?.progress?.owned ?: 0
    val earned = have >= FAVORITE_COUNTRY_GOAL
    val (go, goLabel) = when {
        earned -> null to null
        best != null -> missingFrom(best)
        else -> BadgeTarget.AllMissing to str(R.string.badge_browse_missing)
    }
    return Badge(
        BadgeId.FAVORITE_COUNTRY, earned, have.coerceAtMost(FAVORITE_COUNTRY_GOAL), FAVORITE_COUNTRY_GOAL,
        note = when {
            best == null -> null
            earned -> plural(R.plurals.badge_country_have, have, have, best.name)
            else -> plural(R.plurals.badge_closest, FAVORITE_COUNTRY_GOAL - have, FAVORITE_COUNTRY_GOAL - have, best.name)
        },
        go = go, goLabel = goLabel,
    )
}

/** La moneta da 1 cent di dieci paesi: conta il paese, non la serie né l'anno. */
private fun smallChange(regularItems: List<RegularCollectionItem>): Badge {
    val have = regularItems.filter { it.taglio == SMALL_CHANGE_TAGLIO }.distinctBy { it.paese }.size
    val earned = have >= SMALL_CHANGE_GOAL
    return Badge(
        BadgeId.SMALL_CHANGE, earned, have.coerceAtMost(SMALL_CHANGE_GOAL), SMALL_CHANGE_GOAL,
        note = if (earned) plural(R.plurals.badge_own_countries, have) else plural(R.plurals.badge_countries_to_go, SMALL_CHANGE_GOAL - have),
        go = if (earned) null else BadgeTarget.MissingDenomination(SMALL_CHANGE_TAGLIO),
        goLabel = if (earned) null else str(R.string.badge_browse_missing),
    )
}

/** Almeno una commemorativa di quindici paesi. Il tasto apre il paese ancora vuoto con più monete, dove trovarne una è più facile. */
private fun europeTour(stats: CollectionStats): Badge {
    val have = stats.commemorativeCountries.count { it.progress.owned > 0 }
    val earned = have >= EUROPE_TOUR_GOAL
    val next = if (earned) null else stats.commemorativeCountries.filter { it.progress.owned == 0 }
        .minWithOrNull(compareBy({ -it.progress.total }, { it.name }))
    val target = next?.let(::missingFrom)
    return Badge(
        BadgeId.EUROPE_TOUR, earned, have.coerceAtMost(EUROPE_TOUR_GOAL), EUROPE_TOUR_GOAL,
        note = if (earned) plural(R.plurals.badge_own_countries, have) else plural(R.plurals.badge_countries_to_go, EUROPE_TOUR_GOAL - have),
        go = target?.first, goLabel = target?.second,
    )
}

/** Una commemorativa per ogni anno dal 2004 al 2013. Il tasto apre il primo anno ancora vuoto. */
private fun firstDecade(stats: CollectionStats): Badge {
    val owned = stats.years.filter { it.progress.owned > 0 }.map { it.anno }.toSet()
    val missing = FIRST_DECADE.filter { it !in owned }
    val next = missing.firstOrNull()
    // Le monete dei singoli paesi, se l'anno ne ha: l'emissione comune ha una lista sua.
    val jointOnly = next != null && stats.yearRows.none { it.anno == next && !it.joint }
    return Badge(
        BadgeId.FIRST_DECADE, missing.isEmpty(), FIRST_DECADE.count() - missing.size, FIRST_DECADE.count(),
        note = if (missing.isEmpty()) str(R.string.badge_decade_all) else str(R.string.badge_efs_missing, missing.joinToString(", ")),
        go = next?.let { BadgeTarget.Milestone(MilestoneTarget.Year(it, jointOnly)) },
        goLabel = next?.let { str(R.string.badge_show_missing, it.toString()) },
    )
}

/** Le monete Regular diverse: anche l'anno e la varietà distinguono una moneta, come per le note. */
private fun RegularCollectionItem.coinId() = listOf(seriesKey, taglio, anno, variety)

/** Quante monete diverse hanno una nota, quella generale della moneta o quella di una sua copia. */
private fun notedCoins(
    items: List<CollectionItem>,
    regularItems: List<RegularCollectionItem>,
    notes: Map<String, String>,
    regularNotes: List<RegularCollectionNote>,
): Int {
    fun OwnedCoins.hasOwnNote() = coins().any { it.note.isNotEmpty() }
    val commemorative = notes.filterValues { it.isNotEmpty() }.keys + items.filter { it.hasOwnNote() }.map { it.coinKey }
    val regular = regularNotes.filter { it.note.isNotEmpty() }.map { listOf(it.seriesKey, it.taglio, it.anno, it.variety) } +
        regularItems.filter { it.hasOwnNote() }.map { it.coinId() }
    return commemorative.toSet().size + regular.toSet().size
}

/** Per ogni lettera di zecca quante monete diverse (non le finiture né le copie della stessa). */
private fun coinsPerMint(items: List<CollectionItem>, regularItems: List<RegularCollectionItem>): Map<String, Int> =
    (items.map { it.mint to it.coinKey } + regularItems.map { it.mint to it.coinId() })
        .filter { it.first != NO_MINT }.distinct().groupingBy { it.first }.eachCount()

/** La stessa moneta in tutte e tre le finiture vere ("No finish" non lo è): la barra segue la moneta che ne ha di più. */
private fun tripleThreat(coins: List<Coin>, items: List<CollectionItem>): Badge {
    val coinByKey = coins.associateBy { it.stableKey }
    val best = items.filter { it.coinKey in coinByKey && it.quality in CoinQuality.FINISHES }.groupBy { it.coinKey }
        .mapValues { (_, list) -> list.map { it.quality }.toSet().size }
        .entries.maxWithOrNull(compareBy<Map.Entry<String, Int>>({ it.value }, { coinByKey.getValue(it.key).anno }))
    val count = best?.value ?: 0
    val earned = count >= 3
    val coin = best?.let { coinByKey[it.key] }
    return Badge(
        BadgeId.TRIPLE_THREAT, earned, count.coerceAtMost(3), 3,
        note = when {
            earned -> str(R.string.badge_all_finishes, coin?.displayCountry().orEmpty(), coin?.anno?.toString().orEmpty())
            coin != null -> str(R.string.badge_some_finishes, coin.displayCountry(), coin.anno.toString(), count)
            else -> null
        },
        go = if (earned || coin == null) null else BadgeTarget.Spent(SpentTarget.Commemorative(coin.id)),
        goLabel = if (earned || coin == null) null else str(R.string.badge_show_coin, coin.displayCountry(), coin.anno.toString()),
    )
}

/** Una moneta con le cinque zecche tedesche: commemorativa (per chiave) o riga Regular (per taglio, annata e varietà). */
private fun fiveMints(
    coins: List<Coin>,
    items: List<CollectionItem>,
    regularItems: List<RegularCollectionItem>,
    series: List<RegularIssueSeries>,
): Badge {
    val coinByKey = coins.associateBy { it.stableKey }
    val seriesByKey = series.associateBy { it.stableKey }
    val commemorative = items.filter { it.mint != NO_MINT }.groupBy { it.coinKey }
        .map { (key, list) -> Triple(list.map { it.mint }.toSet().size, key, null as RegularCollectionItem?) }
    val regular = regularItems.filter { it.mint != NO_MINT }.groupBy { listOf(it.seriesKey, it.taglio, it.anno, it.variety) }
        .map { (_, list) -> Triple(list.map { it.mint }.toSet().size, list.first().seriesKey, list.first()) }
    val best = (commemorative + regular).maxByOrNull { it.first }
    val count = best?.first ?: 0
    val earned = count >= 5
    val target: SpentTarget? = best?.let { (_, key, regularItem) ->
        if (regularItem == null) coinByKey[key]?.let { SpentTarget.Commemorative(it.id) }
        else seriesByKey[key]?.let { viewedDenomination(series, it, regularItem) }
    }
    return Badge(
        BadgeId.FIVE_MINTS, earned, count.coerceAtMost(5), 5,
        note = when {
            earned -> str(R.string.badge_mints_all)
            count == 0 -> str(R.string.badge_mints_none)
            else -> str(R.string.badge_mints_some, count)
        },
        go = when {
            earned -> null
            target != null -> BadgeTarget.Spent(target)
            else -> BadgeTarget.Milestone(MilestoneTarget.CommemorativeCountry("Germania"))
        },
        goLabel = when {
            earned -> null
            target != null -> str(R.string.badge_show_that)
            else -> str(R.string.badge_show_german)
        },
    )
}
