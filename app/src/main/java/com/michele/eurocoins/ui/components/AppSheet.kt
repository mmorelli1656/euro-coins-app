package com.michele.eurocoins.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.offset
import com.michele.eurocoins.ui.theme.Motion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
    internal val keyboard: SheetKeyboard,
) {
    /** Vero mentre scivola giù. */
    var closing by closing
        private set

    /** Fa scivolare giù il pannello e poi chiama [then] (di base lo toglie). Cosa c'è da salvare va salvato PRIMA, subito. */
    fun close(then: () -> Unit = onDismiss.value) {
        if (closing) return
        closing = true
        keyboard.leave()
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

/**
 * La tastiera sotto un pannello che si chiude. Material alza il pannello accorciando lo spazio in cui vive: con la tastiera che
 * scende, a ogni fotogramma cambiavano il punto d'arrivo (e la discesa ripartiva da capo, ferma) e l'altezza del contenuto. Qui
 * il pannello vive sempre in tutto lo schermo e lo spazio della tastiera è un margine in fondo, che alla chiusura resta com'era
 * ([held]): la tastiera se ne va mentre il pannello scende tutto intero, in una corsa sola.
 */
@Stable
internal class SheetKeyboard {
    /** Lo spazio tenuto fermo mentre il pannello scende, in pixel; 0 = quello vero della tastiera. */
    private var held by mutableFloatStateOf(0f)

    /** Vero da quando il pannello comincia ad andarsene, finché il dito non lo riporta su. */
    private var leaving by mutableStateOf(false)

    private var current = 0
    private var hideKeyboard: () -> Unit = {}

    /** Il pannello se ne va: manda via la tastiera e ne tiene lo spazio. */
    fun leave() {
        if (leaving) return
        held = maxOf(held, current.toFloat())
        leaving = true
        hideKeyboard()
    }

    /** Si legge solo misurando, o il pannello si ricomporrebbe a ogni fotogramma della tastiera. */
    fun space(keyboard: Int): Int {
        current = keyboard
        return maxOf(keyboard, held.roundToInt())
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun Effects(sheet: SheetState) {
        val controller = LocalSoftwareKeyboardController.current
        val focus = LocalFocusManager.current
        DisposableEffect(controller, focus) {
            hideKeyboard = {
                controller?.hide()
                // Con la tastiera già giù (la conferma di uscita la chiude) il campo ancora scelto la riaprirebbe. Se invece è
                // aperta il cursore resta: toglierlo la faceva passare dai numeri alle lettere, più alta, mentre scendeva.
                if (current == 0) focus.clearFocus()
            }
            onDispose { hideKeyboard = {} }
        }
        LaunchedEffect(leaving) {
            if (!leaving) {
                // Riportato su dal dito: lo spazio della tastiera, che non c'è più, si richiude.
                if (held > 0f) animate(held, 0f, animationSpec = tween(Motion.NORMAL, easing = Motion.Standard)) { value, _ -> held = value }
                return@LaunchedEffect
            }
            // Un fotogramma, perché la discesa sia cominciata.
            withFrameNanos {}
            var lowest = sheet.requireOffset()
            snapshotFlow { sheet.requireOffset() to sheet.targetValue }.first { (offset, target) ->
                val back = target != SheetValue.Hidden || offset < lowest - 1f
                lowest = maxOf(lowest, offset)
                back
            }
            leaving = false
        }
    }
}

/** Restituisce al pannello lo spazio che Material gli toglie per la tastiera: ci pensa [keyboardMargin], che sa tenerlo fermo. */
private fun Modifier.fullHeight(): Modifier = composed {
    val ime = WindowInsets.ime
    layout { measurable, constraints ->
        val sheet = measurable.measure(constraints.copy(maxHeight = constraints.maxHeight + ime.getBottom(this)))
        layout(sheet.width, sheet.height.coerceAtMost(constraints.maxHeight)) { sheet.place(0, 0) }
    }
}

/**
 * Il margine della tastiera in fondo al contenuto. I pannelli mettono già da soli quello della barra dei gesti, che cresce mentre
 * la tastiera scende: si toglie da questo, così la somma resta ferma.
 */
@Composable
private fun Modifier.keyboardMargin(keyboard: SheetKeyboard): Modifier {
    val ime = WindowInsets.ime
    val bars = WindowInsets.navigationBars
    return layout { measurable, constraints ->
        val now = ime.getBottom(this)
        val bar = bars.getBottom(this)
        val margin = maxOf(bar, keyboard.space(now)) - maxOf(bar - now, 0)
        val content = measurable.measure(constraints.offset(vertical = -margin))
        layout(content.width, constraints.constrainHeight(content.height + margin)) { content.place(0, 0) }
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
    val keyboard = remember { SheetKeyboard() }
    val confirm = remember {
        { target: SheetValue ->
            when {
                target != SheetValue.Hidden || closing.value -> true
                // Trascinato giù o toccato fuori: a farlo scendere è Material, subito dopo questo sì.
                currentMayHide.value() -> { keyboard.leave(); true }
                else -> false
            }
        }
    }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = confirm)
    val scope = rememberCoroutineScope()
    return remember(sheet, scope) { AppSheetState(sheet, scope, currentOnDismiss, closing, keyboard) }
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
        modifier = Modifier.fullHeight(),
        sheetState = state.sheet,
        containerColor = containerColor,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = dismissOnBack),
    ) {
        state.keyboard.Effects(state.sheet)
        Column(Modifier.fillMaxWidth().keyboardMargin(state.keyboard), content = content)
    }
}
