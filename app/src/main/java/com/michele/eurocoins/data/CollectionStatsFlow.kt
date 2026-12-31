package com.michele.eurocoins.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

/**
 * [CollectionStats] rifatto a ogni cambio di catalogo, collezione o note, fuori dal thread principale: sono conti su qualche
 * centinaio di righe. Uno solo per tutta l'app (`EuroCoinsApplication.collectionStats`): lo leggono la pillola della Home, le
 * Medaglie, l'avviso e Statistics.
 */
fun collectionStatsFlow(repository: CoinRepository, regularIssueRepository: RegularIssueRepository): Flow<CollectionStats> = combine(
    repository.coins,
    repository.collectionItems,
    regularIssueRepository.series,
    regularIssueRepository.collectionItems,
    combine(repository.notes, regularIssueRepository.notes, ::Pair),
) { coins, items, series, regular, (notes, regularNotes) ->
    collectionStats(coins, items, series, regular, notes, regularNotes)
}.flowOn(Dispatchers.Default)
