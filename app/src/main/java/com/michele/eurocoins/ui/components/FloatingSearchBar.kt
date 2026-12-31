package com.michele.eurocoins.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.State
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.theme.Motion
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlin.math.roundToInt

private val BarHeight = 72.dp
private val BarBottomMargin = 24.dp
private val BarSideMargin = 8.dp
private val BarDeadZone = 32.dp
private val BarButtonSize = 48.dp

/**
 * Spazio da lasciare in fondo a una lista/griglia perché l'ultimo elemento
 * non resti sotto la barra flottante (altezza + margine + barra di
 * navigazione, o tastiera quando è aperta).
 */
@Composable
fun floatingBarClearance(): Dp {
    val insets = WindowInsets.navigationBars.union(WindowInsets.ime)
    return BarHeight + BarBottomMargin + 16.dp + insets.asPaddingValues().calculateBottomPadding()
}

private val HideAfterScroll = 40.dp
private val ShowAfterScroll = 16.dp

/**
 * Se la barra è nascosta: scorrere la lista verso il basso la fa uscire dal bordo, scorrere verso
 * l'alto (o tornare in cima) la riporta. Chi sfoglia in fretta non se la trova sopra le righe.
 * Le soglie evitano che un tremolio del dito la faccia lampeggiare; contano solo gli spostamenti
 * REALI della lista (`consumed`), quindi una lista che non scorre la lascia sempre visibile.
 *
 * Lo stato va creato dalla schermata ([rememberFloatingBarState]), messo con `nestedScroll` su un
 * antenato sia della lista sia della barra (il Box che li contiene) e passato alla barra.
 */
@Stable
class FloatingBarState internal constructor(private val hidePx: Float, private val showPx: Float) {
    var hidden by mutableStateOf(false)
        private set

    /** 0 = in vista, 1 = fuori dallo schermo. Vive qui e non nella barra: ogni scheda ha la sua, e parte da dov'era l'altra. */
    internal val hideProgress = Animatable(0f)

    fun show() {
        hidden = false
        travel = 0f
    }

    // Spostamento accumulato nella direzione corrente: negativo = la lista scorre verso il basso.
    private var travel = 0f

    val connection = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            val dy = consumed.y
            if (dy == 0f) return Offset.Zero
            if (dy * travel < 0f) travel = 0f
            travel += dy
            if (travel < -hidePx) hidden = true else if (travel > showPx) hidden = false
            return Offset.Zero
        }
    }
}

/** [keys] cambiati (es. scheda diversa di Browse) riportano la barra visibile, facendola salire se era nascosta. */
@Composable
fun rememberFloatingBarState(vararg keys: Any?): FloatingBarState {
    val density = LocalDensity.current
    val state = remember(density) {
        FloatingBarState(hidePx = with(density) { HideAfterScroll.toPx() }, showPx = with(density) { ShowAfterScroll.toPx() })
    }
    LaunchedEffect(state, *keys) { state.show() }
    return state
}

/**
 * Il testo scritto nella barra, tenuto dalla schermata: "indietro" e la freccia in alto lo svuotano da fuori.
 *
 * Testo e cursore restano QUI, il ViewModel riceve solo le copie ([onChange]): il valore che ne torna passa da un StateFlow
 * e arriva con uno o più fotogrammi di ritardo, e un campo che riceve un valore vecchio riporta il testo e il cursore
 * indietro (cursore dopo la terza lettera, caratteri persi).
 */
@Stable
class SearchFieldState internal constructor(initial: String, private val onChange: State<(String) -> Unit>) {
    internal var field by mutableStateOf(TextFieldValue(initial, TextRange(initial.length)))
        private set

    val text: String get() = this.field.text

    /** Qualcosa di scritto, spazi esclusi: come per il ViewModel, uno spazio da solo non è una ricerca. */
    val hasQuery: Boolean by derivedStateOf { field.text.isNotBlank() }

    internal fun update(value: TextFieldValue) {
        val changed = value.text != field.text
        field = value
        if (changed) onChange.value(value.text)
    }

    fun clear() = write("")

    /** Mette [text] al posto di quello scritto, con il cursore in fondo. */
    fun write(text: String) = update(TextFieldValue(text, TextRange(text.length)))
}

/** [initial] vale solo alla nascita (anche al ritorno da un dettaglio): poi il testo lo tiene lo stato. */
@Composable
fun rememberSearchField(initial: String, onChange: (String) -> Unit): SearchFieldState {
    val current = rememberUpdatedState(onChange)
    return remember { SearchFieldState(initial, current) }
}

/**
 * Barra a pillola fissa in basso: ricerca a sinistra, a destra due cerchi uguali, ordine e filtri (2026-12-28; prima un solo
 * pulsante con la scritta). Lo sfondo è vetro smerigliato: [hazeState] deve essere lo
 * stesso passato con `hazeSource` al contenuto che scorre sotto. Sotto
 * Android 12 (niente RenderEffect) resta il solo fondo semitrasparente.
 *
 * Va posta in un Box a schermo intero con `Modifier.align(BottomCenter)`;
 * sale da sola sopra la tastiera e scivola fuori scorrendo ([barState]); con
 * la tastiera aperta resta sempre visibile.
 */
