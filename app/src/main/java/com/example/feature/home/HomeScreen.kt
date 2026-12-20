package com.example.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.EmptyStateCard
import com.example.core.designsystem.components.ErrorStateView
import com.example.core.designsystem.components.GameBoardVectorArt
import com.example.core.designsystem.components.GameStatusBadge
import com.example.core.designsystem.components.HeritageOrnamentDivider
import com.example.core.designsystem.components.LoadingStateView
import com.example.core.designsystem.components.OfflineReadyBadge
import com.example.core.designsystem.components.PlayerAvatarBadge
import com.example.core.designsystem.components.SectionHeader
import com.example.core.designsystem.components.AdBannerSlot
import com.example.core.designsystem.components.StatusPill
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.core.designsystem.withScriptFallback
import com.example.core.model.GameDefinition
import com.example.core.model.GameId
import com.example.core.model.MatchRecord
import com.example.core.model.MembershipTier
import com.example.core.model.PlayerAvatar
import com.example.core.model.PlayerStatistics
import com.example.domain.achievements.PlayerAchievement
import com.example.domain.ads.AdPlacement
import com.example.domain.game.TraditionalSavedMatch
import com.example.domain.game.games.pulimeka.PuliMekaSavedMatch
import com.example.domain.monetization.EntitlementSnapshot
import com.example.domain.statistics.MatchSourceType
import java.util.Locale

