package com.example.feature.statistics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.SectionHeader
import com.example.core.model.GameId
import com.example.domain.statistics.DateRangeFilter
import com.example.domain.statistics.GamePerformanceBreakdown
import com.example.domain.statistics.OpponentTypeFilter
import java.util.Locale

@Composable
fun PerGameStatisticsRouteScreen(
    onBackClick: () -> Unit,
    onOpenMatchHistory: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StatisticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PerGameStatisticsScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onOpenMatchHistory = onOpenMatchHistory,
        onSelectGame = viewModel::selectGame,
        onSelectDateRange = viewModel::selectDateRange,
        onSelectOpponentType = viewModel::selectOpponentType,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerGameStatisticsScreen(
    uiState: StatisticsUiState,
    onBackClick: () -> Unit,
    onOpenMatchHistory: () -> Unit,
    onSelectGame: (GameId?) -> Unit,
    onSelectDateRange: (DateRangeFilter) -> Unit,
    onSelectOpponentType: (OpponentTypeFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = DesiAataThemeTokens.colors
    val gameDisplayMap = uiState.games.associate { it.id to it.displayName }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Performance Analytics",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = uiState.activePlayer?.nickname ?: "Local Profile",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("statistics_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Navigate back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenMatchHistory,
                        modifier = Modifier.testTag("statistics_open_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "Open match history"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("statistics_screen_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DateRangeFilter.entries) { range ->
                            FilterChip(
                                selected = uiState.dateRangeFilter == range,
                                onClick = { onSelectDateRange(range) },
                                label = { Text(range.displayName) },
                                modifier = Modifier.testTag("stats_range_${range.name.lowercase()}")
                            )
                        }
                        items(OpponentTypeFilter.entries) { mode ->
                            FilterChip(
                                selected = uiState.opponentTypeFilter == mode,
                                onClick = { onSelectOpponentType(mode) },
                                label = { Text(mode.displayName) },
                                modifier = Modifier.testTag("stats_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = uiState.selectedGameId == null,
                                onClick = { onSelectGame(null) },
                                label = { Text("All Games") },
                                modifier = Modifier.testTag("stats_game_all")
                            )
                        }
                        items(uiState.games) { game ->
                            FilterChip(
                                selected = uiState.selectedGameId == game.id,
                                onClick = {
                                    onSelectGame(if (uiState.selectedGameId == game.id) null else game.id)
                                },
                                label = { Text(game.displayName) },
                                modifier = Modifier.testTag("stats_game_${game.id.stableKey.lowercase()}")
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatKpiTile(
                        label = "Matches",
                        value = uiState.dashboard.totalMatches.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiTile(
                        label = "Wins",
                        value = uiState.dashboard.wins.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiTile(
                        label = "Best Streak",
                        value = uiState.dashboard.bestWinStreak.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiTile(
                        label = "Moves",
                        value = uiState.dashboard.totalMoves.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                DashboardChartCard(title = "Outcome Breakdown") {
                    OutcomeBreakdownDonutChart(
                        wins = uiState.dashboard.wins,
                        losses = uiState.dashboard.losses,
                        draws = uiState.dashboard.draws,
                        winPercentage = uiState.dashboard.winPercentage
                    )
                }
            }

            item {
                DashboardChartCard(title = "Recent Win-Rate Trend") {
                    MatchTrendLineChart(points = uiState.dashboard.trendPoints)
                }
            }

            item {
                DashboardChartCard(title = "AI Difficulty Performance") {
                    AiDifficultyWinRateChart(points = uiState.dashboard.difficultyBreakdown)
                }
            }

            item {
                DashboardChartCard(title = "Win Rate by Game") {
                    PerGameWinRateBarChart(
                        breakdowns = uiState.dashboard.gameBreakdowns,
                        displayNames = gameDisplayMap
                    )
                }
            }

            item {
                SectionHeader(
                    title = "Per-Game Breakdown",
                    subtitle = "Human vs Human and Human vs AI records",
                    trailingAction = {
                        OutlinedButton(
                            onClick = onOpenMatchHistory,
                            modifier = Modifier.testTag("stats_view_history_cta")
                        ) {
                            Text("History")
                        }
                    }
                )
            }

            if (uiState.dashboard.gameBreakdowns.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "No completed matches for the selected filters",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Finish a local or vs-AI match (non-Practice) to record offline statistics and charts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.dashboard.gameBreakdowns,
                    key = { it.gameId.stableKey }
                ) { item ->
                    PerGameDetailCard(
                        title = gameDisplayMap[item.gameId] ?: item.gameId.name,
                        breakdown = item,
                        highlightColor = extended.goldAccent
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StatKpiTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DashboardChartCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            content()
        }
    }
}

@Composable
private fun PerGameDetailCard(
    title: String,
    breakdown: GamePerformanceBreakdown,
    highlightColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("per_game_card_${breakdown.gameId.stableKey.lowercase()}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = String.format(Locale.US, "%.0f%% Win", breakdown.winPercentage),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = highlightColor
                )
            }

            Text(
                text = "${breakdown.wins}W • ${breakdown.losses}L • ${breakdown.draws}D  |  Best Streak: ${breakdown.bestWinStreak}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Local 2P+: ${breakdown.hvhWins}/${breakdown.hvhMatches}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "vs AI: ${breakdown.hvaiWins}/${breakdown.hvaiMatches}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Avg ${(breakdown.averageDurationMs / 1000L).coerceAtLeast(1L)}s",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
