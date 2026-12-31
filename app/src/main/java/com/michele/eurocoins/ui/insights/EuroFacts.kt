package com.michele.eurocoins.ui.insights

import androidx.annotation.StringRes
import com.michele.eurocoins.R
import com.michele.eurocoins.data.countryName
import com.michele.eurocoins.data.formatPurchaseDate
import com.michele.eurocoins.text.localDecimals
import com.michele.eurocoins.text.ordinal
import com.michele.eurocoins.text.str
import java.time.LocalDate

/**
 * Dati fissi della scheda "The euro" di Insights (2026-10-25): storia dell'euro, materiali delle monete e lato
 * comune. Non vengono dalla pipeline né da Numista: sono fatti pubblici ricavati dalle pagine della BCE, della
 * Commissione europea e della Bundesbank (URL in [EURO_SOURCES]). Verificati a mano il 2026-10-22/25: se cambiano
 * (un nuovo paese entra nell'euro) si aggiornano qui, a mano, e `EuroFactsTest` ricorda i conti.
 */

/**
 * Un paese dell'area euro. [rate] è quanto vale 1 euro in [code], scritto come lo scrive la BCE. [joined] è quando
 * ha adottato l'euro, [coins] quando sono arrivati monete e banconote. Il riquadro ha quattro righe uguali per tutti:
 * c'era una quinta ("Only euro from", l'ultimo giorno di doppia circolazione) solo per i paesi dal 2007, perché per i
 * primi 12 la data non era verificata; tolta il 2026-10-25 perché disomogenea e poco chiara.
 */
internal class EuroMember(
    val iso: String,
    val name: String,
    val former: String,
    val code: String,
    val rate: String,
    val joined: String,
    val coins: String,
)

/**
 * Una voce della storia: l'anno e un sottotesto, SEMPRE (niente titoli: l'anno fa da titolo; e dove c'era solo l'anno
 * con le bandiere, accanto a voci con il sottotesto, "stonava": scelta del 2026-10-25). Per gli ingressi il sottotesto
 * dice il numero d'ordine ("The 16th country joins."), che non ripete i nomi dei paesi. [members] sono i paesi
 * entrati quell'anno (vuoto per una tappa come le monete del 2002). [maps]: la voce porta il confronto della mappa
 * prima e dopo il 2007 (a comparsa).
 */
internal class EuroEntry(
    val year: String,
    val text: String,
    val members: List<EuroMember>,
    val maps: Boolean = false,
)

/** Una tappa verso la moneta unica, prima del 1999. */
internal class RoadStep(val year: String, val title: String, val text: String)

/**
 * Uno stato che usa l'euro per accordo con l'UE, senza essere nell'area euro. Ha le stesse righe di un paese dell'area
 * ([since] = "Uses the euro since", [coins], [replaced], [rate]; scelta del 2026-10-25: nel riquadro non devono mancare
 * le informazioni degli altri paesi) più due in più: [ownCoinsFrom] e [agreement]. [replaced] e [rate] sono già testo:
 * Monaco aveva il franco francese, San Marino e il Vaticano la lira, Andorra non aveva una moneta sua e usava franco e
 * peseta senza che avessero corso legale.
 */
internal class AgreementState(
    val iso: String,
    val name: String,
    val since: String,
    val coins: String,
    val replaced: String,
    val rate: String,
    val ownCoinsFrom: String,
    val agreement: String,
)

/** Solo le tappe che servono a capire come si è arrivati al 1999: una riga ciascuna. */
internal val ROAD_STEPS: List<RoadStep> get() = listOf(
    RoadStep("1957", str(R.string.road_1957), str(R.string.road_1957_text)),
    RoadStep("1979", str(R.string.road_1979), str(R.string.road_1979_text)),
    RoadStep("1989", str(R.string.road_1989), str(R.string.road_1989_text)),
    RoadStep("1992", str(R.string.road_1992), str(R.string.road_1992_text)),
    RoadStep("1995", str(R.string.road_1995), str(R.string.road_1995_text)),
    RoadStep("1998", str(R.string.road_1998), str(R.string.road_1998_text)),
)

/** La voce chiusa che contiene le tappe, nello stesso formato delle altre: anno e sottotesto. */
internal const val ROAD_YEARS = "1957–1998"
internal val ROAD_TEXT: String get() = str(R.string.road_text)

/** "1 Jan 1999", "1 gen 1999". */
private fun date(day: Int, month: Int, year: Int): String = formatPurchaseDate(LocalDate.of(year, month, day).toEpochDay())
private fun firstOfYear(year: Int): String = date(1, 1, year)

private val FIRST_GROUP: String get() = firstOfYear(1999)
private val COINS_2002: String get() = firstOfYear(2002)

