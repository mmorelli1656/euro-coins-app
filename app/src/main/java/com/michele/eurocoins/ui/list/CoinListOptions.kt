package com.michele.eurocoins.ui.list

import androidx.annotation.StringRes
import com.michele.eurocoins.ui.components.rememberSearchField
import com.michele.eurocoins.ui.components.SortSheet
import com.michele.eurocoins.ui.components.CollectionFilterSheet
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.michele.eurocoins.R
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.text.str
import com.michele.eurocoins.ui.components.ChoiceSection
import com.michele.eurocoins.ui.components.FloatingBarState
import com.michele.eurocoins.ui.components.FloatingSearchBar
import dev.chrisbanes.haze.HazeState

enum class OwnershipFilter(@param:StringRes private val labelRes: Int) {
    ALL(R.string.tab_all),
    OWNED(R.string.filter_owned),
    MISSING(R.string.filter_missing),
    ;

    val label: String get() = str(labelRes)
}

/**
 * Ordine delle liste di un anno o di un paese (una sola scelta: l'altro asse è costante).
 * [DEFAULT] = ordine del database (anno decrescente, poi nome del paese mostrato): NON è più una scelta mostrata
 * nel pannello (2026-10-08: il pulsante "Default" era inutile, coincide con la prima voce: "Country A → Z" in una
 * lista di anno, "Newest first" in una di paese). Resta come valore interno "l'utente non ha scelto", così `CoinListOptions()`
 * resta il predefinito, il Reset funziona e il pallino del FILTER non si accende per una scelta che non cambia nulla.
 */
enum class CoinSort(@param:StringRes private val labelRes: Int) {
    DEFAULT(R.string.sort_default),
    YEAR_DESC(R.string.newest_first),
    YEAR_ASC(R.string.oldest_first),
    COUNTRY_AZ(R.string.sort_country_az),
    COUNTRY_ZA(R.string.sort_country_za),
    ;

    val label: String get() = str(labelRes)
}

/** Cosa viene prima nell'elenco "All": le monete si raggruppano per anno o per paese. */
enum class CoinGroup(@param:StringRes private val labelRes: Int) {
    YEAR(R.string.year),
    COUNTRY(R.string.all_group_country),
    ;

    val label: String get() = str(labelRes)
}

data class CoinListOptions(
    val ownership: OwnershipFilter = OwnershipFilter.ALL,
    /** Vuoto = nessun vincolo; altrimenti la moneta deve avere almeno una di queste qualità. */
    val qualities: Set<CoinQuality> = emptySet(),
    /** Liste di un anno o di un paese. */
    val sort: CoinSort = CoinSort.DEFAULT,
    /** Elenco "All": tre scelte indipendenti, il predefinito coincide con l'ordine del database (anno decrescente, poi paese A → Z). */
    val group: CoinGroup = CoinGroup.YEAR,
    val countryAscending: Boolean = true,
    val newestFirst: Boolean = true,
) {
    val isActive: Boolean get() = this != CoinListOptions()

    /** Il filtro acceso, per la pillola sopra l'elenco; le finiture esistono solo con "Owned". */
    val activeFilter: String? get() = ownership.takeIf { it != OwnershipFilter.ALL }?.label

    /** Un ordine diverso da quello di partenza. */
    val sorted: Boolean get() = orderKey != CoinListOptions().orderKey

    fun withoutFilter() = with(OwnershipFilter.ALL)

    fun withoutOrder() = CoinListOptions(ownership = ownership, qualities = qualities)

    /** Le finiture esistono solo con Owned: uscendone si azzerano, non restano attive di nascosto. */
    fun with(value: OwnershipFilter) = copy(ownership = value, qualities = if (value == OwnershipFilter.OWNED) qualities else emptySet())

    fun toggled(quality: CoinQuality) = copy(qualities = if (quality in qualities) qualities - quality else qualities + quality)

    /** Cambia con qualunque scelta di ordine: la lista torna in cima (stato di scorrimento nuovo). */
    val orderKey: List<Any> get() = listOf(sort, group, countryAscending, newestFirst)

    /** true se l'ordine dell'elenco "All" è quello del database. */
    val isDefaultAllOrder: Boolean get() = group == CoinGroup.YEAR && countryAscending && newestFirst
}

