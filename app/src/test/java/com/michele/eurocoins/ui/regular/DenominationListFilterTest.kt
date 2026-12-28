package com.michele.eurocoins.ui.regular

import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.DenominationRow
import com.michele.eurocoins.data.RegularCollectionItem
import com.michele.eurocoins.data.RegularIssueSeries
import com.michele.eurocoins.data.RegularIssueSeriesJson
import com.michele.eurocoins.data.denominationRows
import com.michele.eurocoins.data.stableKey
import com.michele.eurocoins.data.toEntity
import com.michele.eurocoins.text.WithTexts
import java.io.File
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/** Il filtro dell'elenco di un taglio: possesso e finitura, come nella scheda All. */
class DenominationListFilterTest : WithTexts() {

    private val series: List<RegularIssueSeries> = Json { ignoreUnknownKeys = true }
        .decodeFromString<List<RegularIssueSeriesJson>>(File("src/main/assets/regular_issues.json").readText())
        .map { it.toEntity() }

    private fun owned(paese: String, quality: CoinQuality) = series.first { it.paese == paese }.let {
        RegularCollectionItem(seriesKey = it.stableKey, taglio = "2 euro", anno = 2015, quality = quality, paese = paese, addedAt = 0L)
    }

    private val rows: List<DenominationRow> =
        denominationRows(series, listOf(owned("Germania", CoinQuality.PROOF), owned("Estonia", CoinQuality.STANDARD))).getValue("2 euro")

    private fun countries(filter: DenominationListFilter) = rows.filter { filter.matches(it) }.map { it.paese }.toSet()

    @Test
    fun ownedCanBeNarrowedToAFinish() {
        val owned = DenominationListFilter().with(OwnershipFilter.OWNED)
        assertEquals(setOf("Germania", "Estonia"), countries(owned))
        assertEquals(setOf("Germania"), countries(owned.toggled(CoinQuality.PROOF)))
        assertEquals(setOf("Germania", "Estonia"), countries(owned.toggled(CoinQuality.PROOF).toggled(CoinQuality.PROOF)))
    }

    @Test
    fun leavingOwnedForgetsTheFinish() {
        val missing = DenominationListFilter().with(OwnershipFilter.OWNED).toggled(CoinQuality.PROOF).with(OwnershipFilter.MISSING)
        assertEquals(emptySet<CoinQuality>(), missing.qualities)
        assertEquals(rows.size - 2, rows.count { missing.matches(it) })
        assertEquals(rows.size, rows.count { DenominationListFilter().matches(it) })
    }
}
