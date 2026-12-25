package com.michele.eurocoins.ui.components

import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * Schede che si cambiano anche con uno swipe: lo stato del `HorizontalPager` più ciò che serve al selettore e alla barra di
 * ricerca (2026-12-25, Commemorative, Regular Issues e Insights).
 *
 * **La scheda la decide solo il pager.** Il tocco sul selettore chiede al pager di spostarsi ([select]); chi vuole ricordarsi
 * la scheda (il ViewModel) la riceve a movimento finito e non la rimanda indietro: con un effetto nei due sensi, un tocco da
 * Years ad All passerebbe per Countries, il ViewModel la segnerebbe e il pager ci tornerebbe (rimbalzo).
 */
@Stable
class TabPagerState internal constructor(val pager: PagerState, private val scope: CoroutineScope) {
    private var goingTo by mutableStateOf<Int?>(null)
    private var job: Job? = null

    /**
     * La scheda "scelta" per etichette, barra di ricerca e filtri: quella sotto il dito (cambia a metà strada) oppure, dopo
     * un tocco sul selettore, subito la destinazione, senza far vedere le schede attraversate.
     */
    val shown: Int get() = goingTo ?: pager.currentPage

    /** Posizione continua (1.5 = a metà tra la seconda e la terza) per la pillola del selettore; da leggere nel disegno. */
    val position: () -> Float = { pager.currentPage + pager.currentPageOffsetFraction }

    fun select(index: Int) {
        job?.cancel()
        goingTo = index
        job = scope.launch {
            val mine = coroutineContext[Job]
            try {
                pager.animateScrollToPage(index)
            } finally {
                // Finito, oppure interrotto dal dito (che comanda): torna a valere la pagina del pager.
                if (job === mine) goingTo = null
            }
        }
    }
}

/**
 * [initialPage] vale solo la prima volta: tornando da un dettaglio la pagina è quella salvata. [onSettled] riceve la scheda a
 * movimento finito. Al cambio scheda la tastiera si chiude (il campo di ricerca cambia con la scheda).
 */
@Composable
fun rememberTabPagerState(count: Int, initialPage: Int, onSettled: (Int) -> Unit = {}): TabPagerState {
    val pager = rememberPagerState(initialPage = initialPage) { count }
    val scope = rememberCoroutineScope()
    val tabs = remember(pager, scope) { TabPagerState(pager, scope) }

    val settled by rememberUpdatedState(onSettled)
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { settled(it) }
    }

    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(tabs) {
        snapshotFlow { tabs.shown }.drop(1).collect {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }
    return tabs
}
