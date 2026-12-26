package com.michele.eurocoins.data

import androidx.room.TypeConverter
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * UNA moneta fisica di una voce di collezione: quanto è stata pagata, quando, e una nota sua. Tutto facoltativo (Pro,
 * 2026-12-25: prima i doppioni avevano un prezzo e una data in comune, e per il proprietario era troppo limitante).
 *
 * È scritta come JSON nella colonna `others` del database e nel backup: un campo nuovo deve avere un DEFAULT, o i dati già
 * salvati non si leggono più.
 */
@Serializable
data class CoinCopy(val priceCents: Int? = null, val purchasedOn: Long? = null, val note: String = "")

/**
 * Le monete di una voce ([CollectionItem] o [RegularCollectionItem]). La PRIMA sta nelle colonne di sempre ([priceCents],
 * [purchasedOn], [coinNote]) e le altre [copies] - 1 in [others], nella stessa riga: così ogni lettura, scrittura e
 * cancellazione di una voce porta con sé le sue monete, senza una tabella da tenere allineata. Si leggono da [coins].
 */
interface OwnedCoins {
    val priceCents: Int?
    val purchasedOn: Long?
    val copies: Int
    val coinNote: String
    val others: List<CoinCopy>
}

/** Tutte le monete della voce, sempre [OwnedCoins.copies]: quelle senza dati sono vuote. */
fun OwnedCoins.coins(): List<CoinCopy> =
    listOf(CoinCopy(priceCents, purchasedOn, coinNote)) + others.padded(copies - 1)

/** La somma dei prezzi scritti, o `null` se nessuna moneta ne ha uno (0 vale "non indicato", come nel resto dell'app). */
fun List<CoinCopy>.totalCents(): Long? = sumOf { (it.priceCents ?: 0).coerceAtLeast(0).toLong() }.takeIf { it > 0 }

/** Quante monete di queste voci hanno una nota propria: si dicono prima di toglierle. */
fun Collection<OwnedCoins>.coinNotes(): Int = sumOf { item -> item.coins().count { it.note.isNotEmpty() } }

/** Esattamente [size] monete: quelle in più si lasciano, quelle che mancano sono [blank]. */
internal fun List<CoinCopy>.padded(size: Int, blank: CoinCopy = CoinCopy()): List<CoinCopy> =
    take(size.coerceAtLeast(0)) + List((size - this.size).coerceAtLeast(0)) { blank }

/** `others` in Room: JSON, e stringa vuota (il DEFAULT della colonna) per la voce di una moneta sola. */
class CoinCopyConverters {
    @TypeConverter
    fun othersToString(value: List<CoinCopy>): String = if (value.isEmpty()) "" else json.encodeToString(value)

    @TypeConverter
    fun othersFromString(value: String): List<CoinCopy> = if (value.isEmpty()) emptyList() else json.decodeFromString(value)

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
