package com.michele.eurocoins.data

import com.michele.eurocoins.text.WithTexts
import java.io.File
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Le medaglie, sul catalogo vero: derivate dalla collezione, mai salvate. */
class BadgesTest : WithTexts() {

    private val json = Json { ignoreUnknownKeys = true }
    private val coins: List<Coin> = json.decodeFromString<List<CoinJson>>(File("src/main/assets/coins.json").readText())
        .map { it.toEntity() }
    private val series: List<RegularIssueSeries> = json
        .decodeFromString<List<RegularIssueSeriesJson>>(File("src/main/assets/regular_issues.json").readText())
        .map { it.toEntity() }

    private fun badges(
        items: List<CollectionItem> = emptyList(),
        regular: List<RegularCollectionItem> = emptyList(),
        notes: Map<String, String> = emptyMap(),
        regularNotes: List<RegularCollectionNote> = emptyList(),
    ) = collectionStats(coins, items, series, regular, notes, regularNotes).badges.associateBy { it.id }

    private fun item(coin: Coin, quality: CoinQuality = CoinQuality.STANDARD, priceCents: Int? = null, mint: String = NO_MINT) =
        CollectionItem(
            coinKey = coin.stableKey, quality = quality, priceCents = priceCents, mint = mint,
            anno = coin.anno, paese = coin.paese, tema = coin.tema, addedAt = 0L,
        )

    private fun regularItem(
        s: RegularIssueSeries, taglio: String, anno: Int, priceCents: Int? = null, variety: String = "", mint: String = NO_MINT,
    ) = RegularCollectionItem(
        seriesKey = s.stableKey, taglio = taglio, anno = anno, quality = CoinQuality.STANDARD, paese = s.paese,
        priceCents = priceCents, variety = variety, mint = mint, addedAt = 0L,
    )

    @Test
    fun anEmptyCollectionShowsAllTwentyBadgesLocked() {
        val b = badges()
        // Sempre tutte e venti, anche senza prezzi né lettere di zecca (nascoste, ne mancava una e si perdeva la scoperta).
        assertEquals(BadgeId.entries.toSet(), b.keys)
        assertEquals(20, b.size)
        assertTrue(b.values.none { it.earned })
        // Senza Pro il conto è su sedici.
        assertEquals(Progress(0, 16), b.values.toList().badgeProgress(isPro = false))
        assertEquals(Progress(0, 20), b.values.toList().badgeProgress(isPro = true))
    }

    @Test
    fun theCoinThresholdsCountOnlyCommemorativeCoins() {
        val items = coins.take(60).map { item(it) }
        val b = badges(items)
        assertTrue(b.getValue(BadgeId.FIRST_COIN).earned)
        assertFalse(b.getValue(BadgeId.COINS_100).earned)
        assertEquals(60, b.getValue(BadgeId.COINS_100).progress)
        assertEquals(100, b.getValue(BadgeId.COINS_100).target)
        assertEquals(250, b.getValue(BadgeId.COINS_250).target)
        assertEquals(500, b.getValue(BadgeId.COINS_500).target)
        // Le Regular non fanno avanzare le soglie: sono un altro catalogo.
        val germany = series.first { it.paese == "Germania" }
        val rows = denominationsOf(listOf(germany), germany).map { regularItem(germany, it.image.taglio, 2005) }
        assertEquals(60, badges(items, rows).getValue(BadgeId.COINS_100).progress)
        // ...ma una sola Regular basta per la prima moneta.
        assertTrue(badges(regular = rows).getValue(BadgeId.FIRST_COIN).earned)
        assertEquals(0, badges(regular = rows).getValue(BadgeId.COINS_100).progress)
        // Cento commemorative conquistano la prima soglia.
        assertTrue(badges(coins.take(100).map { item(it) }).getValue(BadgeId.COINS_100).earned)
    }

    @Test
    fun theFinishBadgesNeedTheirFinish() {
        val coin = coins.first()
        assertFalse(badges(listOf(item(coin))).getValue(BadgeId.FIRST_BU).earned)
        val b = badges(listOf(item(coin, CoinQuality.BU), item(coin, CoinQuality.PROOF)))
        assertTrue(b.getValue(BadgeId.FIRST_BU).earned)
        assertTrue(b.getValue(BadgeId.FIRST_PROOF).earned)
    }

