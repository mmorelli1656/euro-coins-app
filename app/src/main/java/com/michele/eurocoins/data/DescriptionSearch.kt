package com.michele.eurocoins.data

import com.michele.eurocoins.text.Texts
import java.util.BitSet

/** Sotto, una parola è un articolo, una preposizione o l'inizio di una parola che si sta ancora scrivendo. */
private const val MIN_DESCRIPTION_WORD = 4

private const val VOWELS = "aeio"

/** Le coppie di vocali finali che fanno singolare e plurale: porta/porte, porto/porti, nave/navi, stemma/stemmi. Mai o/a: "colomba" non è Colombo. */
private val PLURAL_ENDINGS = setOf("ae", "io", "ei", "ai", "ie", "oi", "ea", "ia")

/**
 * La stessa parola, al singolare o al plurale: "nave" e "navi", "barca" e "barche", "edificio" e "edifici", "ship" e "ships". Una
 * regola sola per le due lingue, senza dizionario: i plurali irregolari ("uomo" e "uomini") restano fuori.
 */
internal fun sameWord(one: String, other: String): Boolean {
    if (one == other) return true
    val (short, long) = if (one.length <= other.length) one to other else other to one
    if (long == short + "s" || long == short + "es" || (short.endsWith("y") && long == short.dropLast(1) + "ies")) return true
    if (short.last() !in VOWELS || long.last() !in VOWELS) return false
    val stem = short.dropLast(1)
    return when (long.length) {
        short.length -> long.dropLast(1) == stem && "${short.last()}${long.last()}" in PLURAL_ENDINGS
        // edificio/edifici, barca/barche, spiaggia/spiagge.
        short.length + 1 -> long == short + "o" && short.last() == 'i' ||
            long.dropLast(1) == stem + "h" && "${short.last()}${long.last()}" in PLURAL_ENDINGS ||
            long == stem + "ia" && short.last() == 'e'
        else -> false
    }
}

/**
 * Le parole delle descrizioni, per trovare una moneta da ciò che ci si vede sopra ("cavallo") e non solo dal titolo (2026-12-28).
 *
 * Dal 2026-12-31 i [texts] sono solo quelli che l'app mostra, nella sua lingua: di ogni moneta trovata si fa vedere la frase, e
 * dev'essere nel testo che si legge aprendola.
 *
 * Una parola che sta in più di un testo ogni [commonShare] non distingue niente ("stelle", "moneta", "zecca") e non si cerca.
 * [countries] sono le parole dei nomi dei paesi.
 *
 * Per parola e non per testo: a ogni lettera si scorrono qualche migliaio di parole diverse invece di 600 descrizioni.
 */
internal class DescriptionIndex<K>(private val texts: Map<K, String>, private val countries: Set<String>, commonShare: Int) {
    private val keys = texts.keys.toList()
    private val limit = keys.size / commonShare
    private val byWord = HashMap<String, BitSet>().apply {
        texts.values.forEachIndexed { i, text ->
            for (word in text.searchWords()) if (word.length >= MIN_DESCRIPTION_WORD) getOrPut(word) { BitSet() }.set(i)
        }
    }

    /**
     * Le parole delle descrizioni che rispondono a [word]. Se è una parola intera, solo quella, al singolare e al plurale: "nave"
     * non è "navegação", "ship" non è "shipping". Se non lo è la si sta ancora scrivendo e vale l'inizio: "cava" trova "cavallo".
     */
    private fun formsOf(word: String): Set<String> =
        byWord.keys.filterTo(mutableSetOf()) { sameWord(it, word) }.ifEmpty { byWord.keys.filterTo(mutableSetOf()) { it.startsWith(word) } }

    /**
     * Cosa cercare di [words], o `null` se nelle descrizioni non c'è niente da cercare. Un numero e il nome di un paese valgono
     * solo nel titolo, nel paese e nell'anno: "italia 2014" non deve trovare chi l'Italia la nomina soltanto.
     */
    fun search(words: List<String>): DescriptionSearch<K>? {
        val (exact, loose) = words.partition { it[0].isDigit() || it in countries }
        // Corta o comune non si pretende: "moneta con cavallo" cerca il cavallo. Una parola che non c'è da nessuna parte sì.
        val tooVague = mutableSetOf<String>()
        val found = mutableMapOf<String, FoundWord<K>>()
        for (word in loose.toSet()) {
            val forms = if (word.length < MIN_DESCRIPTION_WORD) emptySet() else formsOf(word)
            val at = BitSet().apply { for (form in forms) or(byWord.getValue(form)) }
            if (word.length < MIN_DESCRIPTION_WORD || at.cardinality() > limit) tooVague += word
            else found[word] = FoundWord(forms, keys.filterIndexedTo(mutableSetOf()) { i, _ -> at[i] })
        }
        return if (found.values.all { it.keys.isEmpty() }) null else DescriptionSearch(words, exact.toSet(), found, tooVague, texts)
    }
}

