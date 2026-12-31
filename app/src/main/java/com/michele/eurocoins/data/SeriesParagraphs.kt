package com.michele.eurocoins.data

/**
 * Dove le descrizioni delle serie vanno a capo (2026-12-29, richiesta del proprietario: "sembrano un muro di testo"). La
 * Commissione e la BCE le scrivono in un blocco solo, fino a 2.500 caratteri. Il paragrafo nuovo comincia dove il testo passa
 * alla serie dopo; se la serie è una, dove passa a un altro gruppo di tagli. I gruppi sono sempre gli stessi tre, e non si spezzano mai a
 * metà: 2 e 1 euro, poi 50-20-10 cent, poi 5-2-1 cent. Uniche eccezioni Bulgaria e Croazia, dove 2 e 1 euro insieme sarebbero di nuovo un
 * muro (fino a 970 caratteri): lì è un paragrafo per ogni disegno.
 *
 * Sono gli INIZI delle frasi, scelti a mano rileggendo ogni testo nelle due lingue: una regola automatica spezzava le serie di
 * Monaco a ogni taglio e lasciava insieme quelle francesi. Le parole delle fonti non si toccano, si aggiunge solo l'a capo.
 * I testi corti restano interi. Se una fonte cambia e un inizio non si trova più, `SeriesParagraphsTest` lo dice.
 */