    @Test
    fun noFinishIsNotAThirdFinish() {
        val coin = coins.first { it.paese == "Germania" }
        val two = listOf(item(coin, CoinQuality.NO_FINISH), item(coin, CoinQuality.BU), item(coin, CoinQuality.PROOF))
        val b = badges(two).getValue(BadgeId.TRIPLE_THREAT)
        assertFalse(b.earned)
        assertEquals(2, b.progress)
        assertTrue(badges(two + item(coin, CoinQuality.STANDARD)).getValue(BadgeId.TRIPLE_THREAT).earned)
    }

    @Test
    fun favoriteCountryNeedsTenCoinsOfOneCountryThatHasThem() {
        val byCountry = coins.groupBy { it.paese }
        // Un paese con meno di dieci monete, anche completo, non ci può arrivare: la barra non lo segue.
        val small = byCountry.getValue("Croazia")
        assertTrue(small.size < 10)
        assertEquals(0, badges(small.map { item(it) }).getValue(BadgeId.FAVORITE_COUNTRY).progress)
        val italy = byCountry.getValue("Italia")
        // Le monete di paesi diversi non si sommano.
        val nine = badges((italy.take(9) + byCountry.getValue("Spagna").take(5)).map { item(it) }).getValue(BadgeId.FAVORITE_COUNTRY)
        assertFalse(nine.earned)
        assertEquals(9, nine.progress)
        assertEquals(10, nine.target)
        assertEquals(BadgeTarget.Milestone(MilestoneTarget.CommemorativeCountry("Italia")), nine.go)
        val done = badges(italy.take(10).map { item(it) }).getValue(BadgeId.FAVORITE_COUNTRY)
        assertTrue(done.earned)
        assertNull(done.go)
        assertEquals(BadgeTarget.AllMissing, badges().getValue(BadgeId.FAVORITE_COUNTRY).go)
    }

    @Test
    fun europeTourNeedsFifteenCountries() {
        val byCountry = coins.groupBy { it.paese }.values.toList()
        val fourteen = byCountry.take(14).flatten().map { item(it) }
        val almost = badges(fourteen).getValue(BadgeId.EUROPE_TOUR)
        assertFalse(almost.earned)
        assertEquals(14, almost.progress)
        val target = (almost.go as BadgeTarget.Milestone).target as MilestoneTarget.CommemorativeCountry
        assertTrue(fourteen.none { it.paese == target.paese })
        val done = badges(fourteen + item(byCountry[14].first())).getValue(BadgeId.EUROPE_TOUR)
        assertTrue(done.earned)
        assertNull(done.go)
    }

    @Test
    fun aNewCoinNeverTakesAwayTheCountryAndYearBadges() {
        val owned = coins.filter { it.paese == "Italia" }.take(10) + coins.groupBy { it.paese }.values.map { it.first() } +
            (2004..2013).map { year -> coins.first { it.anno == year } }
        val new = coins.filter { it.anno == 2026 }.map { it.copy(id = it.id + 100_000, anno = 2027, tema = it.tema + " (nuova)") }
        val ids = listOf(BadgeId.FAVORITE_COUNTRY, BadgeId.EUROPE_TOUR, BadgeId.FIRST_DECADE)
        val after = collectionStats(coins + new, owned.distinct().map { item(it) }, series, emptyList()).badges.associateBy { it.id }
        ids.forEach { assertTrue(it.name, after.getValue(it).earned) }
    }

    @Test
    fun aJointIssueBadgeNeedsTheCoinOfEveryCountry() {
        val joint = coins.filter { it.emissioneComune }.groupBy { it.anno }
        val year = joint.keys.first()
        assertFalse(badges(joint.getValue(year).dropLast(1).map { item(it) }).getValue(BadgeId.JOINT_ISSUE).earned)
        assertTrue(badges(joint.getValue(year).map { item(it) }).getValue(BadgeId.JOINT_ISSUE).earned)
    }

