package com.michele.eurocoins.ui.navigation

import androidx.navigation.NavController
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import com.michele.eurocoins.ui.regular.pageKey
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.michele.eurocoins.ui.browse.BrowseMode
import com.michele.eurocoins.ui.list.startOptions
import com.michele.eurocoins.ui.settings.LicensesScreen
import com.michele.eurocoins.ui.insights.DuplicatesScreen
import android.net.Uri
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.NavHostController
import androidx.navigation.navArgument
import com.michele.eurocoins.data.CoinQuality
import com.michele.eurocoins.data.CoinRepository
import com.michele.eurocoins.data.GoalStore
import com.michele.eurocoins.data.RegularIssueRepository
import com.michele.eurocoins.data.backup.AutoBackup
import com.michele.eurocoins.data.backup.BackupService
import com.michele.eurocoins.data.backup.GoogleAccountManager
import com.michele.eurocoins.data.pro.ProBilling
import com.michele.eurocoins.ui.settings.CatalogSettingsScreen
import com.michele.eurocoins.ui.settings.SettingsScreen
import com.michele.eurocoins.ui.settings.Welcome
import com.michele.eurocoins.ui.settings.SettingsViewModel
import com.michele.eurocoins.ui.settings.UserSettings
import com.michele.eurocoins.ui.backup.BackupViewModel
import com.michele.eurocoins.ui.browse.BrowseScreen
import com.michele.eurocoins.ui.browse.BrowseViewModel
import com.michele.eurocoins.data.BadgeCenter
import com.michele.eurocoins.data.BadgeTarget
import com.michele.eurocoins.data.CollectionStats
import com.michele.eurocoins.data.badgeProgress
import com.michele.eurocoins.data.MilestoneTarget
import com.michele.eurocoins.data.SpentTarget
import com.michele.eurocoins.ui.detail.CoinDetailScreen
import com.michele.eurocoins.ui.detail.CoinDetailViewModel
import com.michele.eurocoins.ui.detail.CoinPagerSession
import com.michele.eurocoins.ui.home.HomeScreen
import com.michele.eurocoins.ui.home.HomeViewModel
import com.michele.eurocoins.ui.components.LocalProAccess
import com.michele.eurocoins.ui.insights.BadgeNotice
import com.michele.eurocoins.ui.insights.BadgesScreen
import com.michele.eurocoins.ui.insights.InsightsScreen
import com.michele.eurocoins.ui.insights.StatisticsScreen
import com.michele.eurocoins.ui.insights.StatisticsViewModel
import com.michele.eurocoins.ui.list.CoinFilter
import com.michele.eurocoins.ui.list.CoinListScreen
import com.michele.eurocoins.ui.list.CoinListViewModel
import com.michele.eurocoins.ui.regular.RegularDenominationDetailScreen
import com.michele.eurocoins.ui.regular.RegularDenominationDetailViewModel
import com.michele.eurocoins.ui.regular.RegularDenominationListScreen
import com.michele.eurocoins.ui.regular.RegularDenominationListViewModel
import com.michele.eurocoins.ui.regular.RegularPageKey
import com.michele.eurocoins.ui.regular.RegularPagerSession
import com.michele.eurocoins.ui.regular.RegularIssueCountryScreen
import com.michele.eurocoins.ui.regular.RegularIssueCountryViewModel
import com.michele.eurocoins.ui.regular.RegularIssuesScreen
import com.michele.eurocoins.ui.regular.RegularIssuesViewModel
import com.michele.eurocoins.text.LanguagePreference
import com.michele.eurocoins.ui.theme.ThemePreference
import com.michele.eurocoins.widget.WidgetRequest
import kotlinx.coroutines.flow.StateFlow

