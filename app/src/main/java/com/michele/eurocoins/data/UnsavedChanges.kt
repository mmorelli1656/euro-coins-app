package com.michele.eurocoins.data

/**
 * Se chiudere un pannello della collezione senza "Save" butterebbe del lavoro: solo allora si chiede conferma (2026-12-28; prima
 * "indietro" con un prezzo scritto lo perdeva in silenzio). Logica pura, comune ai due pannelli.
 *
 * Conta ciò che è scritto a mano (prezzo, data, nota, più monete), ciò che è diverso da com'è salvato, e due o più spunte nuove.
 * UNA spunta appena messa su una moneta che non si aveva non basta: rifarla costa un tocco, un avviso sarebbe solo un ostacolo.
 *
 * @param saved le voci salvate che il pannello può cambiare, per casella (finitura, zecca, anno…).
 * @param draft le caselle SPUNTATE della bozza. I dati di una casella non spuntata non si salverebbero comunque.
 * @param savedNotes la nota generale di ogni moneta, come [notes] in bozza: qui solo quelle che "Save" scriverebbe.
 * @param coinOf la moneta di una casella: nelle commemorative è una sola, nelle Regular l'anno con la sua varietà.
 */
internal fun <K, C> hasUnsavedChanges(
    saved: Map<K, List<CoinCopy>>,
    draft: Map<K, List<CoinCopy>>,
    savedNotes: Map<C, String>,
    notes: Map<C, String>,
    coinOf: (K) -> C,
): Boolean {
    val changed = saved.any { (key, coins) -> draft[key]?.comparable() != coins.comparable() }
    val added = draft.keys - saved.keys
    val ownedCoins = saved.keys.map(coinOf).toSet()
    return changed ||
        added.size > 1 ||
        added.any { coinOf(it) in ownedCoins || draft.getValue(it).comparable() != ONE_BLANK_COIN } ||
        notes.any { (coin, note) -> cleanNote(note) != cleanNote(savedNotes[coin].orEmpty()) }
}

private val ONE_BLANK_COIN = listOf(CoinCopy())

/** Come si salverebbero: uno spazio in più in una nota o un prezzo a zero non sono una modifica. */
private fun List<CoinCopy>.comparable(): List<CoinCopy> =
    map { it.copy(priceCents = it.priceCents?.takeIf { cents -> cents > 0 }, note = cleanNote(it.note)) }
