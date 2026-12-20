package com.example.feature.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.example.core.designsystem.components.StatusPill
import com.example.core.model.GameId
import com.example.core.model.MatchOutcome
import com.example.domain.statistics.DateRangeFilter
import com.example.domain.statistics.EnrichedMatchHistoryItem
import com.example.domain.statistics.MatchSourceType
import com.example.domain.statistics.OpponentTypeFilter
import com.example.domain.statistics.OutcomeFilter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MatchHistoryRouteScreen(
    onBackClick: () -> Unit,
    onOpenMatchDetail: (String, MatchSourceType) -> Unit,
    onExploreGames: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MatchHistoryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MatchHistoryScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onOpenMatchDetail = onOpenMatchDetail,
        onExploreGames = onExploreGames,
        onSelectGame = viewModel::selectGame,
        onSelectDateRange = viewModel::selectDateRange,
        onSelectOpponentType = viewModel::selectOpponentType,
        onSelectOutcome = viewModel::selectOutcome,
        onClearFilters = viewModel::clearFilters,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchHistoryScreen(
    uiState: MatchHistoryUiState,
    onBackClick: () -> Unit,
    onOpenMatchDetail: (String, MatchSourceType) -> Unit,
    onExploreGames: () -> Unit,
    onSelectGame: (GameId?) -> Unit,
    onSelectDateRange: (DateRangeFilter) -> Unit,
    onSelectOpponentType: (OpponentTypeFilter) -> Unit,
    onSelectOutcome: (OutcomeFilter) -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gameLookup = uiState.games.associate { it.id to it.displayName }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Match History",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${uiState.items.size} of ${uiState.totalUnfilteredCount} matches • ${uiState.activePlayer?.nickname ?: "Player"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("history_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Navigate back"
                        )
                    }
                },
                actions = {
                    if (uiState.selectedGameId != null ||
                        uiState.dateRangeFilter != DateRangeFilter.ALL_TIME ||
                        uiState.opponentTypeFilter != OpponentTypeFilter.ALL ||
                        uiState.outcomeFilter != OutcomeFilter.ALL
                    ) {
                        TextButton(onClick = onClearFilters) {
                            Text("Reset")
                        }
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
                .testTag("match_history_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DateRangeFilter.entries) { range ->
                            FilterChip(
                                selected = uiState.dateRangeFilter == range,
                                onClick = { onSelectDateRange(range) },
                                label = { Text(range.displayName) },
                                modifier = Modifier.testTag("history_date_${range.name.lowercase()}")
                            )
                        }
                        items(OpponentTypeFilter.entries) { mode ->
                            FilterChip(
                                selected = uiState.opponentTypeFilter == mode,
                                onClick = { onSelectOpponentType(mode) },
                                label = { Text(mode.displayName) },
                                modifier = Modifier.testTag("history_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(OutcomeFilter.entries) { outcome ->
                            FilterChip(
                                selected = uiState.outcomeFilter == outcome,
                                onClick = { onSelectOutcome(outcome) },
                                label = { Text(outcome.displayName) },
                                modifier = Modifier.testTag("history_outcome_${outcome.name.lowercase()}")
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = uiState.selectedGameId == null,
                                onClick = { onSelectGame(null) },
                                label = { Text("All Games") },
                                modifier = Modifier.testTag("history_game_all")
                            )
                        }
                        items(uiState.games) { game ->
                            FilterChip(
                                selected = uiState.selectedGameId == game.id,
                                onClick = {
                                    onSelectGame(if (uiState.selectedGameId == game.id) null else game.id)
                                },
                                label = { Text(game.displayName) },
                                modifier = Modifier.testTag("history_game_${game.id.stableKey.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (uiState.items.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = if (uiState.totalUnfilteredCount == 0) "No Completed Matches Yet" else "No Matches Match Filters",
                        description = if (uiState.totalUnfilteredCount == 0) {
                            "Completed local 2-player and vs-AI matches appear here with full move logs and replay support."
                        } else {
                            "Try expanding the date range or resetting filters to view recorded matches."
                        },
                        icon = Icons.Rounded.History,
                        actionLabel = if (uiState.totalUnfilteredCount == 0) "Explore 8 Games" else "Reset Filters",
                        onActionClick = if (uiState.totalUnfilteredCount == 0) onExploreGames else onClearFilters
                    )
                }
            } else {
                items(
                    items = uiState.items,
                    key = { it.matchId }
                ) { item ->
                    MatchHistoryItemCard(
                        item = item,
                        gameName = gameLookup[item.gameId] ?: item.gameId.name,
                        onClick = { onOpenMatchDetail(item.matchId, item.sourceType) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MatchHistoryItemCard(
    item: EnrichedMatchHistoryItem,
    gameName: String,
    onClick: () -> Unit
) {
    val extended = DesiAataThemeTokens.colors
    val (pillBg, pillFg) = when (item.outcome) {
        MatchOutcome.WIN -> extended.successContainer to extended.onSuccessContainer
        MatchOutcome.LOSS -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        MatchOutcome.DRAW -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        MatchOutcome.ABANDONED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    val dateLabel = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(item.completedAtEpochMs))

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("history_item_${item.matchId}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = gameName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = item.opponentSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$dateLabel • ${item.moveCount} moves • ${(item.durationMs / 1000L).coerceAtLeast(1L)}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            StatusPill(
                text = item.outcome.name,
                containerColor = pillBg,
                contentColor = pillFg
            )
        }
    }
}
