package com.michele.eurocoins.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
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

/** In fondo alla card della collezione di una moneta con dettagli, in Simple mode: si leggono e non si modificano ("Rimuovi" è in alto). */
@Composable
fun SimpleDetailsFooter() {
    InfoNote(SIMPLE_MODE_DETAILS_NOTE, modifier = Modifier.padding(top = 8.dp))
}
