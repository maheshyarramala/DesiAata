package com.example.core.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.designsystem.components.AchievementUnlockBanner
import com.example.core.model.GameId
import com.example.domain.statistics.MatchSourceType
import com.example.feature.achievements.AchievementsRouteScreen
import com.example.feature.backup.DataBackupRouteScreen
import com.example.feature.challenges.ChallengesRouteScreen
import com.example.feature.competitive.CreateSeriesRouteScreen
import com.example.feature.competitive.QuickMatchRouteScreen
import com.example.feature.competitive.SeriesDetailRouteScreen
import com.example.feature.competitive.SeriesHubRouteScreen
import com.example.feature.games.GameDetailRouteScreen
import com.example.feature.games.GamesRouteScreen
import com.example.feature.history.MatchDetailRouteScreen
import com.example.feature.history.MatchHistoryRouteScreen
import com.example.feature.home.HomeRouteScreen
import com.example.feature.leaderboard.LeaderboardRouteScreen
import com.example.feature.onboarding.OnboardingRouteScreen
import com.example.feature.premium.PremiumRouteScreen
import com.example.feature.profile.ProfileRouteScreen
import com.example.feature.pulimeka.intro.PuliMekaIntroRouteScreen
import com.example.feature.pulimeka.play.PuliMekaPlayRouteScreen
import com.example.feature.pulimeka.replay.PuliMekaReplayRouteScreen
import com.example.feature.pulimeka.setup.PuliMekaSetupRouteScreen
import com.example.feature.statistics.PerGameStatisticsRouteScreen
import com.example.feature.tournaments.CreateTournamentRouteScreen
import com.example.feature.tournaments.TournamentDetailRouteScreen
import com.example.feature.tournaments.TournamentsRouteScreen
import com.example.feature.traditional.intro.TraditionalIntroRouteScreen
import com.example.feature.traditional.play.TraditionalPlayRouteScreen
import com.example.feature.traditional.replay.TraditionalReplayRouteScreen
import com.example.feature.traditional.setup.TraditionalSetupRouteScreen
import com.example.feature.tutorial.InteractiveTutorialRouteScreen

