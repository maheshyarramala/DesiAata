package com.example.feature.tournaments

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.PlayerAvatarBadge
import com.example.core.designsystem.components.SectionHeader
import com.example.core.designsystem.components.StatusPill
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.domain.ai.AIDifficulty
import com.example.domain.tournament.ParticipantType
import com.example.domain.tournament.TournamentFormat

@Composable
fun CreateTournamentRouteScreen(
    onBackClick: () -> Unit,
    onTournamentCreated: (String) -> Unit,
    viewModel: CreateTournamentViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CreateTournamentScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onNameChanged = viewModel::updateName,
        onGameSelected = viewModel::selectGame,
        onRulesetSelected = viewModel::selectRuleset,
        onFormatSelected = viewModel::selectFormat,
        onDifficultySelected = viewModel::selectAiDifficulty,
        onLeagueLegsSelected = viewModel::selectLeagueLegs,
        onGrandFinalResetToggled = viewModel::toggleGrandFinalReset,
        onDurationChanged = viewModel::updateDurationLabel,
        onAddGuest = viewModel::addGuest,
        onAddAi = viewModel::addAiOpponent,
        onAddLocalProfile = viewModel::addLocalProfile,
        onRemoveParticipant = viewModel::removeParticipant,
        onCreateClick = { viewModel.create(onTournamentCreated) }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateTournamentScreen(
    uiState: CreateTournamentUiState,
    onBackClick: () -> Unit,
    onNameChanged: (String) -> Unit,
    onGameSelected: (com.example.core.model.GameId) -> Unit,
    onRulesetSelected: (String) -> Unit,
    onFormatSelected: (TournamentFormat) -> Unit,
    onDifficultySelected: (AIDifficulty) -> Unit,
    onLeagueLegsSelected: (Int) -> Unit,
    onGrandFinalResetToggled: (Boolean) -> Unit,
    onDurationChanged: (String) -> Unit,
    onAddGuest: () -> Unit,
    onAddAi: () -> Unit,
    onAddLocalProfile: (com.example.core.model.PlayerProfile) -> Unit,
    onRemoveParticipant: (String) -> Unit,
    onCreateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = DesiAataThemeTokens.spacing
    val extended = DesiAataThemeTokens.colors

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Create Tournament") },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .indianJaaliPattern(tint = extended.subtlePatternTint)
                .testTag("create_tournament_screen"),
            contentPadding = PaddingValues(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item {
                OutlinedTextField(
                    value = uiState.name,
                    onValueChange = onNameChanged,
                    label = { Text("Tournament Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tournament_name_input")
                )
            }

            item {
                SectionHeader(title = "Game", subtitle = "Choose any playable DesiAata board")
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uiState.availableGames, key = { it.id.stableKey }) { game ->
                        FilterChip(
                            selected = uiState.selectedGameId == game.id,
                            onClick = { onGameSelected(game.id) },
                            label = { Text(game.displayName) },
                            modifier = Modifier.testTag("tournament_game_${game.id.stableKey}")
                        )
                    }
                }
            }

            if (uiState.availableRulesets.size > 1) {
                item {
                    SectionHeader(title = "Ruleset", subtitle = "Variant used for all fixtures")
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        uiState.availableRulesets.forEach { ruleset ->
                            FilterChip(
                                selected = uiState.selectedRulesetId == ruleset.rulesetId,
                                onClick = { onRulesetSelected(ruleset.rulesetId) },
                                label = { Text(ruleset.displayName) }
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Format",
                    subtitle = uiState.selectedFormat.description
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TournamentFormat.entries.forEach { format ->
                        FilterChip(
                            selected = uiState.selectedFormat == format,
                            onClick = { onFormatSelected(format) },
                            label = { Text(format.shortLabel) },
                            modifier = Modifier.testTag("tournament_format_${format.name}")
                        )
                    }
                }
            }

            if (uiState.selectedFormat == TournamentFormat.LEAGUE) {
                item {
                    SectionHeader(title = "League Legs", subtitle = "Times each pair meets")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3).forEach { legs ->
                            FilterChip(
                                selected = uiState.leagueLegs == legs,
                                onClick = { onLeagueLegsSelected(legs) },
                                label = { Text("$legs ${if (legs == 1) "Leg" else "Legs"}") }
                            )
                        }
                    }
                }
            }

            if (uiState.selectedFormat == TournamentFormat.DOUBLE_ELIMINATION) {
                item {
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Grand Final Reset", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Play a deciding rematch if the Losers bracket winner beats the undefeated leader.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Switch(
                                checked = uiState.grandFinalResetEnabled,
                                onCheckedChange = onGrandFinalResetToggled
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Participants (${uiState.participants.size}/${uiState.selectedFormat.maxParticipants})",
                    subtitle = "Add local profiles, guests, or verified strategic AI"
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onAddGuest,
                        modifier = Modifier.testTag("tournament_add_guest")
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Guest")
                    }
                    if (uiState.supportsVerifiedAi) {
                        OutlinedButton(
                            onClick = onAddAi,
                            modifier = Modifier.testTag("tournament_add_ai")
                        ) {
                            Icon(Icons.Rounded.SmartToy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add AI")
                        }
                    }
                    uiState.availableProfiles
                        .filter { profile -> uiState.participants.none { it.playerId == profile.playerId } }
                        .forEach { profile ->
                            OutlinedButton(onClick = { onAddLocalProfile(profile) }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(profile.nickname)
                            }
                        }
                }
                if (!uiState.supportsVerifiedAi) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "AI opponents are disabled for this game because it uses a fair chance-based auto-roller rather than strategic AI.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (uiState.supportsVerifiedAi && uiState.participants.any { it.type == ParticipantType.VERIFIED_AI }) {
                item {
                    SectionHeader(title = "AI Difficulty", subtitle = "Applied to AI entrants")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AIDifficulty.entries.forEach { diff ->
                            FilterChip(
                                selected = uiState.aiDifficulty == diff,
                                onClick = { onDifficultySelected(diff) },
                                label = { Text(diff.displayName) }
                            )
                        }
                    }
                }
            }

            items(uiState.participants, key = { it.participantId }) { entrant ->
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PlayerAvatarBadge(
                            avatar = entrant.avatar,
                            accentColorToken = entrant.colorToken,
                            modifier = Modifier.size(40.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entrant.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            StatusPill(
                                text = entrant.type.displayName,
                                containerColor = if (entrant.type == ParticipantType.VERIFIED_AI) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                contentColor = if (entrant.type == ParticipantType.VERIFIED_AI) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        IconButton(onClick = { onRemoveParticipant(entrant.participantId) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove ${entrant.displayName}")
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = uiState.durationLabel,
                    onValueChange = onDurationChanged,
                    label = { Text("Duration Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (uiState.validationErrors.isNotEmpty()) {
                item {
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            uiState.validationErrors.forEach { err ->
                                Text(
                                    text = "• $err",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onCreateClick,
                    enabled = !uiState.isCreating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("submit_create_tournament")
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (uiState.isCreating) "Building Bracket…" else "Create Local Tournament")
                }
            }
        }
    }
}
