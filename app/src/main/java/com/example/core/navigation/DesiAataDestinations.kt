package com.example.core.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable
sealed interface DesiAataRoute

@Serializable
data object OnboardingRoute : DesiAataRoute

@Serializable
data class TutorialRoute(val gameId: String) : DesiAataRoute

@Serializable
data object HomeRoute : DesiAataRoute

@Serializable
data object GamesRoute : DesiAataRoute

@Serializable
data object ChallengesRoute : DesiAataRoute

@Serializable
data object LeaderboardRoute : DesiAataRoute

@Serializable
data object ProfileRoute : DesiAataRoute

@Serializable
data class GameDetailRoute(val gameId: String) : DesiAataRoute

@Serializable
data object AchievementsRoute : DesiAataRoute

@Serializable
data object StatisticsRoute : DesiAataRoute

@Serializable
data object MatchHistoryRoute : DesiAataRoute

@Serializable
data class MatchDetailRoute(
    val matchId: String,
    val sourceType: String
) : DesiAataRoute

@Serializable
data object PuliMekaIntroRoute : DesiAataRoute

@Serializable
data class PuliMekaSetupRoute(val rulesetId: String? = null) : DesiAataRoute

@Serializable
data class PuliMekaPlayRoute(
    val matchId: String? = null,
    val rulesetId: String? = null
) : DesiAataRoute

@Serializable
data class PuliMekaReplayRoute(val matchId: String) : DesiAataRoute

@Serializable
data class TraditionalGameIntroRoute(val gameId: String) : DesiAataRoute

@Serializable
data class TraditionalGameSetupRoute(
    val gameId: String,
    val rulesetId: String? = null
) : DesiAataRoute

@Serializable
data class TraditionalGamePlayRoute(
    val gameId: String,
    val matchId: String
) : DesiAataRoute

@Serializable
data class TraditionalGameReplayRoute(
    val gameId: String,
    val matchId: String
) : DesiAataRoute

@Serializable
data object TournamentsRoute : DesiAataRoute

@Serializable
data object CreateTournamentRoute : DesiAataRoute

@Serializable
data class TournamentDetailRoute(val tournamentId: String) : DesiAataRoute

@Serializable
data object SeriesHubRoute : DesiAataRoute

@Serializable
data object CreateSeriesRoute : DesiAataRoute

@Serializable
data class SeriesDetailRoute(val seriesId: String) : DesiAataRoute

@Serializable
data object QuickMatchRoute : DesiAataRoute

@Serializable
data object DataBackupRoute : DesiAataRoute

@Serializable
data object PremiumRoute : DesiAataRoute

enum class TopLevelDestination(
    val route: DesiAataRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(
        route = HomeRoute,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    GAMES(
        route = GamesRoute,
        label = "Games",
        selectedIcon = Icons.Filled.Extension,
        unselectedIcon = Icons.Outlined.Extension,
        testTag = "nav_games"
    ),
    CHALLENGES(
        route = ChallengesRoute,
        label = "Challenges",
        selectedIcon = Icons.Filled.EmojiEvents,
        unselectedIcon = Icons.Outlined.EmojiEvents,
        testTag = "nav_challenges"
    ),
    LEADERBOARD(
        route = LeaderboardRoute,
        label = "Leaderboard",
        selectedIcon = Icons.Filled.Leaderboard,
        unselectedIcon = Icons.Outlined.Leaderboard,
        testTag = "nav_leaderboard"
    ),
    PROFILE(
        route = ProfileRoute,
        label = "Profile",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_profile"
    )
}
