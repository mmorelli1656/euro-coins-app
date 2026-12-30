package com.michele.eurocoins.data

import com.michele.eurocoins.R
import com.michele.eurocoins.text.Texts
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
    // Fonti ufficiali delle tirature: le sigle le scrive la pipeline (mintage_corrections.py), l'indirizzo sta in mintageSourceUrl.
    "gazzetta_ufficiale" -> "Gazzetta Ufficiale"
    "ipzs" -> "IPZS"
    "muenze_deutschland" -> "Münze Deutschland"
    "bundesbank" -> "Deutsche Bundesbank"
    "latvijas_banka" -> "Latvijas Banka"
    "central_bank_malta" -> str(R.string.source_malta)
    "incm" -> "INCM"
    "san_marino_decree" -> str(R.string.source_san_marino)
    "dfn_san_marino" -> "DFN San Marino"
    else -> fonte.uppercase(Locale.ENGLISH)
}

/**
 * Fonte del testo introduttivo della serie, mostrato nella schermata del paese: in inglese quasi sempre la Commissione europea,
 * tradotto quasi sempre la BCE, che ha le sue pagine in ogni lingua. Una traduzione fatta da noi ha la fonte dell'originale.
 */
private val RegularIssueSeries.textSource: String get() = CoinTexts.of(this)?.source?.takeIf { it == "ecb" } ?: fonteDati

fun RegularIssueSeries.displayTextSource(): String = displaySourceName(textSource)

/**
 * La pagina da cui viene davvero il testo mostrato, null se non la conosciamo (mai un indirizzo indovinato). Verificate tutte il
 * 2026-12-28: si aprono, parlano di quel paese e contengono il nostro testo. BCL, CFN e Monaco Tribune hanno solo l'inglese.
 */
fun RegularIssueSeries.textSourceUrl(): String? = when (textSource) {
    "ecb" -> COUNTRY_PAGES[paese]?.let { "https://www.ecb.europa.eu/euro/coins/html/${it.ecb}.${Texts.language.value}.html" }
    "ec_national_sides" -> COUNTRY_PAGES[paese]?.let {
        "https://economy-finance.ec.europa.eu/euro/euro-coins-and-notes/euro-coins/national-sides-euro-coins/${it.ec}_en"
    }
    "vaticanstate_cfn" -> "https://www.cfn.va/en/numismatics/1170-euro-coin-set-bu-2026.html"
    "bcl" -> "https://www.bcl.lu/en/Banknotes-and-Coins/billets_pieces/car_pieces/nouvelles-faces/index.html"
    "monaco_tribune" -> "https://www.monaco-tribune.com/en/2025/10/new-coins-for-the-20th-anniversary-of-prince-albert-iis-reign/"
    else -> null
}

/** Come si chiama la pagina di un paese sul sito della BCE ([ecb]) e della Commissione europea ([ec]). */
private class CountryPage(val ecb: String, val ec: String)

/** I codici BCE non sono sempre quelli ISO: Estonia "et", Slovenia "sl", Monaco "mo", Grecia "gr". */
private val COUNTRY_PAGES = mapOf(
    "Andorra" to CountryPage("ad", "andorra"),
    "Austria" to CountryPage("at", "austria"),
    "Belgio" to CountryPage("be", "belgium"),
    "Bulgaria" to CountryPage("bg", "bulgaria"),
    "Cipro" to CountryPage("cy", "cyprus"),
    "Città del Vaticano" to CountryPage("va", "vatican-city"),
    "Croazia" to CountryPage("hr", "croatia"),
    "Estonia" to CountryPage("et", "estonia"),
    "Finlandia" to CountryPage("fi", "finland"),
    "Francia" to CountryPage("fr", "france"),
    "Germania" to CountryPage("de", "germany"),
    "Grecia" to CountryPage("gr", "greece"),
    "Irlanda" to CountryPage("ie", "ireland"),
    "Italia" to CountryPage("it", "italy"),
    "Lettonia" to CountryPage("lv", "latvia"),
    "Lituania" to CountryPage("lt", "lithuania"),
    "Lussemburgo" to CountryPage("lu", "luxembourg"),
    "Malta" to CountryPage("mt", "malta"),
    "Monaco" to CountryPage("mo", "monaco"),
    "Paesi Bassi" to CountryPage("nl", "netherlands"),
    "Portogallo" to CountryPage("pt", "portugal"),
    "San Marino" to CountryPage("sm", "san-marino"),
    "Slovacchia" to CountryPage("sk", "slovakia"),
    "Slovenia" to CountryPage("sl", "slovenia"),
    "Spagna" to CountryPage("es", "spain"),
)

/** Una foto dal sito del CFN, l'ufficio numismatico vaticano: dove la BCE non ha ancora la sua (eccezione del 2026-12-26). */
fun isCfnPhoto(url: String?): Boolean = url?.startsWith("https://www.cfn.va/") == true

/**
 * Fonte della FOTO di una commemorativa. Quasi sempre è [Coin.fonteDati]; le vaticane del CFN hanno testo e tiratura della
 * BCE. Si ricava dall'indirizzo: `fonteDati` fa parte della chiave della moneta, e una colonna in più vorrebbe una migrazione.
 */
fun Coin.imageSource(): String = if (isCfnPhoto(urlImmagineFonte)) "vaticanstate_cfn" else fonteDati

/** Pagina del type Numista, per il link accanto al N#. */
fun numistaUrl(numistaId: Int): String = "https://en.numista.com/$numistaId"

/**
 * Il sito di chi ha pubblicato una tiratura ([RegularIssueImage.fontiTirature]): la pagina generale, perché ogni anno ha il suo
 * documento. I documenti, uno per numero, stanno nei registri della pipeline.
 */
fun mintageSourceUrl(source: String): String? = when (source) {
    "gazzetta_ufficiale" -> "https://www.gazzettaufficiale.it/"
    "ipzs" -> "https://www.ipzs.it/"
    "muenze_deutschland" -> "https://muenze-deutschland.de/"
    "bundesbank" -> "https://www.bundesbank.de/"
    "vaticanstate_cfn" -> "https://www.cfn.va/en/"
    "latvijas_banka" -> "https://www.bank.lv/en/"
    "central_bank_malta" -> "https://www.centralbankmalta.org/"
    "incm" -> "https://www.incm.pt/"
    "san_marino_decree" -> "https://www.consigliograndeegenerale.sm/"
    "dfn_san_marino" -> "https://www.dfn.sm/en/"
    else -> null
}

/** Il numero di scheda di una fonte "numista:5028", null per le fonti ufficiali. */
fun numistaCardOf(source: String): Int? = source.takeIf { it.startsWith("numista:") }?.removePrefix("numista:")?.toIntOrNull()
