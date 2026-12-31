package com.michele.eurocoins.data

import java.text.Normalizer
import java.util.concurrent.ConcurrentHashMap

private val ACCENTS = Regex("""\p{Mn}+""")

/**
 * Un testo come lo si cerca: senza maiuscole, accenti e apostrofi tipografici. I titoli italiani hanno "Città", "Unità" e
 * "l’Europa" con l'apostrofo curvo, che la tastiera del telefono non scrive. Lo stesso vale per le lettere barrate dei nomi
 * maltesi, polacchi e croati ("Ħal Saflieni", "Wojtyła"), che non sono una lettera più un accento.
 */
internal fun String.forSearch(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(ACCENTS, "").replace('’', '\'').lowercase()
        .replace('ħ', 'h').replace('ł', 'l').replace('đ', 'd').replace('ø', 'o').replace('ı', 'i')

/** Lettere e cifre separate: "10º" è "10", "2euro" sono "2" ed "euro", "dell'Arma" sono "dell" e "arma". */
private val SEARCH_WORD = Regex("""\d+|\p{L}+""")

internal fun String.searchWords(): List<String> = SEARCH_WORD.findAll(forSearch()).map { it.value }.toList()

/** Le parole dei testi del catalogo, già pronte: si cerca a ogni lettera scritta, su 616 monete e 328 righe. Mai per le ricerche. */
private val catalogWords = ConcurrentHashMap<String, List<String>>()

private fun catalogWordsOf(text: String): List<String> = catalogWords.getOrPut(text) { text.searchWords() }

/**
 * Tutte le parole cercate sono l'inizio di una parola di [texts]. Un numero di una o due cifre deve essere intero: "1" non è
 * "10" né "2014"; da tre cifre in su è un anno che si sta scrivendo.
 */
internal fun matchesWords(words: List<String>, texts: List<String>): Boolean = words.all { word ->
    val whole = word.length <= 2 && word[0].isDigit()
    texts.any { text -> catalogWordsOf(text).any { if (whole) it == word else it.startsWith(word) } }
}

private val DENOMINATION_IN_QUERY = Regex("""\b(\d+)\s*(euro|cent)(?:esim[io]|s)?\b""", RegexOption.IGNORE_CASE)
private val SERIES_IN_QUERY = Regex("""\bserie?s?\s*(\d+)\b""", RegexOption.IGNORE_CASE)
private val UNIT_ALONE = Regex("""\b(euro|cent)(?:esim[io]|s)\b""", RegexOption.IGNORE_CASE)

/**
 * Cosa c'è scritto nella barra: un taglio per intero ("5 cent", "2euro", "20 centesimi") e una serie ("serie 2") valgono come
 * una cosa sola, il resto parola per parola. Senza, "1 cent" troverebbe "centenario" e "2" le serie con un 2 negli anni.
 */
internal data class SearchQuery(val words: List<String>, val taglio: String? = null, val series: Int? = null) {
    val isEmpty: Boolean get() = words.isEmpty() && taglio == null && series == null
}

internal fun searchQuery(text: String, withSeries: Boolean = true): SearchQuery {
    var rest = text.forSearch()
    val series = if (withSeries) SERIES_IN_QUERY.find(rest) else null
    if (series != null) rest = rest.removeRange(series.range)
    val taglio = DENOMINATION_IN_QUERY.find(rest)
    if (taglio != null) rest = rest.removeRange(taglio.range)
    return SearchQuery(
        words = rest.replace(UNIT_ALONE, "$1").searchWords(),
        taglio = taglio?.let { "${it.groupValues[1]} ${it.groupValues[2]}" },
        // Un numero troppo lungo per essere una serie non ne trova nessuna.
        series = series?.let { it.groupValues[1].toIntOrNull() ?: -1 },
    )
}

/**
 * Le commemorative trovate da [query]: paese, titolo e anno, in inglese e in italiano qualunque sia la lingua dell'app
 * (chi legge in italiano può cercare "Germany" o il titolo inglese visto altrove, e viceversa). Sono tutte da 2 euro:
 * "italia 2 euro" le trova come "italia", "1 cent" non ne trova nessuna.
 */
internal fun Coin.matchesQuery(query: String): Boolean = matchesQuery(searchQuery(query, withSeries = false))

internal fun Coin.matchesQuery(query: SearchQuery): Boolean =
    query.fitsCommemorative && matchesWords(query.words, searchTexts())

/** I testi in cui si cerca per primi; le descrizioni a parte, in [DescriptionIndex]. */
internal fun Coin.searchTexts(): List<String> =
    countrySearchNames(paese) + zeccaRaw + tema + CoinTexts.titlesOf(this) + commonNames?.all.orEmpty() + anno.toString()

internal val SearchQuery.fitsCommemorative: Boolean get() = taglio == null || taglio == COMMEMORATIVE_TAGLIO

private const val COMMEMORATIVE_TAGLIO = "2 euro"

/** La riga di Regular Issues trovata da [query]: paese, taglio, serie e periodo. */
internal fun DenominationRow.matchesAllQuery(query: String): Boolean = matchesAllQuery(searchQuery(query))

/** [inTaglioList]: nell'elenco di un taglio il taglio non si cerca, o "2" troverebbe tutto l'elenco dei 2 euro. */
internal fun DenominationRow.matchesAllQuery(query: SearchQuery, inTaglioList: Boolean = false): Boolean =
    fits(query) && matchesWords(query.words, searchTexts(inTaglioList))

internal fun DenominationRow.fits(query: SearchQuery): Boolean =
    (query.series == null || query.series == seriesNumber) && (query.taglio == null || query.taglio == denomination.image.taglio)

internal fun DenominationRow.searchTexts(inTaglioList: Boolean): List<String> =
    countrySearchNames(paese) + seriesSearchNames() + if (inTaglioList) emptyList() else listOf(denomination.image.taglio)

/** Una pagina del catalogo che la ricerca nomina: sta sopra le monete trovate e il tocco la apre. */
sealed interface SearchShortcut {
    data class Country(val paese: String) : SearchShortcut
    data class Year(val year: Int, val joint: Boolean) : SearchShortcut
    data class Value(val taglio: String) : SearchShortcut
}

/** Oltre, la ricerca è ancora troppo vaga e le scorciatoie spingerebbero giù le monete. */
private const val MAX_SHORTCUTS = 4

/**
 * Le pagine nominate da [query]: il paese se tutte le parole che non sono un anno stanno nel suo nome, l'anno se è scritto
 * per intero (due se c'è anche l'emissione comune), il taglio se è scritto per intero.
 */
internal fun searchShortcuts(
    query: SearchQuery,
    /** Chiavi dei paesi, nell'ordine in cui mostrarli. */
    countries: List<String>,
    years: Set<SearchShortcut.Year> = emptySet(),
    tagli: List<String> = emptyList(),
): List<SearchShortcut> {
    val (numbers, names) = query.words.partition { it.length == 4 && it[0].isDigit() }
    return buildList {
        // Una lettera sola nominerebbe mezzo elenco.
        if (names.isNotEmpty() && names.any { it.length > 1 }) {
            countries.filter { paese -> countrySearchNames(paese).any { matchesWords(names, listOf(it)) } }
                .forEach { add(SearchShortcut.Country(it)) }
        }
        numbers.singleOrNull()?.toInt()?.let { year ->
            for (joint in listOf(false, true)) SearchShortcut.Year(year, joint).let { if (it in years) add(it) }
        }
        if (query.taglio in tagli) add(SearchShortcut.Value(query.taglio!!))
    }.take(MAX_SHORTCUTS)
}

/** La serie della riga come la si cerca: "Series 2" e "Serie 2", e il periodo. */
internal fun DenominationRow.seriesSearchNames(): List<String> = listOf(seriesLabel, "Series $seriesNumber", "Serie $seriesNumber")