/** Una parola cercata: come è scritta nelle descrizioni ([forms]) e in quali sta ([keys]). */
internal class FoundWord<K>(val forms: Set<String>, val keys: Set<K>)

internal class DescriptionSearch<K>(
    private val words: List<String>,
    private val exact: Set<String>,
    private val found: Map<String, FoundWord<K>>,
    private val tooVague: Set<String>,
    private val texts: Map<K, String>,
) {
    /** Ogni parola sta nei [named] di sempre (titolo, paese, anno) o nella descrizione [key], e almeno una solo in questa. */
    fun matches(key: K, named: () -> List<String>): Boolean {
        // Quasi nessuna passa di qui: i testi di sempre si preparano solo per quelle poche.
        if (found.values.none { key in it.keys }) return false
        val texts = named()
        var described = false
        for (word in words) {
            if (matchesWords(listOf(word), texts)) continue
            if (word in exact) return false
            if (key in found[word]?.keys.orEmpty()) described = true else if (word !in tooVague) return false
        }
        return described
    }

    /** La frase della descrizione [key] con le parole che i [named] non hanno: il motivo per cui la moneta è stata trovata. */
    fun excerpt(key: K, named: List<String>): Excerpt? {
        val forms = found.filter { (word, at) -> key in at.keys && !matchesWords(listOf(word), named) }.values.flatMapTo(mutableSetOf()) { it.forms }
        return texts[key]?.let { excerptOf(it, forms) }
    }
}

/** Una frase di una descrizione, com'è scritta, e dove stanno le parole cercate ([marks]). */
data class Excerpt(val text: String, val marks: List<IntRange>)

/**
 * Dove finisce una frase: un punto dopo una parola vera (non "S. Marco", "a.C.", "A.H.") e prima di una maiuscola.
 */
private val SENTENCE_END = Regex("""(?<=(?:\p{Ll}{3}|[)”"’\d])[.!?;]|[.!?][)”"’])\s+(?=[\p{Lu}“"‘'(\d])""")
private val RAW_WORD = Regex("""[\p{L}\p{Mn}]+""")
private val SPACES = Regex("""\s+""")

/** La frase di [text] con più parole diverse tra le [forms] (già come le dà [forSearch]), la prima a parità; `null` se non ce n'è. */
internal fun excerptOf(text: String, forms: Set<String>): Excerpt? =
    text.split(SENTENCE_END).map { raw ->
        val sentence = raw.replace(SPACES, " ").trim()
        Excerpt(sentence, RAW_WORD.findAll(sentence).filter { it.value.forSearch() in forms }.map { it.range }.toList())
    }.filter { it.marks.isNotEmpty() }.maxByOrNull { it.marks.map { at -> it.text.substring(at).forSearch() }.distinct().size }

/**
 * La frase da poco prima della parola, perché questa cada nelle prime righe: [before] caratteri, che diventano [atEnd] se dopo la
 * parola la frase finisce subito. Si taglia tra una parola e l'altra, con "…" davanti; in fondo ci pensa chi la disegna.
 */
internal fun Excerpt.startingNear(before: Int, atEnd: Int): Excerpt {
    val mark = marks.first()
    val lead = if (text.length - mark.last - 1 < atEnd - before) atEnd else before
    if (mark.first <= lead) return this
    val space = text.indexOf(' ', mark.first - lead)
    val start = if (space in 0 until mark.first) space + 1 else mark.first
    val shift = 1 - start
    return Excerpt("…" + text.substring(start), marks.map { it.first + shift..it.last + shift })
}

/**
 * Gli indici dei due cataloghi: si preparano una volta, in sottofondo quando si apre un catalogo, e di nuovo solo se cambiano le
 * monete o la lingua dell'app, o arrivano i testi tradotti.
 */
internal object DescriptionIndexes {
    /** Un nono delle descrizioni: "stemma", con "stemmi", si cerca; "ritratto", "marchio" e "unione" no. */
    private const val COMMON_COIN_WORD = 9