    @Test
    fun aCompleteRegularSeriesEarnsTheFirstSeriesBadge() {
        val germany = series.first { it.paese == "Germania" }
        val rows = denominationsOf(listOf(germany), germany)
        val almost = badges(regular = rows.drop(1).map { regularItem(germany, it.image.taglio, 2005) }).getValue(BadgeId.FIRST_SERIES)
        assertFalse(almost.earned)
        val all = badges(regular = rows.map { regularItem(germany, it.image.taglio, 2005) })
        assertTrue(all.getValue(BadgeId.FIRST_SERIES).earned)
        assertTrue(all.getValue(BadgeId.FIRST_SERIES).note!!.contains("Germany"))
    }

    @Test
    fun bigSpenderIsAlwaysThereAndEarnedAtOneHundredEuro() {
        val coin = coins.first()
        val none = badges().getValue(BadgeId.BIG_SPENDER)
        assertFalse(none.earned)
        assertEquals(0, none.progress)
        assertTrue(none.note!!.contains("prices"))
        val few = badges(listOf(item(coin, priceCents = 6_400))).getValue(BadgeId.BIG_SPENDER)
        assertFalse(few.earned)
        assertEquals(6_400, few.progress)
        assertEquals(10_000, few.target)
        val enough = badges(listOf(item(coin, priceCents = 6_400), item(coins[1], priceCents = 3_600))).getValue(BadgeId.BIG_SPENDER)
        assertTrue(enough.earned)
    }

    @Test
    fun pocketChangeIsAPricePaidAtOrUnderFaceValue() {
        val coin = coins.first()
        // Una moneta con prezzo sopra il facciale: la medaglia compare ma non è conquistata.
        assertFalse(badges(listOf(item(coin, priceCents = 350))).getValue(BadgeId.POCKET_CHANGE).earned)
        assertTrue(badges(listOf(item(coin, priceCents = 200))).getValue(BadgeId.POCKET_CHANGE).earned)
        // Una Regular: il facciale è quello del taglio (50 cent).
        val germany = series.first { it.paese == "Germania" }
        assertTrue(badges(regular = listOf(regularItem(germany, "50 cent", 2005, priceCents = 50))).getValue(BadgeId.POCKET_CHANGE).earned)
        assertFalse(badges(regular = listOf(regularItem(germany, "50 cent", 2005, priceCents = 51))).getValue(BadgeId.POCKET_CHANGE).earned)
    }

    @Test
    fun faceValueOfADenomination() {
        assertEquals(200, faceValueCents("2 euro"))
        assertEquals(100, faceValueCents("1 euro"))
        assertEquals(50, faceValueCents("50 cent"))
        assertEquals(1, faceValueCents("1 cent"))
        assertEquals(0, faceValueCents("???"))
    }

    @Test
    fun tripleThreatNeedsTheSameCoinInAllThreeFinishes() {
        val coin = coins.first()
        val two = badges(listOf(item(coin), item(coin, CoinQuality.BU))).getValue(BadgeId.TRIPLE_THREAT)
        assertFalse(two.earned)
        assertEquals(2, two.progress)
        assertEquals(BadgeTarget.Spent(SpentTarget.Commemorative(coin.id)), two.go)
        // Tre monete diverse, una finitura ciascuna, non bastano.
        val spread = badges(listOf(item(coins[0]), item(coins[1], CoinQuality.BU), item(coins[2], CoinQuality.PROOF)))
        assertFalse(spread.getValue(BadgeId.TRIPLE_THREAT).earned)
        val three = badges(CoinQuality.entries.map { item(coin, it) })
        assertTrue(three.getValue(BadgeId.TRIPLE_THREAT).earned)
    }