/** "€1 = 6.55957 FRF", "1 € = 6,55957 FRF". */
internal fun euroRate(rate: String, code: String): String = str(R.string.euro_rate, rate, code)

internal val EURO_ENTRIES: List<EuroEntry> get() = listOf(
    EuroEntry(
        year = "1999",
        text = str(R.string.euro_1999),
        members = listOf(
            EuroMember("AT", countryName("Austria"), str(R.string.currency_ats), "ATS", localDecimals("13.7603"), FIRST_GROUP, COINS_2002),
            EuroMember("BE", countryName("Belgio"), str(R.string.currency_bef), "BEF", localDecimals("40.3399"), FIRST_GROUP, COINS_2002),
            EuroMember("FI", countryName("Finlandia"), str(R.string.currency_fim), "FIM", localDecimals("5.94573"), FIRST_GROUP, COINS_2002),
            EuroMember("FR", countryName("Francia"), str(R.string.currency_frf), "FRF", localDecimals("6.55957"), FIRST_GROUP, COINS_2002),
            EuroMember("DE", countryName("Germania"), str(R.string.currency_dem), "DEM", localDecimals("1.95583"), FIRST_GROUP, COINS_2002),
            EuroMember("IE", countryName("Irlanda"), str(R.string.currency_iep), "IEP", localDecimals("0.787564"), FIRST_GROUP, COINS_2002),
            EuroMember("IT", countryName("Italia"), str(R.string.currency_itl), "ITL", localDecimals("1,936.27"), FIRST_GROUP, COINS_2002),
            EuroMember("LU", countryName("Lussemburgo"), str(R.string.currency_luf), "LUF", localDecimals("40.3399"), FIRST_GROUP, COINS_2002),
            EuroMember("NL", countryName("Paesi Bassi"), str(R.string.currency_nlg), "NLG", localDecimals("2.20371"), FIRST_GROUP, COINS_2002),
            EuroMember("PT", countryName("Portogallo"), str(R.string.currency_pte), "PTE", localDecimals("200.482"), FIRST_GROUP, COINS_2002),
            EuroMember("ES", countryName("Spagna"), str(R.string.currency_esp), "ESP", localDecimals("166.386"), FIRST_GROUP, COINS_2002),
        ),
    ),
    EuroEntry("2001", str(R.string.euro_2001), listOf(EuroMember("GR", countryName("Grecia"), str(R.string.currency_grd), "GRD", localDecimals("340.750"), firstOfYear(2001), COINS_2002))),
    // Una tappa senza paesi: è qui che l'euro arriva in tasca (le banconote e le monete dei 12).
    EuroEntry("2002", str(R.string.euro_2002), emptyList()),
    EuroEntry(
        year = "2007",
        text = str(R.string.euro_2007),
        members = listOf(EuroMember("SI", countryName("Slovenia"), str(R.string.currency_sit), "SIT", localDecimals("239.640"), firstOfYear(2007), firstOfYear(2007))),
        maps = true,
    ),
    EuroEntry(
        "2008", str(R.string.euro_2008),
        listOf(
            EuroMember("CY", countryName("Cipro"), str(R.string.currency_cyp), "CYP", localDecimals("0.585274"), firstOfYear(2008), firstOfYear(2008)),
            EuroMember("MT", countryName("Malta"), str(R.string.currency_mtl), "MTL", localDecimals("0.429300"), firstOfYear(2008), firstOfYear(2008)),
        ),
    ),
    EuroEntry("2009", str(R.string.euro_joins, ordinal(16)), listOf(EuroMember("SK", countryName("Slovacchia"), str(R.string.currency_skk), "SKK", localDecimals("30.1260"), firstOfYear(2009), firstOfYear(2009)))),
    EuroEntry("2011", str(R.string.euro_joins, ordinal(17)), listOf(EuroMember("EE", countryName("Estonia"), str(R.string.currency_eek), "EEK", localDecimals("15.6466"), firstOfYear(2011), firstOfYear(2011)))),
    EuroEntry("2014", str(R.string.euro_joins, ordinal(18)), listOf(EuroMember("LV", countryName("Lettonia"), str(R.string.currency_lvl), "LVL", localDecimals("0.702804"), firstOfYear(2014), firstOfYear(2014)))),
    EuroEntry("2015", str(R.string.euro_joins, ordinal(19)), listOf(EuroMember("LT", countryName("Lituania"), str(R.string.currency_ltl), "LTL", localDecimals("3.45280"), firstOfYear(2015), firstOfYear(2015)))),
    EuroEntry("2023", str(R.string.euro_joins, ordinal(20)), listOf(EuroMember("HR", countryName("Croazia"), str(R.string.currency_hrk), "HRK", localDecimals("7.53450"), firstOfYear(2023), firstOfYear(2023)))),
    EuroEntry("2026", str(R.string.euro_joins, ordinal(21)), listOf(EuroMember("BG", countryName("Bulgaria"), str(R.string.currency_bgn), "BGN", localDecimals("1.95583"), firstOfYear(2026), firstOfYear(2026)))),
)