private const val ROUTE_HOME = "home"
private const val ROUTE_BROWSE = "browse"
// Argomenti facoltativi: il catalogo si apre sulla scheda All già filtrata (vedi [browseRoute]).
private const val ROUTE_BROWSE_PATTERN = "browse?owned={owned}&quality={quality}&missing={missing}&query={query}"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_INSIGHTS = "insights"
private const val ROUTE_STATISTICS = "statistics"
private const val ROUTE_BADGES = "badges"
private const val ROUTE_DUPLICATES = "statistics/duplicates"
private const val ROUTE_SETTINGS_CATALOGS = "settings/catalogs"
private const val ROUTE_LICENSES = "licenses"
// `missing` (facoltativo, falso se manca): la lista si apre già filtrata su "Missing".
private const val ROUTE_COINS = "coins/{kind}/{value}?missing={missing}"
private const val ROUTE_DETAIL = "detail/{coinId}"
private const val ROUTE_REGULAR_ISSUES = "regular-issues"
// `owned` (facoltativo): si apre sulla scheda All già su "Owned" (da Statistics, "Your collection").
private const val ROUTE_REGULAR_ISSUES_PATTERN = "regular-issues?owned={owned}&query={query}"
// `series` (facoltativo, 1-based): le monete di quella serie; senza, un paese con più serie mostra le schede tra cui scegliere.
private const val ROUTE_REGULAR_ISSUE_COUNTRY = "regular-issues/{paese}?series={series}"
private const val ROUTE_REGULAR_DENOMINATION = "regular-issues/{paese}/{ordine}/{taglio}"
// Un taglio in tutti i paesi (elenco), non il dettaglio di un taglio di una serie.
private const val ROUTE_REGULAR_DENOMINATION_LIST = "regular-denominations/{taglio}?missing={missing}"
private const val ARG_KIND = "kind"
private const val ARG_VALUE = "value"
private const val ARG_MISSING = "missing"
private const val ARG_QUALITY = "quality"
private const val ARG_OWNED = "owned"
private const val ARG_SERIES = "series"
// Una ricerca già scritta, arrivando dall'altro catalogo.
private const val ARG_QUERY = "query"
private const val ARG_COIN_ID = "coinId"
private const val ARG_PAESE = "paese"
private const val ARG_ORDINE = "ordine"
private const val ARG_TAGLIO = "taglio"

private const val KIND_YEAR = "year"
private const val KIND_YEAR_COMMON = "year-common"
private const val KIND_COUNTRY = "country"

/**
 * Il catalogo delle commemorative aperto sulla scheda All, già sulle monete possedute (tutte o in una finitura) o su quelle che
 * mancano: da Statistics si arriva alla stessa schermata della Home, con le sue schede, come per le Regular Issues.
 */
internal fun browseRoute(owned: Boolean = false, quality: CoinQuality? = null, missing: Boolean = false): String = when {
    quality != null -> "$ROUTE_BROWSE?$ARG_QUALITY=${quality.name}"
    owned -> "$ROUTE_BROWSE?$ARG_OWNED=true"
    missing -> "$ROUTE_BROWSE?$ARG_MISSING=true"
    else -> ROUTE_BROWSE
}

/** Il catalogo [route] con la ricerca [query] già scritta. */
private fun searchRoute(route: String, query: String): String = "$route?$ARG_QUERY=${Uri.encode(query)}"

/**
 * `LocalProAccess` (il Pro e il pannello per chi non ce l'ha) lo fornisce `MainActivity` a tutte le schermate sotto, senza
 * che sappiano di Play Billing.
 */
