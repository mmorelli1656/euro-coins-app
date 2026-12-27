package com.michele.eurocoins.data

import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/**
 * Export della collezione in CSV (funzione Pro, 2026-12-19, mockup approvato): un solo file, una riga per MONETA
 * (finitura, zecca, annata, varietà e copia), le due sezioni insieme con la colonna "Catalog". Solo ciò che si possiede:
 * l'elenco delle mancanti è stato proposto e lasciato per dopo.
 *
 * Testi come nell'app (paese da `displayCountry()`, titolo da `displayTema()`, "Series N" come i chip), mai le
 * chiavi interne: il file si legge in un foglio di calcolo, non si reimporta (per quello c'è il backup su Drive).
 * Una voce la cui moneta non è più nel catalogo esce lo stesso, con paese/anno/tema salvati nella voce.
 *
 * "Copy" numera le copie della stessa voce (1, 2, 3…), ognuna con prezzo, data e "Coin note" suoi: la colonna del prezzo si
 * può sommare così com'è. "Note" è quella generale, ripetuta su ogni riga (così un filtro o un ordinamento non la perde).
 *
 * Formato: RFC 4180 (virgolette doppie dove servono, righe CRLF), con il BOM UTF-8 in testa perché Excel
 * altrimenti legge gli accenti come Latin-1. Date ISO ("2026-03-12"): ordinabili, senza ambiguità tra giorno e mese,
 * e Excel le riconosce in ogni lingua. Separatore e decimali seguono la lingua del telefono ([CsvFormat.forLocale]).
 */
internal data class CsvFormat(val separator: Char, val decimal: Char) {
    companion object {
        /** Virgola tra le colonne, punto nei prezzi ("3.00"): inglese e le lingue che scrivono i decimali col punto. */
        val COMMA = CsvFormat(separator = ',', decimal = '.')

        /** Punto e virgola tra le colonne, virgola nei prezzi ("3,00"): italiano, tedesco, francese, spagnolo… */
        val SEMICOLON = CsvFormat(separator = ';', decimal = ',')

        /**
         * La regola di Excel (2026-12-19, scelta del proprietario al posto di un'opzione nelle Impostazioni): dove i
         * decimali si scrivono con la virgola il separatore delle liste è il punto e virgola, e un CSV con la virgola
         * aperto con un doppio clic finisce tutto in una colonna. Quasi tutta l'area euro è in questo caso. Si guarda
         * la lingua del TELEFONO: chi ha Excel in un'altra lingua ha ancora il problema (raro). Google Sheets e Numbers
         * riconoscono da soli entrambi. Scartata la riga `sep=;` in testa: risolve Excel ma Sheets la mostra come dato.
         */
        fun forLocale(locale: Locale): CsvFormat =
            if (DecimalFormatSymbols.getInstance(locale).decimalSeparator == ',') SEMICOLON else COMMA
    }
}

internal fun csvHeader(): List<String> = str(R.string.csv_header).split('|')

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
    format: CsvFormat = CsvFormat.COMMA,
    notes: Map<String, String> = emptyMap(),
    regularNotes: List<RegularCollectionNote> = emptyList(),
): List<CsvRow> {
    val coinOrder = coins.withIndex().associate { (i, coin) -> coin.stableKey to (i to coin) }
    val commemorative = items
        .sortedWith(
            compareBy<CollectionItem> { coinOrder[it.coinKey]?.first ?: Int.MAX_VALUE }
                .thenBy { it.paese }.thenBy { it.anno }.thenBy { it.tema }
                .thenBy { it.mint }.thenBy { it.quality.ordinal },
        )
        .flatMap { item ->
            val coin = coinOrder[item.coinKey]?.second
            item.coins().mapIndexed { i, copy ->
                CsvRow(listOf(
                    str(R.string.csv_commemorative),
                    coin?.displayCountry() ?: item.paese,
                    (coin?.anno ?: item.anno).toString(),
                    coin?.displayTema() ?: item.tema,
                    "",
                    item.quality.label,
                    item.mint,
                    "",
                    (i + 1).toString(),
                    csvPrice(copy.priceCents, format),
                    csvDay(copy.purchasedOn),
                    csvAdded(item.addedAt, zone),
                    csvNote(copy.note),
                    csvNote(notes[item.coinKey].orEmpty()),
                ))
            }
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
        sortKey to item.coins().mapIndexed { i, copy ->
            CsvRow(listOf(
                str(R.string.csv_regular),
                sortKey.country,
                if (item.anno == NO_YEAR) "" else item.anno.toString(),
                item.taglio,
                seriesNumber?.let { seriesTitle(it) }.orEmpty(),
                item.quality.label,
                item.mint,
                item.variety,
                (i + 1).toString(),
                csvPrice(copy.priceCents, format),
                csvDay(copy.purchasedOn),
                csvAdded(item.addedAt, zone),
                csvNote(copy.note),
                csvNote(regularNotes.firstOrNull { item.hasNote(it) }?.note.orEmpty()),
            ))
        }
    }.sortedWith(
        // Per paese, serie, taglio dal più grande (come la schermata del paese), annata, varietà, zecca, finitura.
        compareBy<Pair<RegularSortKey, List<CsvRow>>> { it.first.country }
            .thenBy { it.first.series }
            .thenBy { it.first.denomination }
            .thenBy { it.first.item.anno }
            .thenBy { it.first.item.variety }
            .thenBy { it.first.item.mint }
            .thenBy { it.first.item.quality.ordinal },
    ).flatMap { it.second }

    return commemorative + regular
}

private data class RegularSortKey(val country: String, val series: Int, val denomination: Int, val item: RegularCollectionItem)

/** Il file intero: BOM, intestazione e righe, separate da CRLF come chiede RFC 4180, con il separatore di [format]. */
internal fun collectionCsv(rows: List<CsvRow>, format: CsvFormat = CsvFormat.COMMA): String = buildString {
    append('﻿')
    append(csvHeader().joinToString(format.separator.toString()) { csvCell(it, format.separator) })
    append("\r\n")
    rows.forEach { row ->
        append(row.cells.joinToString(format.separator.toString()) { csvCell(it, format.separator) })
        append("\r\n")
    }
}

/** Nome proposto nel "Salva con nome": la data dice quale copia è la più recente. */
internal fun collectionCsvFileName(today: LocalDate): String = str(R.string.csv_file_name, today)

/** Virgolette solo dove servono (separatore, virgolette, a capo), raddoppiando quelle interne. */
internal fun csvCell(value: String, separator: Char = ','): String =
    if (value.any { it == separator || it == '"' || it == '\n' || it == '\r' }) "\"" + value.replace("\"", "\"\"") + "\"" else value

/**
 * Una nota scritta a mano: se comincia come una formula ("=", "+", "-", "@") Excel la calcolerebbe, e mostrerebbe un errore al
 * posto del testo. L'apostrofo davanti è il modo di Excel per dire "è testo".
 */
internal fun csvNote(note: String): String = if (note.firstOrNull() in setOf('=', '+', '-', '@')) "'$note" else note

private fun csvPrice(cents: Int?, format: CsvFormat): String =
    if (cents == null || cents <= 0) "" else String.format(Locale.ROOT, "%d%c%02d", cents / 100, format.decimal, cents % 100)

private fun csvDay(epochDay: Long?): String = epochDay?.let { LocalDate.ofEpochDay(it).toString() }.orEmpty()

private fun csvAdded(millis: Long, zone: ZoneId): String =
    if (millis <= 0) "" else Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().toString()
