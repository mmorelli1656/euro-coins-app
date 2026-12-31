package com.michele.eurocoins.data

import com.michele.eurocoins.R
import com.michele.eurocoins.text.str

/**
 * Una voce dell'elenco anni del pannello di collezione: un anno, più la varietà quando quell'anno
 * ne offre una ([VARIETY_EFS], Grecia 2002). La varietà è una VOCE A PARTE e non un'opzione dentro
 * l'anno: il 2002 greco di Atene e il 2002 EFS sono due monete diverse che l'utente può avere
 * entrambe (stessa chiave di [RegularCollectionItem]), e come voci distinte il pannello resta
 * quello delle commemorative, tre card per finitura, senza un controllo in più.
 */
data class YearOption(val year: Int, val variety: String = "") {
    val label: String
        get() = when {
            year == NO_YEAR -> str(R.string.no_year)
            variety.isEmpty() -> year.toString()
            else -> "$year · ${varietyName(variety)}"
        }
}

private fun varietyName(code: String): String = if (code == VARIETY_EFS) str(R.string.efs_variety) else code

/** Primo anno dell'elenco quando il dato non c'è (asset vecchio): l'ingresso nell'euro. */
private const val FALLBACK_START_YEAR = 2002

/**
 * Anni tra cui l'utente sceglie, in ordine crescente: dal primo anno del taglio nella serie fino
 * all'ultimo (o all'anno corrente se la serie è aperta), con la voce EFS subito dopo il 2002
 * greco. Include anche gli anni GIÀ in collezione fuori da quell'intervallo ([owned]), per non
 * perdere voci salvate prima che l'anno fosse una scelta. Il range viene dalla serie, non dalle
 * tirature: dove il taglio non fu coniato in un anno (es. alcuni cent) la voce c'è comunque, è il
 * prezzo di non dipendere da Numista (assente dall'asset pubblico).
 */
fun regularYearOptions(
    series: RegularIssueSeries,
    image: RegularIssueImage,
    owned: Collection<YearOption>,
    currentYear: Int,
): List<YearOption> {
    val start = image.annoInizio ?: FALLBACK_START_YEAR
    val end = maxOf(minOf(image.annoFine ?: currentYear, currentYear), start)
    val options = (start..end).flatMap { year ->
        val variety = series.varietyFor(image.taglio, year)
        listOfNotNull(YearOption(year), variety?.let { YearOption(year, it.code) })
    }
    return (options + owned).distinct().sortedWith(compareBy({ it.year }, { it.variety }))
}

/**
 * L'anno su cui si apre il pannello: quello già indicato ([asked], nella scheda della moneta) o il primo in collezione.
 * `null` = nessuno, lo sceglie l'utente, anche se la serie ha un anno solo (2026-12-31): fino ad allora era già scelto il primo
 * anno della serie, e chi non lo guardava registrava una moneta del 2002 che non aveva.
 */
fun openingYear(options: List<YearOption>, asked: YearOption?, owned: Collection<YearOption>): YearOption? =
    asked?.takeIf { it in options } ?: options.firstOrNull { it in owned }

/** Testo breve di un anno nei chip e nelle etichette: "2008", "2002 EFS" per la varietà, "No year" per la voce senza anno. */
fun YearOption.chipLabel(): String = when {
    year == NO_YEAR -> str(R.string.no_year)
    variety.isEmpty() -> "$year"
    else -> "$year $variety"
}