@Composable
fun EuroCoinsNavHost(
    navController: NavHostController,
    repository: CoinRepository,
    regularIssueRepository: RegularIssueRepository,
    backupService: BackupService,
    accountManager: GoogleAccountManager,
    autoBackup: AutoBackup,
    themePreference: ThemePreference,
    languagePreference: LanguagePreference,
    userSettings: UserSettings,
    goalStore: GoalStore,
    billing: ProBilling,
    collectionStats: StateFlow<CollectionStats?>,
    badgeCenter: BadgeCenter,
    /** Tocco su un widget: porta al catalogo (e alla ricerca), con la Home sotto per "indietro". */
    widgetRequest: WidgetRequest? = null,
    onWidgetRequestHandled: () -> Unit = {},
) {
    // Elenco ordinato della lista da cui si apre un dettaglio (per scorrere tra le monete): vedi CoinPagerSession.
    val pagerSession: CoinPagerSession = viewModel(factory = viewModelFactory { initializer { CoinPagerSession(createSavedStateHandle()) } })
    // Lo stesso per Regular Issues: le righe (taglio di una serie) della lista da cui si apre il dettaglio.
    val regularPagerSession: RegularPagerSession = viewModel(factory = viewModelFactory { initializer { RegularPagerSession(createSavedStateHandle()) } })

    // "Indietro" della schermata [from], che torna indietro solo se è ancora quella mostrata: con due tocchi rapidi il secondo
    // arriva alla schermata che sta sfumando, e senza il controllo chiudeva anche quella sotto (dalla Home: schermo vuoto).
    fun back(from: NavBackStackEntry): () -> Unit = {
        if (navController.currentBackStackEntry?.id == from.id) navController.popBackStack()
    }

    // Cambiando pagina la tastiera scende subito, insieme alla dissolvenza (2026-12-29). Senza, toccando una moneta trovata restava
    // aperta sopra la pagina nuova finché quella vecchia, con il suo campo di ricerca, non era sparita del tutto: mezzo secondo.
    val keyboard = LocalSoftwareKeyboardController.current
    DisposableEffect(navController, keyboard) {
        val onChange = NavController.OnDestinationChangedListener { _, _, _ -> keyboard?.hide() }
        navController.addOnDestinationChangedListener(onChange)
        onDispose { navController.removeOnDestinationChangedListener(onChange) }
    }

    // La stessa ricerca nell'altro catalogo. Se si è arrivati da lì con quel testo ([opened]) si torna indietro, senza aprirne un altro.
    fun searchElsewhere(route: String, query: String, opened: String) {
        if (query == opened) navController.popBackStack() else navController.navigate(searchRoute(route, query))
    }

    fun openDetail(id: Long) = navController.navigate("detail/$id")

    // Una voce di "Most expensive" (e certe medaglie): il dettaglio di quella moneta, a pagina sola (nessuna lista di provenienza).
    val openSpent = { target: SpentTarget ->
        when (target) {
            is SpentTarget.Commemorative -> {
                pagerSession.openSingle()
                navController.navigate("detail/${target.coinId}")
            }
            is SpentTarget.Denomination -> {
                regularPagerSession.open(listOf(RegularPageKey(target.paese, target.ordine, target.taglio)), onShown = {})
                navController.navigate("regular-issues/${Uri.encode(target.paese)}/${target.ordine}/${Uri.encode(target.taglio)}")
            }
        }
    }

    // Un paese commemorativo: la lista già su "Missing".
    fun openCommemorativeCountry(paese: String) = navController.navigate("coins/$KIND_COUNTRY/${Uri.encode(paese)}?$ARG_MISSING=true")

    fun openRegularSeries(paese: String, number: Int) = navController.navigate("regular-issues/${Uri.encode(paese)}?$ARG_SERIES=$number")

    // Un anno: la lista già su "Missing" (l'anno con emissione comune ha la sua, come in Years).
    fun openYear(year: Int, joint: Boolean) {
        val kind = if (joint) KIND_YEAR_COMMON else KIND_YEAR
        navController.navigate("coins/$kind/$year?$ARG_MISSING=true")
    }

    // Il tasto di una medaglia non conquistata, e i traguardi di Milestones: portano a ciò che manca.
    val openBadgeTarget = { target: BadgeTarget ->
        when (target) {
            is BadgeTarget.Spent -> openSpent(target.target)
            BadgeTarget.AllMissing -> navController.navigate(browseRoute(missing = true))
            is BadgeTarget.MissingDenomination ->
                navController.navigate("regular-denominations/${Uri.encode(target.taglio)}?$ARG_MISSING=true")
            is BadgeTarget.Milestone -> when (val t = target.target) {
                is MilestoneTarget.CommemorativeCountry -> openCommemorativeCountry(t.paese)
                is MilestoneTarget.Year -> openYear(t.anno, t.joint)
                is MilestoneTarget.RegularCountry -> openRegularSeries(t.paese, t.seriesNumber)
            }
        }
    }

    // Fade-through: la schermata che esce sfuma in fretta, quella nuova entra dopo una breve pausa con
    // una frenata morbida alla fine (è la parte che dà la sensazione "burrosa"). Nella pausa si vede il
    // fondo dell'app, che in MainActivity è `background` (non `surface`, bianco nel tema chiaro).
    val enterFade = fadeIn(tween(durationMillis = 420, delayMillis = 90, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)))
    val exitTween = tween<Float>(durationMillis = 120, easing = LinearEasing)
    val exitFade = fadeOut(exitTween)

    // Il default di Navigation Compose è una dissolvenza da 700 ms: la nuova schermata
    // resta quasi trasparente per un istante e sembra un ritardo dopo il tocco.
    val drag = remember { BackDrag() }
    NavHost(
        navController = navController,
        startDestination = ROUTE_HOME,
        modifier = Modifier.backDrag(drag),
        enterTransition = { enterFade },
        exitTransition = { exitFade },
        popEnterTransition = { enterFade },
        popExitTransition = { exitFade },
    ) {
        composable(ROUTE_HOME) {
            val viewModel: HomeViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { HomeViewModel(repository, regularIssueRepository, userSettings, backupService, accountManager.isConfigured) }
                },
            )
            val welcome by userSettings.welcome.collectAsState()
            val stats by collectionStats.collectAsState()
            // Il menu della Home è una finestra a parte e la dissolvenza della pagina non lo tocca: gliela si dice, con lo stesso orologio.
            val pageAlpha = transition.animateFloat({ exitTween }, label = "Home") { if (it == EnterExitState.Visible) 1f else 0f }
            HomeScreen(
                viewModel = viewModel,
                badges = stats?.badges?.badgeProgress(LocalProAccess.current.isPro),
                pageAlpha = { pageAlpha.value },
                onBadgesClick = { navController.navigate(ROUTE_BADGES) },
                onCommemorativeClick = { navController.navigate(ROUTE_BROWSE) },
                onRegularIssuesClick = { navController.navigate(ROUTE_REGULAR_ISSUES) },
                onInsightsClick = { navController.navigate(ROUTE_INSIGHTS) },
                onStatisticsClick = { navController.navigate(ROUTE_STATISTICS) },
                onSettingsClick = { navController.navigate(ROUTE_SETTINGS) },
                showWelcome = welcome == Welcome.PENDING,
                welcomeSimple = userSettings.welcomeSimple,
                onWelcomeDone = { simple -> userSettings.finishWelcome(simple) },
                // Account e backup stanno in cima alle Impostazioni: nessun percorso guidato.
                onWelcomeRestore = {
                    userSettings.finishWelcome(simple = null)
                    navController.navigate(ROUTE_SETTINGS)
                },
            )
        }
        composable(ROUTE_SETTINGS) { backStackEntry ->
            val backupViewModel: BackupViewModel = viewModel(
                factory = viewModelFactory { initializer { BackupViewModel(backupService, accountManager, autoBackup) } },
            )
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = viewModelFactory { initializer { SettingsViewModel(repository, regularIssueRepository, userSettings, themePreference, languagePreference, backupService, badgeCenter) } },
            )
            SettingsScreen(
                settingsViewModel = settingsViewModel,
                backupViewModel = backupViewModel,
                billing = billing,
                onCatalogsClick = { navController.navigate(ROUTE_SETTINGS_CATALOGS) },
                onLicensesClick = { navController.navigate(ROUTE_LICENSES) },
                onBack = back(backStackEntry),
            )
        }
        composable(ROUTE_INSIGHTS) { backStackEntry ->
            InsightsScreen(onBack = back(backStackEntry))
        }
        composable(ROUTE_BADGES) { backStackEntry ->
            val stats by collectionStats.collectAsState()
            BadgesScreen(badges = stats?.badges, onBadgeClick = openBadgeTarget, onBack = back(backStackEntry))
        }
        composable(ROUTE_STATISTICS) { backStackEntry ->
            val viewModel: StatisticsViewModel = viewModel(
                factory = viewModelFactory { initializer { StatisticsViewModel(collectionStats, userSettings, goalStore) } },
            )
            StatisticsScreen(
                viewModel = viewModel,
                onCommemorativeCountryClick = ::openCommemorativeCountry,
                onRegularCountryClick = { paese -> navController.navigate("regular-issues/${Uri.encode(paese)}") },
                onRegularSeriesClick = ::openRegularSeries,
                onYearClick = ::openYear,
                onValueClick = { taglio -> navController.navigate("regular-denominations/${Uri.encode(taglio)}?$ARG_MISSING=true") },
                // Una riga di "Your collection": ciò che si possiede in quel catalogo, nella sua scheda All.
                onCommemorativeOwnedClick = { navController.navigate(browseRoute(owned = true)) },
                onRegularOwnedClick = { navController.navigate("regular-issues?$ARG_OWNED=true") },
                onDuplicatesClick = { navController.navigate(ROUTE_DUPLICATES) },
                // Una finitura di "By finish": tutte le commemorative possedute in quella finitura.
                onFinishClick = { quality -> navController.navigate(browseRoute(quality = quality)) },
                onSpentItemClick = openSpent,
                onBadgeClick = openBadgeTarget,
                onBack = back(backStackEntry),
            )
        }
        composable(ROUTE_DUPLICATES) { backStackEntry ->
            val viewModel: StatisticsViewModel = viewModel(
                factory = viewModelFactory { initializer { StatisticsViewModel(collectionStats, userSettings, goalStore) } },
            )
            DuplicatesScreen(viewModel = viewModel, onOpen = openSpent, onBack = back(backStackEntry))
        }
        composable(ROUTE_SETTINGS_CATALOGS) { backStackEntry ->
            val settingsViewModel: SettingsViewModel = viewModel(
                key = "settings-catalogs",
                factory = viewModelFactory { initializer { SettingsViewModel(repository, regularIssueRepository, userSettings, themePreference, languagePreference, backupService, badgeCenter) } },
            )
            val proState by billing.state.collectAsState()
            CatalogSettingsScreen(
                settingsViewModel = settingsViewModel,
                isPro = proState.isPro,
                onBack = back(backStackEntry),
            )
        }
        composable(ROUTE_LICENSES) { backStackEntry -> LicensesScreen(onBack = back(backStackEntry)) }
        composable(
            route = ROUTE_BROWSE_PATTERN,
            arguments = listOf(
                navArgument(ARG_OWNED) { type = NavType.BoolType; defaultValue = false },
                navArgument(ARG_QUALITY) { type = NavType.StringType; defaultValue = "" },
                navArgument(ARG_MISSING) { type = NavType.BoolType; defaultValue = false },
                navArgument(ARG_QUERY) { type = NavType.StringType; defaultValue = "" },
            ),
        ) { backStackEntry ->
            val start = startOptions(
                missing = backStackEntry.arguments?.getBoolean(ARG_MISSING) ?: false,
                quality = backStackEntry.arguments?.getString(ARG_QUALITY)?.let { name -> CoinQuality.entries.firstOrNull { it.name == name } },
                owned = backStackEntry.arguments?.getBoolean(ARG_OWNED) ?: false,
            )
            val query = backStackEntry.arguments?.getString(ARG_QUERY).orEmpty()
            val browseViewModel: BrowseViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { BrowseViewModel(repository, regularIssueRepository, createSavedStateHandle(), query, if (start.isActive) BrowseMode.ALL else userSettings.defaultTab.value) }
                },
            )
            val allCoinsViewModel: CoinListViewModel = viewModel(
                key = "all",
                factory = viewModelFactory { initializer { CoinListViewModel(repository, CoinFilter.All, start) } },
            )
            val foundCoinsViewModel: CoinListViewModel = viewModel(
                key = "found",
                factory = viewModelFactory {
                    initializer { CoinListViewModel(repository, CoinFilter.All, searchOf = allCoinsViewModel, searchQuery = browseViewModel.query) }
                },
            )
            BrowseScreen(
                viewModel = browseViewModel,
                allCoinsViewModel = allCoinsViewModel,
                foundCoinsViewModel = foundCoinsViewModel,
                startQuery = query,
                onSearchRegular = { searchElsewhere(ROUTE_REGULAR_ISSUES, it, opened = query) },
                // Uri.encode: "Città del Vaticano" e "Paesi Bassi" hanno spazi/accenti.
                onYearClick = { year, commonOnly ->
                    val kind = if (commonOnly) KIND_YEAR_COMMON else KIND_YEAR
                    navController.navigate("coins/$kind/$year")
                },
                onCountryClick = { paese -> navController.navigate("coins/$KIND_COUNTRY/${Uri.encode(paese)}") },
                onCoinClick = { id, from ->
                    pagerSession.open(from)
                    openDetail(id)
                },
                onBack = back(backStackEntry),
            )
        }
        composable(
            route = ROUTE_COINS,
            arguments = listOf(
                navArgument(ARG_KIND) { type = NavType.StringType },
                navArgument(ARG_VALUE) { type = NavType.StringType },
                navArgument(ARG_MISSING) { type = NavType.BoolType; defaultValue = false },
            ),
        ) { backStackEntry ->
            val kind = backStackEntry.arguments?.getString(ARG_KIND) ?: return@composable
            val value = backStackEntry.arguments?.getString(ARG_VALUE) ?: return@composable
            val missing = backStackEntry.arguments?.getBoolean(ARG_MISSING) ?: false
            val filter = when (kind) {
                KIND_YEAR -> CoinFilter.Year(value.toInt())
                KIND_YEAR_COMMON -> CoinFilter.Year(value.toInt(), commonOnly = true)
                else -> CoinFilter.Country(value)
            }
            val viewModel: CoinListViewModel = viewModel(
                key = "coins-$kind-$value-$missing",
                factory = viewModelFactory {
                    initializer { CoinListViewModel(repository, filter, startOptions(missing = missing)) }
                },
            )
            CoinListScreen(
                viewModel = viewModel,
                filter = filter,
                onCoinClick = { id ->
                    pagerSession.open(viewModel)
                    openDetail(id)
                },
                onBack = back(backStackEntry),
            )
        }
        composable(
            route = ROUTE_DETAIL,
            arguments = listOf(navArgument(ARG_COIN_ID) { type = NavType.LongType }),
        ) { backStackEntry ->
            val coinId = backStackEntry.arguments?.getLong(ARG_COIN_ID) ?: return@composable
            CoinDetailScreen(
                coinIds = pagerSession.idsFor(coinId),
                initialCoinId = coinId,
                // Stessa chiave = stessa istanza: la pagina e il titolo della barra condividono il ViewModel.
                viewModelFor = { id ->
                    viewModel(
                        key = "detail-$id",
                        factory = viewModelFactory { initializer { CoinDetailViewModel(repository, id) } },
                    )
                },
                onPageShown = { id ->
                    pagerSession.onPageShown(id)
                },
                onBack = back(backStackEntry),
            )
        }
        composable(
            route = ROUTE_REGULAR_ISSUES_PATTERN,
            arguments = listOf(
                navArgument(ARG_OWNED) { type = NavType.BoolType; defaultValue = false },
                navArgument(ARG_QUERY) { type = NavType.StringType; defaultValue = "" },
            ),
        ) { backStackEntry ->
            val owned = backStackEntry.arguments?.getBoolean(ARG_OWNED) ?: false
            val query = backStackEntry.arguments?.getString(ARG_QUERY).orEmpty()
            val viewModel: RegularIssuesViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { RegularIssuesViewModel(regularIssueRepository, repository, createSavedStateHandle(), query, userSettings.defaultRegularTab.value, startOwned = owned) }
                },
            )
            RegularIssuesScreen(
                viewModel = viewModel,
                // Uri.encode: stesso motivo delle commemorative, "Città del Vaticano" e "Paesi Bassi" hanno spazi/accenti.
                onCountryClick = { paese -> navController.navigate("regular-issues/${Uri.encode(paese)}") },
                onDenominationClick = { taglio -> navController.navigate("regular-denominations/${Uri.encode(taglio)}") },
                startQuery = query,
                onSearchCommemorative = { searchElsewhere(ROUTE_BROWSE, it, opened = query) },
                onRowClick = { row, list ->
                    regularPagerSession.open(pages = list.map { it.pageKey }, onShown = viewModel::requestScrollTo)
                    val key = row.pageKey
                    navController.navigate("regular-issues/${Uri.encode(key.paese)}/${key.ordine}/${Uri.encode(key.taglio)}")
                },
                onBack = back(backStackEntry),
            )
        }
        composable(
            route = ROUTE_REGULAR_DENOMINATION_LIST,
            arguments = listOf(
                navArgument(ARG_TAGLIO) { type = NavType.StringType },
                navArgument(ARG_MISSING) { type = NavType.BoolType; defaultValue = false },
            ),
        ) { backStackEntry ->
            val taglio = backStackEntry.arguments?.getString(ARG_TAGLIO) ?: return@composable
            val missing = backStackEntry.arguments?.getBoolean(ARG_MISSING) ?: false
            val viewModel: RegularDenominationListViewModel = viewModel(
                key = "regular-denomination-list-$taglio-$missing",
                factory = viewModelFactory {
                    initializer { RegularDenominationListViewModel(regularIssueRepository, taglio, startMissing = missing) }
                },
            )
            RegularDenominationListScreen(
                taglio = taglio,
                viewModel = viewModel,
                onRowClick = { series ->
                    regularPagerSession.open(
                        pages = viewModel.uiState.value.rows.map {
                            RegularPageKey(it.paese, it.viewedSeries.ordineCronologico, taglio)
                        },
                        onShown = viewModel::requestScrollTo,
                    )
                    navController.navigate(
                        "regular-issues/${Uri.encode(series.paese)}/${series.ordineCronologico}/${Uri.encode(taglio)}",
                    )
                },
                onBack = back(backStackEntry),
            )
        }
        composable(
            route = ROUTE_REGULAR_ISSUE_COUNTRY,
            arguments = listOf(
                navArgument(ARG_PAESE) { type = NavType.StringType },
                navArgument(ARG_SERIES) { type = NavType.IntType; defaultValue = 0 },
            ),
        ) { backStackEntry ->
            val paese = backStackEntry.arguments?.getString(ARG_PAESE) ?: return@composable
            val seriesNumber = backStackEntry.arguments?.getInt(ARG_SERIES)?.takeIf { it > 0 }
            val viewModel: RegularIssueCountryViewModel = viewModel(
                key = "regular-issue-country-$paese",
                factory = viewModelFactory {
                    initializer { RegularIssueCountryViewModel(regularIssueRepository, paese) }
                },
            )
            RegularIssueCountryScreen(
                viewModel = viewModel,
                seriesNumber = seriesNumber,
                onSeriesClick = { number -> navController.navigate("regular-issues/${Uri.encode(paese)}?$ARG_SERIES=$number") },
                onDenominationClick = { shown, taglio ->
                    val ordine = shown.series.ordineCronologico
                    // Gli 8 tagli della serie guardata, nell'ordine della schermata. Niente scorrimento al ritorno: la
                    // schermata del paese non è una lista lazy e mantiene da sola la posizione.
                    regularPagerSession.open(
                        pages = shown.denominations.map { RegularPageKey(paese, ordine, it.image.taglio) },
                        onShown = {},
                    )
                    navController.navigate(
                        "regular-issues/${Uri.encode(paese)}/$ordine/${Uri.encode(taglio)}",
                    )
                },
                onBack = back(backStackEntry),
            )
        }
        composable(
            route = ROUTE_REGULAR_DENOMINATION,
            arguments = listOf(
                navArgument(ARG_PAESE) { type = NavType.StringType },
                navArgument(ARG_ORDINE) { type = NavType.IntType },
                navArgument(ARG_TAGLIO) { type = NavType.StringType },
            ),
        ) { backStackEntry ->
            val paese = backStackEntry.arguments?.getString(ARG_PAESE) ?: return@composable
            val ordine = backStackEntry.arguments?.getInt(ARG_ORDINE) ?: return@composable
            val taglio = backStackEntry.arguments?.getString(ARG_TAGLIO) ?: return@composable
            val initial = RegularPageKey(paese, ordine, taglio)
            RegularDenominationDetailScreen(
                pages = regularPagerSession.pagesFor(initial),
                initialPage = initial,
                // Stessa chiave = stessa istanza: la pagina e il titolo della barra condividono il ViewModel.
                viewModelFor = { page ->
                    viewModel(
                        key = "regular-denomination-${page.paese}-${page.ordine}-${page.taglio}",
                        factory = viewModelFactory {
                            initializer { RegularDenominationDetailViewModel(regularIssueRepository, page.paese, page.ordine, page.taglio) }
                        },
                    )
                },
                onPageShown = { page ->
                    regularPagerSession.onPageShown(page)
                },
                onBack = back(backStackEntry),
            )
        }
    }

    BackDragHandler(navController, drag)

    // Sopra qualunque schermata: una moneta si aggiunge da un elenco, da una pagina o da un paese.
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        BadgeNotice(badgeCenter, onOpen = { navController.navigate(ROUTE_BADGES) { launchSingleTop = true } })
    }

    // Dopo il NavHost, che così ha già il suo grafo. popUpTo(Home): "indietro" dal catalogo torna alla Home, da
    // qualunque schermata si arrivi, e il catalogo riparte da capo.
    LaunchedEffect(widgetRequest) {
        val request = widgetRequest ?: return@LaunchedEffect
        val route = when (request) {
            WidgetRequest.OPEN_COMMEMORATIVE -> ROUTE_BROWSE
            WidgetRequest.OPEN_REGULAR -> ROUTE_REGULAR_ISSUES
        }
        navController.navigate(route) { popUpTo(ROUTE_HOME) }
        onWidgetRequestHandled()
    }
}