@Composable
fun DesiAataAppShell(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    shellViewModel: DesiAataShellViewModel = hiltViewModel()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val activeUnlockBanner by shellViewModel.currentBanner.collectAsStateWithLifecycle()
    val hasCompletedOnboarding by shellViewModel.hasCompletedOnboarding.collectAsStateWithLifecycle()
    val animationsEnabled by shellViewModel.animationsEnabled.collectAsStateWithLifecycle()
    val animationPreferences by shellViewModel.animationPreferences.collectAsStateWithLifecycle()
    val hostContext = LocalContext.current
    val hostActivity = hostContext.findHostActivity()
    var onboardingRedirected by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(hasCompletedOnboarding) {
        if (hasCompletedOnboarding == false && !onboardingRedirected) {
            onboardingRedirected = true
            navController.navigate(OnboardingRoute) {
                popUpTo(HomeRoute) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    val isTopLevelRoute = TopLevelDestination.entries.any { destination ->
        currentDestination?.hierarchy?.any { it.hasRoute(destination.route::class) } == true
    }

    LaunchedEffect(currentDestination) {
        val isGameplay = currentDestination?.hierarchy?.any {
            it.hasRoute(PuliMekaPlayRoute::class) || it.hasRoute(TraditionalGamePlayRoute::class)
        } == true
        val isTutorial = currentDestination?.hierarchy?.any {
            it.hasRoute(TutorialRoute::class) || it.hasRoute(OnboardingRoute::class)
        } == true
        val isTournament = currentDestination?.hierarchy?.any {
            it.hasRoute(TournamentDetailRoute::class)
        } == true
        shellViewModel.updateAdScreenContext(
            isGameplay = isGameplay,
            isTutorial = isTutorial,
            isTournamentRound = isTournament
        )
    }

    val navigateToTab: (TopLevelDestination) -> Unit = { destination ->
        shellViewModel.playNavigationSound()
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    CompositionLocalProvider(
        com.example.core.animation.LocalAnimationPreferences provides animationPreferences
    ) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (isTopLevelRoute && !useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            TopLevelDestination.entries.forEach { destination ->
                                val selected = currentDestination?.hierarchy?.any {
                                    it.hasRoute(destination.route::class)
                                } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(destination) },
                                    modifier = Modifier.testTag(destination.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                            contentDescription = destination.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = destination.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isTopLevelRoute && useNavigationRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            TopLevelDestination.entries.forEach { destination ->
                                val selected = currentDestination?.hierarchy?.any {
                                    it.hasRoute(destination.route::class)
                                } == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(destination) },
                                    modifier = Modifier.testTag(destination.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                            contentDescription = destination.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = destination.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val openGame: (GameId) -> Unit = { gameId ->
                            if (gameId == GameId.PULI_MEKA) {
                                navController.navigate(PuliMekaIntroRoute)
                            } else {
                                navController.navigate(TraditionalGameIntroRoute(gameId.stableKey))
                            }
                        }
                        val openMatchDetail: (String, MatchSourceType) -> Unit = { matchId, sourceType ->
                            navController.navigate(MatchDetailRoute(matchId = matchId, sourceType = sourceType.name))
                        }

                        NavHost(
                            navController = navController,
                            startDestination = HomeRoute,
                            enterTransition = {
                                if (animationsEnabled) {
                                    fadeIn(animationSpec = tween(260, easing = FastOutSlowInEasing)) +
                                        slideInHorizontally(
                                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                                            initialOffsetX = { it / 10 }
                                        )
                                } else EnterTransition.None
                            },
                            exitTransition = {
                                if (animationsEnabled) {
                                    fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing)) +
                                        slideOutHorizontally(
                                            animationSpec = tween(200, easing = FastOutSlowInEasing),
                                            targetOffsetX = { -it / 16 }
                                        )
                                } else ExitTransition.None
                            },
                            popEnterTransition = {
                                if (animationsEnabled) {
                                    fadeIn(animationSpec = tween(260, easing = FastOutSlowInEasing)) +
                                        slideInHorizontally(
                                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                                            initialOffsetX = { -it / 10 }
                                        )
                                } else EnterTransition.None
                            },
                            popExitTransition = {
                                if (animationsEnabled) {
                                    fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                                        slideOutHorizontally(
                                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                                            targetOffsetX = { it / 10 }
                                        )
                                } else ExitTransition.None
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 960.dp)
                        ) {
                            composable<OnboardingRoute> {
                                OnboardingRouteScreen(
                                    onFinished = {
                                        navController.navigate(HomeRoute) {
                                            popUpTo<OnboardingRoute> { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }
                            composable<TutorialRoute> {
                                InteractiveTutorialRouteScreen(
                                    onBackClick = { navController.popBackStack() },
                                    onStartPlaying = { gameId ->
                                        navController.popBackStack()
                                        openGame(gameId)
                                    }
                                )
                            }
                            composable<HomeRoute> {
                                HomeRouteScreen(
                                    onOpenGameDetail = openGame,
                                    onResumePuliMekaMatch = { matchId ->
                                        navController.navigate(PuliMekaPlayRoute(matchId = matchId))
                                    },
                                    onResumeTraditionalMatch = { gameId, matchId ->
                                        navController.navigate(
                                            TraditionalGamePlayRoute(
                                                gameId = gameId.stableKey,
                                                matchId = matchId
                                            )
                                        )
                                    },
                                    onNavigateToGames = {
                                        navigateToTab(TopLevelDestination.GAMES)
                                    },
                                    onNavigateToChallenges = {
                                        navigateToTab(TopLevelDestination.CHALLENGES)
                                    },
                                    onNavigateToLeaderboard = {
                                        navigateToTab(TopLevelDestination.LEADERBOARD)
                                    },
                                    onNavigateToProfile = {
                                        navigateToTab(TopLevelDestination.PROFILE)
                                    },
                                    onNavigateToAchievements = {
                                        navController.navigate(AchievementsRoute)
                                    },
                                    onNavigateToStatistics = {
                                        navController.navigate(StatisticsRoute)
                                    },
                                    onNavigateToMatchHistory = {
                                        navController.navigate(MatchHistoryRoute)
                                    },
                                    onNavigateToTournaments = {
                                        navController.navigate(TournamentsRoute)
                                    },
                                    onNavigateToQuickMatch = {
                                        navController.navigate(QuickMatchRoute)
                                    },
                                    onNavigateToSeries = {
                                        navController.navigate(SeriesHubRoute)
                                    },
                                    onNavigateToPremium = {
                                        navController.navigate(PremiumRoute)
                                    },
                                    onOpenMatchDetail = openMatchDetail
                                )
                            }
                            composable<GamesRoute> {
                                GamesRouteScreen(
                                    onOpenGameDetail = openGame
                                )
                            }
                            composable<ChallengesRoute> {
                                ChallengesRouteScreen(
                                    onOpenGameDetail = openGame,
                                    onOpenTournaments = { navController.navigate(TournamentsRoute) }
                                )
                            }
                            composable<LeaderboardRoute> {
                                LeaderboardRouteScreen(
                                    onExploreGames = {
                                        navigateToTab(TopLevelDestination.GAMES)
                                    },
                                    onOpenStatistics = {
                                        navController.navigate(StatisticsRoute)
                                    },
                                    onOpenProfile = {
                                        navigateToTab(TopLevelDestination.PROFILE)
                                    },
                                    onOpenMatchDetail = openMatchDetail
                                )
                            }
                            composable<ProfileRoute> {
                                ProfileRouteScreen(
                                    onOpenAchievements = { navController.navigate(AchievementsRoute) },
                                    onOpenStatistics = { navController.navigate(StatisticsRoute) },
                                    onOpenMatchHistory = { navController.navigate(MatchHistoryRoute) },
                                    onOpenLeaderboard = { navigateToTab(TopLevelDestination.LEADERBOARD) },
                                    onReplayOnboarding = { navController.navigate(OnboardingRoute) },
                                    onOpenDataBackup = { navController.navigate(DataBackupRoute) },
                                    onOpenPremium = { navController.navigate(PremiumRoute) }
                                )
                            }
                            composable<DataBackupRoute> {
                                DataBackupRouteScreen(
                                    onBackClick = { navController.popBackStack() }
                                )
                            }
                            composable<PremiumRoute> {
                                PremiumRouteScreen(
                                    onBackClick = { navController.popBackStack() }
                                )
                            }
                            composable<AchievementsRoute> {
                                AchievementsRouteScreen(
                                    onBackClick = { navController.popBackStack() }
                                )
                            }
                            composable<StatisticsRoute> {
                                PerGameStatisticsRouteScreen(
                                    onBackClick = { navController.popBackStack() },
                                    onOpenMatchHistory = { navController.navigate(MatchHistoryRoute) }
                                )
                            }
                            composable<MatchHistoryRoute> {
                                MatchHistoryRouteScreen(
                                    onBackClick = { navController.popBackStack() },
                                    onOpenMatchDetail = openMatchDetail,
                                    onExploreGames = { navigateToTab(TopLevelDestination.GAMES) }
                                )
                            }
                            composable<MatchDetailRoute> {
                                MatchDetailRouteScreen(
                                    onBackClick = { navController.popBackStack() },
                                    onWatchReplay = { gameId, matchId, sourceType ->
                                        if (sourceType == MatchSourceType.PULI_MEKA || gameId == GameId.PULI_MEKA) {
                                            navController.navigate(PuliMekaReplayRoute(matchId = matchId))
                                        } else {
                                            navController.navigate(
                                                TraditionalGameReplayRoute(
                                                    gameId = gameId.stableKey,
                                                    matchId = matchId
                                                )
                                            )
                                        }
                                    }
                                )
                            }
                            composable<GameDetailRoute> {
                                GameDetailRouteScreen(
                                    onBackClick = { navController.popBackStack() }
                                )
                            }
                            composable<PuliMekaIntroRoute> {
                                PuliMekaIntroRouteScreen(
                                    onBackClick = { navController.popBackStack() },
                                    onPlayNewMatch = { rulesetId ->
                                        navController.navigate(PuliMekaSetupRoute(rulesetId = rulesetId))
                                    },
                                    onResumeMatch = { matchId ->
                                        navController.navigate(PuliMekaPlayRoute(matchId = matchId))
                                    },
                                    onOpenReplay = { matchId ->
                                        navController.navigate(PuliMekaReplayRoute(matchId = matchId))
                                    },
                                    onOpenTutorial = {
                                        navController.navigate(TutorialRoute(GameId.PULI_MEKA.stableKey))
                                    }
                                )
                            }
                            composable<PuliMekaSetupRoute> {
                                PuliMekaSetupRouteScreen(
                                    onBackClick = { navController.popBackStack() },
                                    onMatchStarted = { matchId ->
                                        navController.navigate(PuliMekaPlayRoute(matchId = matchId)) {
                                            popUpTo<PuliMekaSetupRoute> { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable<PuliMekaPlayRoute> {
                                PuliMekaPlayRouteScreen(
                                    onExitToOverview = { navController.popBackStack() },
                                    onCompletedExit = {
                                        val isTournament = navController.previousBackStackEntry?.destination
                                            ?.hasRoute(TournamentDetailRoute::class) == true
                                        shellViewModel.onCompletedMatchResultsExit(
                                            activity = hostActivity,
                                            isTournamentMatch = isTournament,
                                            onComplete = { navController.popBackStack() }
                                        )
                                    },
                                    onOpenReplay = { matchId ->
                                        navController.navigate(PuliMekaReplayRoute(matchId = matchId)) {
                                            popUpTo<PuliMekaPlayRoute> { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable<PuliMekaReplayRoute> {
                                PuliMekaReplayRouteScreen(
                                    onBackClick = { navController.popBackStack() }
                                )
                            }
                            composable<TraditionalGameIntroRoute> {
                                TraditionalIntroRouteScreen(
                                    onBackClick = { navController.popBackStack() },
                                    onPlayNewMatch = { gameIdKey, rulesetId ->
                                        navController.navigate(
                                            TraditionalGameSetupRoute(
                                                gameId = gameIdKey,
                                                rulesetId = rulesetId
                                            )
                                        )
                                    },
                                    onResumeMatch = { gameIdKey, matchId ->
                                        navController.navigate(
                                            TraditionalGamePlayRoute(
                                                gameId = gameIdKey,
                                                matchId = matchId
                                            )
                                        )
                                    },
                                    onOpenReplay = { gameIdKey, matchId ->
                                        navController.navigate(
                                            TraditionalGameReplayRoute(
                                                gameId = gameIdKey,
                                                matchId = matchId
                                            )
                                        )
                                    },
                                    onOpenTutorial = { gameIdKey ->
                                        navController.navigate(TutorialRoute(gameIdKey))
                                    }
                                )
                            }
                            composable<TraditionalGameSetupRoute> {
                                TraditionalSetupRouteScreen(
                                    onBackClick = { navController.popBackStack() },
                                    onMatchStarted = { gameIdKey, matchId ->
                                        navController.navigate(
                                            TraditionalGamePlayRoute(
                                                gameId = gameIdKey,
                                                matchId = matchId
                                            )
                                        ) {
                                            popUpTo<TraditionalGameSetupRoute> { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable<TraditionalGamePlayRoute> {
                                TraditionalPlayRouteScreen(
                                    onExitToOverview = { navController.popBackStack() },
                                    onCompletedExit = {
                                        val isTournament = navController.previousBackStackEntry?.destination
                                            ?.hasRoute(TournamentDetailRoute::class) == true
                                        shellViewModel.onCompletedMatchResultsExit(
                                            activity = hostActivity,
                                            isTournamentMatch = isTournament,
                                            onComplete = { navController.popBackStack() }
                                        )
                                    },
                                    onOpenReplay = { gameIdKey, matchId ->
                                        navController.navigate(
                                            TraditionalGameReplayRoute(
                                                gameId = gameIdKey,
                                                matchId = matchId
                                            )
                                        ) {
                                            popUpTo<TraditionalGamePlayRoute> { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable<TraditionalGameReplayRoute> {
                                TraditionalReplayRouteScreen(
                                    onBackClick = { navController.popBackStack() }
                                )
                            }
                            composable<TournamentsRoute> {
                                TournamentsRouteScreen(
                                    onBackClick = { navController.popBackStack() },
                                    onCreateTournament = { navController.navigate(CreateTournamentRoute) },
                                    onOpenTournament = { tournamentId ->
                                        navController.navigate(TournamentDetailRoute(tournamentId))
                                    }
                                )
                            }
                            composable<CreateTournamentRoute> {
                                CreateTournamentRouteScreen(
                                    onBackClick = { navController.popBackStack() },
                                    onTournamentCreated = { tournamentId ->
                                        navController.navigate(TournamentDetailRoute(tournamentId)) {
                                            popUpTo<CreateTournamentRoute> { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable<TournamentDetailRoute> {
                                TournamentDetailRouteScreen(
                                    onBackClick = { navController.popBackStack() },
                                    onMatchLaunched = { launched ->
                                        if (launched.gameIdKey == GameId.PULI_MEKA.stableKey) {
                                            navController.navigate(PuliMekaPlayRoute(matchId = launched.gameMatchId))
                                        } else {
                                            navController.navigate(
                                                TraditionalGamePlayRoute(
                                                    gameId = launched.gameIdKey,
                                                    matchId = launched.gameMatchId
                                                )
                                            )
                                        }
                                    }
                                )
                            }
                            composable<SeriesHubRoute> {
                                SeriesHubRouteScreen(
                                    onBackClick = { navController.popBackStack() },
                                    onCreateSeries = { navController.navigate(CreateSeriesRoute) },
                                    onOpenSeries = { seriesId ->
                                        navController.navigate(SeriesDetailRoute(seriesId))
                                    }
                                )
                            }
                            composable<CreateSeriesRoute> {
                                CreateSeriesRouteScreen(
                                    onBackClick = { navController.popBackStack() },
                                    onSeriesCreated = { seriesId ->
                                        navController.navigate(SeriesDetailRoute(seriesId)) {
                                            popUpTo<CreateSeriesRoute> { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable<SeriesDetailRoute> {
                                SeriesDetailRouteScreen(
                                    onBackClick = { navController.popBackStack() },
                                    onMatchLaunched = { launched ->
                                        if (launched.gameIdKey == GameId.PULI_MEKA.stableKey) {
                                            navController.navigate(PuliMekaPlayRoute(matchId = launched.gameMatchId))
                                        } else {
                                            navController.navigate(
                                                TraditionalGamePlayRoute(
                                                    gameId = launched.gameIdKey,
                                                    matchId = launched.gameMatchId
                                                )
                                            )
                                        }
                                    }
                                )
                            }
                            composable<QuickMatchRoute> {
                                QuickMatchRouteScreen(
                                    onBackClick = { navController.popBackStack() },
                                    onMatchLaunched = { launched ->
                                        if (launched.gameIdKey == GameId.PULI_MEKA.stableKey) {
                                            navController.navigate(PuliMekaPlayRoute(matchId = launched.gameMatchId)) {
                                                popUpTo<QuickMatchRoute> { inclusive = true }
                                            }
                                        } else {
                                            navController.navigate(
                                                TraditionalGamePlayRoute(
                                                    gameId = launched.gameIdKey,
                                                    matchId = launched.gameMatchId
                                                )
                                            ) {
                                                popUpTo<QuickMatchRoute> { inclusive = true }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            AchievementUnlockBanner(
                banner = activeUnlockBanner,
                onDismiss = shellViewModel::dismissCurrentBanner,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
            )
        }
    }
    }
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
