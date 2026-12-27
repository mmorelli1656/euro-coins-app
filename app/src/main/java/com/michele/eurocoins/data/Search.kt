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
 *
 * Parola per parola, come nelle Regular: "Germania 2024" trova le tedesche del 2024, e lo spazio che la tastiera aggiunge
 * dopo un suggerimento non conta.
 */
internal fun Coin.matchesQuery(query: String): Boolean {
    val words = query.forSearch().split(' ', '\u00A0').filter { it.isNotEmpty() }
    if (words.isEmpty()) return true
    val texts = (countrySearchNames(paese) + zeccaRaw + tema + CoinTexts.titlesOf(this)).map { it.forSearch() } + anno.toString()
    return words.all { word -> texts.any { it.contains(word) } }
}

/** La serie della riga come la si cerca: "Series 2" e "Serie 2", e il periodo. */
internal fun DenominationRow.seriesSearchNames(): List<String> = listOf(seriesLabel, "Series $seriesNumber", "Serie $seriesNumber")

/** Vero se [query] è nel nome del paese, in inglese o in italiano. */
internal fun countryMatches(paese: String, query: String): Boolean {
    val q = query.trim().forSearch()
    return countrySearchNames(paese).any { it.forSearch().contains(q) }
}
