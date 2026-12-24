package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.audio.BriefingPlayer
import com.example.ui.components.CityPickerSheet
import com.example.ui.components.MiniAudioBriefingBar
import com.example.ui.screens.ArticleReaderScreen
import com.example.ui.screens.FrontPageScreen
import com.example.ui.screens.LocalPulseScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.theme.LocalWireTheme
import com.example.ui.viewmodel.LocalWireViewModel

private const val ROUTE_FRONT_PAGE = "front_page"
private const val ROUTE_LOCAL_PULSE = "local_pulse"
private const val ROUTE_SAVED = "saved"
private const val ROUTE_READER = "reader/{articleId}"

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topDestinations = listOf(
    TopLevelDestination(
        route = ROUTE_FRONT_PAGE,
        labelRes = R.string.nav_front_page,
        selectedIcon = Icons.Filled.Newspaper,
        unselectedIcon = Icons.Outlined.Newspaper,
        testTag = "nav_front_page"
    ),
    TopLevelDestination(
        route = ROUTE_LOCAL_PULSE,
        labelRes = R.string.nav_local_pulse,
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Outlined.Explore,
        testTag = "nav_local_pulse"
    ),
    TopLevelDestination(
        route = ROUTE_SAVED,
        labelRes = R.string.nav_saved,
        selectedIcon = Icons.Filled.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder,
        testTag = "nav_saved"
    )
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as LocalWireApplication
        val factory = LocalWireViewModel.Factory(
            repository = app.newsRepository,
            preferencesStore = app.preferencesStore,
            briefingPlayer = BriefingPlayer(applicationContext)
        )

        setContent {
            val viewModel: LocalWireViewModel = viewModel(factory = factory)
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()

            LaunchedEffect(preferences.darkNewsroomEnabled) {
                val barStyle = if (preferences.darkNewsroomEnabled) {
                    SystemBarStyle.dark(Color.Transparent.toArgb())
                } else {
                    SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            LocalWireTheme(darkTheme = preferences.darkNewsroomEnabled) {
                LocalWireAppShell(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun LocalWireAppShell(viewModel: LocalWireViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_FRONT_PAGE
    val isReaderScreen = currentRoute.startsWith("reader/")

    val frontPageState by viewModel.frontPageState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val bookmarkedArticles by viewModel.bookmarkedArticles.collectAsStateWithLifecycle()
    val recentlyReadArticles by viewModel.recentlyReadArticles.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()

    var showCityPicker by rememberSaveable { mutableStateOf(false) }

    fun openArticle(articleId: String) {
        viewModel.markArticleOpened(articleId)
        navController.navigate("reader/$articleId")
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail && !isReaderScreen) {
                NavigationRail(
                    modifier = Modifier.statusBarsPadding(),
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    topDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes)
                                )
                            },
                            label = { Text(stringResource(dest.labelRes)) },
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    Column {
                        MiniAudioBriefingBar(
                            audioState = audioState,
                            onTogglePlayPause = viewModel::toggleAudioPlayPause,
                            onNext = viewModel::nextAudioHeadline,
                            onPrevious = viewModel::previousAudioHeadline,
                            onCycleSpeed = viewModel::cycleTtsSpeed,
                            onClose = viewModel::stopAudioBriefing
                        )
                        if (!useNavigationRail && !isReaderScreen) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                topDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(dest.labelRes)) },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_FRONT_PAGE,
                        enterTransition = { fadeIn() },
                        exitTransition = { fadeOut() }
                    ) {
                        composable(ROUTE_FRONT_PAGE) {
                            FrontPageScreen(
                                uiState = frontPageState,
                                darkTheme = preferences.darkNewsroomEnabled,
                                onToggleTheme = viewModel::toggleDarkNewsroom,
                                onOpenCityPicker = { showCityPicker = true },
                                onCategorySelected = viewModel::selectCategory,
                                onClearSourceFilter = { viewModel.filterBySource(null) },
                                onRefresh = viewModel::refreshNow,
                                onArticleClick = { openArticle(it.id) },
                                onToggleBookmark = viewModel::toggleBookmark,
                                onListenArticle = viewModel::listenToArticle,
                                onPlayBriefing = viewModel::startLocalAudioBriefing
                            )
                        }

                        composable(ROUTE_LOCAL_PULSE) {
                            LocalPulseScreen(
                                uiState = frontPageState,
                                audioState = audioState,
                                onOpenCityPicker = { showCityPicker = true },
                                onPlayBriefing = viewModel::startLocalAudioBriefing,
                                onToggleBriefingPlayPause = viewModel::toggleAudioPlayPause,
                                onCycleTtsSpeed = viewModel::cycleTtsSpeed,
                                onSelectSourceToRead = { sourceName ->
                                    viewModel.filterBySource(sourceName)
                                    navigateTopLevel(ROUTE_FRONT_PAGE)
                                }
                            )
                        }

                        composable(ROUTE_SAVED) {
                            SavedScreen(
                                searchQuery = searchQuery,
                                searchResults = searchResults,
                                bookmarkedArticles = bookmarkedArticles,
                                recentlyReadArticles = recentlyReadArticles,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onArticleClick = { openArticle(it.id) },
                                onToggleBookmark = viewModel::toggleBookmark
                            )
                        }

                        composable(
                            route = ROUTE_READER,
                            arguments = listOf(navArgument("articleId") { type = NavType.StringType })
                        ) { entry ->
                            val articleId = entry.arguments?.getString("articleId").orEmpty()
                            val articleFlow = remember(articleId) {
                                viewModel.observeArticle(articleId)
                            }
                            val article by articleFlow.collectAsStateWithLifecycle(initialValue = null)
                            ArticleReaderScreen(
                                article = article,
                                timeZoneId = frontPageState.metro.timeZoneId,
                                fontMultiplier = preferences.readerFontMultiplier,
                                onBack = { navController.popBackStack() },
                                onToggleBookmark = viewModel::toggleBookmark,
                                onListenArticle = viewModel::listenToArticle,
                                onCycleFontScale = viewModel::cycleReaderFontScale
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        CityPickerSheet(
            selectedMetroId = frontPageState.metro.id,
            onMetroSelected = { metro -> viewModel.selectMetro(metro.id) },
            onDismiss = { showCityPicker = false }
        )
    }
}
