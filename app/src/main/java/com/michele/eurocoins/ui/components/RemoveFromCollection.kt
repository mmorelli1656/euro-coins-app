package com.michele.eurocoins.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.MintFinish
import com.michele.eurocoins.data.NO_MINT
import com.michele.eurocoins.data.NO_YEAR
import com.michele.eurocoins.data.YearOption

/**
 * "Remove" dei pannelli della collezione (commemorative e Regular Issues): toglie dalla collezione TUTTO ciò che il
 * pannello vede per quella moneta, con una conferma. Sta in basso a sinistra, in testo rosso (il colore del
 * distruttivo, come "Reset collection"), lontano da Cancel e Save; compare solo se c'è già qualcosa di salvato.
 * Non serve nessuna funzione nuova nel database: è il salvataggio con zero spunte, che già sostituisce tutto.
 * (2026-10-08, mockup approvato.) Nelle Regular vale per il taglio della serie guardata, cioè le annate nella sua
 * finestra: quelle di un'altra serie sono un'altra riga e restano.
 */
@Composable
fun RemoveButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text("Remove", color = MaterialTheme.colorScheme.error)
    }
}

/** Finestra di conferma: il testo dice cosa si perde; "Remove" in rosso, "Cancel" a fianco. */
@Composable
fun RemoveConfirmDialog(message: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        containerColor = MaterialTheme.colorScheme.surface,
        onDismissRequest = onDismiss,
        title = { DialogTitle("Remove from collection?") },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Remove", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Quante annate elencare nel testo prima di abbreviare con "…" (con 12 annate il testo sarebbe un muro). */
private const val MAX_LISTED_YEARS = 6

/**
 * Testo di conferma di un taglio Regular: quante annate si perdono e quali (la varietà EFS compare come "2002 EFS").
 * Una sola annata si nomina; da due in su si conta e si elencano le prime [MAX_LISTED_YEARS].
 */
internal fun regularRemovalMessage(
    denomination: String,
    where: String,
    years: List<YearOption>,
    /** Zecche con lettera tra le voci che si perdono (vuota = nessuna): si nominano in una frase a parte. */
    mints: Collection<String> = emptyList(),
    /** Le copie di ogni voce che si perde e quante note (quella generale e quelle delle singole monete): vedi [extrasSentence]. */
    copies: List<Int> = emptyList(),
    notes: Int = 0,
): String {
    // Si contano e si elencano solo gli anni veri: la voce senza anno (Simple mode) non è un anno e non ha dettagli da
    // perdere. Prima entrava nel conto ("all 2 years … no year and 2026"). Da sola: "This removes 2 euro for …".
    val labels = years.distinct().filter { it.year != NO_YEAR }
        .sortedWith(compareBy({ it.year }, { it.variety }))
        .map { if (it.variety.isEmpty()) "${it.year}" else "${it.year} ${it.variety}" }
    val base = when {
        labels.isEmpty() -> "This removes $denomination for $where."
        labels.size == 1 -> "This removes ${labels[0]} of $denomination for $where."
        labels.size <= MAX_LISTED_YEARS ->
            "This removes all ${labels.size} years of $denomination for $where: " +
                labels.dropLast(1).joinToString(", ") + " and " + labels.last() + "."
        else ->
            "This removes all ${labels.size} years of $denomination for $where: " +
                labels.take(MAX_LISTED_YEARS).joinToString(", ") + "…"
    }
    val letters = mints.filter { it != NO_MINT }.distinct().sorted()
    val withMints = when (letters.size) {
        0 -> base
        1 -> "$base Mint ${letters[0]} is included."
        else -> "$base Mints ${joinLabels(letters)} are included."
    }
    return withMints + extrasSentence(copies, notes)
}

/** " That is 5 coins in all. Your note is removed too.": solo se ci sono doppioni o note, altrimenti niente. */
private fun extrasSentence(copies: List<Int>, notes: Int): String = buildString {
    if (copies.any { it > 1 }) append(" That is ${copies.sum()} coins in all.")
    if (notes == 1) append(" Your note is removed too.")
    if (notes > 1) append(" Your notes are removed too.")
}

/** "Standard", "Standard and BU", "Standard, Standard (D) and BU (D)": un elenco per il testo di una conferma. */
private fun joinLabels(labels: List<String>): String = when (labels.size) {
    0 -> ""
    1 -> labels[0]
    else -> labels.dropLast(1).joinToString(", ") + " and " + labels.last()
}

/**
 * Testo di conferma di una commemorativa: quali finiture si perdono. La voce senza zecca si nomina con la sola
 * finitura, quelle con zecca con la lettera ("Standard (D)").
 */
internal fun commemorativeRemovalMessageFor(
    title: String,
    finishes: Collection<MintFinish>,
    copies: List<Int> = emptyList(),
    notes: Int = 0,
): String {
    val extras = extrasSentence(copies, notes)
    // Solo la voce della Simple mode: "No finish" non è un nome da elencare ("This removes No finish for …").
    if (finishes.isNotEmpty() && finishes.all { it.quality == CoinQuality.NO_FINISH && it.mint == NO_MINT }) {
        return "This removes $title from your collection.$extras"
    }
    val labels = finishes.distinct()
        .sortedWith(compareBy({ it.mint != NO_MINT }, { it.mint }, { it.quality.ordinal }))
        .map { if (it.mint == NO_MINT) it.quality.label else "${it.quality.label} (${it.mint})" }
    return "This removes ${joinLabels(labels)} for $title.$extras"
}
