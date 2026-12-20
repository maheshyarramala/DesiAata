package com.example.feature.tournaments

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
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
import com.example.domain.tournament.TournamentMetadata
import com.example.domain.tournament.TournamentStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TournamentsRouteScreen(
    onBackClick: () -> Unit,
    onCreateTournament: () -> Unit,
    onOpenTournament: (String) -> Unit,
    viewModel: TournamentsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TournamentsScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onCreateTournament = onCreateTournament,
        onOpenTournament = onOpenTournament,
        onDeleteTournament = viewModel::deleteTournament
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentsScreen(
    uiState: TournamentsUiState,
    onBackClick: () -> Unit,
    onCreateTournament: () -> Unit,
    onOpenTournament: (String) -> Unit,
    onDeleteTournament: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = DesiAataThemeTokens.spacing
    val extended = DesiAataThemeTokens.colors

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Offline Tournaments") },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("tournaments_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateTournament,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("New Cup") },
                modifier = Modifier.testTag("create_tournament_fab")
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            LoadingStateView(
                message = "Loading local tournaments…",
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .indianJaaliPattern(tint = extended.subtlePatternTint)
                .testTag("tournaments_screen"),
            contentPadding = PaddingValues(
                start = spacing.md,
                end = spacing.md,
                top = spacing.md,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            text = "Device-Local • Real Game Engines",
                            containerColor = extended.successContainer,
                            contentColor = extended.onSuccessContainer,
                            icon = Icons.Rounded.OfflineBolt
                        )
                        Text(
                            text = "Run Household Cups & Leagues Offline",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Single Elimination, Double Elimination, Round Robin, and League formats. Every bracket match runs inside the actual game engine.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (uiState.activeTournaments.isEmpty() && uiState.completedTournaments.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No Local Tournaments Yet",
                        description = "Create a cup for local profiles, guests, or verified offline AI opponents.",
                        icon = Icons.Rounded.EmojiEvents,
                        actionLabel = "Create Tournament",
                        onActionClick = onCreateTournament
                    )
                }
            }

            if (uiState.activeTournaments.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Active Tournaments",
                        subtitle = "Tap to view bracket, standings & launch next match"
                    )
                }
                items(uiState.activeTournaments, key = { it.tournamentId }) { tournament ->
                    TournamentSummaryCard(
                        tournament = tournament,
                        gameName = uiState.gameLookup[tournament.gameId.stableKey]?.displayName
                            ?: tournament.gameId.stableKey,
                        onOpen = { onOpenTournament(tournament.tournamentId) },
                        onDelete = { onDeleteTournament(tournament.tournamentId) }
                    )
                }
            }

            if (uiState.completedTournaments.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Completed Cups & History",
                        subtitle = "Local champions preserved on this device"
                    )
                }
                items(uiState.completedTournaments, key = { it.tournamentId }) { tournament ->
                    TournamentSummaryCard(
                        tournament = tournament,
                        gameName = uiState.gameLookup[tournament.gameId.stableKey]?.displayName
                            ?: tournament.gameId.stableKey,
                        onOpen = { onOpenTournament(tournament.tournamentId) },
                        onDelete = { onDeleteTournament(tournament.tournamentId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TournamentSummaryCard(
    tournament: TournamentMetadata,
    gameName: String,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val extended = DesiAataThemeTokens.colors
    val dateLabel = SimpleDateFormat("dd MMM yyyy", Locale.US)
        .format(Date(tournament.scheduledStartEpochMs))
    val isDone = tournament.status == TournamentStatus.COMPLETED

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onOpen)
            .testTag("tournament_card_${tournament.tournamentId}"),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GameBoardVectorArt(
                gameId = tournament.gameId,
                contentDescription = "$gameName tournament",
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = tournament.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$gameName • ${tournament.format.shortLabel} • ${tournament.participantCount} players",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = if (isDone) "Completed" else "Round ${tournament.currentRound}",
                        containerColor = if (isDone) extended.successContainer else MaterialTheme.colorScheme.primaryContainer,
                        contentColor = if (isDone) extended.onSuccessContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                        icon = if (isDone) Icons.Rounded.EmojiEvents else null
                    )
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete ${tournament.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
