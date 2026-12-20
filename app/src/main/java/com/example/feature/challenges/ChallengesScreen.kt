package com.example.feature.challenges

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.core.designsystem.components.GameBoardVectorArt
import com.example.core.designsystem.components.LoadingStateView
import com.example.core.designsystem.components.SectionHeader
import com.example.core.designsystem.components.StatusPill
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.core.model.GameId
import com.example.domain.challenge.ChallengeInstance
import com.example.domain.challenge.ChallengePeriod
import com.example.domain.challenge.ChallengeStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChallengesRouteScreen(
    onOpenGameDetail: (GameId) -> Unit,
    onOpenTournaments: () -> Unit = {},
    viewModel: ChallengesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ChallengesScreen(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onOpenGameDetail = onOpenGameDetail,
        onOpenTournaments = onOpenTournaments
    )
}

@Composable
fun ChallengesScreen(
    uiState: ChallengesUiState,
    onEvent: (ChallengesUiEvent) -> Unit,
    onOpenGameDetail: (GameId) -> Unit,
    onOpenTournaments: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (uiState.isLoading) {
        LoadingStateView(message = "Loading offline challenges…", modifier = modifier)
        return
    }

    val spacing = DesiAataThemeTokens.spacing
    val extended = DesiAataThemeTokens.colors
    val filter = uiState.selectedPeriod

    val showDaily = filter == null || filter == ChallengePeriod.DAILY
    val showWeekly = filter == null || filter == ChallengePeriod.WEEKLY
    val showSpecial = filter == null || filter == ChallengePeriod.SPECIAL

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .indianJaaliPattern(tint = extended.subtlePatternTint)
            .testTag("challenges_screen"),
        contentPadding = PaddingValues(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(186.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_heritage_dice_art),
                        contentDescription = stringResource(R.string.cd_heritage_dice_art),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x66101827), Color(0xEB101827))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            text = "${uiState.totalChallengePoints} Challenge Pts • ${uiState.claimedRewards.size} Rewards",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            icon = Icons.Rounded.WorkspacePremium
                        )
                        Text(
                            text = "Daily & Puzzle Challenges",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFFF6F0E4)
                        )
                        Text(
                            text = "Live offline objectives for ${uiState.playerName.ifBlank { "active profile" }}. Verified from real completed matches — Practice mode excluded.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD6DCE6)
                        )
                    }
                }
            }
        }

        // Offline clock honesty disclaimer
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("challenges_clock_disclaimer"),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Offline Schedule: Daily and weekly rotations use your device clock and are not server-verified. All rewards are local cosmetics and achievements.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Active Tournament shortcut
        item {
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(onClick = onOpenTournaments)
                    .testTag("challenges_open_tournaments_card"),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = extended.goldAccent,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Offline Tournaments",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (uiState.activeTournamentCount > 0) {
                                "${uiState.activeTournamentCount} active bracket(s) on this device"
                            } else {
                                "Create Knockout, Double Elim, Round Robin, or League events"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Open Tournaments",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        val bannerText = uiState.statusMessage ?: uiState.errorMessage
        if (bannerText != null) {
            item {
                val isError = uiState.errorMessage != null
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("challenges_feedback_banner"),
                    shape = MaterialTheme.shapes.medium,
                    color = if (isError) MaterialTheme.colorScheme.errorContainer else extended.successContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = bannerText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) MaterialTheme.colorScheme.onErrorContainer else extended.onSuccessContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onEvent(ChallengesUiEvent.DismissMessage) }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss message",
                                tint = if (isError) MaterialTheme.colorScheme.onErrorContainer else extended.onSuccessContainer
                            )
                        }
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                item {
                    FilterChip(
                        selected = filter == null,
                        onClick = { onEvent(ChallengesUiEvent.SelectPeriodFilter(null)) },
                        label = { Text("All") },
                        modifier = Modifier.testTag("challenges_filter_all")
                    )
                }
                items(ChallengePeriod.entries) { period ->
                    val count = when (period) {
                        ChallengePeriod.DAILY -> uiState.dailyChallenges.size
                        ChallengePeriod.WEEKLY -> uiState.weeklyChallenges.size
                        ChallengePeriod.SPECIAL -> uiState.specialChallenges.size
                    }
                    FilterChip(
                        selected = filter == period,
                        onClick = { onEvent(ChallengesUiEvent.SelectPeriodFilter(period)) },
                        label = { Text("${period.displayName} ($count)") },
                        modifier = Modifier.testTag("challenges_filter_${period.name.lowercase()}")
                    )
                }
            }
        }

        if (showDaily) {
            item {
                SectionHeader(
                    title = "Daily Challenges",
                    subtitle = "Rotates every calendar day (device clock)"
                )
            }
            if (uiState.dailyChallenges.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No Daily Challenges Active",
                        description = "Pull to refresh or check back once the day rotates.",
                        icon = Icons.Rounded.CalendarToday,
                        actionLabel = "Refresh",
                        onActionClick = { onEvent(ChallengesUiEvent.Refresh) }
                    )
                }
            } else {
                items(uiState.dailyChallenges, key = { it.challengeId }) { challenge ->
                    ChallengeCard(
                        challenge = challenge,
                        onClaimClick = { onEvent(ChallengesUiEvent.ClaimReward(challenge.challengeId)) },
                        onPlayClick = { onOpenGameDetail(challenge.recommendedGameId()) }
                    )
                }
            }
        }

        if (showWeekly) {
            item {
                SectionHeader(
                    title = "Weekly Challenges",
                    subtitle = "Longer offline goals spanning the week"
                )
            }
            if (uiState.weeklyChallenges.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No Weekly Challenges Active",
                        description = "Refresh to generate this week's deterministic offline slate.",
                        icon = Icons.Rounded.CalendarToday,
                        actionLabel = "Refresh",
                        onActionClick = { onEvent(ChallengesUiEvent.Refresh) }
                    )
                }
            } else {
                items(uiState.weeklyChallenges, key = { it.challengeId }) { challenge ->
                    ChallengeCard(
                        challenge = challenge,
                        onClaimClick = { onEvent(ChallengesUiEvent.ClaimReward(challenge.challengeId)) },
                        onPlayClick = { onOpenGameDetail(challenge.recommendedGameId()) }
                    )
                }
            }
        }

        if (showSpecial) {
            item {
                SectionHeader(
                    title = "Special Challenges",
                    subtitle = "Multi-game & tournament milestones"
                )
            }
            if (uiState.specialChallenges.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No Special Challenges Yet",
                        description = "Refresh to load seasonal offline milestones.",
                        icon = Icons.Rounded.Star,
                        actionLabel = "Refresh",
                        onActionClick = { onEvent(ChallengesUiEvent.Refresh) }
                    )
                }
            } else {
                items(uiState.specialChallenges, key = { it.challengeId }) { challenge ->
                    ChallengeCard(
                        challenge = challenge,
                        onClaimClick = { onEvent(ChallengesUiEvent.ClaimReward(challenge.challengeId)) },
                        onPlayClick = { onOpenGameDetail(challenge.recommendedGameId()) }
                    )
                }
            }
        }

        if (uiState.claimedRewards.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Unlocked Local Rewards",
                    subtitle = "Cosmetic badges & crests claimed by ${uiState.playerName}"
                )
            }
            items(uiState.claimedRewards.take(10), key = { it.rewardId }) { reward ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = extended.goldAccent
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = reward.rewardLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = reward.rewardType.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = "+${reward.pointsAwarded} pts",
                            containerColor = extended.successContainer,
                            contentColor = extended.onSuccessContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChallengeCard(
    challenge: ChallengeInstance,
    onClaimClick: () -> Unit,
    onPlayClick: () -> Unit
) {
    val extended = DesiAataThemeTokens.colors
    val statusColors = when (challenge.status) {
        ChallengeStatus.COMPLETED -> extended.successContainer to extended.onSuccessContainer
        ChallengeStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        ChallengeStatus.EXPIRED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        ChallengeStatus.AVAILABLE -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusIcon = when (challenge.status) {
        ChallengeStatus.COMPLETED -> Icons.Rounded.CheckCircle
        ChallengeStatus.IN_PROGRESS -> Icons.Rounded.PlayArrow
        ChallengeStatus.EXPIRED -> Icons.Rounded.HourglassEmpty
        ChallengeStatus.AVAILABLE -> Icons.Rounded.CalendarToday
    }

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("challenge_card_${challenge.challengeId}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                GameBoardVectorArt(
                    gameId = challenge.recommendedGameId(),
                    contentDescription = "${challenge.title} board preview",
                    modifier = Modifier.size(60.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = challenge.status.displayName,
                            containerColor = statusColors.first,
                            contentColor = statusColors.second,
                            icon = statusIcon
                        )
                        Text(
                            text = "+${challenge.pointsValue} pts",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = extended.goldAccent
                        )
                    }
                    Text(
                        text = challenge.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = challenge.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Progress: ${challenge.currentProgress.coerceAtMost(challenge.targetCount)} / ${challenge.targetCount}",
                        style = DesiAataThemeTokens.typography.counterSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val expiryFormatter = SimpleDateFormat("MMM d", Locale.US)
                    Text(
                        text = if (challenge.status == ChallengeStatus.EXPIRED) {
                            "Expired"
                        } else {
                            "Ends ${expiryFormatter.format(Date(challenge.expiresAtEpochMs))}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { challenge.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(MaterialTheme.shapes.extraSmall),
                    color = if (challenge.status == ChallengeStatus.COMPLETED) {
                        extended.goldAccent
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Reward: ${challenge.rewardLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                when {
                    challenge.isClaimable -> {
                        Button(
                            onClick = onClaimClick,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("challenge_claim_${challenge.challengeId}")
                        ) {
                            Text("Claim")
                        }
                    }
                    challenge.rewardClaimed -> {
                        StatusPill(
                            text = "Claimed",
                            containerColor = extended.successContainer,
                            contentColor = extended.onSuccessContainer,
                            icon = Icons.Rounded.CheckCircle
                        )
                    }
                    challenge.status != ChallengeStatus.EXPIRED -> {
                        FilledTonalButton(
                            onClick = onPlayClick,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("challenge_play_${challenge.challengeId}")
                        ) {
                            Text("Play")
                        }
                    }
                }
            }
        }
    }
}
