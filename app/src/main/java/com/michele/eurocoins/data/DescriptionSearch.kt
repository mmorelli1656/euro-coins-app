package com.michele.eurocoins.data

import java.util.BitSet

/** Sotto, una parola è un articolo, una preposizione o l'inizio di una parola che si sta ancora scrivendo. */
private const val MIN_DESCRIPTION_WORD = 4

/**
 * Le parole delle descrizioni, per trovare una moneta da ciò che ci si vede sopra ("cavallo") e non solo dal titolo (2026-12-28).
 *
 * Una parola che sta in più di un testo ogni [commonShare] non distingue niente ("stelle", "moneta", "zecca") e non si cerca. Le
 * parole di tutte le lingue stanno insieme, come per i titoli. [countries] sono le parole dei nomi dei paesi.
 *
 * Per parola e non per testo: a ogni lettera si scorrono qualche migliaio di parole diverse invece di 1200 descrizioni.
 */
internal class DescriptionIndex<K>(texts: Map<K, List<String>>, private val countries: Set<String>, commonShare: Int) {
    private val keys = texts.keys.toList()
    private val limit = keys.size / commonShare
    private val byWord = HashMap<String, BitSet>().apply {
        texts.values.forEachIndexed { i, versions ->
            for (text in versions) for (word in text.searchWords()) if (word.length >= MIN_DESCRIPTION_WORD) getOrPut(word) { BitSet() }.set(i)
        }
    }

    private fun textsWith(word: String): BitSet = BitSet().apply { for ((known, at) in byWord) if (known.startsWith(word)) or(at) }

    /**
     * Cosa cercare di [words], o `null` se nelle descrizioni non c'è niente da cercare. Un numero e il nome di un paese valgono
     * solo nel titolo, nel paese e nell'anno: "italia 2014" non deve trovare chi l'Italia la nomina soltanto.
     */
    fun search(words: List<String>): DescriptionSearch<K>? {
        val (exact, loose) = words.partition { it[0].isDigit() || it in countries }
        // Corta o comune non si pretende: "moneta con cavallo" cerca il cavallo. Una parola che non c'è da nessuna parte sì.
        val tooVague = mutableSetOf<String>()
        val found = mutableMapOf<String, Set<K>>()
        for (word in loose.toSet()) {
            val at = if (word.length < MIN_DESCRIPTION_WORD) null else textsWith(word)
            if (at == null || at.cardinality() > limit) tooVague += word
            else found[word] = keys.filterIndexedTo(mutableSetOf()) { i, _ -> at[i] }
        }
        return if (found.values.all { it.isEmpty() }) null else DescriptionSearch(words, exact.toSet(), found, tooVague)
    }
}

internal class DescriptionSearch<K>(
    private val words: List<String>,
    private val exact: Set<String>,
    private val found: Map<String, Set<K>>,
    private val tooVague: Set<String>,
) {
    /** Ogni parola sta nei [texts] di sempre (titolo, paese, anno) o nella descrizione [key], e almeno una solo in questa. */
    fun matches(key: K, texts: () -> List<String>): Boolean {
        // Quasi nessuna passa di qui: i testi di sempre si preparano solo per quelle poche.
        if (found.values.none { key in it }) return false
        val named = texts()
        var described = false
        for (word in words) {
            if (matchesWords(listOf(word), named)) continue
            if (word in exact) return false
            if (key in found[word].orEmpty()) described = true else if (word !in tooVague) return false
        }
        return described
    }
}

/**
 * Gli indici dei due cataloghi: si preparano una volta, in sottofondo quando si apre un catalogo, e di nuovo solo se cambiano le
 * monete o arrivano i testi tradotti.
 */
internal object DescriptionIndexes {
    /** Un decimo delle descrizioni: "ritratto" e "stemma" si cercano, "marchio" e "unione" no. */
    private const val COMMON_COIN_WORD = 10

    /** Un quinto: qui un soggetto vale spesso per otto tagli, e "stemma" sta in uno su cinque. */
    private const val COMMON_REGULAR_WORD = 5

    private class Built<K>(val source: Any, val texts: Any?, val index: DescriptionIndex<K>)

    private var coins: Built<String>? = null
    private var regular: Built<String>? = null

    @Synchronized
    fun ofCoins(all: List<Coin>): DescriptionIndex<String> {
        val texts = CoinTexts.loadedTexts
        coins?.takeIf { it.source === all && it.texts === texts }?.let { return it.index }
        // La chiave è il testo: le emissioni comuni hanno lo stesso in ogni paese, e contano una volta.
        val byText = HashMap<String, List<String>>()
        for (coin in all) coin.noteStoriche?.let { byText[it] = byText[it].orEmpty().ifEmpty { listOf(it) } + CoinTexts.notesOf(coin) }
        return DescriptionIndex(byText, countryWords(all.map { it.paese }), COMMON_COIN_WORD).also { coins = Built(all, texts, it) }
    }

    /** Solo il testo del singolo taglio: quello della serie vale per tutti e otto, e li farebbe uscire tutti. */
    @Synchronized
    fun ofRegular(all: List<RegularIssueSeries>): DescriptionIndex<String> {
        val texts = CoinTexts.loadedTexts
        regular?.takeIf { it.source === all && it.texts === texts }?.let { return it.index }
        val byKey = all.flatMap { series ->
            series.immagini.map { descriptionKey(series, it.taglio) to listOfNotNull(it.descrizione) + CoinTexts.descriptionsOf(series, it.taglio) }
        }.toMap()
        return DescriptionIndex(byKey, countryWords(all.map { it.paese }), COMMON_REGULAR_WORD).also { regular = Built(all, texts, it) }
    }

    private fun countryWords(countries: List<String>): Set<String> =
        countries.distinct().flatMap { countrySearchNames(it) }.flatMap { it.searchWords() }.toSet()
}

private fun descriptionKey(series: RegularIssueSeries, taglio: String) = "${series.paese}|${series.ordineCronologico}|$taglio"

/** Prima le monete trovate nei testi di sempre, nel loro ordine, poi le altre, trovate solo nella descrizione. */
internal data class Found<T>(val named: List<T>, val described: List<T>) {
    val all: List<T> get() = named + described
}

internal fun findCoins(among: List<Coin>, query: SearchQuery, index: () -> DescriptionIndex<String>): Found<Coin> {
    val named = among.filter { it.matchesQuery(query) }
    if (!query.fitsCommemorative) return Found(named, emptyList())
    val search = query.words.takeIf { it.isNotEmpty() }?.let { index().search(it) } ?: return Found(named, emptyList())
    return Found(named, among.filter { coin -> coin.noteStoriche?.let { search.matches(it, coin::searchTexts) } == true && !coin.matchesQuery(query) })
}

/** [inTaglioList]: come in [matchesAllQuery]. */
internal fun findRows(among: List<DenominationRow>, query: SearchQuery, inTaglioList: Boolean = false, index: () -> DescriptionIndex<String>): Found<DenominationRow> {
    val named = among.filter { it.matchesAllQuery(query, inTaglioList) }
    val search = query.words.takeIf { it.isNotEmpty() }?.let { index().search(it) } ?: return Found(named, emptyList())
    return Found(
        named,
        among.filter { row ->
            row.fits(query) && search.matches(descriptionKey(row.denomination.series, row.denomination.image.taglio)) { row.searchTexts(inTaglioList) } &&
                !row.matchesAllQuery(query, inTaglioList)
        },
    )
}
