package com.michele.eurocoins

import android.graphics.drawable.ColorDrawable
import androidx.compose.ui.graphics.toArgb
import com.michele.eurocoins.ui.components.CollectionNotes
import com.michele.eurocoins.ui.components.LocalCollectionNotes
import android.graphics.Color
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.michele.eurocoins.ui.theme.BackgroundDark
import com.michele.eurocoins.ui.theme.BackgroundLight
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import com.michele.eurocoins.ui.home.preloadHomeShowcase
import androidx.navigation.compose.rememberNavController
import com.michele.eurocoins.text.Texts
import com.michele.eurocoins.text.applyChosenLanguage
import com.michele.eurocoins.ui.components.ListThumbnailSize
import com.michele.eurocoins.ui.components.LocalMintLetters
import com.michele.eurocoins.ui.components.LocalProAccess
import com.michele.eurocoins.ui.components.LocalQuickAdd
import com.michele.eurocoins.ui.components.LocalShowMints
import com.michele.eurocoins.ui.components.ProAccess
import com.michele.eurocoins.ui.components.ProSheet
import com.michele.eurocoins.ui.detail.LocalSwipeHint
import com.michele.eurocoins.ui.navigation.EuroCoinsNavHost
import com.michele.eurocoins.ui.theme.EuroCoinsTheme
import com.michele.eurocoins.ui.theme.ThemeMode
import com.michele.eurocoins.widget.WidgetRequest

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        applyChosenLanguage(newBase)
    }

    /** Il tocco su un widget ancora da eseguire: lo consuma la navigazione, una volta sola. */
    private var widgetRequest by mutableStateOf<WidgetRequest?>(null)

    /** App già aperta (in qualunque schermata): il widget arriva qui, non crea una seconda activity (singleTop). */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        WidgetRequest.fromAction(intent.action)?.let { widgetRequest = it }
    }

    /** L'utente lascia l'app: se la collezione è cambiata dall'ultimo backup parte il salvataggio automatico (se acceso). */
    override fun onStop() {
        super.onStop()
        // L'activity si ricrea (lingua, schermo): l'utente non è uscito, e il tentativo occuperebbe l'attesa del prossimo.
        if (isChangingConfigurations) return
        (application as EuroCoinsApplication).autoBackup.onAppLeft()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Fino ad Android 10 l'altezza della tastiera arriva solo con questa modalità: senza, coprirebbe la barra di ricerca.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            @Suppress("DEPRECATION")
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }

        // Solo al primo avvio di questa activity: dopo una ricreazione, o riaperta dai recenti, l'intent è ancora quello
        // vecchio e riporterebbe al catalogo.
        if (savedInstanceState == null && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) {
            widgetRequest = WidgetRequest.fromAction(intent.action)
        }

        val app = application as EuroCoinsApplication
        // Tema scelto nell'app: il fondo della finestra è suo da subito (prima di Android 12 il telefono non lo sa).
        when (app.themePreference.mode.value) {
            ThemeMode.SYSTEM -> Unit
            ThemeMode.LIGHT -> window.setBackgroundDrawable(ColorDrawable(BackgroundLight.toArgb()))
            ThemeMode.DARK -> window.setBackgroundDrawable(ColorDrawable(BackgroundDark.toArgb()))
        }
        app.themePreference.tellSystem()
        // Decodifica delle foto della Home già adesso, in parallelo alla prima composizione.
        preloadHomeShowcase(this, app.userSettings)

        // Ogni volta che l'app torna in primo piano si riallinea il Pro con Play (un rimborso o un
        // acquisto fatto su un altro telefono).
        val billing = app.proBilling
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { billing.refresh() }
        }

        // Lingua cambiata dalle Impostazioni: si ricrea l'activity, come fa Android quando cambia quella del telefono. Non se
        // i testi restano gli stessi (si tocca "Italiano" su un telefono italiano).
        lifecycleScope.launch {
            app.languagePreference.choice.map { Texts.language.value }.distinctUntilChanged().drop(1).collect { recreate() }
        }

        // Le medaglie nuove: i conti si guardano da qualunque schermata, perché una moneta si aggiunge ovunque (vedi BadgeCenter).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(app.collectionStats.filterNotNull(), billing.state.map { it.isPro }.distinctUntilChanged(), ::Pair)
                    .collect { (stats, isPro) -> app.badgeCenter.onBadges(stats.badges, isPro) }
            }
        }

        val thumbnailPx = with(Density(this)) { ListThumbnailSize.roundToPx() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { app.photoDownloader.run(thumbnailPx) }
        }

        setContent {
            val themeMode by app.themePreference.mode.collectAsState()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // enableEdgeToEdge() da solo sceglie il colore delle icone di barra di stato e di
            // navigazione dal tema del *telefono*: con un tema forzato dall'app (es. chiaro su
            // telefono scuro) le icone sparirebbero. Si riapplica a ogni cambio di tema; gli
            // scrim della barra di navigazione sono quelli di default di enableEdgeToEdge.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        Color.argb(0xe6, 0xFF, 0xFF, 0xFF),
                        Color.argb(0x80, 0x1b, 0x1b, 0x1b),
                    ) { darkTheme },
                )
                onDispose { }
            }

            EuroCoinsTheme(darkTheme = darkTheme) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val quickAdd by app.userSettings.quickAdd.collectAsState()
                    val showMints by app.userSettings.showMints.collectAsState()
                    val navController = rememberNavController()
                    val pro by billing.state.collectAsState()
                    // Il pannello del Pro sta qui, sopra la navigazione: si apre da qualunque schermata senza lasciarla.
                    var proSheetOpen by rememberSaveable { mutableStateOf(false) }
                    val proAccess = remember(pro.isPro) {
                        ProAccess(
                            isPro = pro.isPro,
                            onGoPro = {
                                // Via l'esito di prima ("No purchase found…"), e un prezzo mancante si richiede a Play.
                                billing.clearMessage()
                                billing.refresh()
                                proSheetOpen = true
                            },
                        )
                    }
                    val coinNotes by app.repository.notes.collectAsState(app.repository.notesNow)
                    val regularNotes by app.regularIssueRepository.notes.collectAsState(app.regularIssueRepository.notesNow)
                    val notes = remember(coinNotes, regularNotes) { CollectionNotes(coinNotes, regularNotes) }
                    CompositionLocalProvider(
                        LocalCollectionNotes provides notes,
                        LocalSwipeHint provides app.swipeHint,
                        LocalQuickAdd provides quickAdd,
                        // Senza Pro la funzione si vede sempre (bloccata, con gli inviti): l'interruttore è del Pro e non si può toccare.
                        LocalShowMints provides (showMints || !pro.isPro),
                        LocalProAccess provides proAccess,
                        LocalMintLetters provides app.mintLetters,
                    ) {
                        EuroCoinsNavHost(
                            navController = navController,
                            repository = app.repository,
                            regularIssueRepository = app.regularIssueRepository,
                            backupService = app.backupService,
                            accountManager = app.accountManager,
                            autoBackup = app.autoBackup,
                            themePreference = app.themePreference,
                            languagePreference = app.languagePreference,
                            userSettings = app.userSettings,
                            goalStore = app.goalStore,
                            billing = app.proBilling,
                            collectionStats = app.collectionStats,
                            badgeCenter = app.badgeCenter,
                            widgetRequest = widgetRequest,
                            onWidgetRequestHandled = { widgetRequest = null },
                        )
                        if (proSheetOpen) {
                            ProSheet(
                                state = pro,
                                onUnlock = { billing.purchase(this@MainActivity) },
                                onDismiss = {
                                    proSheetOpen = false
                                    billing.clearMessage()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
