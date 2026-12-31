package com.michele.eurocoins.data

import com.michele.eurocoins.text.Texts
import java.util.TreeSet
import kotlin.math.abs
import kotlin.math.min

/** "Forse cercavi [text]?", per la ricerca [typed]: chi la mostra controlla che sia ancora quella scritta. */
data class SearchSuggestion(val typed: String, val text: String)

/** Sotto, le parole vicine sono troppe per sapere quale si voleva scrivere. */
private const val MIN_TYPED_WORD = 5

/** Da qui in su si perdonano due errori; prima uno. */
private const val LONG_WORD = 9

/** Le combinazioni da provare, se gli errori sono in più parole. Oltre, la ricerca è troppo vaga per indovinarla. */
private const val MAX_TRIES = 24

private val LETTERS = Regex("""[\p{L}\p{Mn}]+""")

/**
 * Quante lettere cambiano tra [one] e [other]: una in più, una in meno, una diversa o due vicine scambiate valgono 1. Oltre [max]
 * non interessa e dà `max + 1`.
 */
internal fun editDistance(one: String, other: String, max: Int): Int {
    if (abs(one.length - other.length) > max) return max + 1
    var beforeLast = IntArray(other.length + 1)
    var last = IntArray(other.length + 1) { it }
    for (i in 1..one.length) {
        val row = IntArray(other.length + 1)
        row[0] = i
        for (j in 1..other.length) {
            val same = one[i - 1] == other[j - 1]
            row[j] = min(min(row[j - 1], last[j]) + 1, last[j - 1] + if (same) 0 else 1)
            if (i > 1 && j > 1 && one[i - 1] == other[j - 2] && one[i - 2] == other[j - 1]) row[j] = min(row[j], beforeLast[j - 2] + 1)
        }
        if (row.min() > max) return max + 1
        beforeLast = last
        last = row
    }
    return min(last[other.length], max + 1)
}

/**
 * Le parole che l'app conosce, per capire un errore di battitura quando una ricerca non trova niente (2026-12-31).
 *
 * Si corregge solo una parola che non sta da nessuna parte, in nessuna lingua, e solo con una parola della lingua dell'app: il
 * suggerimento si deve capire. Con la stessa iniziale, che di rado si sbaglia: senza questa regola "gatto" diventava "patto".
 */
internal class SearchVocabulary(coins: List<Coin>, series: List<RegularIssueSeries>, language: String) {

    /** [word]: come sta scritta più spesso nei testi ("Leonardo"). [named]: sta in un titolo o nel nome di un paese. */
    private class Known(val key: String, val word: String, val named: Boolean, val count: Int)

    private val everywhere = TreeSet<String>()
    private val byInitial: Map<Char, List<Known>>

    init {
        val named = mutableListOf<String>()
        val described = mutableSetOf<String>()
        for (paese in (coins.map { it.paese } + series.map { it.paese }).distinct()) {
            (countryNameOrNull(paese) ?: paese).let { named += it }
            countrySearchNames(paese).forEach(::know)
        }
        for (coin in coins) {
            named += coin.displayTema()
            named += coin.commonNames?.inLanguage(language).orEmpty()
            coin.displayNotes()?.let { described += it }
            coin.searchTexts().forEach(::know)
        }
        for (one in series) for (image in one.immagini) {
            image.displayCoinDescription(one)?.let { described += it }
            image.descrizione?.let(::know)
        }
        coins.mapNotNull { it.noteStoriche }.distinct().forEach(::know)
        REGULAR_DENOMINATIONS.forEach(::know)
        // "serie 9" che non esiste non è un errore di battitura.
        know("series serie euro cent cents centesimi centesimo")

        val spellings = HashMap<String, HashMap<String, Int>>()
        val inNames = HashSet<String>()
        fun learn(text: String, isName: Boolean) {
            for (match in LETTERS.findAll(text)) {
                val key = match.value.forSearch()
                spellings.getOrPut(key) { HashMap() }.merge(match.value, 1, Int::plus)
                if (isName) inNames += key
            }
        }
        named.forEach { learn(it, true) }
        described.forEach { learn(it, false) }
        everywhere += spellings.keys
        byInitial = spellings.filterKeys { it.length >= MIN_TYPED_WORD - 1 }
            .map { (key, forms) -> Known(key, forms.maxWith(compareBy({ it.value }, { it.key })).key, key in inNames, forms.values.sum()) }
            .groupBy { it.key[0] }
    }

