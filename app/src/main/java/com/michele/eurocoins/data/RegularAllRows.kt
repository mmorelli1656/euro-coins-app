package com.michele.eurocoins.data

import androidx.annotation.StringRes
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str

/** Cosa viene prima nell'elenco "All": le righe si raggruppano per paese o per taglio. */
enum class RegularAllGroup(@param:StringRes private val labelRes: Int) {
    COUNTRY(R.string.all_group_country),
    VALUE(R.string.all_group_value),
    ;

    val label: String get() = str(labelRes)
}

/**
 * Ordine dell'elenco "All" di Regular Issues: tre scelte indipendenti. [group] dice quale asse ha la
 * precedenza (paese: tutte le righe di un paese insieme; taglio: tutte le righe di un taglio insieme),
 * le altre due la direzione di ciascun asse. Il predefinito è il vecchio "Country A → Z".
 */
data class RegularAllOrder(
    val group: RegularAllGroup = RegularAllGroup.COUNTRY,
    val countryAscending: Boolean = true,
    val largestFirst: Boolean = true,
)

/**
 * Tutte le righe di tutti i tagli in un solo elenco (328 = 41 serie × 8), nell'ordine scelto.
 * Parte da [denominationRows] (già ordinate per paese e serie dentro ogni taglio), quindi il
 * possesso e le finestre di anni sono gli stessi di ogni altra schermata. Dentro lo stesso paese la
 * serie va sempre dalla 1 in su. [REGULAR_DENOMINATIONS] è dal più piccolo al più grande.
 */
fun allDenominationRows(
    byDenomination: Map<String, List<DenominationRow>>,
    order: RegularAllOrder,
): List<DenominationRow> {
    val rows = REGULAR_DENOMINATIONS.flatMap { byDenomination[it].orEmpty() }
    val rank = REGULAR_DENOMINATIONS.withIndex().associate { (index, taglio) -> taglio to index }
    fun DenominationRow.rank() = rank[denomination.image.taglio] ?: Int.MAX_VALUE
    val byValue = if (order.largestFirst) compareByDescending<DenominationRow> { it.rank() } else compareBy { it.rank() }
    val byCountry = if (order.countryAscending) compareBy<DenominationRow> { it.countryName } else compareByDescending { it.countryName }
    val bySeries = compareBy<DenominationRow> { it.seriesNumber }
    return when (order.group) {
        RegularAllGroup.COUNTRY -> rows.sortedWith(byCountry.then(bySeries).then(byValue))
        RegularAllGroup.VALUE -> rows.sortedWith(byValue.then(byCountry).then(bySeries))
    }
}

/** Filtro "Owned quality": vuoto = nessun vincolo, altrimenti almeno un'annata della riga in una di queste qualità. */
fun DenominationRow.ownsAnyQuality(qualities: Set<CoinQuality>): Boolean =
    qualities.isEmpty() || items.any { it.quality in qualities }
