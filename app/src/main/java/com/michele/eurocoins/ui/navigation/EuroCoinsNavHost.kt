package com.michele.eurocoins.ui.navigation

import com.michele.eurocoins.ui.insights.DuplicatesScreen
import android.net.Uri
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation.NavController
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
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
import com.michele.eurocoins.ui.settings.SetupTour
import com.michele.eurocoins.ui.settings.SettingsViewModel
import com.michele.eurocoins.ui.settings.UserSettings
import com.michele.eurocoins.ui.backup.BackupViewModel
import com.michele.eurocoins.ui.browse.BrowseMode
import com.michele.eurocoins.ui.browse.BrowseScreen
import com.michele.eurocoins.ui.browse.BrowseViewModel
import com.michele.eurocoins.data.BadgeTarget
import com.michele.eurocoins.data.MilestoneTarget
import com.michele.eurocoins.data.SpentTarget
import com.michele.eurocoins.ui.detail.CoinDetailScreen
import com.michele.eurocoins.ui.detail.CoinDetailViewModel
import com.michele.eurocoins.ui.detail.CoinPagerSession
import com.michele.eurocoins.ui.home.HomeScreen
import com.michele.eurocoins.ui.home.HomeViewModel
import com.michele.eurocoins.ui.insights.InsightsScreen
import com.michele.eurocoins.ui.insights.InsightsViewModel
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
import com.michele.eurocoins.ui.regular.RegularBrowseMode
import com.michele.eurocoins.ui.regular.RegularIssuesViewModel
import com.michele.eurocoins.ui.theme.ThemePreference
import com.michele.eurocoins.widget.WidgetRequest

private const val ROUTE_HOME = "home"
private const val ROUTE_BROWSE = "browse"
// `search` (facoltativo): scheda All con la tastiera aperta sulla ricerca (il "+" di un widget).
private const val ROUTE_BROWSE_PATTERN = "browse?search={search}"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_INSIGHTS = "insights"
private const val ROUTE_DUPLICATES = "insights/duplicates"
private const val ROUTE_SETTINGS_CATALOGS = "settings/catalogs"
// `missing` (facoltativo, falso se manca): la lista si apre già filtrata su "Missing".
// `quality` (facoltativo): la lista parte su "Owned" in quella finitura (nome di `CoinQuality`).
// `owned` (facoltativo): la lista parte su "Owned", in qualunque finitura.
private const val ROUTE_COINS = "coins/{kind}/{value}?missing={missing}&quality={quality}&owned={owned}"
private const val ROUTE_DETAIL = "detail/{coinId}"
private const val ROUTE_REGULAR_ISSUES = "regular-issues"
// `owned` (facoltativo): si apre sulla scheda All già su "Owned" (da Insights, "Your collection").
// `search` come in Commemorative.
private const val ROUTE_REGULAR_ISSUES_PATTERN = "regular-issues?owned={owned}&search={search}"
// `series` (facoltativo, 1-based): la schermata si apre già su quella serie.
private const val ROUTE_REGULAR_ISSUE_COUNTRY = "regular-issues/{paese}?series={series}"
private const val ROUTE_REGULAR_DENOMINATION = "regular-issues/{paese}/{ordine}/{taglio}"
// Un taglio in tutti i paesi (elenco), non il dettaglio di un taglio di una serie.
private const val ROUTE_REGULAR_DENOMINATION_LIST = "regular-denominations/{taglio}?missing={missing}"
private const val ARG_TOUR = "tour"
private const val ARG_SEARCH = "search"
private const val ARG_KIND = "kind"
private const val ARG_VALUE = "value"
private const val ARG_MISSING = "missing"
private const val ARG_QUALITY = "quality"
private const val ARG_OWNED = "owned"
private const val ARG_SERIES = "series"
private const val ARG_COIN_ID = "coinId"
private const val ARG_PAESE = "paese"
private const val ARG_ORDINE = "ordine"
private const val ARG_TAGLIO = "taglio"