    private fun know(text: String) {
        everywhere += text.searchWords()
    }

    /** Anche solo l'inizio di una parola: la si sta ancora scrivendo. */
    private fun knows(word: String): Boolean = everywhere.ceiling(word)?.startsWith(word) == true

    /**
     * [typed] con le parole sbagliate corrette, o `null`. [words] sono le parole che la ricerca ha cercato davvero; [finds] dice se
     * un testo trova qualcosa. Vince la correzione con meno lettere cambiate, poi quella presa da un titolo; se ne restano due che
     * non sono la stessa parola al singolare e al plurale non si propone niente.
     */
    fun suggest(typed: String, words: List<String>, finds: (String) -> Boolean): SearchSuggestion? {
        val wrong = words.distinct().filter { !it[0].isDigit() && !knows(it) }
        if (wrong.isEmpty() || wrong.any { it.length < MIN_TYPED_WORD }) return null
        var tries = listOf<Pair<List<Known>, Int>>(emptyList<Known>() to 0)
        for (word in wrong) {
            val near = near(word)
            tries = tries.flatMap { (chosen, edits) -> near.map { (known, more) -> (chosen + known) to edits + more } }
            if (tries.isEmpty() || tries.size > MAX_TRIES) return null
        }
        fun corrected(chosen: List<Known>): String {
            val to = wrong.zip(chosen).toMap()
            return LETTERS.replace(typed.trim()) { match -> to[match.value.forSearch()]?.word ?: match.value }
        }
        val best = tries.groupBy({ it.second }, { it.first }).toSortedMap().values
            .firstNotNullOfOrNull { sameEdits -> sameEdits.filter { finds(corrected(it)) }.ifEmpty { null } } ?: return null
        val chosen = wrong.indices.map { i -> choose(best.map { it[i] }.distinct()) ?: return null }
        return if (chosen in best) SearchSuggestion(typed, corrected(chosen)) else null
    }

    private fun near(word: String): List<Pair<Known, Int>> {
        val max = if (word.length >= LONG_WORD) 2 else 1
        return byInitial[word[0]].orEmpty().map { it to editDistance(word, it.key, max) }.filter { it.second <= max }
    }

    private fun choose(among: List<Known>): Known? {
        val names = among.filter { it.named }.ifEmpty { among }
        val first = names.maxBy { it.count }
        return first.takeIf { names.all { sameWord(it.key, first.key) } }
    }
}

/** L'ultimo vocabolario preparato: si rifà solo se cambiano le monete o la lingua, o arrivano i testi tradotti. */
internal object SearchVocabularies {
    private class Built(val source: List<Any?>, val vocabulary: SearchVocabulary) {
        fun isFor(now: List<Any?>) = source.zip(now).all { (a, b) -> a === b }
    }

    private var last: Built? = null

    /** Una lista ristretta alle commemorative non ha le serie sottomano, e può farne a meno. */
    @Synchronized
    fun of(coins: List<Coin>, series: List<RegularIssueSeries> = emptyList()): SearchVocabulary {
        val language = Texts.language.value
        val source = listOf(coins, series, CoinTexts.loadedTexts, language)
        last?.takeIf { it.isFor(source) }?.let { return it.vocabulary }
        return SearchVocabulary(coins, series, language).also { last = Built(source, it) }
    }
}
