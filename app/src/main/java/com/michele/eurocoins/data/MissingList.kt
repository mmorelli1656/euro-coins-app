package com.michele.eurocoins.data

import com.michele.eurocoins.R
import com.michele.eurocoins.text.str

/*
 * La lista delle mancanti da mandare a qualcuno come testo semplice (2026-12-28, gratis per scelta del proprietario): le monete
 * dell'elenco come lo si vede, con filtro e ricerca. Intera anche con centinaia di monete: tagliarla farebbe credere che le
 * altre non manchino. Non è la condivisione dei doppioni, che è scartata.
 */

/** [byCountry]: un gruppo per paese, altrimenti per anno, come l'elenco è ordinato. [query] = la ricerca scritta. */
internal fun missingCoinsText(coins: List<Coin>, byCountry: Boolean, query: String = ""): String {
    val groups = coins.groupBy { if (byCountry) it.displayCountry() else it.anno.toString() }
    return missingText(
        count = coins.size,
        catalog = str(R.string.missing_commemorative),
        query = query,
        groups = groups.map { (name, list) ->
            "$name (${list.size})" to list.map { "${if (byCountry) it.anno.toString() else it.displayCountry()}, ${it.displayTema()}" }
        },
    )
}

/** Sempre per paese, con una riga per serie: i tagli in fila sono molto più corti di una riga l'uno. */
internal fun missingRowsText(rows: List<DenominationRow>, query: String = ""): String =
    missingText(
        count = rows.size,
        catalog = str(R.string.regular_issues),
        query = query,
        groups = rows.groupBy { it.countryName }.map { (name, list) ->
            "$name (${list.size})" to list.groupBy { it.seriesNumber }.toSortedMap().values.map { series ->
                "${series.first().seriesLabel}: ${series.joinToString(", ") { it.denomination.image.taglio }}"
            }
        },
    )

private fun missingText(count: Int, catalog: String, query: String, groups: List<Pair<String, List<String>>>): String = buildString {
    append(str(R.string.missing_title, count)).append('\n')
    append(catalog)
    if (query.isNotBlank()) append(" · “${query.trim()}”")
    for ((name, lines) in groups) {
        append("\n\n").append(name)
        lines.forEach { append("\n• ").append(it) }
    }
}
