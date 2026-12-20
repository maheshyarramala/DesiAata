package com.example.feature.competitive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.core.designsystem.components.GameBoardVectorArt
import com.example.core.designsystem.components.LoadingStateView
import com.example.core.designsystem.components.SectionHeader
import com.example.core.designsystem.components.StatusPill
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.core.model.GameId
import com.example.core.model.MatchMode
import com.example.domain.ai.AIDifficulty
import com.example.domain.competitive.LaunchedCompetitiveMatch
import com.example.domain.competitive.SeriesMatchRecord
import com.example.domain.competitive.SeriesRecord
import com.example.domain.competitive.SeriesStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesHubRouteScreen(
    onBackClick: () -> Unit,
    onCreateSeries: () -> Unit,
    onOpenSeries: (String) -> Unit,
    viewModel: SeriesHubViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spacing = DesiAataThemeTokens.spacing
    val extended = DesiAataThemeTokens.colors

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Competitive Series") },
                navigationIcon = {
                    IconButton(onClick = onBackClick, modifier = Modifier.testTag("series_hub_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateSeries,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("New Series") },
                modifier = Modifier.testTag("series_create_fab")
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            LoadingStateView(message = "Loading saved series…", modifier = Modifier.padding(innerPadding))
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .indianJaaliPattern(tint = extended.subtlePatternTint)
                .testTag("series_hub_screen"),
            contentPadding = PaddingValues(
                start = spacing.md,
                end = spacing.md,
                top = spacing.md,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                SectionHeader(
                    title = "Best-of-3, 5 & 7 Matches",
                    subtitle = "Persistent offline head-to-head series saved in Room"
                )
            }

            if (uiState.allSeries.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No Series Started Yet",
                        description = "Challenge a local friend or Offline AI to a Best-of-3, Best-of-5, or Best-of-7 match series.",
                        icon = Icons.Rounded.Repeat,
                        actionLabel = "Create Series",
                        onActionClick = onCreateSeries
                    )
                }
            } else {
                items(uiState.allSeries, key = { it.seriesId }) { series ->
                    val gameName = uiState.gameLookup[series.gameId.stableKey]?.displayName ?: series.gameId.stableKey
                    SeriesSummaryCard(
                        series = series,
                        gameName = gameName,
                        onOpen = { onOpenSeries(series.seriesId) },
                        onDelete = { viewModel.deleteSeries(series.seriesId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SeriesSummaryCard(
    series: SeriesRecord,
    gameName: String,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val extended = DesiAataThemeTokens.colors
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onOpen)
            .testTag("series_card_${series.seriesId}"),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GameBoardVectorArt(
                gameId = series.gameId,
                contentDescription = gameName,
                modifier = Modifier.size(54.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = series.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$gameName • Best of ${series.bestOf}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${series.playerAName} ${series.playerAWins} – ${series.playerBWins} ${series.playerBName}",
                    style = DesiAataThemeTokens.typography.counterSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                StatusPill(
                    text = if (series.status == SeriesStatus.COMPLETED) {
                        "Winner: ${series.winnerName ?: "Complete"}"
                    } else {
                        "First to ${series.winsNeeded}"
                    },
                    containerColor = if (series.status == SeriesStatus.COMPLETED) {
                        extended.successContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (series.status == SeriesStatus.COMPLETED) {
                        extended.onSuccessContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("series_delete_${series.seriesId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete series",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateSeriesRouteScreen(
    onBackClick: () -> Unit,
    onSeriesCreated: (String) -> Unit,
    viewModel: CreateSeriesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spacing = DesiAataThemeTokens.spacing
    val extended = DesiAataThemeTokens.colors

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Series") },
                navigationIcon = {
                    IconButton(onClick = onBackClick, modifier = Modifier.testTag("create_series_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            LoadingStateView(message = "Preparing series setup…", modifier = Modifier.padding(innerPadding))
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .indianJaaliPattern(tint = extended.subtlePatternTint)
                .testTag("create_series_screen"),
            contentPadding = PaddingValues(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                OutlinedTextField(
                    value = uiState.title,
                    onValueChange = viewModel::updateTitle,
                    label = { Text("Series Name (optional)") },
                    placeholder = { Text("e.g., Weekend Showdown") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_series_title_input")
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Series Format", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 7).forEach { bestOf ->
                            FilterChip(
                                selected = uiState.bestOf == bestOf,
                                onClick = { viewModel.selectBestOf(bestOf) },
                                label = { Text("Best of $bestOf") },
                                modifier = Modifier.testTag("create_series_bo$bestOf")
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Opponent Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = uiState.matchMode == MatchMode.HUMAN_VS_AI,
                            onClick = { viewModel.selectMode(MatchMode.HUMAN_VS_AI) },
                            label = {
                                Text(if (uiState.selectedGameId == GameId.SNAKES_AND_LADDERS) "vs Auto Bot" else "vs Offline AI")
                            },
                            modifier = Modifier.testTag("create_series_mode_ai")
                        )
                        FilterChip(
                            selected = uiState.matchMode == MatchMode.HUMAN_VS_HUMAN,
                            onClick = { viewModel.selectMode(MatchMode.HUMAN_VS_HUMAN) },
                            label = { Text("Local 2-Player") },
                            modifier = Modifier.testTag("create_series_mode_hvh")
                        )
                    }
                }
            }

            if (uiState.matchMode == MatchMode.HUMAN_VS_AI && uiState.selectedGameId != GameId.SNAKES_AND_LADDERS) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("AI Difficulty", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AIDifficulty.entries.forEach { diff ->
                                FilterChip(
                                    selected = uiState.aiDifficulty == diff,
                                    onClick = { viewModel.selectDifficulty(diff) },
                                    label = { Text(diff.displayName) },
                                    modifier = Modifier.testTag("create_series_diff_${diff.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.matchMode == MatchMode.HUMAN_VS_HUMAN) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Player 2", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        val otherProfiles = uiState.profiles.filter { it.playerId != uiState.playerA?.playerId }
                        if (otherProfiles.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                otherProfiles.forEach { prof ->
                                    FilterChip(
                                        selected = uiState.playerB?.playerId == prof.playerId,
                                        onClick = { viewModel.selectPlayerB(prof) },
                                        label = { Text(prof.nickname) }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = uiState.playerBNameInput,
                            onValueChange = viewModel::updatePlayerBName,
                            label = { Text("Or Guest Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Game", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        uiState.games.forEach { game ->
                            FilterChip(
                                selected = uiState.selectedGameId == game.id,
                                onClick = { viewModel.selectGame(game.id) },
                                label = { Text(game.displayName) },
                                modifier = Modifier.testTag("create_series_game_${game.id.stableKey}")
                            )
                        }
                    }
                }
            }

            uiState.errorMessage?.let { err ->
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = { viewModel.create(onSeriesCreated) },
                    enabled = !uiState.isCreating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("create_series_submit_button")
                ) {
                    Text(if (uiState.isCreating) "Creating…" else "Start Best-of-${uiState.bestOf} Series")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesDetailRouteScreen(
    onBackClick: () -> Unit,
    onMatchLaunched: (LaunchedCompetitiveMatch) -> Unit,
    viewModel: SeriesDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spacing = DesiAataThemeTokens.spacing
    val extended = DesiAataThemeTokens.colors

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.series?.title ?: "Series Details") },
                navigationIcon = {
                    IconButton(onClick = onBackClick, modifier = Modifier.testTag("series_detail_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            LoadingStateView(message = "Loading series…", modifier = Modifier.padding(innerPadding))
            return@Scaffold
        }
        val series = uiState.series
        if (series == null) {
            EmptyStateCard(
                title = "Series Not Found",
                description = "This series may have been deleted from this device.",
                icon = Icons.Rounded.Repeat,
                actionLabel = "Go Back",
                onActionClick = onBackClick,
                modifier = Modifier.padding(innerPadding).padding(spacing.md)
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .indianJaaliPattern(tint = extended.subtlePatternTint)
                .testTag("series_detail_screen"),
            contentPadding = PaddingValues(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        StatusPill(
                            text = "${uiState.gameName} • Best of ${series.bestOf}",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ScoreColumn(name = series.playerAName, score = series.playerAWins)
                            Text("–", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            ScoreColumn(name = series.playerBName, score = series.playerBWins)
                        }
                        if (series.draws > 0) {
                            Text(
                                text = "Draws: ${series.draws}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (series.status == SeriesStatus.COMPLETED) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = extended.successContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = extended.onSuccessContainer)
                                    Text(
                                        text = "Series Winner: ${series.winnerName ?: "Complete"}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = extended.onSuccessContainer
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "First to ${series.winsNeeded} wins claims the series",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { viewModel.launchNextGame(onMatchLaunched) },
                                enabled = !uiState.isLaunching,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("series_play_next_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (uiState.isLaunching) "Launching…" else "Play Game ${uiState.matches.size + 1}"
                                )
                            }
                        }
                    }
                }
            }

            uiState.errorMessage?.let { err ->
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Series Results",
                    subtitle = "Automatically recorded when each match finishes"
                )
            }

            if (uiState.matches.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No Games Completed Yet",
                        description = "Launch Game 1 above to start recording official results for this series.",
                        icon = Icons.Rounded.PlayArrow
                    )
                }
            } else {
                items(uiState.matches, key = { it.seriesMatchId }) { match ->
                    SeriesMatchRow(series = series, match = match)
                }
            }
        }
    }
}

@Composable
private fun ScoreColumn(name: String, score: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(120.dp)) {
        Text(
            text = score.toString(),
            style = DesiAataThemeTokens.typography.counterLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SeriesMatchRow(series: SeriesRecord, match: SeriesMatchRecord) {
    val outcomeLabel = when {
        match.isDraw -> "Draw"
        match.winnerSlot == "A" -> "${series.playerAName} won"
        match.winnerSlot == "B" -> "${series.playerBName} won"
        else -> "Completed"
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Game ${match.gameNumber}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "${match.moveCount} moves",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(
                text = outcomeLabel,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
