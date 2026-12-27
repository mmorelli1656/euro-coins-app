package com.michele.eurocoins.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.michele.eurocoins.ui.list.CoinListViewModel

/**
 * Contesto del dettaglio a pagine: l'elenco ORDINATO di monete da cui si è arrivati (stesso filtro,
 * ricerca e ordine della lista) e la lista stessa, a cui dire in che moneta si è finiti.
 *
 * Copia degli id presa al tocco, non un riferimento vivo alla lista: con "Missing" attivo,
 * segnare una moneta come posseduta la farebbe sparire dall'elenco e le pagine si sposterebbero
 * sotto le dita. È un `ViewModel` (dell'Activity) perché così sopravvive alla rotazione, e l'elenco sta in [saved] perché
 * sopravviva anche alla chiusura dell'app in sottofondo: Android ripristina il numero di pagina del pager, e con un elenco
 * di una moneta sola l'app andava in crash (2026-12-27). La lista di origine invece non si salva: al ritorno riparte da sola
 * dalla posizione che aveva.
 */
class CoinPagerSession(private val saved: SavedStateHandle) : ViewModel() {
    private var ids: List<Long>
        get() = saved.get<LongArray>(KEY_IDS)?.asList().orEmpty()
        set(value) = saved.set(KEY_IDS, value.toLongArray())
    private var origin: CoinListViewModel? = null

    /** Da chiamare al tocco di una moneta in [from]: fotografa l'elenco com'è in quel momento. */
    fun open(from: CoinListViewModel) {
        ids = from.uiState.value.coins.map { it.id }
        origin = from
    }

    /** Dettaglio aperto fuori da una lista (Insights): una pagina sola, senza la lista di una apertura precedente. */
    fun openSingle() {
        ids = emptyList()
        origin = null
    }

    /** Le pagine del dettaglio di [coinId]: l'elenco fotografato, o la sola moneta se non ne fa parte. */
    fun idsFor(coinId: Long): List<Long> = ids.let { if (coinId in it) it else listOf(coinId) }

    /** La moneta mostrata è cambiata: la lista di origine la porterà in vista al ritorno. */
    fun onPageShown(coinId: Long) {
        origin?.requestScrollTo(coinId)
    }

    override fun onCleared() {
        origin = null
    }

    private companion object {
        const val KEY_IDS = "ids"
    }
}

/**
 * [page] dentro [items]: il pager ricorda la pagina anche dopo che Android ha chiuso l'app, e la legge PRIMA di sapere quante
 * pagine ci sono. Se l'elenco è più corto di allora si resta sull'ultima pagina, invece di andare in crash.
 */
internal fun pageIn(items: List<*>, page: Int): Int = page.coerceIn(0, items.lastIndex.coerceAtLeast(0))