internal val SERIES_PARAGRAPH_STARTS: Map<String, List<String>> = mapOf(
    "Andorra" to listOf(
        "La moneta da 2\u00A0€ reca lo stemma",
    ),
    "Austria" to listOf(
        "The 10, 20, and 50-cent coins depict",
        "The 1, 2 and 5-cent coins show Alpine",
        "La moneta da 2\u00A0€ reca il ritratto della pacifista",
        "La moneta da 50 cent raffigura il Palazzo della Secessione",
        "Sulla moneta da 5 cent è raffigurata una rosa alpina",
    ),
    "Belgio" to listOf(
        "In 2008, Belgium made",
        "As of 2014, the second series",
        "La prima serie reca",
        "Nel 2008 il Belgio ha apportato",
        "Nel 2014 il Belgio",
    ),
    "Bulgaria" to listOf(
        "1 euro - The design",
        "2, 5, 10, 20 and 50 cent - The design",
        "La moneta da 1\u00A0€ raffigura Ivan",
        "Le monete da 1, 2, 5, 10, 20 e 50 cent raffigurano",
    ),
    "Croazia" to listOf(
        "Sulla moneta da 2\u00A0€ è raffigurata",
        "La moneta da 1\u00A0€ reca l’immagine",
        "Sulle monete da 10, 20 e 50 cent è riprodotto",
        "Sulle monete da 1, 2 e 5 cent sono raffigurate",
    ),
    "Cipro" to listOf(
        "The 10, 20 and 50-cent coins feature",
        "The 1, 2 and 5-cent coins show the mouflon",
        "Sulle monete da 10, 20 e 50 cent figura la nave",
        "Sulle monete da 1, 2 e 5 cent è raffigurato",
    ),
    "Finlandia" to listOf(
        "The 1, 2, 5, 10, 20 and 50-cent coins",
        "Le monete da 1, 2, 5, 10, 20 e 50 cent raffigurano",
    ),
    "Francia" to listOf(
        "On the €1 and €2 coins, a tree",
        "The 10, 20 and 50-cent coins depict a sower",
        "Second series As of 2022",
        "As of 2024, France issued",
        "Il motivo scelto per le monete da 1\u00A0€ e 2\u00A0€",
        "Nel 2022 la Francia",
        "La prima serie di monete da 10, 20 e 50 cent",
        "Nel 2024 la Francia ha introdotto una nuova serie di monete da 50 cent",
        "Nel 2024 la Francia ha introdotto una seconda serie di monete da 20 cent",
        "Nel 2024 la Francia ha introdotto una nuova moneta da 10 cent",
        "Sulle monete da 1, 2 e 5 cent è raffigurata",
    ),
    "Germania" to listOf(
        "The 10, 20 and 50-cent coins show",
        "The 1, 2 and 5-cent coins show",
        "Sulle monete da 10, 20 e 50 cent è raffigurata",
        "Sulle monete da 1, 2 e 5 cent è raffigurato",
    ),
    "Grecia" to listOf(
        "The 10, 20 and 50-cent coins depict",
        "The 1, 2 and 5-cent coins feature",
        "Sulla moneta da 2\u00A0€ figura una scena",
        "La moneta da 50 cent reca",
        "Sulla moneta da 5 cent è raffigurata",
    ),
    "Italia" to listOf(
        "The 50-cent coin reproduces",
        "The 5-cent coin features",
        "Sulla moneta da 2\u00A0€ figura il ritratto",
        "La moneta da 50 cent reca",
        "La moneta da 5 cent raffigura",
    ),
    "Lituania" to listOf(
        "They were designed by the sculptor",
    ),
    "Lussemburgo" to listOf(
        "The new national sides come",
        "In accordance with tradition",
        "Sulle monete da 1, 2 e 5 cent si vede",
        "Tutte portano la scritta",
    ),
    "Malta" to listOf(
        "The 1, 2 and 5-cent coins depict",
        "Sulle monete da 10, 20 e 50 cent figura",
        "Sulle monete da 1, 2 e 5 cent figura",
    ),
    "Monaco" to listOf(
        "Following the death",
        "La seconda serie, introdotta nel 2006",
        "La terza serie, introdotta nel 2025",
        "His monogram is shown",
        "Il monogramma figura sulle monete",
    ),
    "Paesi Bassi" to listOf(
        "As of 2014, the second series",
        "On the 1- and 2-euro coins the design",
        "The edge lettering on the €2 coin is GOD",
        "La prima serie reca",
        "La seconda serie, introdotta nel 2014",
    ),
    "Portogallo" to listOf(
        "Sulle monete da 1\u00A0€ e 2\u00A0€ figurano",
        "Le monete da 10, 20 e 50 cent recano",
        "Le monete da 1, 2 e 5 cent recano il primo sigillo",
    ),
    "San Marino" to listOf(
        "50 euro cent = the portrait",
        "5 euro cent = Church",
        "Su tutte figurano l’anno 2017",
        "The 50-cent coin features the three towers",
        "The 5-cent and 1-cent coins show",
        "Sulla moneta da 50 cent figurano le tre torri",
        "Le monete da 5 e 1 cent recano",
    ),
    "Slovacchia" to listOf(
        "The €1 and €2 coins depict",
        "The 10-, 20- and 50-cent coins depict",
        "The 1-, 2- and 5-cent coins feature",
    ),
    "Slovenia" to listOf(
        "The 10, 20 and 50-cent coins depict",
        "The 1, 2 and 5-cent coins feature, respectively",
        "The Slovenian euro coins were also",
        "Sulla moneta da 50 cent figura",
        "Sulla moneta da 5 cent è raffigurato un seminatore",
    ),
    "Spagna" to listOf(
        "Spain has updated the design",
        "The 10, 20 and 50-cent coins show",
        "In 2010, Spain revised",
        "Nel 2010, per la seconda serie",
        "Nel 2015 la Spagna",
        "Le monete da 10, 20 e 50 cent recano",
        "Le monete da 1, 2 e 5 cent recano",
    ),
    "Città del Vaticano" to listOf(
        "During the interregnum",
        "The third series of Vatican",
        "As of 2014 the fourth series",
        "The fifth series",
        "La seconda serie, emessa",
        "La terza serie, emessa",
        "La quarta serie, emessa",
        "La quinta serie, immessa",
        "Sulle monete di ciascuna serie",
        "The 2-euro coin also incorporates",
        "Artist and sculptor",
        "La moneta da 2 euro riprende",
        "Artista e scultrice",
    ),
)

/** [displayDescription] divisa in paragrafi, separati da un a capo. */
fun RegularIssueSeries.displayParagraphs(): String =
    SERIES_PARAGRAPH_STARTS[paese].orEmpty().fold(displayDescription()) { text, start -> text.replaceFirst(" $start", "\n$start") }
