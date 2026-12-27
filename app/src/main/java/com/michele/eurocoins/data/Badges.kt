package com.michele.eurocoins.data

import androidx.annotation.PluralsRes
import com.michele.eurocoins.R
import com.michele.eurocoins.text.formatEuro
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.text.str

/**
 * Le medaglie di Statistics (2026-11-01, mockup approvato): dodici "badge" con un progresso e quattro "just for
 * fun" che premiano un gesto. Si DERIVANO dalla collezione ogni volta, senza salvare niente: non vanno nel backup, non si
 * perdono ripristinando, non servono migrazioni.
 */
enum class BadgeId(val isFun: Boolean = false) {
    // L'ordine della griglia, quattro per riga: monete commemorative, set commemorativi, Regular, finiture e soldi.
    FIRST_COIN, COINS_100, COINS_250, COINS_500,
    FIRST_COUNTRY, FIVE_COUNTRIES, JOINT_ISSUE, FIVE_MINTS,
    FIRST_SERIES, TEN_SERIES, LETTER_HUNTER(true), POCKET_CHANGE(true),
    FIRST_BU, FIRST_PROOF, TRIPLE_THREAT(true), BIG_SPENDER(true),
}

/** Dove porta il tasto di una medaglia non ancora conquistata: le stesse destinazioni di Milestones e di "Most expensive". */
sealed interface BadgeTarget {
    data class Milestone(val target: MilestoneTarget) : BadgeTarget
    data class Spent(val target: SpentTarget) : BadgeTarget

    /** La lista di tutte le commemorative, già su "Missing". */
    data object AllMissing : BadgeTarget
}

/**
 * Una medaglia. [progress] su [target] è quanto manca alla barra (per i soldi sono centesimi); [note] è la riga dinamica sotto
 * la descrizione ("You own 288 coins.", "Italy is the closest: 3 to go."); [go]/[goLabel] il tasto, `null` dove non c'è
 * niente da aprire (BU, Proof, i due soldi).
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

private const val BIG_SPENDER_CENTS = 10_000

/** Il taglio di una riga Regular in centesimi ("2 euro" → 200, "50 cent" → 50); 0 se non riconosciuto. */
internal fun faceValueCents(taglio: String): Int {
    val match = Regex("""(\d+)\s*(euro|cent)""", RegexOption.IGNORE_CASE).find(taglio) ?: return 0
    val n = match.groupValues[1].toInt()
    return if (match.groupValues[2].equals("euro", ignoreCase = true)) n * 100 else n
}

/** Le commemorative sono tutte da 2 euro. */
private const val COMMEMORATIVE_FACE_CENTS = 200

/** Le serie Regular per le medaglie: i nomi di quelle complete e il progresso (righe con qualcosa su righe) della più vicina. */
internal class BadgeSeriesInfo(val completed: List<String>, val closest: Progress?)

private fun nameList(names: List<String>, shown: Int = 3): String {
    val head = names.take(shown).joinToString(", ")
    return if (names.size > shown) "$head +${names.size - shown}" else head
}

/**
 * Le sedici medaglie, nell'ordine in cui si mostrano (prima le dodici, poi le quattro "just for fun"), SEMPRE tutte: anche quelle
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

    val completedCountries = stats.commemorativeCountries.filter { it.progress.total > 0 && it.progress.owned == it.progress.total }.map { it.name }
    val closestCountry = stats.commemorativeCountries.filter { it.progress.owned < it.progress.total }
        .minWithOrNull(compareBy({ it.progress.total - it.progress.owned }, { it.name }))?.progress
    val completedJoint = stats.yearRows.filter { it.joint && it.progress.total > 0 && it.progress.owned == it.progress.total }.map { it.anno.toString() }
    val closestJoint = stats.yearRows.filter { it.joint && it.progress.owned < it.progress.total }
        .minWithOrNull(compareBy({ it.progress.total - it.progress.owned }, { -it.anno }))?.progress

    firstOf(BadgeId.JOINT_ISSUE, completedJoint, closestJoint, m.nextJoint)
    firstOf(BadgeId.FIRST_COUNTRY, completedCountries, closestCountry, m.nextCountry)

    run {
        val earned = completedCountries.size >= 5
        out += Badge(
            BadgeId.FIVE_COUNTRIES, earned, completedCountries.size.coerceAtMost(5), 5,
            note = if (earned) str(R.string.badge_completed, nameList(completedCountries)) else str(R.string.badge_completed_of, completedCountries.size, 5),
            go = if (earned) null else m.nextCountry?.let { BadgeTarget.Milestone(it.target) },
            goLabel = if (earned) null else m.nextCountry?.let { str(R.string.badge_show_missing, it.label) },
        )
    }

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
    // Basta una delle copie: si contano le monete diverse, come nei totali.
    fun OwnedCoins.atMost(cents: Int) = coins().any { (it.priceCents ?: 0) in 1..cents }
    val lucky = items.count { it.atMost(COMMEMORATIVE_FACE_CENTS) } +
            regularItems.count { it.atMost(faceValueCents(it.taglio)) }
    out += Badge(
        BadgeId.POCKET_CHANGE, lucky > 0, if (lucky > 0) 1 else 0, 1,
        note = if (lucky > 0) plural(R.plurals.badge_face_value, lucky) else str(R.string.badge_add_cheap_price, formatEuro(200L)),
    )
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
