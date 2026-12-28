package com.michele.eurocoins.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Un pannello dal basso che si chiude sempre allo stesso modo: scivola giù e POI sparisce, anche da un suo pulsante (prima
 * "Save", "Cancel" e "Done" lo toglievano di colpo, mentre trascinandolo scivolava). Chi lo apre lo tiene nella composizione
 * finché non arriva `onDismiss`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Stable
class AppSheetState internal constructor(
    internal val sheet: SheetState,
    private val scope: CoroutineScope,
    private val onDismiss: State<() -> Unit>,
    closing: MutableState<Boolean>,
) {
    /** Vero mentre scivola giù. */
    var closing by closing
        private set

    /** Fa scivolare giù il pannello e poi chiama [then] (di base lo toglie). Cosa c'è da salvare va salvato PRIMA, subito. */
    fun close(then: () -> Unit = onDismiss.value) {
        if (closing) return
        closing = true
        scope.launch { sheet.hide() }.invokeOnCompletion {
            // Ancora in vista = il dito l'ha ripreso a metà discesa: resta aperto.
            if (sheet.isVisible) closing = false else then()
        }
    }

    /**
     * [value] com'era all'inizio della chiusura: "Save" scrive subito, e mentre il pannello scende i dati nuovi
     * cambierebbero le righe e i pulsanti sotto gli occhi.
     */
    @Composable
    fun <T> whileOpen(value: T): T {
        val last = remember { arrayOf<Any?>(value) }
        if (!closing) last[0] = value
        @Suppress("UNCHECKED_CAST")
        return last[0] as T
    }
}

/** [mayHide] falso = né il dito né un tocco fuori lo chiudono. [AppSheetState.close] lo chiude sempre. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberAppSheet(onDismiss: () -> Unit, mayHide: () -> Boolean = { true }): AppSheetState {
    val currentMayHide = rememberUpdatedState(mayHide)
    val currentOnDismiss = rememberUpdatedState(onDismiss)
    // Fuori dallo stato del pannello: il suo permesso di chiudersi serve già per crearlo.
    val closing = remember { mutableStateOf(false) }
    val confirm = remember { { target: SheetValue -> target != SheetValue.Hidden || closing.value || currentMayHide.value() } }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = confirm)
    val scope = rememberCoroutineScope()
    return remember(sheet, scope) { AppSheetState(sheet, scope, currentOnDismiss, closing) }
}

/**
 * Il contenitore di ogni pannello dell'app. Un pannello solo da leggere non ha il pulsante "Close": si trascina giù, si tocca
 * fuori o si torna indietro, e per TalkBack la maniglia ha la sua azione di chiusura.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(
    onDismiss: () -> Unit,
    state: AppSheetState = rememberAppSheet(onDismiss),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    dismissOnBack: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state.sheet,
        containerColor = containerColor,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = dismissOnBack),
        content = content,
    )
}
