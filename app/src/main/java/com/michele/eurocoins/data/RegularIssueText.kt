package com.michele.eurocoins.data

import com.michele.eurocoins.R
import com.michele.eurocoins.text.str

/**
 * La frase standard della Commissione europea sul bordo esterno ("The coin's outer ring depicts the
 * 12 stars of the European flag."): identica in 7 serie su 41 (Andorra, Belgio, Lituania, Paesi
 * Bassi) e uguale su tutte le monete dell'Eurozona, quindi non dice niente su QUESTA serie.
 * Non tocca la frase belga "not in the outer ring" né quella spagnola sulle dodici stelle, che
 * hanno un'altra forma e un altro contenuto.
 */
private val OUTER_RING_BOILERPLATE =
    Regex("""\s*The coin['’]s outer ring depicts the 12 stars of the European flag\.""")

/**
 * La frase generica sul bordo del 2 euro: "2**" (o "2*") ripetuto sei volte, alternato dritto e
 * rovesciato, in tutte le sue forme di scrittura (con e senza virgolette e virgola, "The edge
 * lettering on the €2 coin is", "of the 2-euro coin is:", "In all series, ..."). Compare in 22 serie su
 * 41 ed e' la stessa su quasi tutte le monete: non dice niente della serie. Le iscrizioni SPECIFICHE
 * di un paese (Germania "EINIGKEIT UND RECHT UND FREIHEIT", Finlandia, Lettonia, Paesi Bassi...,
 * 12 serie) restano: sono parte dell'identita' della moneta, e qui non vengono toccate.
 */
private const val EDGE_SENTENCE =
    """(?:In (?:all|both) series, )?[Tt]he edge[- ]lettering(?: on the €2 coin| of the 2[- ]euro coin)? is:? """ +
        """[‘’'"]?2 ?\*{1,2}[‘’'"]?,? repeated six times, alternately """ +
        """(?:upright and inverted|from the bottom up and top down)\."""

/** Il caso "...; The edge-lettering ... inverted." in coda a un'altra frase (San Marino 2017): si lascia il punto. */
private val EDGE_LETTERING_TAIL = Regex("""\s*;\s*""" + EDGE_SENTENCE)

private val EDGE_LETTERING_BOILERPLATE = Regex("""\s*""" + EDGE_SENTENCE)

/**
 * Il conto delle serie in testa al testo italiano della BCE sul Vaticano: "cinque", ma dal 2026 sono sei e l'app le mostra tutte
 * (2026-12-28). Si toglie la frase invece di correggerne il numero, che metterebbe in bocca alla BCE parole nostre; il resto del
 * testo racconta una per una le prime cinque, e la card dice già "Sulle serie 1–5". In inglese la frase non c'è.
 */
private val VATICAN_SERIES_COUNT = Regex("""^Attualmente circolano \p{L}+ serie di monete della Città del Vaticano[^.]*\.\s*""")

/**
 * Descrizione della serie per la UI, senza la frase standard sull'anello esterno e senza quella
 * generica sul bordo del 2 euro, e senza il conto superato delle serie vaticane. Solo in visualizzazione: `descrizione` resta com'è nel dataset e
 * nel database, e l'asset non cambia (quindi nessun ripopolamento).
 */
fun RegularIssueSeries.displayDescription(): String = withOwnNote(
    (CoinTexts.of(this)?.text ?: descrizione)
        .replace(OUTER_RING_BOILERPLATE, "")
        .replace(EDGE_LETTERING_TAIL, ".")
        .replace(EDGE_LETTERING_BOILERPLATE, "")
        .trim()
        .replace(VATICAN_SERIES_COUNT, ""),
)

/** Dove comincia, nel testo sul Belgio (inglese e italiano), la frase sulla serie del 2014: la nostra va subito prima. */
private val BELGIUM_2014_SENTENCE = Regex("""(?= (?:As of|Nel) 2014\b)""")

/** Questa serie ha una frase NOSTRA dentro la descrizione: il credito sotto la card deve dirlo. Vedi [withOwnNote]. */
val RegularIssueSeries.hasOwnNote: Boolean get() = paese == "Belgio"

/**
 * Il Belgio (2026-12-26, richiesta del proprietario: "integrata con il resto della descrizione"): nel 2008 il re ha un ritratto
 * diverso e dal 2009 torna quello di prima, così altrove le serie sono quattro. Qui restano tre, con le loro chiavi. La frase sta
 * dove il testo parla della seconda serie, e in tutte e tre le serie perché il testo è lo stesso ("About series 1–3").
 */