    /** Un quinto: qui un soggetto vale spesso per otto tagli, e "stemma" sta in uno su cinque. */
    private const val COMMON_REGULAR_WORD = 5

    private class Built<K>(val source: Any, val texts: Any?, val language: String, val index: DescriptionIndex<K>) {
        fun isFor(all: Any, texts: Any?, language: String) = source === all && this.texts === texts && this.language == language
    }

    private var coins: Built<String>? = null
    private var regular: Built<String>? = null

    @Synchronized
    fun ofCoins(all: List<Coin>): DescriptionIndex<String> {
        val texts = CoinTexts.loadedTexts
        val language = Texts.language.value
        coins?.takeIf { it.isFor(all, texts, language) }?.let { return it.index }
        // La chiave è il testo: le emissioni comuni hanno lo stesso in ogni paese, e contano una volta.
        val byText = all.mapNotNull { it.displayNotes() }.associateWith { it }
        return DescriptionIndex(byText, countryWords(all.map { it.paese }), COMMON_COIN_WORD).also { coins = Built(all, texts, language, it) }
    }

    /** Solo il testo del singolo taglio: quello della serie vale per tutti e otto, e li farebbe uscire tutti. */
    @Synchronized
    fun ofRegular(all: List<RegularIssueSeries>): DescriptionIndex<String> {
        val texts = CoinTexts.loadedTexts
        val language = Texts.language.value
        regular?.takeIf { it.isFor(all, texts, language) }?.let { return it.index }
        val byKey = all.flatMap { series ->
            series.immagini.mapNotNull { image -> image.displayCoinDescription(series)?.let { descriptionKey(series, image.taglio) to it } }
        }.toMap()
        return DescriptionIndex(byKey, countryWords(all.map { it.paese }), COMMON_REGULAR_WORD).also { regular = Built(all, texts, language, it) }
    }

    private fun countryWords(countries: List<String>): Set<String> =
        countries.distinct().flatMap { countrySearchNames(it) }.flatMap { it.searchWords() }.toSet()
}

private fun descriptionKey(series: RegularIssueSeries, taglio: String) = "${series.paese}|${series.ordineCronologico}|$taglio"

/** Prima le monete trovate nei testi di sempre, nel loro ordine, poi le altre, trovate solo nella descrizione: di queste [why] dà la frase. */
internal class Found<T>(val named: List<T>, val described: List<T> = emptyList(), private val why: (T) -> Excerpt? = { null }) {
    val all: List<T> get() = named + described

    fun excerpts(): Map<T, Excerpt> = described.mapNotNull { item -> why(item)?.let { item to it } }.toMap()
}

internal fun findCoins(among: List<Coin>, query: SearchQuery, index: () -> DescriptionIndex<String>): Found<Coin> {
    val named = among.filter { it.matchesQuery(query) }
    if (!query.fitsCommemorative) return Found(named)
    val search = query.words.takeIf { it.isNotEmpty() }?.let { index().search(it) } ?: return Found(named)
    return Found(
        named,
        among.filter { coin -> coin.displayNotes()?.let { search.matches(it, coin::searchTexts) } == true && !coin.matchesQuery(query) }.dedicatedFirst(),
    ) { coin -> coin.displayNotes()?.let { search.excerpt(it, coin.searchTexts()) } }
}

/**
 * Le emissioni comuni in fondo, il resto nell'ordine che aveva: hanno lo stesso testo in ogni paese, e una parola di passaggio
 * ("il commercio (nave)", 2012) metteva diciotto monete davanti alle tre con una nave vera.
 */
internal fun List<Coin>.dedicatedFirst(): List<Coin> = sortedBy { it.emissioneComune }

/** [inTaglioList]: come in [matchesAllQuery]. */
internal fun findRows(among: List<DenominationRow>, query: SearchQuery, inTaglioList: Boolean = false, index: () -> DescriptionIndex<String>): Found<DenominationRow> {
    val named = among.filter { it.matchesAllQuery(query, inTaglioList) }
    val search = query.words.takeIf { it.isNotEmpty() }?.let { index().search(it) } ?: return Found(named)
    return Found(
        named,
        among.filter { row ->
            row.fits(query) && search.matches(row.descriptionKey) { row.searchTexts(inTaglioList) } && !row.matchesAllQuery(query, inTaglioList)
        },
    ) { row -> search.excerpt(row.descriptionKey, row.searchTexts(inTaglioList)) }
}

private val DenominationRow.descriptionKey: String get() = descriptionKey(denomination.series, denomination.image.taglio)
