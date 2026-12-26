package com.michele.eurocoins.data

import androidx.room.ColumnInfo
import androidx.room.Entity

/**
 * Cosa l'utente ha scritto per UNA finitura nel pannello: prezzo e data di acquisto della prima moneta, entrambi
 * facoltativi, e le altre monete uguali.
 *
 * [coinNote] e [others] `null` = "non le tocco": il salvataggio tiene quelle che la voce ha già. È il valore predefinito
 * perché un salvataggio che SOSTITUISCE le voci non deve cancellare i doppioni se chi lo chiama non ne sa niente.
 */
data class FinishEntry(
    val priceCents: Int?,
    val purchasedOn: Long?,
    val coinNote: String? = null,
    val others: List<CoinCopy>? = null,
)

/**
 * Una moneta posseduta in una certa qualità. Dati dell'UTENTE: vivono in una
 * tabella separata da `coins` (che è un catalogo rigenerabile) e non vengono
 * mai toccati dal ripopolamento del dataset.
 *
 * [anno]/[paese]/[tema] sono una copia di quando la voce è stata salvata:
 * servono solo a riconoscere una voce "orfana" se la chiave della moneta
 * cambiasse (vedi [stableKey]).
 */
@Entity(tableName = "collection_items", primaryKeys = ["coinKey", "quality", "mint"])
data class CollectionItem(
    val coinKey: String,
    val quality: CoinQuality,
    /**
     * Zecca della moneta ([NO_MINT] = non indicata; poi la lettera, oggi solo la Germania: vedi [mintLettersFor]).
     * Nella chiave: la stessa finitura di due zecche sono due monete, ognuna con il suo prezzo e la sua data.
     */
    val mint: String = NO_MINT,
    /** Prezzo pagato in centesimi di euro, se l'utente lo ha inserito. */
    override val priceCents: Int? = null,
    /** Giorno di acquisto (`LocalDate.toEpochDay()`), se l'utente lo ha inserito: vedi `PurchaseDates.kt`. */
    override val purchasedOn: Long? = null,
    val anno: Int,
    val paese: String,
    val tema: String,
    val addedAt: Long,
    /**
     * Quante copie di QUESTA voce (stessa moneta, finitura e zecca), da 1 a [MAX_COPIES]. Funzione Pro (2026-12-25).
     * [priceCents], [purchasedOn] e [coinNote] sono della prima; le altre stanno in [others] (vedi [OwnedCoins]). I totali
     * dell'app contano le monete diverse, mai le copie.
     */
    @ColumnInfo(defaultValue = "1")
    override val copies: Int = 1,
    /** La nota di questa sola moneta; quella generale, della moneta in ogni finitura, è [CollectionNote]. */
    @ColumnInfo(defaultValue = "")
    override val coinNote: String = "",
    @ColumnInfo(defaultValue = "")
    override val others: List<CoinCopy> = emptyList(),
) : OwnedCoins
