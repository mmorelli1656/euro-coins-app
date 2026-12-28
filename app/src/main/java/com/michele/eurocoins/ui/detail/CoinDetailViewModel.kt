package com.michele.eurocoins.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.michele.eurocoins.data.Coin
import com.michele.eurocoins.data.CoinRepository
import com.michele.eurocoins.data.CollectionItem
import com.michele.eurocoins.data.FinishEntry
import com.michele.eurocoins.data.MintFinish
import com.michele.eurocoins.data.stableKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CoinDetailViewModel(
    private val repository: CoinRepository,
    private val coinId: Long,
) : ViewModel() {

    private val _coin = MutableStateFlow<Coin?>(null)
    val coin: StateFlow<Coin?> = _coin.asStateFlow()

    /** Le voci di collezione di QUESTA moneta (una per qualità posseduta); `null` finché non sono state lette. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val items: StateFlow<List<CollectionItem>?> = _coin
        .filterNotNull()
        .flatMapLatest { coin ->
            repository.collectionItems.map { all -> all.filter { it.coinKey == coin.stableKey } }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch {
            _coin.value = repository.getById(coinId)
        }
    }

    /** [editableMints]: le zecche che il pannello può cambiare (`null` = tutte), vedi `CollectionSheet`. */
    fun onSaveCollection(entries: Map<MintFinish, FinishEntry>, editableMints: Set<String>?, note: String?) {
        val coin = _coin.value ?: return
        viewModelScope.launch { repository.saveCollection(coin, entries, editableMints, note) }
    }

    /**
     * Simple mode, pulsanti della card COLLECTION: "Add to collection" aggiunge la voce "No finish" e "Remove from
     * collection" la toglie (lo stesso tocco della casella dell'elenco, vedi `quickTapFor`).
     */
    fun onQuickToggle() {
        val coin = _coin.value ?: return
        val current = items.value ?: return
        viewModelScope.launch { repository.quickToggle(coin, current) }
    }

    /** Simple mode, conferma di rimozione: toglie tutte le voci della moneta, anche quelle con zecca (come dall'elenco). */
    fun onRemoveAll() {
        val coin = _coin.value ?: return
        viewModelScope.launch { repository.saveCollection(coin, emptyMap(), editableMints = null) }
    }
}

/**
 * Paesi per cui abbiamo osservato che la tiratura BCE è quasi certamente il
 * contingente autorizzato del paese per il periodo, non la tiratura reale
 * della singola moneta — vedi NOTES.md nella pipeline dati per il dettaglio
 * dell'indagine. Va tenuto sincronizzato a mano con quel documento.
 */
val PAESI_TIRATURA_SOSPETTA = setOf(
    "Italia", "Slovacchia", "Slovenia", "Grecia", "Germania", "Lituania", "Lussemburgo",
)
