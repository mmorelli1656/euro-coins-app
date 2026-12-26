package com.michele.eurocoins.data

import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import java.util.Locale

/**
 * Nome leggibile di una fonte dati nei crediti: `fonteDati` arriva dalla pipeline come slug
 * (`ec_national_sides`, `ecb`...) e finiva a schermo così com'era in maiuscolo. Valore sconosciuto:
 * lo slug in maiuscolo, per notarlo e aggiungere una riga qui.
 */
fun displaySourceName(fonte: String): String = when (fonte.lowercase(Locale.ENGLISH)) {
    "ecb" -> str(R.string.source_ecb)
    "bcl" -> "BCL"
    "ec_national_sides" -> str(R.string.source_ec)
    "vaticanstate_cfn" -> str(R.string.source_vatican)
    "monaco_tribune" -> "Monaco Tribune"
    // Commemorative 2026 che la BCE non ha ancora pubblicato: banca centrale/zecca/ministero del paese.
    "emittente_nazionale" -> str(R.string.source_national)
    "eurlex_notice" -> str(R.string.source_eurlex)
    else -> fonte.uppercase(Locale.ENGLISH)
}

/** Fonte del testo introduttivo della serie, mostrato nella schermata del paese: una traduzione viene dalla BCE o, se l'abbiamo fatta noi, ha la fonte dell'originale. */
fun RegularIssueSeries.displayTextSource(): String =
    displaySourceName(CoinTexts.of(this)?.source?.takeIf { it == "ecb" } ?: fonteDati)

/** Una foto dal sito del CFN, l'ufficio numismatico vaticano: dove la BCE non ha ancora la sua (eccezione del 2026-12-26). */
fun isCfnPhoto(url: String?): Boolean = url?.startsWith("https://www.cfn.va/") == true

/**
 * Fonte della FOTO di una commemorativa. Quasi sempre è [Coin.fonteDati]; le vaticane del CFN hanno testo e tiratura della
 * BCE. Si ricava dall'indirizzo: `fonteDati` fa parte della chiave della moneta, e una colonna in più vorrebbe una migrazione.
 */
fun Coin.imageSource(): String = if (isCfnPhoto(urlImmagineFonte)) "vaticanstate_cfn" else fonteDati

/** Pagina del type Numista, per il link accanto al N#. */
fun numistaUrl(numistaId: Int): String = "https://en.numista.com/$numistaId"
