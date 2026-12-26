package com.michele.eurocoins.data

import com.michele.eurocoins.R
import com.michele.eurocoins.text.str

/**
 * Zecca fisica → paese della zecca ("Rome" → "Italy"), per [displayMint]. Il dataset
 * mescola città ("Rome", "Berlin", "Kremnica"), istituzioni ("Monnaie de Paris", "Royal Dutch
 * Mint") e nomi lunghissimi ("State Mint of Stuttgart / State Mints of Baden-Württemberg"):
 * il nome del paese li porta tutti allo stesso tipo di etichetta (scelto dall'utente al posto
 * dell'aggettivo "Italian") e risponde a "dove è stata coniata", che non coincide con il paese
 * emittente (Vaticano e San Marino → "Italy", Lettonia → "Germany").
 * Niente "Mint" nel valore: l'etichetta DETAILS già lo dice.
 *
 * Le stringhe grezze restano intatte in `Coin.zeccaFisicaRaw`/`RegularIssueImage.zeccaFisicaRaw`
 * (e nel dataset della pipeline): questa è solo la forma mostrata, non un dato sostituito, così
 * il nome istituzionale o la città restano disponibili per usi futuri (es. zecca per anno).
 * Le 5 zecche tedesche (Berlin, Munich, Stuttgart, Karlsruhe, Hamburg) collassano da sole in un
 * solo "Germany" perché [displayMint] toglie i doppioni dopo la mappatura.
 *
 * Un valore non in tabella compare com'è scritto nel dataset (si nota e si aggiunge una riga:
 * `MintNamesTest` lo segnala per i dataset in repo). Elenco ricavato da coins_with_mintages e
 * numista_divisional della pipeline.
 */
private val MINT_COUNTRY = mapOf(
    "Austrian Mint" to R.string.country_austria,
    "Berlin" to R.string.country_germany,
    "Hamburg Mint" to R.string.country_germany,
    "Munich" to R.string.country_germany,
    "State Mint of Karlsruhe / State Mints of Baden-Württemberg" to R.string.country_germany,
    "State Mint of Stuttgart / State Mints of Baden-Württemberg" to R.string.country_germany,
    "Croatian Mint" to R.string.country_croatia,
    "Imprensa Nacional - Casa da Moeda" to R.string.country_portugal,
    "Irish Mint" to R.string.country_ireland,
    "Kremnica" to R.string.country_slovakia,
    "Lithuanian Mint" to R.string.country_lithuania,
    "Mint of Finland" to R.string.country_finland,
    "Mint of Poland" to R.string.country_poland,
    "Monnaie de Paris" to R.string.country_france,
    "National Mint of the Bank of Greece" to R.string.country_greece,
    "Rome" to R.string.country_italy,
    "Royal Dutch Mint" to R.string.country_netherlands,
    "Royal Mint" to R.string.country_united_kingdom,
    "Royal Mint of Belgium" to R.string.country_belgium,
    "Royal Mint of Madrid" to R.string.country_spain,
)

/** Paese della zecca; il testo grezzo se non è in tabella. */
fun mintCountry(raw: String): String = MINT_COUNTRY[raw]?.let { str(it) } ?: raw

/** `true` se [raw] ha un paese in tabella (per i test sul dataset). */
internal fun isKnownMint(raw: String): Boolean = raw in MINT_COUNTRY
