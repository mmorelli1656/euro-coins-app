package com.michele.eurocoins.data

import com.michele.eurocoins.text.Texts

/** I nomi d'uso di una moneta: in tutte le lingue ([any]), in italiano, in inglese. */
internal class CommonNames(val any: List<String> = emptyList(), val italian: List<String> = emptyList(), val english: List<String> = emptyList()) {
    val all: List<String> get() = any + italian + english

    fun inLanguage(language: String): List<String> = any + if (language == Texts.ITALIAN) italian else english
}

/**
 * Come si chiama di solito ciò che il titolo della BCE nomina in un altro modo: chi cerca "Grace Kelly" trova la "principessa
 * Grace", come se quel nome fosse nel titolo. Solo per cercare, mai mostrato.
 *
 * Scelti a mano: solo un altro nome della stessa persona, dello stesso luogo o dello stesso fatto, mai un'associazione
 * ("Kelly" sì, "Hollywood" no). Un nome che il titolo ha già non serve. `CommonNamesTest` controlla che ognuno trovi la sua moneta.
 */
internal val COMMON_NAMES: Map<String, CommonNames> = mapOf(
    "ecb|2007|Monaco|25th-anniversary-of-the-death-of-princess-grace" to CommonNames(any = listOf("Grace Kelly")),
    "ecb|2007|Città del Vaticano|80th-birthday-of-his-holiness-pope-benedict-xvi" to
        CommonNames(any = listOf("Joseph Ratzinger"), italian = listOf("Papa Ratzinger")),
    "ecb|2020|Città del Vaticano|100th-anniversary-of-the-birth-of-pope-john-paul-ii" to
        CommonNames(any = listOf("Karol Wojtyla"), italian = listOf("Papa Wojtyla")),
    "ecb|2022|Città del Vaticano|the-125th-anniversary-of-the-birth-of-pope-paul-vi" to
        CommonNames(any = listOf("Giovanni Battista Montini"), italian = listOf("Papa Montini")),
    "emittente_nazionale|2026|Città del Vaticano|magisterium-of-pope-leo-xiv" to
        CommonNames(any = listOf("Robert Prevost"), italian = listOf("Papa Prevost")),
    "ecb|2018|Città del Vaticano|50th-anniversary-of-the-death-of-padre-pio" to
        CommonNames(italian = listOf("San Pio da Pietrelcina"), english = listOf("Saint Pio of Pietrelcina")),
    "ecb|2014|Grecia|400-years-since-the-death-of-domenikos-theotokopoulos-1614-2014" to CommonNames(any = listOf("El Greco")),
    "ecb|2022|Andorra|the-legend-of-charlemagne" to CommonNames(italian = listOf("Carlo Magno")),
    "ecb|2023|Germania|the-1275th-anniversary-of-the-birth-of-charlemagne-748-814-king-of-the-franks-and-holy-roman-emperor" to
        CommonNames(italian = listOf("Carlo Magno")),
    "ecb|2013|Slovacchia|1150th-anniversary-of-the-advent-of-the-mission-of-constantine-and-methodius-to-great-moravia" to
        CommonNames(italian = listOf("Cirillo e Metodio"), english = listOf("Cyril and Methodius")),
    "ecb|2014|Francia|70th-anniversary-of-the-normandy-landings-of-6-june-1944" to CommonNames(any = listOf("D-Day")),
    "ecb|2014|Portogallo|40th-anniversary-of-the-25th-april-revolution" to
        CommonNames(italian = listOf("Rivoluzione dei garofani"), english = listOf("Carnation Revolution")),
    "ecb|2024|Portogallo|the-50th-anniversary-of-the-25th-of-april-1974" to
        CommonNames(italian = listOf("Rivoluzione dei garofani"), english = listOf("Carnation Revolution")),
    "ecb|2014|Belgio|centenary-of-the-start-of-the-first-world-war" to
        CommonNames(italian = listOf("Grande Guerra"), english = listOf("Great War")),
    "ecb|2011|Belgio|100th-anniversary-of-international-women-s-day" to CommonNames(italian = listOf("Festa della donna")),
    "ecb|2011|Francia|30th-anniversary-of-the-day-of-music" to
        CommonNames(any = listOf("Fête de la musique"), italian = listOf("Festa della musica")),
    "ecb|2016|Monaco|the-150th-anniversary-of-the-foundation-of-monte-carlo-by-charles-iii" to CommonNames(any = listOf("Montecarlo")),
    "ecb|2024|Italia|the-250th-anniversary-of-the-foundation-of-the-guardia-di-finanza-corps" to CommonNames(italian = listOf("Fiamme Gialle")),
    "ecb|2020|Italia|the-80th-anniversary-of-foundation-of-corpo-nazionale-dei-vigili-del-fuoco-national-fire-department" to
        CommonNames(italian = listOf("Pompieri"), english = listOf("Firefighters")),
    "ecb|2020|Lituania|unesco-cultural-heritage-kry-i-kalnas-the-hill-of-crosses" to CommonNames(italian = listOf("Collina delle croci")),
    "ecb|2026|Malta|il-kelb-tal-fenek" to CommonNames(italian = listOf("Cane dei faraoni"), english = listOf("Pharaoh Hound")),
    "ecb|2022|Malta|unesco-al-saflieni-hypogeum" to CommonNames(italian = listOf("Ipogeo di Hal Saflieni")),
)

/** Quasi nessuna moneta ne ha: prima il paese e l'anno, che non costano, poi la chiave, che va calcolata. */
private val WITH_NAMES = COMMON_NAMES.keys.mapTo(mutableSetOf()) { key -> key.split('|').let { it[2] to it[1].toInt() } }

internal val Coin.commonNames: CommonNames?
    get() = if (paese to anno in WITH_NAMES) COMMON_NAMES[naturalKey] else null
