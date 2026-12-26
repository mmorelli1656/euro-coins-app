package com.michele.eurocoins.data

/**
 * Cosa scrivere in `collection_items` salvando una commemorativa: logica pura, separata dal database per
 * poterla provare.
 *
 * [editableMints] è l'insieme delle zecche che il pannello può cambiare (`null` = tutte). Le voci di una zecca
 * fuori da quell'insieme restano com'erano e le [entries] che la riguardano si ignorano. Serve a un pannello che
 * vede solo una parte delle voci: senza Pro i pannelli modificano solo "No mint", e un salvataggio che SOSTITUISCE
 * tutte le voci della moneta cancellerebbe quelle con zecca che l'utente aveva registrato (e un Pro scaduto non
 * deve far perdere dati).
 *
 * La data di aggiunta delle voci già esistenti (stessa zecca e finitura) si conserva, e così le altre monete uguali se
 * l'entry non le indica ([FinishEntry.others]).
 */
fun planCommemorativeSave(
    existing: List<CollectionItem>,
    entries: Map<MintFinish, FinishEntry>,
    editableMints: Set<String>?,
    coinKey: String,
    anno: Int,
    paese: String,
    tema: String,
    now: Long,
): List<CollectionItem> {
    fun editable(mint: String) = editableMints == null || mint in editableMints
    val before = existing.associateBy { MintFinish(it.mint, it.quality) }
    val kept = existing.filterNot { editable(it.mint) }
    val written = entries.filterKeys { editable(it.mint) }.map { (key, entry) ->
        val others = othersToSave(entry.others, before[key])
        CollectionItem(
            coinKey = coinKey,
            quality = key.quality,
            mint = key.mint,
            priceCents = entry.priceCents,
            purchasedOn = entry.purchasedOn,
            anno = anno,
            paese = paese,
            tema = tema,
            addedAt = before[key]?.addedAt ?: now,
            copies = others.size + 1,
            coinNote = noteToSave(entry.coinNote, before[key]),
            others = others,
        )
    }
    return kept + written
}

/**
 * Le voci salvate che la bozza di un pannello aperto non ha ancora. Serve quando il Pro si sblocca con il pannello GIÀ
 * aperto (dal 2026-12-26 si compra senza lasciarlo): da quel momento il salvataggio vale per tutte le zecche, e le voci con
 * zecca che il pannello non vedeva (rimaste da un Pro perso) verrebbero cancellate. Una voce che l'utente ha già tolto dalla
 * bozza ha la sua chiave in [draft] e non torna.
 */
internal fun <T, K> missingFromDraft(saved: List<T>, draft: Set<K>, key: (T) -> K): List<T> = saved.filter { key(it) !in draft }

/** Le monete oltre la prima da scrivere: quelle indicate, altrimenti quelle che la voce aveva già. */
private fun othersToSave(entered: List<CoinCopy>?, saved: OwnedCoins?): List<CoinCopy> =
    (entered?.map { it.copy(note = cleanNote(it.note)) } ?: saved?.coins()?.drop(1).orEmpty()).take(MAX_COPIES - 1)

private fun noteToSave(entered: String?, saved: OwnedCoins?): String = entered?.let(::cleanNote) ?: saved?.coinNote.orEmpty()

/** Una scrittura di [RegularIssueRepository.saveCollection]: tutte le voci di (serie, taglio) dopo il salvataggio. */
data class RegularSaveWrite(val seriesKey: String, val items: List<RegularCollectionItem>)

/**
 * Cosa scrivere in `regular_collection_items` salvando un taglio, come [planCommemorativeSave] ma per le Regular
 * (logica che stava dentro il repository, spostata qui per provarla).
 *
 * - [inWindow]: gli anni che il pannello vede e può cambiare (la finestra della serie guardata, vedi
 *   `denominationsOf`); `null` = senza finestra, si sostituisce tutto. Le voci FUORI finestra restano.
 * - Le voci SENZA ANNO ([NO_YEAR]) appartengono alla serie GUARDATA ([viewedKey]), non a quella di origine
 *   ([seriesKey]): per un taglio ereditato stanno sotto un'altra chiave e si scrivono a parte.
 * - [editableMints]: come in [planCommemorativeSave].
 *
 * @param atOrigin le voci già salvate per (seriesKey, taglio).
 * @param atViewed le voci già salvate per (viewedKey, taglio); vuota se le due chiavi coincidono.
 */
