package com.michele.eurocoins.ui.home

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// La fascia delle monete nelle due schede della Home, senza disegno: UNA regola (2026-12-31) per i caratteri grandi, il
// promemoria di backup e gli schermi bassi. La fascia prende ciò che i testi lasciano; se è poco si stringe con le sue monete, e
// solo sotto [MinBandHeight] la scheda si allunga e la Home scorre.

/** Fascia comoda: da qui in su le monete non crescono più, l'avanzo è aria. */
internal val BandHeight = 153.dp

/** Sotto questa altezza le monete (80 dp) diventerebbero un ornamento: meglio che la Home scorra. */
internal val MinBandHeight = 110.dp

private val FullCoin = 113.dp

/** Aria sopra e sotto le monete, insieme, quando la fascia è stretta. */
private val TightAir = 30.dp

/** Quanto scende la fila in una fascia stretta: le due monete centrali sono rialzate e finirebbero a 9 dp dal bordo della scheda. */
private val TightDrop = 6.dp

/** Diametro delle monete centrali in una fascia alta [room]; [fitWidth] è il massimo che sta in larghezza. */
internal fun bandCoin(room: Dp, fitWidth: Dp): Dp = minOf(FullCoin, room - TightAir, fitWidth)

/** Zero nella fascia comoda, [TightDrop] da quando le monete cominciano a rimpicciolire; in mezzo cresce senza salti. */
internal fun bandDrop(room: Dp): Dp {
    val tight = FullCoin + TightAir
    return TightDrop * ((BandHeight - room) / (BandHeight - tight)).coerceIn(0f, 1f)
}

/**
 * Una riga di dati come "616 coins · 24 countries · 2004–2026", a capo solo tra un dato e l'altro: il numero resta con la sua
 * parola e il puntino sparisce invece di restare appeso. [fits] dice se un testo sta in una riga.
 */
internal fun wrapAtDots(text: String, fits: (String) -> Boolean): String =
    text.split(DOT).reduce { done, next ->
        val line = done.substringAfterLast('\n') + DOT + next
        if (fits(line)) done + DOT + next else done + "\n" + next
    }

private const val DOT = " · "
