package com.michele.eurocoins.data

/**
 * Chiavi congelate: chiave naturale di oggi -> chiave con cui la moneta è stata pubblicata la prima volta.
 *
 * La chiave di una moneta è fonte + anno + paese + titolo ([stableKey]). Le 2026 sono entrate dagli emittenti nazionali;
 * quando la BCE ha pubblicato la sua pagina (dicembre 2026) fonte e titolo sono cambiati, e senza questa tabella chi le
 * aveva segnate le avrebbe perse. La moneta tiene invece per sempre la prima chiave: collezione, istantanea e backup su
 * Drive (vecchi e nuovi) restano validi senza riscrivere un solo dato, e un telefono con l'app non aggiornata ripristina
 * anche un backup fatto da quella nuova. Scartata la riscrittura delle chiavi nel database: tocca dati veri, va ripetuta
 * nel ripristino e nell'istantanea, e un'app vecchia non riconoscerebbe le chiavi nuove.
 *
 * **Quando una moneta cambia fonte o titolo si aggiunge una riga, non se ne toglie mai nessuna.** `PublishedCoinKeysTest`
 * fallisce se una chiave già pubblicata sparisce dal catalogo. Gli abbinamenti vengono da `VERIFIED_EU_TITLES` della
 * pipeline (`src/sources/national_issuers_2026.py`), verificati a mano uno per uno.
 */
internal val FROZEN_COIN_KEYS: Map<String, String> = mapOf(
    "ecb|2026|Slovacchia|tren-n-european-capital-of-culture-2026" to
        "emittente_nazionale|2026|Slovacchia|tren-n-european-capital-of-culture-2026",
    "ecb|2026|Slovacchia|the-50th-anniversary-of-czechoslovakia-s-victory-in-the-european-football-championship" to
        "emittente_nazionale|2026|Slovacchia|50th-anniversary-of-the-victory-of-czechoslovak-footballers-at-the-european-championship",
    "ecb|2026|Estonia|sipsik-the-beloved-hero-of-the-estonian-children-s-literature-a-rag-doll-who-can-speak-think-and-act-quite-independently" to
        "emittente_nazionale|2026|Estonia|sipsik",
    "ecb|2026|Slovenia|the-150th-anniversary-of-birth-of-ivan-cankar" to
        "emittente_nazionale|2026|Slovenia|150th-anniversary-of-ivan-cankar-s-birth",
    "ecb|2026|Spagna|the-recognition-of-the-cistercian-abbey-of-poblet-monastery-in-catalonia-one-of-the-largest-in-spain-as-a-unesco-world-heritage-site" to
        "emittente_nazionale|2026|Spagna|monastery-of-poblet",
    "ecb|2026|Spagna|the-reform-of-article-49-of-the-spanish-constitution" to
        "emittente_nazionale|2026|Spagna|spain-and-disability-protection-rights-and-inclusion",
    "ecb|2026|Germania|konrad-adenauer-1876-1967-the-first-chancellor-of-the-federal-republic-of-germany" to
        "emittente_nazionale|2026|Germania|konrad-adenauer",
    "ecb|2026|Germania|the-city-state-of-bremen" to
        "emittente_nazionale|2026|Germania|bremen-klimahaus-bremerhaven",
    "ecb|2026|Francia|80th-anniversary-of-the-publication-in-france-of-the-little-prince" to
        "emittente_nazionale|2026|Francia|the-little-prince-80-years-since-publication",
    "ecb|2026|Francia|400-years-of-the-french-navy" to
        "emittente_nazionale|2026|Francia|400-years-of-the-marine-nationale",
    "ecb|2026|Malta|the-walled-city-valletta-which-is-the-capital-city-of-malta" to
        "emittente_nazionale|2026|Malta|maltese-walled-cities-valletta",
    "ecb|2026|Malta|il-kelb-tal-fenek" to
        "emittente_nazionale|2026|Malta|il-kelb-tal-fenek",
    "ecb|2026|Cipro|cyprus-s-presidency-of-the-council-of-the-eu-in-2026" to
        "emittente_nazionale|2026|Cipro|presidency-of-the-council-of-the-european-union-by-the-republic-of-cyprus-first-half-of-2026",
    "ecb|2026|Italia|800th-anniversary-of-the-death-of-st-francis-of-assisi" to
        "emittente_nazionale|2026|Italia|800th-anniversary-of-the-death-of-saint-francis-of-assisi",
    "ecb|2026|Italia|200th-anniversary-of-carlo-collodi-s-birth" to
        "emittente_nazionale|2026|Italia|200th-anniversary-of-the-birth-of-carlo-collodi",
    "ecb|2026|Portogallo|100-years-of-rotarians-in-portugal" to
        "emittente_nazionale|2026|Portogallo|rotary",
    "ecb|2026|Lussemburgo|the-45th-birthday-of-grand-duke-guillaume-and-his-accession-to-the-throne" to
        "emittente_nazionale|2026|Lussemburgo|accession-to-the-throne-of-grand-duke-guillaume-and-his-45th-birthday",
    "ecb|2026|Lussemburgo|the-40th-anniversary-of-the-awarding-of-the-charlemagne-prize-to-the-people-of-luxembourg" to
        "emittente_nazionale|2026|Lussemburgo|40th-anniversary-of-the-awarding-of-the-international-charlemagne-prize-to-the-luxembourgish-people",
    "ecb|2026|Finlandia|the-100th-anniversary-of-the-finnish-broadcast-company-yle" to
        "emittente_nazionale|2026|Finlandia|yleisradio-100-years",
    // Titolo letto male fino a dicembre 2026: nella pagina BCE sta fuori dal paragrafo e restava il nome del paese.
    "ecb|2023|Lussemburgo|the-25th-anniversary-of-the-membership-of-grand-duke-henri-to-the-international-olympic-committee" to
        "ecb|2023|Lussemburgo|luxembourg",
)
