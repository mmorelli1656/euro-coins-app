package com.michele.eurocoins.data

/**
 * Chiave stabile di una moneta, per agganciare i dati dell'utente
 * (collezione) senza dipendere da `Coin.id`: quell'id viene rigenerato a
 * ogni ripopolamento del catalogo (vedi CoinRepository.ensureSeeded).
 *
 * fonte + anno + paese + tema (in forma normalizzata), univoca su tutto il
 * catalogo. Se la pipeline cambia fonte o titolo di una moneta già
 * pubblicata, la chiave NON cambia: [FROZEN_COIN_KEYS] la riporta alla
 * prima, quella che gli utenti hanno nel database e nei backup.
 */
val Coin.stableKey: String
    get() = naturalKey.let { FROZEN_COIN_KEYS[it] ?: it }

/** La chiave calcolata dai dati di oggi, prima di [FROZEN_COIN_KEYS]. */
internal val Coin.naturalKey: String
    get() = listOf(fonteDati, anno.toString(), paese, tema.toKeySlug()).joinToString("|")

private fun String.toKeySlug(): String =
    lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
