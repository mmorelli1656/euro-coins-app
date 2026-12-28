package com.michele.eurocoins.ui.components

import com.michele.eurocoins.data.CoinCopy
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.CollectionItem
import com.michele.eurocoins.data.MAX_COPIES
import com.michele.eurocoins.data.OwnedCoins
import com.michele.eurocoins.data.RegularCollectionItem
import com.michele.eurocoins.data.coins

/**
 * Una moneta nella bozza dei pannelli di collezione: il prezzo è ancora il testo del campo. [id] la riconosce nella pagina
 * delle monete quando se ne toglie una in mezzo (la posizione cambia, i campi no).
 */
internal data class CoinDraft(val id: Int = 0, val price: String = "", val date: Long? = null, val note: String = "")

/** Una finitura appena spuntata: una moneta senza dati. */
internal val OneBlankCoin = listOf(CoinDraft())

internal fun OwnedCoins.toDrafts(): List<CoinDraft> =
    coins().mapIndexed { i, coin -> CoinDraft(i, formatPrice(coin.priceCents), coin.purchasedOn, coin.note) }

internal fun List<CoinDraft>.toCoins(): List<CoinCopy> = map { CoinCopy(parsePriceCents(it.price), it.date, it.note) }

/** "Add a coin": sempre vuota, un prezzo copiato per sbaglio dalla precedente falserebbe la spesa. */
internal fun List<CoinDraft>.withNewCoin(): List<CoinDraft> =
    if (size >= MAX_COPIES) this else this + CoinDraft(id = (maxOfOrNull { it.id } ?: -1) + 1)

internal fun List<CoinDraft>.replacing(coin: CoinDraft): List<CoinDraft> = map { if (it.id == coin.id) coin else it }

/**
 * Le monete di una finitura appena spuntata. Se nella stessa zecca (e anno) era spuntato "No finish", sono le stesse monete
 * di cui ora si dice la finitura: ne prende il numero, vuote da compilare, senza buttare quelle che in bozza hanno già dati.
 */
internal fun coinsWhenTicked(own: List<CoinDraft>, noFinishTicked: Boolean, noFinishCopies: Int): List<CoinDraft> =
    if (noFinishTicked) own.withCount(noFinishCopies) else own

/** [count] monete: ne aggiunge di vuote, o toglie dalla fine solo quelle vuote. "No finish" ha solo il numero, quindi arriva sempre a [count]. */
internal fun List<CoinDraft>.withCount(count: Int): List<CoinDraft> {
    var coins = this
    while (coins.size < count.coerceIn(1, MAX_COPIES)) coins = coins.withNewCoin()
    while (coins.size > count.coerceAtLeast(1) && coins.last().copy(id = 0) == CoinDraft()) coins = coins.dropLast(1)
    return coins
}

/**
 * Il pannello mostra il totale e la freccia verso la pagina delle monete, invece di prezzo e data, quando sono più di una; o
 * quando la sola rimasta ha una nota sua, che altrimenti non si vedrebbe da nessuna parte.
 */
internal val List<CoinDraft>.needsPage: Boolean get() = size > 1 || first().note.isNotEmpty()

/** Dati scritti a mano (prezzo, data, nota, più monete), che un "Save" senza più quella finitura cancellerebbe: prima si chiede conferma. */
internal val CollectionItem.hasCoinDetails: Boolean get() = hasDetails(quality)
internal val RegularCollectionItem.hasCoinDetails: Boolean get() = hasDetails(quality)

private fun OwnedCoins.hasDetails(quality: CoinQuality) =
    quality != CoinQuality.NO_FINISH && (copies > 1 || coinNote.isNotEmpty() || (priceCents ?: 0) > 0 || purchasedOn != null)
