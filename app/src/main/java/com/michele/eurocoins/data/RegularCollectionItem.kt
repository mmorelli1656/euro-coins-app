package com.michele.eurocoins.data

import androidx.room.ColumnInfo
import androidx.room.Entity

/**
 * Una moneta circolante posseduta: un taglio (denominazione) di una serie, in un anno e una
 * qualità specifici. Dati dell'UTENTE: tabella separata da `regular_issue_series` (il catalogo,
 * rigenerabile), mai toccata dal ripopolamento del dataset.
 *
 * A differenza di [CollectionItem] (Commemorative, dove anno+paese+tema identificano UNA moneta
 * precisa nel dataset), qui l'anno non è nel dataset — una `RegularIssueSeries` copre un
 * intervallo di anni con lo stesso disegno — quindi lo inserisce l'utente, e la stessa
 * (seriesKey, taglio) può avere più righe: un utente può possedere più annate dello stesso
 * disegno (es. 1 euro Belgio serie 2, sia 2018 sia 2020).
 *
 * [paese] è una copia di quando la voce è stata salvata: serve solo a riconoscere una voce
 * "orfana" se la chiave della serie cambiasse (vedi [stableKey]).
 */
@Entity(tableName = "regular_collection_items", primaryKeys = ["seriesKey", "taglio", "anno", "quality", "variety", "mint"])
data class RegularCollectionItem(
    val seriesKey: String,
    val taglio: String,
    val anno: Int,
    val quality: CoinQuality,
    /**
     * Varietà dell'annata (oggi solo [VARIETY_EFS], Grecia 2002), stringa vuota per la moneta
     * normale. Nella chiave: il 2002 greco di Atene e il 2002 EFS sono lo stesso anno e la stessa
     * qualità ma due monete, e un utente può averle entrambe. Vedi [RegularIssueSeries.varietyFor].
     */
    val variety: String = "",
    /** Zecca ([NO_MINT] = non indicata; poi la lettera: vedi [CollectionItem.mint]). Nella chiave, dopo la varietà. */
    val mint: String = NO_MINT,
    /** Prezzo pagato in centesimi di euro, se l'utente lo ha inserito. */
    override val priceCents: Int? = null,
    /** Giorno di acquisto (`LocalDate.toEpochDay()`), se l'utente lo ha inserito: vedi `PurchaseDates.kt`. */
    override val purchasedOn: Long? = null,
    val paese: String,
    val addedAt: Long,
    /** Quante copie di questa voce (stesso anno, finitura, varietà e zecca): vedi [CollectionItem.copies]. */
    @ColumnInfo(defaultValue = "1")
    override val copies: Int = 1,
    @ColumnInfo(defaultValue = "")
    override val coinNote: String = "",
    @ColumnInfo(defaultValue = "")
    override val others: List<CoinCopy> = emptyList(),
) : OwnedCoins

/** Un'annata inserita nel pannello di collezione, prima di essere salvata come [RegularCollectionItem]. */
data class RegularCollectionEntry(
    val anno: Int,
    val quality: CoinQuality,
    val priceCents: Int?,
    val variety: String = "",
    val purchasedOn: Long? = null,
    val mint: String = NO_MINT,
    /** `null` = restano quelle che la voce ha già: vedi [FinishEntry.others]. */
    val coinNote: String? = null,
    val others: List<CoinCopy>? = null,
)