private fun RegularIssueSeries.withOwnNote(text: String): String {
    if (!hasOwnNote || text.isEmpty()) return text
    val at = BELGIUM_2014_SENTENCE.find(text)?.range?.first ?: text.length
    return text.substring(0, at) + " " + str(R.string.belgium_series_note) + text.substring(at)
}

/**
 * Titolo della serie in UI: sempre "Series N", mai l'intestazione della fonte (`intestazioneRaw`:
 * "2022 – second series 1 and 2 euro coins", "Coat of arms / Leo XIV"...), lunga e disomogenea da
 * paese a paese. [number] è la posizione (1-based) della serie nella lista del paese, NON
 * `numeroSerieIpotesi`: quel campo raggruppa varianti minori sotto lo stesso numero (Belgio: 2002 e
 * 2008 sono entrambe "1") e può ripetersi, due serie si chiamavano entrambe "Series 1".
 */
fun seriesTitle(number: Int): String = str(R.string.series_title, number)

/** Primo anno di circolazione dell'euro: le monete datate 1999-2001 (Belgio, Francia...) non fanno partire una serie prima. */
private const val FIRST_CIRCULATION_YEAR = 2002

/** Periodo di una serie: [to] null = serie ancora aperta; [from] null = inizio non ricavabile dai dati. */
data class SeriesPeriod(val from: Int?, val to: Int?) {
    /** "2022 – 2023", "2005" se è un anno solo, "2024 – today" se aperta, null senza inizio. */
    val label: String?
        get() = when {
            from == null -> null
            to == null -> str(R.string.series_open, from.toString())
            to == from -> "$from"
            else -> "$from – $to"
        }
}

/**
 * Periodo di [series] dentro [allForCountry]. Inizio: il primo anno delle sue immagini (non prima
 * del 2002); senza immagini (il Vaticano 2026 fino alle foto CFN) l'anno dopo la fine della
 * serie precedente. Fine: se TUTTE le sue immagini hanno una fine esplicita, la più tarda; se
 * qualcuna è ancora aperta (Francia 2002: i 5 cent non sono mai cambiati) è la vigilia della serie
 * successiva, e senza successiva la serie è aperta. Stessa logica delle finestre di tempo di
 * [denominationsOf], che però lavora per singolo taglio.
 */
fun seriesPeriod(allForCountry: List<RegularIssueSeries>, series: RegularIssueSeries): SeriesPeriod {
    val ordered = allForCountry.sortedBy { it.ordineCronologico }
    fun start(s: RegularIssueSeries): Int? = s.immagini.mapNotNull { it.annoInizio }.minOrNull()?.coerceAtLeast(FIRST_CIRCULATION_YEAR)
    fun period(s: RegularIssueSeries): SeriesPeriod {
        val from = start(s) ?: ordered.lastOrNull { it.ordineCronologico < s.ordineCronologico }
            ?.let { previous -> period(previous).to?.plus(1) }
        val to = when {
            s.immagini.isEmpty() -> null
            s.immagini.all { it.annoFine != null } -> s.immagini.maxOf { it.annoFine!! }
            else -> ordered.firstOrNull { it.ordineCronologico > s.ordineCronologico && start(it) != null }
                ?.let { next -> start(next)!! - 1 }
        }
        return SeriesPeriod(from, to)
    }
    return period(series)
}

/**
 * Etichetta della card della descrizione: "About this series" se il paese ha una serie sola, "About series 6" se il testo è
 * solo di [series] tra tante (la card sta nella pagina del paese, dove "this" non direbbe quale), "About series 1–3" se lo stesso testo compare identico su più serie dello stesso paese (Belgio,
 * Francia, Spagna, Paesi Bassi, Vaticano 1-5, Monaco 1-2: la Commissione europea pubblica UN testo
 * per paese e la pipeline lo copia su ogni serie). Così il testo dice da sé di essere comune. I numeri
 * sono le posizioni (1-based) nella lista del paese, come nei titoli.
 */