    @Test
    fun letterHunterNeedsTheWholeGreekEfsSeries() {
        val greece = series.first { it.paese == "Grecia" && it.ordineCronologico == 1 }
        val locked = badges().getValue(BadgeId.LETTER_HUNTER)
        assertFalse(locked.earned)
        assertEquals(8, locked.target)
        assertEquals(0, locked.progress)
        assertEquals(BadgeTarget.Milestone(MilestoneTarget.RegularCountry("Grecia", 1)), locked.go)
        // Una Grecia 2002 senza la varietà non conta.
        assertEquals(0, badges(regular = listOf(regularItem(greece, "2 euro", 2002))).getValue(BadgeId.LETTER_HUNTER).progress)
        // Una moneta EFS non basta; lo stesso taglio in due qualità conta una volta sola.
        val one = badges(regular = listOf(regularItem(greece, "2 euro", 2002, variety = VARIETY_EFS)))
        assertEquals(1, one.getValue(BadgeId.LETTER_HUNTER).progress)
        assertFalse(one.getValue(BadgeId.LETTER_HUNTER).earned)
        val twice = badges(regular = listOf(
            regularItem(greece, "2 euro", 2002, variety = VARIETY_EFS),
            regularItem(greece, "2 euro", 2002, variety = VARIETY_EFS).copy(quality = CoinQuality.BU),
        ))
        assertEquals(1, twice.getValue(BadgeId.LETTER_HUNTER).progress)
        // Tutti e otto i tagli.
        val all = REGULAR_DENOMINATIONS.map { regularItem(greece, it, 2002, variety = VARIETY_EFS) }
        assertEquals(8, all.size)
        assertTrue(badges(regular = all).getValue(BadgeId.LETTER_HUNTER).earned)
    }

    @Test
    fun fiveMintsIsAlwaysThereAndNeedsAllFiveOnOneCoin() {
        val germany = coins.first { it.paese == "Germania" }
        val none = badges(listOf(item(germany))).getValue(BadgeId.FIVE_MINTS)
        assertEquals(0, none.progress)
        assertEquals(BadgeTarget.Milestone(MilestoneTarget.CommemorativeCountry("Germania")), none.go)
        val three = badges(listOf("A", "D", "F").map { item(germany, mint = it) }).getValue(BadgeId.FIVE_MINTS)
        assertFalse(three.earned)
        assertEquals(3, three.progress)
        assertNotNull(three.go)
        // Le lettere su monete diverse non si sommano.
        val other = coins.first { it.paese == "Germania" && it.stableKey != germany.stableKey }
        val spread = badges(listOf(item(germany, mint = "A"), item(germany, mint = "D"), item(other, mint = "F"), item(other, mint = "G")))
        assertEquals(2, spread.getValue(BadgeId.FIVE_MINTS).progress)
        assertTrue(badges(listOf("A", "D", "F", "G", "J").map { item(germany, mint = it) }).getValue(BadgeId.FIVE_MINTS).earned)
    }

    @Test
    fun firstDecadeNeedsEveryYearFrom2004To2013() {
        val byYear = coins.groupBy { it.anno }
        // Gli anni dopo non contano.
        assertEquals(0, badges(coins.filter { it.anno > 2013 }.map { item(it) }).getValue(BadgeId.FIRST_DECADE).progress)
        val nine = (2004..2013).filter { it != 2008 }.map { item(byYear.getValue(it).first()) }
        val almost = badges(nine).getValue(BadgeId.FIRST_DECADE)
        assertFalse(almost.earned)
        assertEquals(9, almost.progress)
        assertEquals(10, almost.target)
        assertTrue(almost.note!!.contains("2008"))
        assertEquals(BadgeTarget.Milestone(MilestoneTarget.Year(2008, joint = false)), almost.go)
        val done = badges(nine + item(byYear.getValue(2008).first())).getValue(BadgeId.FIRST_DECADE)
        assertTrue(done.earned)
        assertNull(done.go)
        // Le Regular hanno un altro catalogo.
        val germany = series.first { it.paese == "Germania" }
        assertEquals(0, badges(regular = listOf(regularItem(germany, "2 euro", 2005))).getValue(BadgeId.FIRST_DECADE).progress)
    }