/** "Italian lira (ITL)". */
private fun former(@StringRes currency: Int, code: String): String = "${str(currency)} ($code)"

/** Gli anni delle prime monete proprie: 2002 per Monaco, San Marino e Vaticano, 2014 per Andorra. */
internal val EURO_AGREEMENTS: List<AgreementState> get() = listOf(
    AgreementState(
        "AD", countryName("Andorra"), since = "2002", coins = COINS_2002,
        // Due monete: una per riga, a destra, invece di una frase lunga che va a capo a metà parola.
        replaced = former(R.string.currency_frf, "FRF") + "\n" + former(R.string.currency_esp, "ESP"),
        rate = euroRate(localDecimals("6.55957"), "FRF") + "\n" + euroRate(localDecimals("166.386"), "ESP"),
        ownCoinsFrom = str(R.string.own_from_andorra), agreement = str(R.string.agreement_signed, date(30, 6, 2011)),
    ),
    AgreementState(
        "MC", countryName("Monaco"), since = FIRST_GROUP, coins = COINS_2002,
        replaced = former(R.string.currency_frf, "FRF"), rate = euroRate(localDecimals("6.55957"), "FRF"),
        ownCoinsFrom = "2002", agreement = str(R.string.agreement_in_force, date(1, 12, 2011)),
    ),
    AgreementState(
        "SM", countryName("San Marino"), since = FIRST_GROUP, coins = COINS_2002,
        replaced = former(R.string.currency_itl, "ITL"), rate = euroRate(localDecimals("1,936.27"), "ITL"),
        ownCoinsFrom = "2002", agreement = str(R.string.agreement_in_force, date(1, 9, 2012)),
    ),
    AgreementState(
        "VA", countryName("Città del Vaticano"), since = FIRST_GROUP, coins = COINS_2002,
        replaced = former(R.string.currency_itl, "ITL"), rate = euroRate(localDecimals("1,936.27"), "ITL"),
        ownCoinsFrom = "2002", agreement = str(R.string.agreement_in_force, date(1, 1, 2010)),
    ),
)

/**
 * Una moneta con le misure ufficiali della BCE e la spiegazione del suo materiale: è ciò che mostra la card sotto le
 * otto monete (la versione "una card che spiega" piaciuta al proprietario, al posto delle tre famiglie).
 * Misure come stringhe già pronte (mm e g).
 */
internal enum class Magnetism(@param:StringRes private val labelRes: Int) {
    /** 1, 2 e 5 cent: acciaio ricoperto di rame. */
    STRONG(R.string.magnet_strong),

    /** 10, 20 e 50 cent: Nordic gold. */
    NONE(R.string.magnet_none),

    /** 1 e 2 euro: solo il centro, appena. */
    CENTRE(R.string.magnet_centre),
    ;

    val label: String get() = str(labelRes)
}

internal class CoinMaterial(
    val taglio: String,
    val title: String,
    val text: String,
    val diameter: String,
    val weight: String,
    val thickness: String,
    val edge: String,
    val magnetism: Magnetism,
)

private val STEEL_TITLE: String get() = str(R.string.steel)
private val STEEL_TEXT: String get() = str(R.string.steel_text)
private val NORDIC_TITLE: String get() = str(R.string.nordic)
private val NORDIC_TEXT: String get() = str(R.string.nordic_text)
private val TWO_METALS_TITLE: String get() = str(R.string.two_metals)

