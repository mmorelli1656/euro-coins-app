package com.michele.eurocoins.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.michele.eurocoins.R
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.MintFinish
import com.michele.eurocoins.data.NO_MINT
import com.michele.eurocoins.data.NO_YEAR
import com.michele.eurocoins.data.YearOption
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.text.str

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
        Text(str(R.string.remove), color = MaterialTheme.colorScheme.error)
    }
}

/** Finestra di conferma: il testo dice cosa si perde; "Remove" in rosso, "Cancel" a fianco. */
@Composable
fun RemoveConfirmDialog(message: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        containerColor = MaterialTheme.colorScheme.surface,
        onDismissRequest = onDismiss,
        title = { DialogTitle(str(R.string.remove_question)) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(str(R.string.remove), color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(str(R.string.cancel)) } },
    )
}

/**
 * Uscendo da un pannello con dati scritti e non salvati ("indietro", trascinando, toccando fuori): si resta o si buttano. "Cancel"
 * non lo chiede, dice già che si rinuncia. Quando serve lo decide `hasUnsavedChanges`.
 */
@Composable
fun LeaveConfirmDialog(onLeave: () -> Unit, onStay: () -> Unit) {
    AlertDialog(
        containerColor = MaterialTheme.colorScheme.surface,
        onDismissRequest = onStay,
        title = { DialogTitle(str(R.string.leave_question)) },
        text = { Text(str(R.string.leave_message)) },
        confirmButton = {
            TextButton(onClick = onLeave) { Text(str(R.string.leave), color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onStay) { Text(str(R.string.stay)) } },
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
        labels.isEmpty() -> str(R.string.removes_value, denomination, where)
        labels.size == 1 -> str(R.string.removes_year, labels[0], denomination, where)
        labels.size <= MAX_LISTED_YEARS ->
            str(R.string.removes_years, labels.size, denomination, where, joinLabels(labels))
        else ->
            str(R.string.removes_many_years, labels.size, denomination, where, labels.take(MAX_LISTED_YEARS).joinToString(", "))
    }
    val letters = mints.filter { it != NO_MINT }.distinct().sorted()
    val withMints = when (letters.size) {
        0 -> base
        else -> base + " " + plural(R.plurals.removes_mints, letters.size, joinLabels(letters))
    }
    return withMints + extrasSentence(copies, notes)
}

/** " That is 5 coins in all. Your note is removed too.": solo se ci sono doppioni o note, altrimenti niente. */
private fun extrasSentence(copies: List<Int>, notes: Int): String = buildString {
    if (copies.any { it > 1 }) append(" " + plural(R.plurals.removes_total, copies.sum()))
    if (notes > 0) append(" " + plural(R.plurals.removes_notes, notes))
}

/** "Standard", "Standard and BU", "Standard, Standard (D) and BU (D)": un elenco per il testo di una conferma. */
private fun joinLabels(labels: List<String>): String = when (labels.size) {
    0 -> ""
    1 -> labels[0]
    else -> str(R.string.two_numbers, labels.dropLast(1).joinToString(", "), labels.last())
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
        return str(R.string.removes_coin, title) + extras
    }
    val labels = finishes.distinct()
        .sortedWith(compareBy({ it.mint != NO_MINT }, { it.mint }, { it.quality.ordinal }))
        .map { if (it.mint == NO_MINT) it.quality.label else "${it.quality.label} (${it.mint})" }
    return str(R.string.removes_finishes, joinLabels(labels), title) + extras
}