fun planRegularSave(
    seriesKey: String,
    viewedKey: String,
    taglio: String,
    paese: String,
    entries: List<RegularCollectionEntry>,
    atOrigin: List<RegularCollectionItem>,
    atViewed: List<RegularCollectionItem>,
    inWindow: ((Int) -> Boolean)?,
    editableMints: Set<String>?,
    now: Long,
): List<RegularSaveWrite> {
    fun editable(mint: String) = editableMints == null || mint in editableMints
    val sameKey = viewedKey == seriesKey
    val mine = entries.filter { editable(it.mint) }
    val noYear = mine.filter { it.anno == NO_YEAR }
    val withYear = mine.filter { it.anno != NO_YEAR }

    fun replacedAtOrigin(item: RegularCollectionItem): Boolean = when {
        inWindow == null -> true
        item.anno == NO_YEAR -> sameKey // quelle senza anno si sostituiscono solo se sono della riga guardata
        else -> inWindow(item.anno)
    }
    val kept = atOrigin.filterNot { replacedAtOrigin(it) && editable(it.mint) }
    val writes = mutableListOf(
        RegularSaveWrite(
            seriesKey,
            kept + regularItems(seriesKey, taglio, paese, if (sameKey) withYear + noYear else withYear, atOrigin, now),
        ),
    )
    if (!sameKey && (noYear.isNotEmpty() || atViewed.any { it.anno == NO_YEAR && editable(it.mint) })) {
        writes += RegularSaveWrite(
            viewedKey,
            atViewed.filterNot { it.anno == NO_YEAR && editable(it.mint) } +
                regularItems(viewedKey, taglio, paese, noYear, atViewed, now),
        )
    }
    return writes
}

/** Le voci da scrivere per [entries], con la data di aggiunta di quelle già in [existing] (stessa anno, qualità, varietà, zecca). */
private fun regularItems(
    seriesKey: String,
    taglio: String,
    paese: String,
    entries: List<RegularCollectionEntry>,
    existing: List<RegularCollectionItem>,
    now: Long,
): List<RegularCollectionItem> {
    val before = existing.associateBy { listOf(it.anno, it.quality, it.variety, it.mint) }
    return entries.map { entry ->
        val saved = before[listOf(entry.anno, entry.quality, entry.variety, entry.mint)]
        val others = othersToSave(entry.others, saved)
        RegularCollectionItem(
            seriesKey = seriesKey,
            taglio = taglio,
            anno = entry.anno,
            quality = entry.quality,
            variety = entry.variety,
            mint = entry.mint,
            priceCents = entry.priceCents,
            purchasedOn = entry.purchasedOn,
            paese = paese,
            addedAt = saved?.addedAt ?: now,
            copies = others.size + 1,
            coinNote = noteToSave(entry.coinNote, saved),
            others = others,
        )
    }
}

/**
 * Se "Save" dei pannelli (commemorative e Regular) ha senso: c'è qualcosa di spuntato, oppure la moneta ha già voci
 * salvate (a bozza vuota "Save" le toglie: è il caso del tutto deselezionato). Con una moneta non ancora in
 * collezione e niente spuntato il pulsante sarebbe un tocco che non fa niente.
 *
 * Nessun pannello preseleziona più una finitura (2026-10-13): prima nelle commemorative "Standard" era già
 * spuntata (con una preselezione "morbida" che spariva se si spuntava qualcosa in una lettera, per evitare il
 * doppione "Standard" + "Standard · D"), ma una spunta già messa non si distingue da una scelta dell'utente.
 */
fun canSaveCollection(hasSaved: Boolean, anyChecked: Boolean): Boolean = hasSaved || anyChecked
