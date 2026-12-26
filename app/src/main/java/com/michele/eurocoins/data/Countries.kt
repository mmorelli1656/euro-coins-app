package com.michele.eurocoins.data

import com.michele.eurocoins.R
import com.michele.eurocoins.text.Texts
import com.michele.eurocoins.text.str

/**
 * I nomi dei paesi nella lingua dell'app, chiave sul `paese` stabile del dataset (italiano). Uno solo per commemorative, Regular
 * Issues e storia dell'euro. Prima le commemorative mostravano `zeccaRaw`, il nome letto dalla pagina BCE, con le eccezioni di due
 * paesi scritti in due modi: gli stessi nomi inglesi, ma da lì non si passa a un'altra lingua.
 */
private val COUNTRY_NAMES: Map<String, Int> = mapOf(
    "Andorra" to R.string.country_andorra,
    "Austria" to R.string.country_austria,
    "Belgio" to R.string.country_belgium,
    "Bulgaria" to R.string.country_bulgaria,
    "Cipro" to R.string.country_cyprus,
    "Città del Vaticano" to R.string.country_vatican_city,
    "Croazia" to R.string.country_croatia,
    "Estonia" to R.string.country_estonia,
    "Finlandia" to R.string.country_finland,
    "Francia" to R.string.country_france,
    "Germania" to R.string.country_germany,
    "Grecia" to R.string.country_greece,
    "Irlanda" to R.string.country_ireland,
    "Italia" to R.string.country_italy,
    "Lettonia" to R.string.country_latvia,
    "Lituania" to R.string.country_lithuania,
    "Lussemburgo" to R.string.country_luxembourg,
    "Malta" to R.string.country_malta,
    "Monaco" to R.string.country_monaco,
    "Paesi Bassi" to R.string.country_netherlands,
    "Portogallo" to R.string.country_portugal,
    "San Marino" to R.string.country_san_marino,
    "Slovacchia" to R.string.country_slovakia,
    "Slovenia" to R.string.country_slovenia,
    "Spagna" to R.string.country_spain,
)

/** Il nome del paese [paese] ("Germania" → "Germany"), o `null` se non è in tabella. */
internal fun countryNameOrNull(paese: String): String? = COUNTRY_NAMES[paese]?.let { str(it) }

/** Come [countryNameOrNull], con il valore grezzo per un paese nuovo non ancora in tabella (nessun crash, si nota). */
internal fun countryName(paese: String): String = countryNameOrNull(paese) ?: paese

/** Tutti i modi in cui si può cercare un paese: italiano (il dataset), inglese e la lingua dell'app. */
internal fun countrySearchNames(paese: String): List<String> =
    listOfNotNull(paese, COUNTRY_NAMES[paese]?.let { Texts.english(it) }, countryNameOrNull(paese)).distinct()
