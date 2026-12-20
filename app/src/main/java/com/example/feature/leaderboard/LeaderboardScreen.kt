package com.example.feature.leaderboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.EmptyStateCard
import com.example.core.designsystem.components.ErrorStateView
import com.example.core.designsystem.components.LoadingStateView
import com.example.core.designsystem.components.PlayerAvatarBadge
import com.example.core.designsystem.components.SectionHeader
import com.example.core.designsystem.components.StatusPill
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.core.designsystem.withScriptFallback
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.core.model.MatchRecord
import com.example.domain.statistics.DateRangeFilter
import com.example.domain.statistics.LeaderboardCategory
import com.example.domain.statistics.LeaderboardSortBy
import com.example.domain.statistics.LocalLeaderboardEntry
import com.example.domain.statistics.MatchSourceType
import com.example.domain.statistics.OpponentTypeFilter
import java.util.Locale

@Composable
fun LeaderboardRouteScreen(
    onExploreGames: () -> Unit,
    onOpenStatistics: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenMatchDetail: (String, MatchSourceType) -> Unit = { _, _ -> },
    viewModel: LeaderboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LeaderboardScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onExploreGames = onExploreGames,
        onOpenStatistics = onOpenStatistics,
        onOpenProfile = onOpenProfile,
        onOpenMatchDetail = onOpenMatchDetail
    )
}

