package com.example.feature.tournaments

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.example.core.designsystem.components.LoadingStateView
import com.example.core.designsystem.components.PlayerAvatarBadge
import com.example.core.designsystem.components.SectionHeader
import com.example.core.designsystem.components.StatusPill
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.domain.tournament.BracketType
import com.example.domain.tournament.LaunchedTournamentMatch
import com.example.domain.tournament.ParticipantType
import com.example.domain.tournament.TournamentEngine
import com.example.domain.tournament.TournamentMatch
import com.example.domain.tournament.TournamentMatchStatus
import com.example.domain.tournament.TournamentParticipant
import com.example.domain.tournament.TournamentRound
import com.example.domain.tournament.TournamentSnapshot
import com.example.domain.tournament.TournamentStatus
import java.util.Locale

@Composable
fun TournamentDetailRouteScreen(
    onBackClick: () -> Unit,
    onMatchLaunched: (LaunchedTournamentMatch) -> Unit,
    viewModel: TournamentDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TournamentDetailScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onPlayMatch = { matchId -> viewModel.launchMatch(matchId, onMatchLaunched) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentDetailScreen(
    uiState: TournamentDetailUiState,
    onBackClick: () -> Unit,
    onPlayMatch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = DesiAataThemeTokens.spacing
    val extended = DesiAataThemeTokens.colors
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Bracket", "Standings", "Results")

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = uiState.snapshot?.metadata?.name ?: "Tournament",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        val snap = uiState.snapshot
        if (uiState.isLoading) {
            LoadingStateView(modifier = Modifier.padding(innerPadding))
            return@Scaffold
        }
        if (snap == null) {
            EmptyStateCard(
                title = "Tournament Not Found",
                description = "This local tournament may have been removed.",
                icon = Icons.Rounded.EmojiEvents,
                actionLabel = "Go Back",
                onActionClick = onBackClick,
                modifier = Modifier.padding(innerPadding).padding(spacing.md)
            )
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .indianJaaliPattern(tint = extended.subtlePatternTint)
                .testTag("tournament_detail_screen")
        ) {
            // Summary header card
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.md, vertical = spacing.sm),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${uiState.gameDefinition?.displayName ?: snap.metadata.gameId.stableKey} • ${snap.metadata.format.displayName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${snap.completedRealMatchCount}/${snap.totalRealMatchCount} matches completed • ${snap.metadata.participantCount} entrants",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = snap.metadata.status.displayName,
                            containerColor = if (snap.metadata.status == TournamentStatus.COMPLETED) {
                                extended.successContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            contentColor = if (snap.metadata.status == TournamentStatus.COMPLETED) {
                                extended.onSuccessContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                    }

                    if (snap.metadata.status == TournamentStatus.COMPLETED && snap.champion != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .background(extended.goldAccent.copy(alpha = 0.14f))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.EmojiEvents,
                                contentDescription = "Champion",
                                tint = extended.goldAccent,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Champion: ${snap.champion!!.displayName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                snap.runnerUp?.let {
                                    Text(
                                        text = "Runner-up: ${it.displayName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        snap.nextReadyMatch?.let { nextMatch ->
                            val aName = nameOf(snap, nextMatch.participantAId)
                            val bName = nameOf(snap, nextMatch.participantBId)
                            Button(
                                onClick = { onPlayMatch(nextMatch.tournamentMatchId) },
                                enabled = !uiState.isLaunching,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("launch_next_tournament_match")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (nextMatch.status == TournamentMatchStatus.IN_PROGRESS) {
                                        "Resume: $aName vs $bName"
                                    } else {
                                        "Play Next: $aName vs $bName"
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    uiState.errorMessage?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            SecondaryTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            when (selectedTab) {
                0 -> BracketOrFixturesTab(snapshot = snap, onPlayMatch = onPlayMatch)
                1 -> StandingsTab(snapshot = snap)
                2 -> ResultsTab(snapshot = snap)
            }
        }
    }
}

@Composable
private fun BracketOrFixturesTab(
    snapshot: TournamentSnapshot,
    onPlayMatch: (String) -> Unit
) {
    val spacing = DesiAataThemeTokens.spacing
    val bracketGroups = snapshot.rounds.groupBy { it.bracketType }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.lg)
    ) {
        bracketGroups.forEach { (bracketType, rounds) ->
            item(key = "hdr_${bracketType.name}") {
                SectionHeader(
                    title = bracketType.displayName,
                    subtitle = "Scroll horizontally to inspect all rounds"
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rounds.sortedBy { it.roundNumber }.forEach { round ->
                        RoundColumn(
                            round = round,
                            matches = snapshot.matches.filter {
                                it.bracketType == bracketType && it.roundNumber == round.roundNumber
                            }.sortedBy { it.matchOrder },
                            snapshot = snapshot,
                            onPlayMatch = onPlayMatch
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundColumn(
    round: TournamentRound,
    matches: List<TournamentMatch>,
    snapshot: TournamentSnapshot,
    onPlayMatch: (String) -> Unit
) {
    Column(
        modifier = Modifier.width(236.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatusPill(
            text = if (round.isCompleted) "${round.name} ✓" else round.name,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
        matches.forEach { match ->
            BracketMatchCard(
                match = match,
                snapshot = snapshot,
                onPlay = { onPlayMatch(match.tournamentMatchId) }
            )
        }
    }
}

@Composable
private fun BracketMatchCard(
    match: TournamentMatch,
    snapshot: TournamentSnapshot,
    onPlay: () -> Unit
) {
    val extended = DesiAataThemeTokens.colors
    val playable = !match.isBye &&
        (match.status == TournamentMatchStatus.READY || match.status == TournamentMatchStatus.IN_PROGRESS) &&
        match.participantAId != null && match.participantBId != null

    val aName = nameOf(snapshot, match.participantAId)
    val bName = nameOf(snapshot, match.participantBId)
    val aWon = match.winnerParticipantId != null && match.winnerParticipantId == match.participantAId
    val bWon = match.winnerParticipantId != null && match.winnerParticipantId == match.participantBId

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .then(if (playable) Modifier.clickable(onClick = onPlay) else Modifier),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (playable) 1.5.dp else 1.dp,
            color = if (playable) extended.goldAccent else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = match.status.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (playable) extended.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (playable) {
                    Text(
                        text = if (match.status == TournamentMatchStatus.IN_PROGRESS) "Resume ›" else "Play ›",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = extended.goldAccent
                    )
                }
            }
            Text(
                text = aName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (aWon) FontWeight.Bold else FontWeight.Normal,
                color = if (aWon) extended.success else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            HorizontalDivider(thickness = 0.5.dp)
            Text(
                text = bName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (bWon) FontWeight.Bold else FontWeight.Normal,
                color = if (bWon) extended.success else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            match.summaryNote?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StandingsTab(snapshot: TournamentSnapshot) {
    val spacing = DesiAataThemeTokens.spacing
    val extended = DesiAataThemeTokens.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        item {
            Text(
                text = "Tie-breaker: Points (${snapshot.metadata.winPoints}/${snapshot.metadata.drawPoints}/${snapshot.metadata.lossPoints}) → Wins → Head-to-head → Win % → Seed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(snapshot.standings, key = { it.participantId }) { st ->
            val p: TournamentParticipant? = snapshot.participantById[st.participantId]
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "#${st.rank}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (st.rank == 1) extended.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (p != null) {
                        PlayerAvatarBadge(
                            avatar = p.avatar,
                            accentColorToken = p.colorToken,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = p?.displayName ?: st.participantId,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        val tag = if (p?.type == ParticipantType.VERIFIED_AI) "AI • " else ""
                        val elim = if (p?.isEliminated == true) " • Eliminated" else ""
                        Text(
                            text = "${tag}${st.wins}W ${st.draws}D ${st.losses}L (${st.matchesPlayed} played)$elim",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${st.points} pts",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = String.format(Locale.US, "%.0f%%", st.winPercentage),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultsTab(snapshot: TournamentSnapshot) {
    val spacing = DesiAataThemeTokens.spacing
    val completed = snapshot.matches.filter { !it.isBye && it.status == TournamentMatchStatus.COMPLETED }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatColumn("Matches", "${snapshot.completedRealMatchCount}/${snapshot.totalRealMatchCount}")
                    StatColumn("Duration", formatDuration(snapshot.totalDurationMs))
                    StatColumn("Format", snapshot.metadata.format.shortLabel)
                }
            }
        }
        if (completed.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Completed Fixtures Yet",
                    description = "Play any upcoming match from the Bracket tab. Results come strictly from real finished games.",
                    icon = Icons.Rounded.EmojiEvents
                )
            }
        } else {
            items(completed, key = { it.tournamentMatchId }) { m ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${nameOf(snapshot, m.participantAId)} vs ${nameOf(snapshot, m.participantBId)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = when {
                                m.isDraw -> "Draw • ${m.moveCount} moves"
                                m.winnerParticipantId != null -> "Winner: ${nameOf(snapshot, m.winnerParticipantId)} • ${m.moveCount} moves"
                                else -> "Completed"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun nameOf(snapshot: TournamentSnapshot, participantId: String?): String = when {
    participantId == null -> "TBD"
    participantId == TournamentEngine.BYE_SENTINEL -> "BYE"
    else -> snapshot.participantById[participantId]?.displayName ?: "TBD"
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return if (min > 0) "${min}m ${sec}s" else "${sec}s"
}
