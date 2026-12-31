package com.michele.eurocoins.ui.settings

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.michele.eurocoins.R
import com.michele.eurocoins.text.AppLanguage
import com.michele.eurocoins.text.LanguagePreference
import com.michele.eurocoins.text.Texts
import com.michele.eurocoins.text.plural
import com.michele.eurocoins.text.str
import com.michele.eurocoins.data.BadgeCenter
import com.michele.eurocoins.data.CoinRepository
import com.michele.eurocoins.data.RegularIssueRepository
import com.michele.eurocoins.data.CsvFormat
import com.michele.eurocoins.data.backup.BackupService
import com.michele.eurocoins.data.collectionCsv
import com.michele.eurocoins.data.collectionCsvRows
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.Locale
import com.michele.eurocoins.ui.browse.BrowseMode
import com.michele.eurocoins.ui.regular.RegularBrowseMode
import com.michele.eurocoins.ui.theme.ThemeMode
import com.michele.eurocoins.ui.theme.ThemePreference
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Parte "catalogo, aspetto e reset" della schermata Impostazioni (account e backup: `BackupViewModel`). */
class SettingsViewModel(
    private val repository: CoinRepository,
    private val regularIssueRepository: RegularIssueRepository,
    private val settings: UserSettings,
    private val themePreference: ThemePreference,
    private val languagePreference: LanguagePreference,
    private val backupService: BackupService,
    private val badgeCenter: BadgeCenter,
) : ViewModel() {

    val hideCommemorativeMicrostates: StateFlow<Boolean> = settings.hideCommemorativeMicrostates
    val hideRegularMicrostates: StateFlow<Boolean> = settings.hideRegularMicrostates
    val defaultTab: StateFlow<BrowseMode> = settings.defaultTab
    val defaultRegularTab: StateFlow<RegularBrowseMode> = settings.defaultRegularTab
    val rotateHomeCoins: StateFlow<Boolean> = settings.rotateHomeCoins
    val quickAdd: StateFlow<Boolean> = settings.quickAdd
    val showMints: StateFlow<Boolean> = settings.showMints
    val themeMode: StateFlow<ThemeMode> = themePreference.mode
    /** La lingua che si VEDE, scelta o del telefono: nel selettore una delle due è sempre accesa. */
    val language: StateFlow<String> = Texts.language

    /**
     * Monete possedute (commemorative in almeno una qualità, tagli di Regular Issues in almeno
     * un'annata), anche quelle di microstati nascosti: sono tutte quelle che il reset toglie.
     */
    val ownedCounts: StateFlow<OwnedCounts> = combine(repository.ownedCount, regularIssueRepository.ownedCount, ::OwnedCounts)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OwnedCounts(0, 0))

    fun setHideCommemorativeMicrostates(value: Boolean) = settings.setHideCommemorativeMicrostates(value)
    fun setHideRegularMicrostates(value: Boolean) = settings.setHideRegularMicrostates(value)
    fun setDefaultTab(mode: BrowseMode) = settings.setDefaultTab(mode)
    fun setDefaultRegularTab(mode: RegularBrowseMode) = settings.setDefaultRegularTab(mode)
    fun setRotateHomeCoins(value: Boolean) = settings.setRotateHomeCoins(value)
    fun setQuickAdd(value: Boolean) = settings.setQuickAdd(value)
    fun setShowMints(value: Boolean) = settings.setShowMints(value)
    fun setThemeMode(mode: ThemeMode) = themePreference.set(mode)
    fun setLanguage(language: AppLanguage) = languagePreference.set(language)

    /** Sezione Developer (solo debug): il benvenuto del primo avvio ricompare sulla Home. */
    fun restartWelcome() = settings.restartWelcome()

    /**
     * Svuota entrambe le collezioni: commemorative e Regular Issues. Il backup su Drive resta com'è, e resta al sicuro: il
     * telefono dimentica di averlo fatto, così il salvataggio automatico non lo sovrascrive con le prime monete aggiunte dopo.
     * Anche le medaglie si riguadagnano da capo, con il loro avviso.
     */
    fun resetCollection() {
        badgeCenter.onReset()
        // A parte: aspetta un backup in corso, e l'azzeramento non deve aspettare la rete.
        viewModelScope.launch { backupService.forgetSnapshot(newCollection = true) }
        viewModelScope.launch {
            repository.resetCollection()
            regularIssueRepository.resetCollection()
        }
    }

    private val _exportMessage = MutableStateFlow<ExportMessage?>(null)

    /** Esito dell'ultimo export CSV, mostrato sotto la riga (null = niente da dire). */
    val exportMessage: StateFlow<ExportMessage?> = _exportMessage.asStateFlow()

    fun showExportMessage(message: ExportMessage?) {
        _exportMessage.value = message
    }

    /**
     * Scrive la collezione in CSV nel file scelto dall'utente con "Salva con nome" ([uri], dal selettore di sistema:
     * nessun permesso di archiviazione). Legge dal database e non dagli StateFlow: il file deve avere tutto, anche
     * le voci dei microstati nascosti.
     */
    fun exportCsv(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _exportMessage.value = try {
                val rows = withContext(Dispatchers.IO) {
                    val (coins, items) = repository.exportSnapshot()
                    val (series, regularItems) = regularIssueRepository.exportSnapshot()
                    val format = CsvFormat.forLocale(Locale.getDefault())
                    val rows = collectionCsvRows(
                        items, regularItems, coins, series, format = format,
                        notes = repository.exportNotes(), regularNotes = regularIssueRepository.exportNotes(),
                    )
                    val stream = resolver.openOutputStream(uri, "wt") ?: error("no stream")
                    stream.use { it.write(collectionCsv(rows, format).toByteArray(Charsets.UTF_8)) }
                    rows.size
                }
                ExportMessage(exportedText(rows), isError = false)
            } catch (e: Exception) {
                ExportMessage(str(R.string.csv_failed), isError = true)
            }
        }
    }
}

data class ExportMessage(val text: String, val isError: Boolean)

/** "Saved 1 entry." / "Saved 298 entries.": voci, non monete (una moneta in due finiture sono due righe). */
internal fun exportedText(rows: Int): String = plural(R.plurals.csv_saved, rows)

/** Quanto possiede l'utente nelle due sezioni: serve al messaggio del reset. */
data class OwnedCounts(val commemorative: Int, val regular: Int) {
    val total: Int get() = commemorative + regular

    /**
     * Una riga per sezione non vuota (nome del catalogo, numero), per il riquadro "This removes" del dialog di Reset:
     * ("Commemorative", "85"), ("Regular Issues", "4"), i nomi dei cataloghi come nel resto dell'app. Prima era un
     * elenco puntato sotto "This removes the following coins:"; dal 2026-10-10 il Reset ha lo stesso riquadro del
     * ripristino ([com.michele.eurocoins.ui.components.CountsBox]), con il totale.
     */
    fun rows(): List<Pair<String, String>> = listOfNotNull(
        commemorative.takeIf { it > 0 }?.let { str(R.string.commemorative) to it.toString() },
        regular.takeIf { it > 0 }?.let { str(R.string.regular_issues) to it.toString() },
    )
}