@Composable
fun LeaderboardScreen(
    uiState: LeaderboardUiState,
    onEvent: (LeaderboardUiEvent) -> Unit,
    onExploreGames: () -> Unit,
    onOpenStatistics: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenMatchDetail: (String, MatchSourceType) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    if (uiState.isLoading) {
        LoadingStateView(message = "Loading device leaderboard…", modifier = modifier)
        return
    }
    if (uiState.errorMessage != null) {
        ErrorStateView(
            message = uiState.errorMessage,
            onRetry = { onEvent(LeaderboardUiEvent.Refresh) },
            modifier = modifier
        )
        return
    }

    val spacing = DesiAataThemeTokens.spacing
    val extended = DesiAataThemeTokens.colors
    val stats = uiState.statistics

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .indianJaaliPattern(tint = extended.subtlePatternTint)
            .testTag("leaderboard_screen"),
        contentPadding = PaddingValues(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        item {
            SectionHeader(
                title = "Device Leaderboard",
                subtitle = "Verified offline rankings across saved local profiles",
                trailingAction = {
                    TextButton(
                        onClick = onOpenStatistics,
                        modifier = Modifier.testTag("leaderboard_open_analytics_button")
                    ) {
                        Text("Charts")
                    }
                }
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = MaterialTheme.shapes.medium
                    )
                    .padding(14.dp)
                    .testTag("leaderboard_local_banner"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    text = "Device-Local Leaderboard • 100% Offline",
                    containerColor = extended.successContainer,
                    contentColor = extended.onSuccessContainer,
                    icon = Icons.Rounded.OfflineBolt
                )
                Text(
                    text = "Local Household & Pass-and-Play Standings",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Rankings reflect real completed matches (excluding Practice, Replay, and Abandoned games) for profiles saved on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Category separation tabs
        item {
            val selectedTabIndex = LeaderboardCategory.entries.indexOf(uiState.category).coerceAtLeast(0)
            PrimaryTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.medium)
                    .testTag("leaderboard_category_tabs")
            ) {
                LeaderboardCategory.entries.forEach { category ->
                    Tab(
                        selected = uiState.category == category,
                        onClick = { onEvent(LeaderboardUiEvent.SelectCategory(category)) },
                        text = {
                            Text(
                                text = category.displayName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("leaderboard_cat_${category.name.lowercase()}")
                    )
                }
            }
        }

        // Category-specific filters
        if (uiState.category == LeaderboardCategory.MATCH_STANDINGS) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(
                            listOf(
                                LeaderboardSortBy.WINS,
                                LeaderboardSortBy.WIN_RATE,
                                LeaderboardSortBy.MATCHES,
                                LeaderboardSortBy.BEST_STREAK,
                                LeaderboardSortBy.AI_WINS
                            )
                        ) { sortOption ->
                            FilterChip(
                                selected = uiState.sortBy == sortOption,
                                onClick = { onEvent(LeaderboardUiEvent.SelectSort(sortOption)) },
                                label = { Text(sortOption.displayName) },
                                modifier = Modifier.testTag("leaderboard_sort_${sortOption.name.lowercase()}")
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = uiState.gameFilter == null,
                                onClick = { onEvent(LeaderboardUiEvent.SelectGameFilter(null)) },
                                label = { Text("All Games") },
                                modifier = Modifier.testTag("leaderboard_game_all")
                            )
                        }
                        items(uiState.allGames, key = { it.id.stableKey }) { game ->
                            FilterChip(
                                selected = uiState.gameFilter == game.id,
                                onClick = { onEvent(LeaderboardUiEvent.SelectGameFilter(game.id)) },
                                label = { Text(game.displayName) },
                                modifier = Modifier.testTag("leaderboard_game_${game.id.stableKey}")
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(OpponentTypeFilter.entries) { opp ->
                            FilterChip(
                                selected = uiState.opponentFilter == opp,
                                onClick = { onEvent(LeaderboardUiEvent.SelectOpponentFilter(opp)) },
                                label = { Text(opp.displayName) },
                                modifier = Modifier.testTag("leaderboard_opp_${opp.name.lowercase()}")
                            )
                        }
                        items(DateRangeFilter.entries) { range ->
                            FilterChip(
                                selected = uiState.dateRange == range,
                                onClick = { onEvent(LeaderboardUiEvent.SelectDateRange(range)) },
                                label = { Text(range.displayName) },
                                modifier = Modifier.testTag("leaderboard_range_${range.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Explicit ranking rule card
        item {
            val ruleText = when (uiState.category) {
                LeaderboardCategory.TOURNAMENTS ->
                    "Ranking Rule: Tournament Championships → Total Match Wins → Matches Played → Name. Shared metrics share the same rank."
                LeaderboardCategory.CHALLENGES ->
                    "Ranking Rule: Total Challenge Points claimed → Total Match Wins → Matches Played → Name."
                LeaderboardCategory.MATCH_STANDINGS -> when (uiState.sortBy) {
                    LeaderboardSortBy.WIN_RATE ->
                        "Ranking Rule: Profiles with ≥ ${uiState.minMatchesForWinRate} valid matches rank above fewer-match profiles, then Win %, Total Wins, and Matches Played."
                    else ->
                        "Ranking Rule: Sorted by ${uiState.sortBy.displayName}, ties broken by Win % / Total Wins / Matches Played. Exact ties share the same rank."
                }
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("leaderboard_ranking_rule_card"),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = ruleText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (uiState.leaderboardEntries.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Local Profiles Yet",
                    description = "Create profiles in the Profile tab to compare local win rates and streaks.",
                    icon = Icons.Rounded.EmojiEvents,
                    actionLabel = "Explore Games",
                    onActionClick = onExploreGames
                )
            }
        } else {
            items(
                items = uiState.leaderboardEntries,
                key = { it.playerId }
            ) { entry ->
                LeaderboardProfileRow(
                    entry = entry,
                    category = uiState.category,
                    sortBy = uiState.sortBy,
                    minMatchesForWinRate = uiState.minMatchesForWinRate,
                    favoriteGameName = entry.favoriteGameId?.let { id ->
                        uiState.gameLookup[id.stableKey]?.displayName ?: id.name
                    }
                )
            }

            if (uiState.leaderboardEntries.size == 1) {
                item {
                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = onOpenProfile)
                            .testTag("leaderboard_single_profile_prompt"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GroupAdd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Add another household player",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Create a second local profile in the Profile tab to compare wins, tournaments, and challenge points side by side.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(onClick = onOpenStatistics),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${uiState.playerProfile?.nickname ?: "Active Player"} Highlights",
                            style = MaterialTheme.typography.titleMedium
                        )
                        StatusPill(
                            text = "Analytics",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            icon = Icons.Rounded.Analytics
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        RecordMetric(label = "Matches", value = stats.totalMatches.toString())
                        RecordMetric(label = "Wins", value = stats.wins.toString())
                        RecordMetric(
                            label = "Win %",
                            value = String.format(Locale.US, "%.0f%%", stats.winPercentage)
                        )
                        RecordMetric(label = "Best Streak", value = stats.bestWinStreak.toString())
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Active Profile Match Log",
                subtitle = "Tap a match to inspect details & replay"
            )
        }

        if (uiState.recentMatches.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Matches Recorded Yet",
                    description = "Complete any offline match (non-Practice) to populate rankings, streaks, and replays.",
                    icon = Icons.Rounded.EmojiEvents,
                    actionLabel = "Explore Games Catalog",
                    onActionClick = onExploreGames
                )
            }
        } else {
            items(uiState.recentMatches.take(10), key = { it.matchId }) { record ->
                MatchRecordRow(
                    record = record,
                    gameName = uiState.gameLookup[record.gameId.stableKey]?.displayName
                        ?: record.gameId.stableKey,
                    onClick = {
                        val src = if (record.gameId == GameId.PULI_MEKA) {
                            MatchSourceType.PULI_MEKA
                        } else {
                            MatchSourceType.TRADITIONAL
                        }
                        onOpenMatchDetail(record.matchId, src)
                    }
                )
            }
        }
    }
}

@Composable
private fun LeaderboardProfileRow(
    entry: LocalLeaderboardEntry,
    category: LeaderboardCategory,
    sortBy: LeaderboardSortBy,
    minMatchesForWinRate: Int,
    favoriteGameName: String?
) {
    val extended = DesiAataThemeTokens.colors
    val rankColor = when (entry.rank) {
        1 -> extended.goldAccent
        2 -> MaterialTheme.colorScheme.secondary
        3 -> extended.terracottaAccent
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("leaderboard_entry_${entry.playerId}"),
        shape = MaterialTheme.shapes.medium,
        color = if (entry.isActive) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (entry.isActive) 1.5.dp else 1.dp,
            color = if (entry.isActive) extended.goldAccent else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(rankColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#${entry.rank}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = rankColor
                )
            }

            PlayerAvatarBadge(
                avatar = entry.avatar,
                accentColorToken = entry.preferredColorToken,
                isSelected = entry.isActive,
                modifier = Modifier.size(44.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.nickname,
                        style = MaterialTheme.typography.titleSmall.withScriptFallback(entry.nickname),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (entry.isActive) {
                        StatusPill(
                            text = "Active",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    } else if (entry.isGuest) {
                        StatusPill(
                            text = "Guest",
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                val subtitle = when (category) {
                    LeaderboardCategory.TOURNAMENTS ->
                        "${entry.wins} match wins • ${entry.totalMatches} games"
                    LeaderboardCategory.CHALLENGES ->
                        "${entry.wins} match wins • ${entry.totalMatches} games"
                    LeaderboardCategory.MATCH_STANDINGS ->
                        "${entry.wins}W • ${entry.losses}L • ${entry.draws}D • AI ${entry.aiWins}W • Streak ${entry.bestWinStreak}"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (category == LeaderboardCategory.MATCH_STANDINGS && sortBy == LeaderboardSortBy.WIN_RATE && entry.totalMatches < minMatchesForWinRate) {
                    Text(
                        text = "Needs $minMatchesForWinRate+ matches for ranked win %",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (favoriteGameName != null && category == LeaderboardCategory.MATCH_STANDINGS) {
                    Text(
                        text = "Top game: $favoriteGameName",
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.goldAccent
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                val primaryMetric = when (category) {
                    LeaderboardCategory.TOURNAMENTS -> "${entry.tournamentWins}"
                    LeaderboardCategory.CHALLENGES -> "${entry.challengePoints}"
                    LeaderboardCategory.MATCH_STANDINGS -> when (sortBy) {
                        LeaderboardSortBy.WINS -> "${entry.wins}W"
                        LeaderboardSortBy.MATCHES -> "${entry.totalMatches}"
                        LeaderboardSortBy.BEST_STREAK -> "${entry.bestWinStreak}"
                        LeaderboardSortBy.AI_WINS -> "${entry.aiWins}W"
                        else -> String.format(Locale.US, "%.0f%%", entry.winPercentage)
                    }
                }
                val primaryUnit = when (category) {
                    LeaderboardCategory.TOURNAMENTS -> if (entry.tournamentWins == 1) "title" else "titles"
                    LeaderboardCategory.CHALLENGES -> "pts"
                    LeaderboardCategory.MATCH_STANDINGS -> when (sortBy) {
                        LeaderboardSortBy.AI_WINS -> "vs AI"
                        LeaderboardSortBy.BEST_STREAK -> "streak"
                        else -> "${entry.totalMatches} games"
                    }
                }
                Text(
                    text = primaryMetric,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = primaryUnit,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RecordMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = DesiAataThemeTokens.typography.counterMedium,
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
private fun MatchRecordRow(
    record: MatchRecord,
    gameName: String,
    onClick: () -> Unit
) {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = gameName,
                    style = MaterialTheme.typography.titleSmall
                )
                val modeDetail = if (record.matchMode == MatchMode.HUMAN_VS_AI) {
                    val diff = record.aiDifficulty?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "AI"
                    "vs AI ($diff)"
                } else {
                    "${record.playerCount} players"
                }
                Text(
                    text = "${record.moveCount} moves • $modeDetail • v${record.gameEngineVersion}",
                    style = DesiAataThemeTokens.typography.counterSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(
                text = record.outcome.name,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