/** Dall'1 cent al 2 euro; l'ordine è quello del selettore. */
internal val COIN_MATERIALS: List<CoinMaterial> get() = listOf(
    CoinMaterial("1 cent", STEEL_TITLE, STEEL_TEXT, localDecimals("16.25"), localDecimals("2.30"), localDecimals("1.67"), str(R.string.edge_smooth), Magnetism.STRONG),
    CoinMaterial("2 cent", STEEL_TITLE, STEEL_TEXT, localDecimals("18.75"), localDecimals("3.06"), localDecimals("1.67"), str(R.string.edge_groove), Magnetism.STRONG),
    CoinMaterial("5 cent", STEEL_TITLE, STEEL_TEXT, localDecimals("21.25"), localDecimals("3.92"), localDecimals("1.67"), str(R.string.edge_smooth), Magnetism.STRONG),
    CoinMaterial("10 cent", NORDIC_TITLE, NORDIC_TEXT, localDecimals("19.75"), localDecimals("4.10"), localDecimals("1.93"), str(R.string.edge_scallops), Magnetism.NONE),
    CoinMaterial("20 cent", NORDIC_TITLE, NORDIC_TEXT, localDecimals("22.25"), localDecimals("5.74"), localDecimals("2.14"), str(R.string.edge_plain), Magnetism.NONE),
    CoinMaterial("50 cent", NORDIC_TITLE, NORDIC_TEXT, localDecimals("24.25"), localDecimals("7.80"), localDecimals("2.38"), str(R.string.edge_scallops), Magnetism.NONE),
    CoinMaterial(
        taglio = "1 euro",
        title = TWO_METALS_TITLE,
        text = str(R.string.one_euro_text),
        diameter = localDecimals("23.25"), weight = localDecimals("7.50"), thickness = localDecimals("2.33"), edge = str(R.string.edge_interrupted),
        magnetism = Magnetism.CENTRE,
    ),
    CoinMaterial(
        taglio = "2 euro",
        title = TWO_METALS_TITLE,
        text = str(R.string.two_euro_text),
        diameter = localDecimals("25.75"), weight = localDecimals("8.50"), thickness = localDecimals("2.20"), edge = str(R.string.edge_lettering),
        magnetism = Magnetism.CENTRE,
    ),
)

/** Frase sotto i materiali: le fonti nominano i metalli ma non danno le percentuali, e non le inventiamo. */
internal val MATERIALS_NOTE: String get() = str(R.string.materials_note)

/** Sotto le due foto del 2007, a comparsa: cosa è cambiato e perché, in due frasi. */
internal val COMMON_SIDE_TEXT: String get() = str(R.string.common_side_text)

private const val ECB_COMMON_IMAGES = "https://www.ecb.europa.eu/euro/coins/common/shared/img"

/** Le foto BCE del 50 cent prima e dopo il 2007 (hotlink, come le altre foto: mai ospitate nell'APK). */
internal const val COMMON_SIDE_OLD_URL = "$ECB_COMMON_IMAGES/common_50cent_800.jpg"
internal const val COMMON_SIDE_NEW_URL = "$ECB_COMMON_IMAGES/newcommon_50cent_800.jpg"

/** Le foto di Insights da avere già sul telefono: le prepara [com.michele.eurocoins.photos.PhotoDownloader] come quelle del catalogo. */
val INSIGHTS_PHOTOS = listOf(COMMON_SIDE_OLD_URL, COMMON_SIDE_NEW_URL)

/** Le fonti della scheda History, nello stesso formato dei crediti dei dettagli (etichetta, fonte, link). */
internal val HISTORY_SOURCES: List<Triple<String, String, String>> get() = listOf(
    Triple(str(R.string.tab_history), str(R.string.source_ecb), "https://www.ecb.europa.eu/ecb/history/emu/html/index.en.html"),
    Triple(str(R.string.source_joining), str(R.string.source_ecb), "https://www.ecb.europa.eu/euro/changeover/html/index.en.html"),
    Triple(str(R.string.source_agreements), str(R.string.source_ec), "https://economy-finance.ec.europa.eu/euro/euro-coins-and-notes/euro-coins/legislation-euro-coins_en"),
    Triple(str(R.string.source_design), str(R.string.source_ec), "https://economy-finance.ec.europa.eu/euro/euro-coins-and-notes/euro-coins/common-sides-euro-coins_en"),
    // Le due foto della mappa e la frase sul 1° maggio 2004 vengono dalla pagina BCE dei lati comuni: ora è un link,
    // non più la riga "Photos: ECB" senza collegamento.
    Triple(str(R.string.source_photos), str(R.string.source_ecb), "https://www.ecb.europa.eu/euro/coins/common/html/index.en.html"),
)

/**
 * Le fonti della scheda Coins: la tabella con misure e metalli (BCE), le descrizioni della Bundesbank (magnetismo) e la
 * pagina BCE sulla sicurezza, da cui viene la frase attribuita alla BCE sul Nordic gold ("difficile da fondere, usato
 * solo per le monete").
 */
internal val COIN_SOURCES: List<Triple<String, String, String>> get() = listOf(
    Triple(str(R.string.tab_coins), str(R.string.source_ecb), "https://www.ecb.europa.eu/euro/coins/common/html/index.en.html"),
    Triple(str(R.string.source_security), str(R.string.source_ecb), "https://www.ecb.europa.eu/euro/coins/security/html/index.en.html"),
    Triple(str(R.string.source_metals), "Bundesbank", "https://www.bundesbank.de/en/tasks/cash-management/frequently-asked-questions/frequently-asked-questions-euro-coins"),
)