fun seriesTextLabel(allForCountry: List<RegularIssueSeries>, series: RegularIssueSeries): String {
    val ordered = allForCountry.sortedBy { it.ordineCronologico }
    if (ordered.size < 2) return str(R.string.about_series)
    val numbers = numbersSharingText(ordered, series)
    return when {
        numbers.size < 2 -> str(R.string.about_series_one, ordered.indexOf(series) + 1)
        numbers.areConsecutive() -> str(R.string.about_series_range, numbers.first(), numbers.last())
        else -> str(R.string.about_series_list, numbers.joinToString(", "))
    }
}

/** Le posizioni (1-based) delle serie con lo stesso testo di [series]. */
private fun numbersSharingText(ordered: List<RegularIssueSeries>, series: RegularIssueSeries): List<Int> {
    val text = series.displayDescription()
    return ordered.mapIndexedNotNull { index, s -> (index + 1).takeIf { s.displayDescription() == text } }
}

private fun List<Int>.areConsecutive(): Boolean = zipWithNext().all { (a, b) -> b == a + 1 }

/**
 * Le serie di cui mostrare la descrizione nella pagina del paese, una per ogni testo diverso (oggi al massimo due per paese): un
 * testo comune a più serie compare una volta sola, con l'etichetta di [seriesTextLabel].
 */
fun seriesWithDistinctTexts(allForCountry: List<RegularIssueSeries>): List<RegularIssueSeries> =
    allForCountry.sortedBy { it.ordineCronologico }.filter { it.displayDescription().isNotBlank() }.distinctBy { it.displayDescription() }

/** La fonte di una o più descrizioni: [label] è "Text", o "Series 1–5" quando nella pagina ce n'è più di una; [url] null = senza link. */
data class SeriesTextCredit(val label: String, val source: String, val url: String?)

/**
 * Le fonti delle descrizioni di un paese, da mettere tutte insieme in fondo alla pagina (richiesta del proprietario: in mezzo
 * spezzavano le schede). Lì una fonte non sta più sotto il suo testo, quindi l'etichetta dice di quali serie parla. Due testi
 * dalla stessa pagina (San Marino) sono una fonte sola.
 */
fun seriesTextCredits(allForCountry: List<RegularIssueSeries>): List<SeriesTextCredit> {
    val ordered = allForCountry.sortedBy { it.ordineCronologico }
    val bySource = seriesWithDistinctTexts(ordered).groupBy { it.displayTextSource() to it.textSourceUrl() }
    return bySource.map { (source, series) ->
        val numbers = series.flatMap { numbersSharingText(ordered, it) }.sorted()
        val label = when {
            bySource.size == 1 -> str(R.string.credit_text_label)
            numbers.size > 1 && numbers.areConsecutive() -> str(R.string.series_title, "${numbers.first()}–${numbers.last()}")
            else -> str(R.string.series_title, numbers.joinToString(", "))
        }
        SeriesTextCredit(label, source.first, source.second)
    }
}

/**
 * A-capo e righe vuote tra paragrafi: 163 testi dei tagli su 295 (BCE) sono scritti a paragrafi
 * separati da `\n\n`. Nella card a 4 righe di `NotesCard` la quarta riga cadeva spesso sulla riga
 * vuota e l'ellissi restava da sola ("…" su una riga), con uno spazio morto nel testo; le note
 * commemorative sono invece un unico blocco. Si uniscono i paragrafi con uno spazio: leggono bene
 * come prosa giustificata (nessun elenco: verificato su tutti i testi).
 */
private val LINE_BREAKS = Regex("""\s*[\r\n]+\s*""")

/**
 * Descrizione del singolo taglio ("About this coin") che finisce sempre con un punto. I testi
 * Numista, scritti da utenti, spesso si fermano senza ("…the twelve stars of Europe": 124 su 303
 * nell'export completo) e uno della BCE finisce con una parentesi: in una card di testo giustificato
 * la frase tronca sembra un errore. Si aggiunge il punto solo dove manca ".", "!" o "?" (anche se
 * seguito da una chiusura di virgolette o parentesi: `."` e `.)` sono già a posto); null se il taglio
 * non ha testo. Solo in visualizzazione, il dato resta com'è. [owner] è la serie che contiene l'immagine: serve a trovare la
 * traduzione.
 */
fun RegularIssueImage.displayCoinDescription(owner: RegularIssueSeries? = null): String? {
    val text = (owner?.let { CoinTexts.of(it, taglio)?.text } ?: descrizione)?.replace(LINE_BREAKS, " ")?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val closers = "\"”’)"
    val core = text.trimEnd { it in closers }
    return if (core.isNotEmpty() && core.last() in ".!?") text else "$text."
}
