package com.michele.eurocoins.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/**
 * Export della collezione in CSV (funzione Pro, 2026-12-19, mockup approvato): un solo file, una riga per VOCE
 * (finitura, zecca, annata e varietà), le due sezioni insieme con la colonna "Catalog". Solo ciò che si possiede:
 * l'elenco delle mancanti è stato proposto e lasciato per dopo.
 *
 * Testi come nell'app (paese da `displayCountry()`, titolo da `displayTema()`, "Series N" come i chip), mai le
 * chiavi interne: il file si legge in un foglio di calcolo, non si reimporta (per quello c'è il backup su Drive).
 * Una voce la cui moneta non è più nel catalogo esce lo stesso, con paese/anno/tema salvati nella voce.
 *
 * Formato: RFC 4180 (virgola, virgolette doppie dove servono, righe CRLF), con il BOM UTF-8 in testa perché Excel
 * altrimenti legge gli accenti come Latin-1. Prezzi con il punto ("3.00"), date ISO ("2026-03-12"): ordinabili e
 * senza ambiguità tra giorno e mese. Limite noto: Excel in italiano usa il punto e virgola come separatore e con
 * un doppio clic mette tutto in una colonna (Dati → Da testo/CSV lo legge bene; Google Sheets e Numbers sì).
 */
internal val CSV_HEADER = listOf(
    "Catalog", "Country", "Year", "Coin", "Series", "Finish", "Mint", "Variety", "Price (EUR)", "Date", "Added",
)

/** Una riga del file, già nel testo che compare (stringa vuota = nessun valore). */
internal data class CsvRow(val cells: List<String>)

/**
 * Le righe del file. [coins] e [allSeries] sono il catalogo INTERO (anche i microstati nascosti dalle Impostazioni:
 * le voci restano della collezione e il file le deve nominare per bene). [zone] serve a "Added" (`addedAt` è un
 * istante, si scrive il giorno locale).
 */
internal fun collectionCsvRows(
    items: List<CollectionItem>,
    regularItems: List<RegularCollectionItem>,
    coins: List<Coin>,
    allSeries: List<RegularIssueSeries>,
    zone: ZoneId = ZoneId.systemDefault(),
): List<CsvRow> {
    val coinOrder = coins.withIndex().associate { (i, coin) -> coin.stableKey to (i to coin) }
    val commemorative = items
        .sortedWith(
            compareBy<CollectionItem> { coinOrder[it.coinKey]?.first ?: Int.MAX_VALUE }
                .thenBy { it.paese }.thenBy { it.anno }.thenBy { it.tema }
                .thenBy { it.mint }.thenBy { it.quality.ordinal },
        )
        .map { item ->
            val coin = coinOrder[item.coinKey]?.second
            CsvRow(
                listOf(
                    "Commemorative",
                    coin?.displayCountry() ?: item.paese,
                    (coin?.anno ?: item.anno).toString(),
                    coin?.displayTema() ?: item.tema,
                    "",
                    item.quality.label,
                    item.mint,
                    "",
                    csvPrice(item.priceCents),
                    csvDay(item.purchasedOn),
                    csvAdded(item.addedAt, zone),
                ),
            )
        }

    val seriesByKey = allSeries.associateBy { it.stableKey }
    val regular = regularItems.map { item ->
        val owner = seriesByKey[item.seriesKey]
        // La serie GUARDATA che contiene l'annata (il 5 cent francese del 2023 è della serie 2, anche se salvato con
        // la chiave della serie 1): la stessa che l'app mostra, e quella che "Series N" deve nominare.
        val country = owner?.let { o -> allSeries.filter { it.paese == o.paese }.sortedBy { it.ordineCronologico } }.orEmpty()
        val viewedOrder = owner?.let { viewedDenomination(allSeries, it, item).ordine }
        val seriesNumber = country.indexOfFirst { it.ordineCronologico == viewedOrder }.takeIf { it >= 0 }?.plus(1)
        val sortKey = RegularSortKey(
            country = owner?.displayCountry() ?: item.paese,
            series = seriesNumber ?: Int.MAX_VALUE,
            denomination = REGULAR_DENOMINATIONS.size - REGULAR_DENOMINATIONS.indexOf(item.taglio),
            item = item,
        )
        sortKey to CsvRow(
            listOf(
                "Regular Issues",
                sortKey.country,
                if (item.anno == NO_YEAR) "" else item.anno.toString(),
                item.taglio,
                seriesNumber?.let { seriesTitle(it) }.orEmpty(),
                item.quality.label,
                item.mint,
                item.variety,
                csvPrice(item.priceCents),
                csvDay(item.purchasedOn),
                csvAdded(item.addedAt, zone),
            ),
        )
    }.sortedWith(
        // Per paese, serie, taglio dal più grande (come la schermata del paese), annata, varietà, zecca, finitura.
        compareBy<Pair<RegularSortKey, CsvRow>> { it.first.country }
            .thenBy { it.first.series }
            .thenBy { it.first.denomination }
            .thenBy { it.first.item.anno }
            .thenBy { it.first.item.variety }
            .thenBy { it.first.item.mint }
            .thenBy { it.first.item.quality.ordinal },
    ).map { it.second }

    return commemorative + regular
}

private data class RegularSortKey(val country: String, val series: Int, val denomination: Int, val item: RegularCollectionItem)

/** Il file intero: BOM, intestazione e righe, separate da CRLF come chiede RFC 4180. */
internal fun collectionCsv(rows: List<CsvRow>): String = buildString {
    append('﻿')
    append(CSV_HEADER.joinToString(",") { csvCell(it) })
    append("\r\n")
    rows.forEach { row ->
        append(row.cells.joinToString(",") { csvCell(it) })
        append("\r\n")
    }
}

/** Nome proposto nel "Salva con nome": la data dice quale copia è la più recente. */
internal fun collectionCsvFileName(today: LocalDate): String = "euro-coins-collection-$today.csv"

/** Virgolette solo dove servono (virgola, virgolette, a capo), raddoppiando quelle interne. */
internal fun csvCell(value: String): String =
    if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + value.replace("\"", "\"\"") + "\"" else value

private fun csvPrice(cents: Int?): String =
    if (cents == null || cents <= 0) "" else String.format(Locale.ROOT, "%d.%02d", cents / 100, cents % 100)

private fun csvDay(epochDay: Long?): String = epochDay?.let { LocalDate.ofEpochDay(it).toString() }.orEmpty()

private fun csvAdded(millis: Long, zone: ZoneId): String =
    if (millis <= 0) "" else Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().toString()
