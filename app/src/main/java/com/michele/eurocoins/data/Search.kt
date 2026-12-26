package com.michele.eurocoins.data

import java.text.Normalizer

private val ACCENTS = Regex("""\p{Mn}+""")

/**
 * Un testo come lo si cerca: senza maiuscole, accenti e apostrofi tipografici. I titoli italiani hanno "Città", "Unità" e
 * "l’Europa" con l'apostrofo curvo, che la tastiera del telefono non scrive.
 */
internal fun String.forSearch(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(ACCENTS, "").replace('’', '\'').lowercase()

/**
 * Le commemorative trovate da [query]: paese, titolo e anno, in inglese e in italiano qualunque sia la lingua dell'app
 * (chi legge in italiano può cercare "Germany" o il titolo inglese visto altrove, e viceversa).
 */
internal fun Coin.matchesQuery(query: String): Boolean {
    val q = query.forSearch()
    return (countrySearchNames(paese) + zeccaRaw + tema + CoinTexts.titlesOf(this)).any { it.forSearch().contains(q) } ||
        anno.toString().contains(query)
}

/** La serie della riga come la si cerca: "Series 2" e "Serie 2", e il periodo. */
internal fun DenominationRow.seriesSearchNames(): List<String> = listOf(seriesLabel, "Series $seriesNumber", "Serie $seriesNumber")

/** Vero se [query] è nel nome del paese, in inglese o in italiano. */
internal fun countryMatches(paese: String, query: String): Boolean {
    val q = query.trim().forSearch()
    return countrySearchNames(paese).any { it.forSearch().contains(q) }
}
