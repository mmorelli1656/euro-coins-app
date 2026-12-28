package com.michele.eurocoins.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str

/**
 * Simple mode accesa (Impostazioni, sezione Collection; si chiamava "Quick add", la chiave salvata è ancora
 * `quick_add`). Il tocco sulla casella di una moneta aggiunge la voce "No finish" o la toglie, senza aprire il
 * pannello; una moneta con dettagli chiede conferma prima di toglierli (`quickTapFor`, `quickTapForRegular`). Dal
 * 2026-12-19 è una modalità vera: il pannello non si apre mai, nemmeno dal dettaglio, e i dettagli già presenti si
 * leggono senza poterli modificare. Fornito da `MainActivity`.
 */
val LocalQuickAdd = compositionLocalOf { false }

/** Testo della card COLLECTION con la Simple mode accesa, sotto i dettagli di una moneta che ne ha (sola lettura). */
val SIMPLE_MODE_DETAILS_NOTE: String get() = str(R.string.simple_mode_note)

/**
 * Card COLLECTION in Simple mode di una moneta segnata solo con il tocco ("No finish"): dice soltanto che è in
 * collezione, senza "No finish · No year" (mockup approvato), e un pulsante a contorno per toglierla.
 */
@Composable
fun SimpleOwnedContent(onRemove: () -> Unit) {
    Text(
        text = str(R.string.in_your_collection),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
    )
    SimpleRemoveButton(onRemove)
}

/** Il pulsante a contorno che toglie la moneta in Simple mode, con o senza dettagli. */
@Composable
private fun SimpleRemoveButton(onRemove: () -> Unit) {
    OutlinedButton(
        onClick = onRemove,
        shape = RoundedCornerShape(50),
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp).heightIn(min = 48.dp),
    ) { Text(str(R.string.remove_from_collection), textAlign = TextAlign.Center) }
}

/**
 * In fondo alla card COLLECTION di una moneta con dettagli, in Simple mode: si leggono e non si modificano, ma la moneta si
 * può togliere anche da qui, come dalla casella dell'elenco (2026-12-28: prima bisognava tornare alla lista).
 */
@Composable
fun SimpleDetailsFooter(onRemove: () -> Unit) {
    InfoNote(SIMPLE_MODE_DETAILS_NOTE, modifier = Modifier.padding(top = 12.dp))
    SimpleRemoveButton(onRemove)
}