private const val KIND_YEAR = "year"
private const val KIND_YEAR_COMMON = "year-common"
private const val KIND_COUNTRY = "country"
private const val KIND_ALL = "all"

/** Porta alle Impostazioni (dove sta la card Pro): l'invito "Go Pro" delle viste riservate al Pro. */
fun NavController.openSettings() {
    navigate(ROUTE_SETTINGS) { launchSingleTop = true }
}

/**
 * [navController] arriva da `MainActivity`, che lo usa anche per fornire `LocalProAccess` (il Pro e "dove
 * portare chi non ce l'ha") a tutte le schermate sotto, senza che sappiano di navigazione né di Play Billing.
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
    userSettings: UserSettings,
    goalStore: GoalStore,
    billing: ProBilling,
    /** Tocco su un widget: porta al catalogo (e alla ricerca), con la Home sotto per "indietro". */
    widgetRequest: WidgetRequest? = null,
    onWidgetRequestHandled: () -> Unit = {},
) {
    // Elenco ordinato della lista da cui si apre un dettaglio (per scorrere tra le monete): vedi CoinPagerSession.
    val pagerSession: CoinPagerSession = viewModel()
    // Lo stesso per Regular Issues: le righe (taglio di una serie) della lista da cui si apre il dettaglio.
    val regularPagerSession: RegularPagerSession = viewModel()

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

    // Fade-through: la schermata che esce sfuma in fretta, quella nuova entra dopo una breve pausa con
    // una frenata morbida alla fine (è la parte che dà la sensazione "burrosa"). Nella pausa si vede il
    // fondo dell'app, che in MainActivity è `background` (non `surface`, bianco nel tema chiaro).
    val enterFade = fadeIn(tween(durationMillis = 420, delayMillis = 90, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)))
    val exitFade = fadeOut(tween(durationMillis = 120, easing = LinearEasing))

    // Il default di Navigation Compose è una dissolvenza da 700 ms: la nuova schermata
    // resta quasi trasparente per un istante e sembra un ritardo dopo il tocco.
    NavHost(
        navController = navController,
        startDestination = ROUTE_HOME,
        enterTransition = { enterFade },
        exitTransition = { exitFade },
        popEnterTransition = { enterFade },
        popExitTransition = { exitFade },
    ) {
        composable(ROUTE_HOME) {
            val viewModel: HomeViewModel = viewModel(
                factory = viewModelFactory { initializer { HomeViewModel(repository, regularIssueRepository, userSettings) } },
            )
            val tour by userSettings.setupTour.collectAsState()
            HomeScreen(
                viewModel = viewModel,
                onCommemorativeClick = { navController.navigate(ROUTE_BROWSE) },
                onRegularIssuesClick = { navController.navigate(ROUTE_REGULAR_ISSUES) },
                onInsightsClick = { navController.navigate(ROUTE_INSIGHTS) },
                onSettingsClick = { navController.navigate(ROUTE_SETTINGS) },
                showWelcome = tour == SetupTour.PENDING,
                onSetUp = {
                    userSettings.finishSetupTour()
                    navController.navigate("$ROUTE_SETTINGS?$ARG_TOUR=true")
                },
                onLater = userSettings::finishSetupTour,
            )
        }
        composable(
            route = "$ROUTE_SETTINGS?$ARG_TOUR={$ARG_TOUR}",
            arguments = listOf(navArgument(ARG_TOUR) { type = NavType.BoolType; defaultValue = false }),
        ) { backStackEntry ->
            val tour = backStackEntry.arguments?.getBoolean(ARG_TOUR) ?: false
            val backupViewModel: BackupViewModel = viewModel(
                factory = viewModelFactory { initializer { BackupViewModel(backupService, accountManager, autoBackup) } },
            )
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = viewModelFactory { initializer { SettingsViewModel(repository, regularIssueRepository, userSettings, themePreference) } },
            )
            SettingsScreen(
                settingsViewModel = settingsViewModel,
                backupViewModel = backupViewModel,
                billing = billing,
                tour = tour,
                onCatalogsClick = { navController.navigate(ROUTE_SETTINGS_CATALOGS) },
                onBack = { navController.popBackStack() },
            )
        }
        composable(ROUTE_INSIGHTS) {
            val viewModel: InsightsViewModel = viewModel(
                factory = viewModelFactory { initializer { InsightsViewModel(repository, regularIssueRepository, userSettings, goalStore) } },
            )
            // Un paese in "By country": la lista già su "Missing" (commemorative) o la schermata del paese (Regular).
            val openCommemorativeCountry = { paese: String ->
                navController.navigate("coins/$KIND_COUNTRY/${Uri.encode(paese)}?$ARG_MISSING=true")
            }
            val openRegularSeries = { paese: String, number: Int ->
                navController.navigate("regular-issues/${Uri.encode(paese)}?$ARG_SERIES=$number")
            }
            // Un anno di "Progress": la lista già su "Missing" (l'anno con emissione comune ha la sua, come in Years).
            val openYear = { year: Int, joint: Boolean ->
                val kind = if (joint) KIND_YEAR_COMMON else KIND_YEAR
                navController.navigate("coins/$kind/$year?$ARG_MISSING=true")
            }
            InsightsScreen(
                viewModel = viewModel,
                onCommemorativeCountryClick = openCommemorativeCountry,
                onRegularCountryClick = { paese -> navController.navigate("regular-issues/${Uri.encode(paese)}") },
                onRegularSeriesClick = openRegularSeries,
                onYearClick = openYear,
                onValueClick = { taglio -> navController.navigate("regular-denominations/${Uri.encode(taglio)}?$ARG_MISSING=true") },
                // Una riga di "Your collection": ciò che si possiede in quel catalogo (le commemorative nella scheda All, le Regular nella sua).
                onCommemorativeOwnedClick = { navController.navigate("coins/$KIND_ALL/all?$ARG_OWNED=true") },
                onRegularOwnedClick = { navController.navigate("regular-issues?$ARG_OWNED=true") },
                onDuplicatesClick = { navController.navigate(ROUTE_DUPLICATES) },
                // Una finitura di "By finish": tutte le commemorative possedute in quella finitura.
                onFinishClick = { quality -> navController.navigate("coins/$KIND_ALL/all?$ARG_QUALITY=${quality.name}") },
                onSpentItemClick = openSpent,
                // Il tasto di una medaglia non conquistata: le stesse destinazioni di Milestones e di "Most expensive".
                onBadgeClick = { target ->
                    when (target) {
                        is BadgeTarget.Spent -> openSpent(target.target)
                        BadgeTarget.AllMissing -> navController.navigate("coins/$KIND_ALL/all?$ARG_MISSING=true")
                        is BadgeTarget.Milestone -> when (val t = target.target) {
                            is MilestoneTarget.CommemorativeCountry -> openCommemorativeCountry(t.paese)
                            is MilestoneTarget.Year -> openYear(t.anno, t.joint)
                            is MilestoneTarget.RegularCountry -> openRegularSeries(t.paese, t.seriesNumber)
                        }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable(ROUTE_DUPLICATES) {
            val viewModel: InsightsViewModel = viewModel(
                factory = viewModelFactory { initializer { InsightsViewModel(repository, regularIssueRepository, userSettings, goalStore) } },
            )
            DuplicatesScreen(viewModel = viewModel, onOpen = openSpent, onBack = { navController.popBackStack() })
        }
        composable(ROUTE_SETTINGS_CATALOGS) {
            val settingsViewModel: SettingsViewModel = viewModel(
                key = "settings-catalogs",
                factory = viewModelFactory { initializer { SettingsViewModel(repository, regularIssueRepository, userSettings, themePreference) } },
            )
            val proState by billing.state.collectAsState()
            CatalogSettingsScreen(
                settingsViewModel = settingsViewModel,
                isPro = proState.isPro,
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            route = ROUTE_BROWSE_PATTERN,
            arguments = listOf(navArgument(ARG_SEARCH) { type = NavType.BoolType; defaultValue = false }),
        ) { backStackEntry ->
            val search = backStackEntry.arguments?.getBoolean(ARG_SEARCH) ?: false
            // Il "+" del widget apre la scheda iniziale scelta nelle Impostazioni; la tastiera solo se quella scheda è All,
            // dove si cerca la moneta. Salvato con la schermata: tornando da un dettaglio la tastiera non si riapre.
            var focusSearch by rememberSaveable { mutableStateOf(search && userSettings.defaultTab.value == BrowseMode.ALL) }
            val browseViewModel: BrowseViewModel = viewModel(
                factory = viewModelFactory { initializer { BrowseViewModel(repository, userSettings.defaultTab.value) } },
            )
            val allCoinsViewModel: CoinListViewModel = viewModel(
                key = "all",
                factory = viewModelFactory { initializer { CoinListViewModel(repository, CoinFilter.All) } },
            )
            BrowseScreen(
                viewModel = browseViewModel,
                allCoinsViewModel = allCoinsViewModel,
                // Uri.encode: "Città del Vaticano" e "Paesi Bassi" hanno spazi/accenti.
                onYearClick = { year, commonOnly ->
                    val kind = if (commonOnly) KIND_YEAR_COMMON else KIND_YEAR
                    navController.navigate("coins/$kind/$year")
                },
                onCountryClick = { paese -> navController.navigate("coins/$KIND_COUNTRY/${Uri.encode(paese)}") },
                onCoinClick = { id ->
                    pagerSession.open(allCoinsViewModel)
                    openDetail(id)
                },
                onBack = { navController.popBackStack() },
                focusSearch = focusSearch,
                onSearchFocused = { focusSearch = false },
            )
        }
        composable(
            route = ROUTE_COINS,
            arguments = listOf(
                navArgument(ARG_KIND) { type = NavType.StringType },
                navArgument(ARG_VALUE) { type = NavType.StringType },
                navArgument(ARG_MISSING) { type = NavType.BoolType; defaultValue = false },
                navArgument(ARG_QUALITY) { type = NavType.StringType; defaultValue = "" },
                navArgument(ARG_OWNED) { type = NavType.BoolType; defaultValue = false },
            ),
        ) { backStackEntry ->
            val kind = backStackEntry.arguments?.getString(ARG_KIND) ?: return@composable
            val value = backStackEntry.arguments?.getString(ARG_VALUE) ?: return@composable
            val missing = backStackEntry.arguments?.getBoolean(ARG_MISSING) ?: false
            val owned = backStackEntry.arguments?.getBoolean(ARG_OWNED) ?: false
            val quality = backStackEntry.arguments?.getString(ARG_QUALITY)?.let { name -> CoinQuality.entries.firstOrNull { it.name == name } }
            val filter = when (kind) {
                KIND_YEAR -> CoinFilter.Year(value.toInt())
                KIND_YEAR_COMMON -> CoinFilter.Year(value.toInt(), commonOnly = true)
                KIND_ALL -> CoinFilter.All
                else -> CoinFilter.Country(value)
            }
            val viewModel: CoinListViewModel = viewModel(
                key = "coins-$kind-$value-$missing-$quality-$owned",
                factory = viewModelFactory {
                    initializer { CoinListViewModel(repository, filter, startMissing = missing, startQuality = quality, startOwned = owned) }
                },
            )
            CoinListScreen(
                viewModel = viewModel,
                filter = filter,
                onCoinClick = { id ->
                    pagerSession.open(viewModel)
                    openDetail(id)
                },
                onBack = { navController.popBackStack() },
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
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            route = ROUTE_REGULAR_ISSUES_PATTERN,
            arguments = listOf(
                navArgument(ARG_OWNED) { type = NavType.BoolType; defaultValue = false },
                navArgument(ARG_SEARCH) { type = NavType.BoolType; defaultValue = false },
            ),
        ) { backStackEntry ->
            val owned = backStackEntry.arguments?.getBoolean(ARG_OWNED) ?: false
            val search = backStackEntry.arguments?.getBoolean(ARG_SEARCH) ?: false
            var focusSearch by rememberSaveable { mutableStateOf(search && userSettings.defaultRegularTab.value == RegularBrowseMode.ALL) }
            val viewModel: RegularIssuesViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { RegularIssuesViewModel(regularIssueRepository, userSettings.defaultRegularTab.value, startOwned = owned) }
                },
            )
            RegularIssuesScreen(
                viewModel = viewModel,
                // Uri.encode: stesso motivo delle commemorative, "Città del Vaticano" e "Paesi Bassi" hanno spazi/accenti.
                onCountryClick = { paese -> navController.navigate("regular-issues/${Uri.encode(paese)}") },
                onDenominationClick = { taglio -> navController.navigate("regular-denominations/${Uri.encode(taglio)}") },
                onRowClick = { series, taglio ->
                    regularPagerSession.open(
                        pages = viewModel.uiState.value.all.map {
                            RegularPageKey(it.paese, it.viewedSeries.ordineCronologico, it.denomination.image.taglio)
                        },
                        onShown = viewModel::requestScrollTo,
                    )
                    navController.navigate(
                        "regular-issues/${Uri.encode(series.paese)}/${series.ordineCronologico}/${Uri.encode(taglio)}",
                    )
                },
                onBack = { navController.popBackStack() },
                focusSearch = focusSearch,
                onSearchFocused = { focusSearch = false },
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
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            route = ROUTE_REGULAR_ISSUE_COUNTRY,
            arguments = listOf(
                navArgument(ARG_PAESE) { type = NavType.StringType },
                navArgument(ARG_SERIES) { type = NavType.IntType; defaultValue = 1 },
            ),
        ) { backStackEntry ->
            val paese = backStackEntry.arguments?.getString(ARG_PAESE) ?: return@composable
            val seriesNumber = backStackEntry.arguments?.getInt(ARG_SERIES) ?: 1
            val viewModel: RegularIssueCountryViewModel = viewModel(
                key = "regular-issue-country-$paese-$seriesNumber",
                factory = viewModelFactory {
                    initializer { RegularIssueCountryViewModel(regularIssueRepository, paese, startIndex = seriesNumber - 1) }
                },
            )
            RegularIssueCountryScreen(
                viewModel = viewModel,
                onDenominationClick = { series, taglio ->
                    // Gli 8 tagli della serie guardata, nell'ordine della schermata. Niente scorrimento al ritorno: la
                    // schermata del paese non è una lista lazy e mantiene da sola la posizione.
                    regularPagerSession.open(
                        pages = viewModel.uiState.value.denominations.map {
                            RegularPageKey(paese, series.ordineCronologico, it.image.taglio)
                        },
                        onShown = {},
                    )
                    navController.navigate(
                        "regular-issues/${Uri.encode(paese)}/${series.ordineCronologico}/${Uri.encode(taglio)}",
                    )
                },
                onBack = { navController.popBackStack() },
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
                onBack = { navController.popBackStack() },
            )
        }
    }

    // Dopo il NavHost, che così ha già il suo grafo. popUpTo(Home): "indietro" dal catalogo torna alla Home, da
    // qualunque schermata si arrivi, e il catalogo riparte da capo.
    LaunchedEffect(widgetRequest) {
        val request = widgetRequest ?: return@LaunchedEffect
        val route = when (request) {
            WidgetRequest.OPEN_COMMEMORATIVE -> ROUTE_BROWSE
            WidgetRequest.ADD_COMMEMORATIVE -> "$ROUTE_BROWSE?$ARG_SEARCH=true"
            WidgetRequest.OPEN_REGULAR -> ROUTE_REGULAR_ISSUES
            WidgetRequest.ADD_REGULAR -> "$ROUTE_REGULAR_ISSUES?$ARG_SEARCH=true"
        }
        navController.navigate(route) { popUpTo(ROUTE_HOME) }
        onWidgetRequestHandled()
    }
}