@Composable
fun FloatingSearchBar(
    search: SearchFieldState,
    placeholder: String,
    /**
     * Un filtro di collezione acceso: il pallino sul cerchio, perché mancano delle monete. Quale, lo dice la pillola sopra
     * l'elenco. L'ordine non ha il pallino: cambiandolo non sparisce niente.
     */
    filterActive: Boolean,
    onFilterClick: () -> Unit,
    hazeState: HazeState,
    barState: FloatingBarState,
    modifier: Modifier = Modifier,
    /** Null = qui non c'è niente da ordinare (l'elenco di un taglio) e il cerchio non si mostra. */
    onSortClick: (() -> Unit)? = null,
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    // Tema scuro: fondo molto opaco (0.84), altrimenti il solo blur lascia leggibile il testo
    // chiaro che scorre sotto. Tema chiaro: la superficie quasi bianca sopra un fondo chiaro
    // non lasciava vedere né il blur né il bordo; meno opaco di quello scuro (0.78) il vetro si vede ma il
    // testo sotto non deve leggersi (0.72 era troppo trasparente); contorno scuro da 2 dp.
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val glassTint = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.84f else 0.78f)
    val borderColor = if (isDark) onSurface.copy(alpha = 0.4f) else onSurface.copy(alpha = 0.5f)
    val borderWidth = if (isDark) 1.5.dp else 2.dp
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val field = search.field
    val keyboard = LocalSoftwareKeyboardController.current

    // Sollevamento sopra barra di navigazione o tastiera. Usa direttamente gli
    // insets: il sistema li anima insieme alla tastiera, quindi la barra parte
    // e si muove con lei, senza ritardo.
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    val liftPx = maxOf(WindowInsets.navigationBars.getBottom(density), imeBottom)

    // Nascosta solo se la lista è stata scorsa verso il basso E la tastiera è chiusa. Si guarda la
    // tastiera e non il focus: il campo tiene il focus anche dopo averla chiusa col tasto indietro,
    // e la barra non si nasconderebbe più. Il fuoco sul campo la rimostra (vedi sotto), così dopo
    // aver scritto non scivola via davanti ai risultati.
    val hidden = barState.hidden && imeBottom == 0
    LaunchedEffect(barState, hidden) {
        barState.hideProgress.animateTo(if (hidden) 1f else 0f, tween(Motion.LARGE, easing = Motion.Decisive))
    }
    // Scivola con `offset` (layout) e non con graphicsLayer: Haze legge la posizione dal layout, come
    // per il sollevamento sopra la tastiera. Percorso = altezza del Box (zona morta + pillola + margine).
    val hideTravelPx = with(density) { (BarDeadZone + BarHeight + BarBottomMargin).roundToPx() }

    // La zona morta è il Box esterno: assorbe i tocchi nel margine attorno alla
    // pillola (larga tutto lo schermo) così non finiscono sulle monete vicine.
    Box(
        modifier = modifier
            .offset { IntOffset(0, -liftPx + (barState.hideProgress.value * (liftPx + hideTravelPx)).roundToInt()) }
            .fillMaxWidth()
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(start = BarSideMargin, end = BarSideMargin, top = BarDeadZone, bottom = BarBottomMargin),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(BarHeight)
                .clip(CircleShape)
                .hazeEffect(state = hazeState) {
                    blurRadius = 64.dp
                    tints = listOf(HazeTint(glassTint))
                    noiseFactor = 0.06f
                }
                .border(BorderStroke(borderWidth, borderColor), CircleShape),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Tutta la metà sinistra (lente, margini, altezza intera della pillola) porta il focus al campo:
            // il BasicTextField è alto quanto una riga di testo, e toccare fuori da quella striscia
            // (sulla lente, sopra o sotto) non apriva la tastiera.
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        focusRequester.requestFocus()
                        keyboard?.show()
                    }
                    .padding(start = 18.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(modifier = Modifier.weight(1f).padding(start = 12.dp), contentAlignment = Alignment.CenterStart) {
                    if (field.text.isEmpty()) {
                        ShrinkingText(placeholder, MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                    }
                    BasicTextField(
                        value = field,
                        onValueChange = search::update,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            // Il testo grigio sta fuori dal campo: vuoto, TalkBack diceva solo "casella di modifica".
                            .semantics { if (field.text.isEmpty()) contentDescription = placeholder }
                            .onFocusChanged { if (it.isFocused) barState.show() },
                    )
                }
                if (field.text.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(onClick = search::clear),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = str(R.string.clear_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.padding(end = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (onSortClick != null) {
                    BarButton(Icons.Filled.SwapVert, str(R.string.sort_header), onClick = onSortClick)
                }
                BarButton(
                    Icons.Filled.FilterList,
                    str(if (filterActive) R.string.filter_on else R.string.filter),
                    active = filterActive,
                    onClick = onFilterClick,
                )
            }
        }
    }
}

/** Un cerchio della barra: solo il simbolo (il nome lo legge TalkBack), con il pallino se [active]. */
@Composable
private fun BarButton(icon: ImageVector, name: String, active: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(BarButtonSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = name, tint = MaterialTheme.colorScheme.onPrimary)
        if (active) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 9.dp, end = 9.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onPrimary),
            )
        }
    }
}