    @Test
    fun tenSparesCountsTheCoinsBeyondTheFirst() {
        val germany = series.first { it.paese == "Germania" }
        val nine = badges(listOf(item(coins[0]).copy(copies = 8)), listOf(regularItem(germany, "2 euro", 2005).copy(copies = 3)))
        assertEquals(9, nine.getValue(BadgeId.TEN_SPARES).progress)
        assertFalse(nine.getValue(BadgeId.TEN_SPARES).earned)
        assertTrue(badges(listOf(item(coins[0]).copy(copies = 11))).getValue(BadgeId.TEN_SPARES).earned)
        // Dieci monete diverse non sono doppioni.
        assertEquals(0, badges(coins.take(10).map { item(it) }).getValue(BadgeId.TEN_SPARES).progress)
    }

    @Test
    fun theDiaryCountsCoinsWithANoteOnce() {
        val germany = series.first { it.paese == "Germania" }
        val items = coins.take(9).map { item(it) }
        val notes = coins.take(7).associate { it.stableKey to "Da Vienna" }
        // La stessa moneta con la nota generale e quella di una copia vale uno; l'ottava ha solo la nota della copia.
        val withOwn = items.mapIndexed { i, it -> if (i == 0 || i == 7) it.copy(coinNote = "Dal nonno") else it }
        val eight = badges(withOwn, notes = notes).getValue(BadgeId.DIARY)
        assertEquals(8, eight.progress)
        // La nona ha la nota sulla seconda copia, la decima è una Regular.
        val copies = withOwn.mapIndexed { i, it -> if (i == 8) it.copy(copies = 2, others = listOf(CoinCopy(note = "Al mercatino"))) else it }
        val regular = regularItem(germany, "2 euro", 2005)
        val regularNote = RegularCollectionNote(germany.stableKey, "2 euro", 2005, "", "Dal resto")
        assertEquals(9, badges(copies, notes = notes).getValue(BadgeId.DIARY).progress)
        assertTrue(badges(copies, listOf(regular.copy(coinNote = "Mia")), notes, listOf(regularNote)).getValue(BadgeId.DIARY).earned)
    }

    @Test
    fun sameMintNeedsTenDifferentCoinsFromOneMint() {
        val german = coins.filter { it.paese == "Germania" }
        // Nove di D e dieci sparse: conta la zecca che ne ha di più, senza sommarle.
        val nine = german.take(9).map { item(it, mint = "D") } + german.take(8).map { item(it, mint = "F") }
        val b = badges(nine).getValue(BadgeId.SAME_MINT)
        assertEquals(9, b.progress)
        assertTrue(b.note!!.contains("D"))
        assertNotNull(b.go)
        // La stessa moneta in un'altra finitura non è una moneta in più.
        assertEquals(9, badges(nine + item(german[0], CoinQuality.BU, mint = "D")).getValue(BadgeId.SAME_MINT).progress)
        // Una Regular della stessa zecca sì.
        val germany = series.first { it.paese == "Germania" }
        assertTrue(badges(nine, listOf(regularItem(germany, "2 euro", 2005, mint = "D"))).getValue(BadgeId.SAME_MINT).earned)
    }

    @Test
    fun theBadgesComeInFiveThemedRowsOfFour() {
        val order = badges().keys.toList()
        assertEquals(20, order.size)
        assertEquals(
            listOf(
                listOf(BadgeId.FIRST_COIN, BadgeId.COINS_100, BadgeId.COINS_250, BadgeId.COINS_500),
                listOf(BadgeId.FAVORITE_COUNTRY, BadgeId.EUROPE_TOUR, BadgeId.JOINT_ISSUE, BadgeId.FIRST_DECADE),
                listOf(BadgeId.FIRST_SERIES, BadgeId.TEN_SERIES, BadgeId.LETTER_HUNTER, BadgeId.POCKET_CHANGE),
                listOf(BadgeId.FIRST_BU, BadgeId.FIRST_PROOF, BadgeId.TRIPLE_THREAT, BadgeId.BIG_SPENDER),
                listOf(BadgeId.TEN_SPARES, BadgeId.DIARY, BadgeId.SAME_MINT, BadgeId.FIVE_MINTS),
            ),
            order.chunked(4),
        )
        // La riga del Pro è una riga intera: né una di meno, né una in mezzo alle altre.
        assertEquals(order.takeLast(4), order.filter { it.isPro })
    }
}
