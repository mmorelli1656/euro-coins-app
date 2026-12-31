package com.michele.eurocoins

import android.app.Application
import android.content.res.Configuration
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import com.michele.eurocoins.data.CoinDatabase
import com.michele.eurocoins.data.BadgeCenter
import com.michele.eurocoins.data.CoinRepository
import com.michele.eurocoins.data.CollectionStats
import com.michele.eurocoins.data.collectionStatsFlow
import com.michele.eurocoins.data.CoinTexts
import com.michele.eurocoins.data.GoalStore
import com.michele.eurocoins.data.MintLetters
import com.michele.eurocoins.data.RegularIssueRepository
import com.michele.eurocoins.data.backup.AutoBackup
import com.michele.eurocoins.data.backup.BackupService
import com.michele.eurocoins.data.backup.BackupSnapshotStore
import com.michele.eurocoins.data.backup.DriveBackupClient
import com.michele.eurocoins.data.backup.GoogleAccountManager
import com.michele.eurocoins.data.pro.ProBilling
import com.michele.eurocoins.photos.CoinPhotos
import com.michele.eurocoins.photos.PhotoDownloader
import com.michele.eurocoins.text.AndroidTextSource
import com.michele.eurocoins.text.LanguagePreference
import com.michele.eurocoins.text.Texts
import com.michele.eurocoins.ui.detail.SwipeHint
import com.michele.eurocoins.ui.insights.INSIGHTS_PHOTOS
import com.michele.eurocoins.ui.settings.UserSettings
import com.michele.eurocoins.ui.theme.ThemePreference
import com.michele.eurocoins.widget.CollectionWidgets
import com.michele.eurocoins.widget.WidgetState
import com.michele.eurocoins.widget.widgetState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EuroCoinsApplication : Application(), SingletonImageLoader.Factory {

    /** Per il lavoro che non appartiene a nessuna schermata (i widget). */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Finché il processo è vivo i widget seguono i dati: aggiunte, rimozioni, reset, ripristino da Drive, catalogo
    // ripopolato, microstati nascosti e tema passano tutti di qui. Ad app chiusa li ridisegna il sistema (vedi
    // CollectionWidgetProvider).
    override fun onCreate() {
        super.onCreate()
        // Prima di tutto: ogni testo dell'app passa di qui.
        installTexts()
        scope.launch(Dispatchers.IO) { CoinTexts.load(assets) }
        scope.launch {
            widgetStates().filter { it.loaded }.distinctUntilChanged().collect { CollectionWidgets.update(this@EuroCoinsApplication, it) }
        }
    }

    /** Il telefono ha cambiato lingua con l'app viva. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        installTexts()
    }

    private fun installTexts() = Texts.install(AndroidTextSource(this, languagePreference.choice.value?.code))

    private fun widgetStates(): Flow<WidgetState> = combine(
        combine(
            repository.coins,
            repository.ownedKeys,
            regularIssueRepository.series,
            regularIssueRepository.collectionItems,
            themePreference.mode,
            ::widgetState,
        ),
        Texts.language,
    ) { state, language -> state.copy(language = language) }

    /** Lo stato dei widget con il catalogo letto, popolandolo se l'app non è mai stata aperta (o è stata aggiornata). */
    suspend fun loadedWidgetState(): WidgetState {
        repository.ensureSeeded()
        regularIssueRepository.ensureSeeded()
        return widgetStates().filter { it.loaded }.first()
    }

    /** Le foto delle monete, con le miniature già pronte sul telefono: vedi [CoinPhotos]. */
    val photos: CoinPhotos by lazy { CoinPhotos(this) }

    override fun newImageLoader(context: Context): ImageLoader = photos.imageLoader

    /** Le foto scaricate in anticipo, solo con il Wi-Fi: lo tiene acceso `MainActivity` finché è in primo piano. */
    val photoDownloader: PhotoDownloader by lazy {
        PhotoDownloader(this, photos, repository.coins, regularIssueRepository.series, INSIGHTS_PHOTOS) {
            repository.exportSnapshot().first to regularIssueRepository.exportSnapshot().first
        }
    }

    val repository: CoinRepository by lazy {
        val db = CoinDatabase.getInstance(this)
        CoinRepository(this, db.coinDao(), db.collectionDao(), userSettings.hideCommemorativeMicrostates, badgeCenter::onHandSave)
    }

    val regularIssueRepository: RegularIssueRepository by lazy {
        val db = CoinDatabase.getInstance(this)
        RegularIssueRepository(this, db.regularIssueDao(), db.regularCollectionDao(), userSettings.hideRegularMicrostates, badgeCenter::onHandSave)
    }

    /** Tirature per lettera di zecca (Germania), asset opzionale: vedi [MintLetters]. */
    val mintLetters: MintLetters by lazy { MintLetters.load(assets) }

    val accountManager: GoogleAccountManager by lazy { GoogleAccountManager(this) }

    val themePreference: ThemePreference by lazy { ThemePreference(this) }

    val languagePreference: LanguagePreference by lazy { LanguagePreference(this) }

    val userSettings: UserSettings by lazy { UserSettings(this) }

    /** Gli obiettivi personali di Statistics → Milestones: vedi [GoalStore]. */
    val goalStore: GoalStore by lazy { GoalStore(this) }

    /** Le medaglie già annunciate e l'avviso di quelle nuove: vedi [BadgeCenter]. Lo tiene aggiornato `MainActivity`. */
    val badgeCenter: BadgeCenter by lazy { BadgeCenter.create(this) }

    /** I numeri della collezione, medaglie comprese, per tutte le schermate: vedi [collectionStatsFlow]. */
    val collectionStats: StateFlow<CollectionStats?> by lazy {
        collectionStatsFlow(repository, regularIssueRepository).stateIn(scope, SharingStarted.WhileSubscribed(5_000), null)
    }

    /** Suggerimento "la card si scorre" nel dettaglio: vedi [SwipeHint]. */
    val swipeHint: SwipeHint by lazy { SwipeHint(this) }

    /** Pro (acquisto in-app che sblocca le funzioni in più): vedi [ProBilling]. */
    val proBilling: ProBilling by lazy { ProBilling(this) }

    val backupService: BackupService by lazy {
        val db = CoinDatabase.getInstance(this)
        BackupService(db.collectionDao(), db.regularCollectionDao(), goalStore, DriveBackupClient(), BackupSnapshotStore(this))
    }

    /** Salvataggio automatico su Drive all'uscita dall'app (vedi [AutoBackup]); lo avvia `MainActivity.onStop`. */
    val autoBackup: AutoBackup by lazy { AutoBackup(this, backupService, accountManager) }
}