/** Ordinamenti sensati per le liste di un anno o di un paese (la prima voce è il predefinito); "All" ha invece le tre scelte di [CoinListOptions]. */
fun CoinFilter.sortChoices(): List<CoinSort> = when (this) {
    CoinFilter.All -> emptyList()
    is CoinFilter.Year -> listOf(CoinSort.COUNTRY_AZ, CoinSort.COUNTRY_ZA)
    is CoinFilter.Country -> listOf(CoinSort.YEAR_DESC, CoinSort.YEAR_ASC)
}

/**
 * La voce di [sortChoices] che coincide con l'ordine di base ([CoinSort.DEFAULT]): selezionata finché non si sceglie altro,
 * e scegliendola di nuovo si torna a [CoinSort.DEFAULT] (stessa lista, filtro non attivo).
 */
fun CoinFilter.defaultSort(): CoinSort = sortChoices().firstOrNull() ?: CoinSort.DEFAULT

/** Barra flottante con i suoi due pannelli per una lista di monete, collegati al suo [viewModel]. */
@Composable
fun BoxScope.CoinListSearchBar(
    viewModel: CoinListViewModel,
    placeholder: String,
    hazeState: HazeState,
    barState: FloatingBarState,
) {
    val state by viewModel.uiState.collectAsState()
    var showFilters by remember { mutableStateOf(false) }
    var showSort by remember { mutableStateOf(false) }

    FloatingSearchBar(
        search = rememberSearchField(viewModel.currentQuery, viewModel::onQueryChange),
        placeholder = placeholder,
        filterActive = state.options.activeFilter != null,
        onFilterClick = { showFilters = true },
        sortActive = state.options.sorted,
        onSortClick = { showSort = true },
        hazeState = hazeState,
        barState = barState,
        modifier = Modifier.align(Alignment.BottomCenter),
    )

    if (showFilters) CoinListFilterSheet(viewModel, state.options) { showFilters = false }
    if (showSort) CoinListSortSheet(viewModel, state.options) { showSort = false }
}

@Composable
internal fun CoinListFilterSheet(viewModel: CoinListViewModel, options: CoinListOptions, onDismiss: () -> Unit) {
    CollectionFilterSheet(
        options = OwnershipFilter.entries,
        selected = options.ownership,
        label = { it.label },
        onSelect = { viewModel.onOptionsChange(options.with(it)) },
        onDismiss = onDismiss,
        keepOpenOn = OwnershipFilter.OWNED,
        qualities = options.qualities,
        onToggleQuality = { viewModel.onOptionsChange(options.toggled(it)) },
    )
}

@Composable
internal fun CoinListSortSheet(viewModel: CoinListViewModel, options: CoinListOptions, onDismiss: () -> Unit) {
    SortSheet(onReset = { viewModel.onOptionsChange(options.withoutOrder()) }, onDismiss = onDismiss) {
        if (viewModel.sortChoices.isEmpty()) {
            // "All": due assi (paese e anno), quindi tre scelte indipendenti invece di un solo ordine.
            ChoiceSection(
                title = str(R.string.sort_first_by),
                options = CoinGroup.entries,
                selected = options.group,
                label = { it.label },
                onSelect = { viewModel.onOptionsChange(options.copy(group = it)) },
            )
            ChoiceSection(
                title = str(R.string.country_order),
                options = listOf(true, false),
                selected = options.countryAscending,
                label = { if (it) str(R.string.a_z) else str(R.string.z_a) },
                onSelect = { viewModel.onOptionsChange(options.copy(countryAscending = it)) },
            )
            ChoiceSection(
                title = str(R.string.year_order),
                options = listOf(true, false),
                selected = options.newestFirst,
                label = { if (it) str(R.string.newest_first) else str(R.string.oldest_first) },
                onSelect = { viewModel.onOptionsChange(options.copy(newestFirst = it)) },
            )
        } else {
            ChoiceSection(
                title = str(R.string.sort_by),
                options = viewModel.sortChoices,
                selected = if (options.sort == CoinSort.DEFAULT) viewModel.defaultSort else options.sort,
                label = { it.label },
                onSelect = { viewModel.onOptionsChange(options.copy(sort = if (it == viewModel.defaultSort) CoinSort.DEFAULT else it)) },
            )
        }
    }
}
