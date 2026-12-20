package com.example.feature.games

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.ErrorStateView
import com.example.core.designsystem.components.GameBoardVectorArt
import com.example.core.designsystem.components.GameStatusBadge
import com.example.core.designsystem.components.LoadingStateView
import com.example.core.designsystem.components.OfflineReadyBadge
import com.example.core.model.GameAvailabilityStatus
import com.example.core.model.GameDefinition
import com.example.core.model.GameId

@Composable
fun GameDetailRouteScreen(
    onBackClick: () -> Unit,
    viewModel: GameDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    GameDetailScreen(
        uiState = uiState,
        onBackClick = onBackClick
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailScreen(
    uiState: GameDetailUiState,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = uiState.game?.displayName ?: "Game Details",
                        style = MaterialTheme.typography.headlineMedium
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("game_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                LoadingStateView(modifier = Modifier.padding(innerPadding))
            }
            uiState.notFound || uiState.game == null -> {
                ErrorStateView(
                    message = "This traditional game could not be found in the local registry.",
                    onRetry = onBackClick,
                    modifier = Modifier.padding(innerPadding)
                )
            }
            else -> {
                GameDetailContent(
                    game = uiState.game,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

@Composable
private fun GameDetailContent(
    game: GameDefinition,
    modifier: Modifier = Modifier
) {
    val spacing = DesiAataThemeTokens.spacing
    val isPuliMeka = game.id == GameId.PULI_MEKA

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("game_detail_content"),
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
                        .height(210.dp)
                ) {
                    if (isPuliMeka) {
                        Image(
                            painter = painterResource(id = R.drawable.img_puli_meka_art),
                            contentDescription = stringResource(R.string.cd_puli_meka_art),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        GameBoardVectorArt(
                            gameId = game.id,
                            contentDescription = "${game.displayName} board pattern",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color(0xCC101827))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GameStatusBadge(status = game.availabilityStatus)
                            if (game.offlineSupported) {
                                OfflineReadyBadge()
                            }
                        }
                        Text(
                            text = game.traditionalOrigin,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color(0xFFF6F0E4)
                        )
                    }
                }
            }
        }

        item {
            ImplementationStatusBanner(game = game)
        }

        item {
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Heritage & Gameplay Overview",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = game.detailedDescription,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Engine & Catalog Specifications",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    SpecRow(
                        icon = Icons.Rounded.Groups,
                        label = "Supported Players",
                        value = game.playerCountLabel
                    )
                    SpecRow(
                        icon = Icons.Rounded.OfflinePin,
                        label = "Offline Mode",
                        value = if (game.offlineSupported) "Full Offline Play Planned" else "Requires Network"
                    )
                    SpecRow(
                        icon = Icons.Rounded.SmartToy,
                        label = "AI Opponents",
                        value = game.aiSupportStatus.displayLabel
                    )
                    SpecRow(
                        icon = Icons.Rounded.Verified,
                        label = "Ruleset ID",
                        value = game.rulesetId
                    )
                    SpecRow(
                        icon = Icons.Rounded.Construction,
                        label = "Foundation Version",
                        value = "${game.version} • Priority #${game.implementationOrder}"
                    )
                }
            }
        }
    }
}

@Composable
private fun ImplementationStatusBanner(game: GameDefinition) {
    val isPlayable = game.availabilityStatus == GameAvailabilityStatus.PLAYABLE
    val isNextUp = game.availabilityStatus == GameAvailabilityStatus.NEXT_IN_DEVELOPMENT
    val highlighted = isPlayable || isNextUp
    val containerColor = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (highlighted) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val hasOfflineAi = game.aiSupportStatus == com.example.core.model.AiSupportStatus.AVAILABLE_OFFLINE
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(containerColor)
            .border(
                width = 1.dp,
                color = contentColor.copy(alpha = 0.25f),
                shape = MaterialTheme.shapes.medium
            )
            .padding(16.dp)
            .testTag("game_implementation_status_banner"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = when {
                isPlayable && hasOfflineAi -> "Playable Offline — Local 2-Player & Offline AI"
                isPlayable -> "Playable Offline — Local Pass & Play (${game.playerCountLabel})"
                isNextUp -> "First Playable Game — Scheduled Next"
                else -> "Implementation Planned — Foundation Ready"
            },
            style = MaterialTheme.typography.titleMedium,
            color = contentColor
        )
        Text(
            text = when {
                isPlayable && hasOfflineAi -> "${game.displayName} is playable completely offline with full board rules, local two-player mode, replay, and 4 offline AI difficulty levels."
                isPlayable -> "${game.displayName} is playable completely offline with authentic regional rulesets, local pass-and-play (${game.playerCountLabel}), save/resume, and move replay."
                isNextUp -> "${game.displayName} is registered for an upcoming dedicated bundle."
                else -> "${game.displayName} is registered in DesiAata's offline catalog and Room schema. Its complete interactive board and rules engine will be delivered in an upcoming dedicated bundle."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = contentColor
        )
    }
}

@Composable
private fun SpecRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