@Composable
fun HomeRouteScreen(
    onOpenGameDetail: (GameId) -> Unit,
    onResumePuliMekaMatch: (String) -> Unit,
    onResumeTraditionalMatch: (GameId, String) -> Unit,
    onNavigateToGames: () -> Unit,
    onNavigateToChallenges: () -> Unit,
    onNavigateToLeaderboard: () -> Unit,
    onNavigateToProfile: () -> Unit = {},
    onNavigateToAchievements: () -> Unit = {},
    onNavigateToStatistics: () -> Unit = {},
    onNavigateToMatchHistory: () -> Unit = {},
    onNavigateToTournaments: () -> Unit = {},
    onNavigateToQuickMatch: () -> Unit = {},
    onNavigateToSeries: () -> Unit = {},
    onNavigateToPremium: () -> Unit = {},
    onOpenMatchDetail: (String, MatchSourceType) -> Unit = { _, _ -> },
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onOpenGameDetail = onOpenGameDetail,
        onResumePuliMekaMatch = onResumePuliMekaMatch,
        onResumeTraditionalMatch = onResumeTraditionalMatch,
        onNavigateToGames = onNavigateToGames,
        onNavigateToChallenges = onNavigateToChallenges,
        onNavigateToLeaderboard = onNavigateToLeaderboard,
        onNavigateToProfile = onNavigateToProfile,
        onNavigateToAchievements = onNavigateToAchievements,
        onNavigateToStatistics = onNavigateToStatistics,
        onNavigateToMatchHistory = onNavigateToMatchHistory,
        onNavigateToTournaments = onNavigateToTournaments,
        onNavigateToQuickMatch = onNavigateToQuickMatch,
        onNavigateToSeries = onNavigateToSeries,
        onNavigateToPremium = onNavigateToPremium,
        onOpenMatchDetail = onOpenMatchDetail
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onEvent: (HomeUiEvent) -> Unit,
    onOpenGameDetail: (GameId) -> Unit,
    onResumePuliMekaMatch: (String) -> Unit,
    onResumeTraditionalMatch: (GameId, String) -> Unit,
    onNavigateToGames: () -> Unit,
    onNavigateToChallenges: () -> Unit,
    onNavigateToLeaderboard: () -> Unit,
    onNavigateToProfile: () -> Unit = {},
    onNavigateToAchievements: () -> Unit = {},
    onNavigateToStatistics: () -> Unit = {},
    onNavigateToMatchHistory: () -> Unit = {},
    onNavigateToTournaments: () -> Unit = {},
    onNavigateToQuickMatch: () -> Unit = {},
    onNavigateToSeries: () -> Unit = {},
    onNavigateToPremium: () -> Unit = {},
    onOpenMatchDetail: (String, MatchSourceType) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    if (uiState.isLoading) {
        LoadingStateView(modifier = modifier)
        return
    }
    if (uiState.errorMessage != null) {
        ErrorStateView(
            message = uiState.errorMessage,
            onRetry = { onEvent(HomeUiEvent.RetryLoad) },
            modifier = modifier
        )
        return
    }

    val spacing = DesiAataThemeTokens.spacing
    val extended = DesiAataThemeTokens.colors
    val gameLookup = uiState.popularGames.associateBy { it.id }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .indianJaaliPattern(tint = extended.subtlePatternTint)
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.lg)
    ) {
        item {
            HeroWelcomeBanner(
                nickname = uiState.playerProfile?.nickname ?: "Desi Strategist",
                avatar = uiState.playerProfile?.avatar ?: PlayerAvatar.TIGER_CREST,
                colorToken = uiState.playerProfile?.preferredColorToken,
                onAvatarClick = onNavigateToProfile
            )
        }

        // Quick navigation strip for Progression, Analytics & Competitive Modes
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeQuickTile(
                        label = "Stats",
                        icon = Icons.Rounded.Analytics,
                        onClick = onNavigateToStatistics,
                        testTag = "home_open_statistics",
                        modifier = Modifier.weight(1f)
                    )
                    HomeQuickTile(
                        label = "Milestones",
                        icon = Icons.Rounded.EmojiEvents,
                        onClick = onNavigateToAchievements,
                        testTag = "home_open_achievements",
                        modifier = Modifier.weight(1f)
                    )
                    HomeQuickTile(
                        label = "History",
                        icon = Icons.Rounded.History,
                        onClick = onNavigateToMatchHistory,
                        testTag = "home_open_history",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeQuickTile(
                        label = "Tournaments",
                        icon = Icons.Rounded.MilitaryTech,
                        onClick = onNavigateToTournaments,
                        testTag = "home_open_tournaments",
                        modifier = Modifier.weight(1f)
                    )
                    HomeQuickTile(
                        label = "Quick Match",
                        icon = Icons.Rounded.Bolt,
                        onClick = onNavigateToQuickMatch,
                        testTag = "home_open_quick_match",
                        modifier = Modifier.weight(1f)
                    )
                    HomeQuickTile(
                        label = "Series",
                        icon = Icons.Rounded.Repeat,
                        onClick = onNavigateToSeries,
                        testTag = "home_open_series",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        val hasActiveMatch = uiState.activePuliMekaMatch != null || uiState.activeTraditionalMatch != null
        item {
            if (hasActiveMatch) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    SectionHeader(
                        title = "Continue Playing",
                        subtitle = "Resume your latest active offline match"
                    )
                    ContinuePlayingSection(
                        activePuliMekaMatch = uiState.activePuliMekaMatch,
                        activeTraditionalMatch = uiState.activeTraditionalMatch,
                        recentMatches = uiState.recentMatches,
                        onResumePuliMeka = onResumePuliMekaMatch,
                        onResumeTraditional = onResumeTraditionalMatch,
                        onOpenPuliMeka = { onOpenGameDetail(GameId.PULI_MEKA) }
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    Button(
                        onClick = { onOpenGameDetail(GameId.PULI_MEKA) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("home_quick_play_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Quick Play", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedCard(
                        onClick = onNavigateToGames,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("home_browse_games_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Browse 8 Games",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        uiState.featuredGame?.let { featured ->
            item {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    SectionHeader(
                        title = "Featured: Puli Meka",
                        subtitle = "Local 2-player & 4-level Offline AI"
                    )
                    FeaturedPuliMekaCard(
                        game = featured,
                        onClick = { onOpenGameDetail(featured.id) }
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                SectionHeader(
                    title = "Traditional Boards",
                    subtitle = "All 8 heritage games playable offline with AI",
                    trailingAction = {
                        TextButton(onClick = onNavigateToGames) {
                            Text(text = "See All 8")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(uiState.popularGames, key = { it.id.stableKey }) { game ->
                        PopularGameCard(
                            game = game,
                            onClick = { onOpenGameDetail(game.id) }
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                SectionHeader(
                    title = "Achievements Progress",
                    subtitle = "Milestones for ${uiState.playerProfile?.nickname ?: "Active Player"}",
                    trailingAction = {
                        TextButton(onClick = onNavigateToAchievements) {
                            Text("View All")
                        }
                    }
                )
                AchievementsSummaryCard(
                    unlockedCount = uiState.unlockedAchievementCount,
                    totalCount = uiState.totalAchievementCount,
                    nextAchievement = uiState.nextAchievement,
                    onClick = onNavigateToAchievements
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                SectionHeader(
                    title = "Player Statistics",
                    subtitle = "Charts, AI win rates & streaks",
                    trailingAction = {
                        TextButton(onClick = onNavigateToLeaderboard) {
                            Text(text = "Rankings")
                        }
                    }
                )
                PlayerStatsSummaryCard(
                    stats = uiState.statistics,
                    favoriteGameName = uiState.statistics.mostPlayedGameId?.let {
                        gameLookup[it]?.displayName ?: it.name
                    },
                    onOpenStatistics = onNavigateToStatistics
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                SectionHeader(
                    title = "Recently Played",
                    subtitle = "Offline match history",
                    trailingAction = {
                        if (uiState.recentMatches.isNotEmpty()) {
                            TextButton(onClick = onNavigateToMatchHistory) {
                                Text("All History")
                            }
                        }
                    }
                )
                RecentlyPlayedSection(
                    recentMatches = uiState.recentMatches,
                    gameLookup = gameLookup,
                    onExploreCatalog = onNavigateToGames,
                    onOpenMatchDetail = onOpenMatchDetail
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                SectionHeader(
                    title = "Daily Challenge Preview",
                    subtitle = "Tactical scenarios across traditional boards"
                )
                DailyChallengePreviewCard(
                    title = uiState.dailyChallengeTitle,
                    subtitle = uiState.dailyChallengeSubtitle,
                    onExploreChallenges = onNavigateToChallenges
                )
            }
        }

        item {
            HeritageOrnamentDivider()
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                SectionHeader(
                    title = "DesiAata Premium",
                    subtitle = if (uiState.entitlement.isPremiumActive) {
                        "Active: ${uiState.entitlement.activePlan.displayName}"
                    } else {
                        "Optional ad-free & heritage themes via Google Play"
                    }
                )
                MembershipPreviewCard(
                    entitlement = uiState.entitlement,
                    onOpenPremium = onNavigateToPremium
                )
            }
        }

        if (uiState.showBannerAd) {
            item {
                AdBannerSlot(
                    isEligible = uiState.showBannerAd,
                    placement = AdPlacement.HOME_BANNER,
                    adUnitId = uiState.bannerAdUnitId,
                    isTestAd = uiState.isTestAd
                )
            }
        }
    }
}

@Composable
private fun HomeQuickTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HeroWelcomeBanner(
    nickname: String,
    avatar: PlayerAvatar,
    colorToken: String?,
    onAvatarClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_hero_banner"),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_banner),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xEC101827),
                                Color(0xCC101827),
                                Color(0x66101827)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OfflineReadyBadge()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onAvatarClick,
                            modifier = Modifier.testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Profile and Settings",
                                tint = Color(0xFFF6F0E4)
                            )
                        }
                        PlayerAvatarBadge(
                            avatar = avatar,
                            accentColorToken = colorToken,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(MaterialTheme.shapes.extraLarge)
                                .clickable(onClick = onAvatarClick)
                                .testTag("home_profile_avatar_button"),
                            isSelected = true
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val welcomeText = "Welcome back, $nickname"
                    Text(
                        text = welcomeText,
                        style = MaterialTheme.typography.labelLarge.withScriptFallback(welcomeText),
                        color = Color(0xFFE7C271),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayMedium,
                        color = Color(0xFFF6F0E4)
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD6DCE6)
                    )
                }
            }
        }
    }
}

@Composable
private fun AchievementsSummaryCard(
    unlockedCount: Int,
    totalCount: Int,
    nextAchievement: PlayerAchievement?,
    onClick: () -> Unit
) {
    val extended = DesiAataThemeTokens.colors
    val fraction = if (totalCount > 0) unlockedCount.toFloat() / totalCount.toFloat() else 0f

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("home_achievements_card"),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = extended.goldAccent
                    )
                    Text(
                        text = "$unlockedCount / $totalCount Milestones Unlocked",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open achievements",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(MaterialTheme.shapes.extraSmall),
                color = extended.goldAccent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            if (nextAchievement != null) {
                Text(
                    text = if (nextAchievement.isUnlocked) {
                        "Latest crest: ${nextAchievement.definition.title}"
                    } else {
                        "Next up: ${nextAchievement.definition.title} (${nextAchievement.currentProgress}/${nextAchievement.definition.targetProgress})"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FeaturedPuliMekaCard(
    game: GameDefinition,
    onClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("featured_puli_meka_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_puli_meka_art),
                    contentDescription = stringResource(R.string.cd_puli_meka_art),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xD9101827))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GameStatusBadge(status = game.availabilityStatus)
                }
                Text(
                    text = game.traditionalOrigin,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFF6F0E4),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = game.displayName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = game.playerCountLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = game.shortDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(text = "Play Puli Meka")
                }
            }
        }
    }
}

@Composable
private fun ContinuePlayingSection(
    activePuliMekaMatch: PuliMekaSavedMatch?,
    activeTraditionalMatch: TraditionalSavedMatch?,
    recentMatches: List<MatchRecord>,
    onResumePuliMeka: (String) -> Unit,
    onResumeTraditional: (GameId, String) -> Unit,
    onOpenPuliMeka: () -> Unit
) {
    val showTraditionalOverPuliMeka = activeTraditionalMatch != null &&
        (activePuliMekaMatch == null || activeTraditionalMatch.updatedAtEpochMs >= activePuliMekaMatch.state.updatedAtEpochMs)

    if (showTraditionalOverPuliMeka && activeTraditionalMatch != null) {
        val gameTitle = activeTraditionalMatch.gameId.stableKey.replace("_", " ")
            .lowercase()
            .split(" ")
            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable { onResumeTraditional(activeTraditionalMatch.gameId, activeTraditionalMatch.matchId) }
                .testTag("home_continue_traditional_card"),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$gameTitle • In Progress",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val matchupText = activeTraditionalMatch.matchConfig.players.joinToString(" vs ") { it.displayName }
                        Text(
                            text = matchupText,
                            style = MaterialTheme.typography.bodySmall.withScriptFallback(matchupText),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Move ${activeTraditionalMatch.moveCount} • Turn: ${activeTraditionalMatch.currentPlayerName} • ${activeTraditionalMatch.currentPhase}",
                            style = DesiAataThemeTokens.typography.counterSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(
                        text = activeTraditionalMatch.matchStatus.name,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Button(
                    onClick = { onResumeTraditional(activeTraditionalMatch.gameId, activeTraditionalMatch.matchId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("home_resume_match_button")
                ) {
                    Text(text = "Resume Match")
                }
            }
        }
    } else if (activePuliMekaMatch != null) {
        val state = activePuliMekaMatch.state
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable { onResumePuliMeka(state.matchId) }
                .testTag("home_continue_puli_meka_card"),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val headerText = if (activePuliMekaMatch.assignment.isAiMatch) {
                            "Puli Meka • vs AI (${activePuliMekaMatch.assignment.aiDifficulty?.displayName ?: "AI"})"
                        } else {
                            "Puli Meka • In Progress"
                        }
                        Text(
                            text = headerText,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val matchupText = "${activePuliMekaMatch.assignment.tigerPlayerName} vs ${activePuliMekaMatch.assignment.goatPlayerName}"
                        Text(
                            text = matchupText,
                            style = MaterialTheme.typography.bodySmall.withScriptFallback(matchupText),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Move ${state.moveCount} • Turn: ${state.currentPlayer.displayName} • Captured: ${state.capturedGoatCount}",
                            style = DesiAataThemeTokens.typography.counterSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(
                        text = state.matchStatus.name,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Button(
                    onClick = { onResumePuliMeka(state.matchId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("home_resume_match_button")
                ) {
                    Text(text = "Resume Match")
                }
            }
        }
    } else if (recentMatches.isEmpty()) {
        EmptyStateCard(
            title = "No Active Match Yet",
            description = "Start any offline board game in DesiAata. Unfinished matches can be resumed right here.",
            icon = Icons.Rounded.PlayCircleOutline,
            actionLabel = "Play Puli Meka",
            onActionClick = onOpenPuliMeka
        )
    } else {
        val latest = recentMatches.first()
        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = latest.gameId.stableKey.replace("_", " "),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Last result: ${latest.outcome.name} • ${latest.moveCount} moves",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = latest.gameEngineVersion,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PopularGameCard(
    game: GameDefinition,
    onClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .width(196.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GameBoardVectorArt(
                gameId = game.id,
                contentDescription = "${game.displayName} board pattern",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            )
            Text(
                text = game.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${game.playerCountLabel} • ${game.category.displayName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            GameStatusBadge(status = game.availabilityStatus)
        }
    }
}

@Composable
private fun DailyChallengePreviewCard(
    title: String,
    subtitle: String,
    onExploreChallenges: () -> Unit
) {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onExploreChallenges),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Open challenges",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun PlayerStatsSummaryCard(
    stats: PlayerStatistics,
    favoriteGameName: String?,
    onOpenStatistics: () -> Unit
) {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onOpenStatistics),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatMetricCell(label = "Matches", value = stats.totalMatches.toString())
                StatMetricCell(label = "Wins", value = stats.wins.toString())
                StatMetricCell(
                    label = "Win Rate",
                    value = String.format(Locale.US, "%.0f%%", stats.winPercentage)
                )
                StatMetricCell(label = "Best Streak", value = stats.bestWinStreak.toString())
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Favorite: ${favoriteGameName ?: "Play a match to discover"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Open Charts",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun StatMetricCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = DesiAataThemeTokens.typography.counterLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RecentlyPlayedSection(
    recentMatches: List<MatchRecord>,
    gameLookup: Map<GameId, GameDefinition>,
    onExploreCatalog: () -> Unit,
    onOpenMatchDetail: (String, MatchSourceType) -> Unit
) {
    if (recentMatches.isEmpty()) {
        EmptyStateCard(
            title = "No Match History Recorded",
            description = "Matches played offline will be stored in your local Room database with move counts and win streaks.",
            icon = Icons.Rounded.History,
            actionLabel = "Browse 8 Games",
            onActionClick = onExploreCatalog
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            recentMatches.forEach { match ->
                val src = if (match.gameId == GameId.PULI_MEKA) {
                    MatchSourceType.PULI_MEKA
                } else {
                    MatchSourceType.TRADITIONAL
                }
                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onOpenMatchDetail(match.matchId, src) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = gameLookup[match.gameId]?.displayName ?: match.gameId.stableKey.replace("_", " "),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${match.moveCount} moves • v${match.gameEngineVersion}",
                                style = DesiAataThemeTokens.typography.counterSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = match.outcome.name,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MembershipPreviewCard(
    entitlement: EntitlementSnapshot,
    onOpenPremium: () -> Unit
) {
    val extended = DesiAataThemeTokens.colors
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onOpenPremium)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                shape = MaterialTheme.shapes.medium
            )
            .testTag("home_premium_card"),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = extended.goldAccent
                    )
                    Text(
                        text = if (entitlement.isPremiumActive) {
                            entitlement.activePlan.displayName
                        } else {
                            "DesiAata Heritage+"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                StatusPill(
                    text = entitlement.effectiveState.displayLabel,
                    containerColor = if (entitlement.isPremiumActive) {
                        extended.successContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (entitlement.isPremiumActive) {
                        extended.onSuccessContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
            }
            Text(
                text = if (entitlement.isPremiumActive) {
                    "Thank you for supporting DesiAata! All heritage board themes, unlimited local profiles, and ad-free play are active."
                } else {
                    "All 8 offline boards, pass-and-play, AI, tutorials, stats, and backups remain free forever. Upgrade on Google Play for ad-free play, all 4 board themes, and unlimited local profiles."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onOpenPremium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("home_open_premium_button")
            ) {
                Text(
                    text = if (entitlement.isPremiumActive) "Manage Subscription" else "View Plans & Benefits"
                )
            }
        }
    }
}
