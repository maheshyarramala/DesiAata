package com.example.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.DesiPrimaryButton
import com.example.core.designsystem.components.DesiSecondaryButton
import com.example.core.designsystem.components.PlayerAvatarBadge
import com.example.core.designsystem.components.indianJaaliPattern
import com.example.core.model.PlayerAvatar
import com.example.core.model.ThemePreference

@Composable
fun OnboardingRouteScreen(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    OnboardingScreen(
        uiState = uiState,
        onNicknameChanged = viewModel::onNicknameChanged,
        onAvatarSelected = viewModel::onAvatarSelected,
        onThemeSelected = viewModel::onThemeSelected,
        onNext = viewModel::onNextStep,
        onPrevious = viewModel::onPreviousStep,
        onFinish = { viewModel.onFinish(onFinished) },
        onSkip = { viewModel.onSkip(onFinished) }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    uiState: OnboardingUiState,
    onNicknameChanged: (String) -> Unit,
    onAvatarSelected: (PlayerAvatar) -> Unit,
    onThemeSelected: (ThemePreference) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onFinish: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = DesiAataThemeTokens.spacing
    val extended = DesiAataThemeTokens.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .indianJaaliPattern(tint = extended.subtlePatternTint)
            .verticalScroll(rememberScrollState())
            .padding(spacing.md)
            .testTag("onboarding_screen"),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DesiAata",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.ExtraBold
            )
            TextButton(
                onClick = onSkip,
                modifier = Modifier.testTag("onboarding_skip_button")
            ) {
                Text("Skip")
            }
        }

        // Progress dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            repeat(3) { idx ->
                val active = idx == uiState.stepIndex
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(if (active) 28.dp else 10.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        )
                )
            }
        }

        AnimatedContent(
            targetState = uiState.stepIndex,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "onboarding_content",
            modifier = Modifier.weight(1f, fill = false)
        ) { step ->
            when (step) {
                0 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(MaterialTheme.shapes.extraLarge)
                                .border(1.dp, extended.goldAccent.copy(alpha = 0.4f), MaterialTheme.shapes.extraLarge)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_hero_banner),
                                contentDescription = "DesiAata traditional board games",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0x22101827), Color(0xEE101827))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Traditional Games. Endless Fun.",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color(0xFFF6F0E4)
                                )
                                Text(
                                    text = "8 timeless Indian strategy and dice classics crafted for modern Android.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD6DCE6)
                                )
                            }
                        }
                        OnboardingFeatureRow(
                            icon = Icons.Rounded.OfflineBolt,
                            title = "100% Offline-First",
                            description = "No login, no internet required. Play anywhere with full local saves."
                        )
                        OnboardingFeatureRow(
                            icon = Icons.Rounded.Groups,
                            title = "Local Pass & Play",
                            description = "Gather around one device for 2–4 player family matches and rivalries."
                        )
                        OnboardingFeatureRow(
                            icon = Icons.Rounded.SmartToy,
                            title = "Offline AI Opponents",
                            description = "Challenge 4-tier strategic AI across 7 games plus a fair Snakes & Ladders bot."
                        )
                    }
                }
                1 -> {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(spacing.md),
                            verticalArrangement = Arrangement.spacedBy(spacing.md)
                        ) {
                            Text(
                                text = "Create Your Local Profile",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Your name and crest stay private on this device for match history and leaderboards.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = uiState.nickname,
                                onValueChange = onNicknameChanged,
                                label = { Text("Display Name") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_nickname_input")
                            )
                            Text(
                                text = "Choose Your Crest",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PlayerAvatar.entries.forEach { avatar ->
                                    val selected = uiState.selectedAvatar == avatar
                                    Box(
                                        modifier = Modifier
                                            .clip(MaterialTheme.shapes.medium)
                                            .clickable { onAvatarSelected(avatar) }
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                shape = MaterialTheme.shapes.medium
                                            )
                                            .padding(6.dp)
                                            .testTag("onboarding_avatar_${avatar.id}")
                                    ) {
                                        PlayerAvatarBadge(
                                            avatar = avatar,
                                            isSelected = selected,
                                            modifier = Modifier.size(48.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(spacing.md),
                            verticalArrangement = Arrangement.spacedBy(spacing.md),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "Choose Your Atmosphere",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Preview Royal Navy (Dark) or Warm Ivory (Light) instantly. You can change this anytime in Profile.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ThemePreference.entries.forEach { option ->
                                    FilterChip(
                                        selected = uiState.selectedTheme == option,
                                        onClick = { onThemeSelected(option) },
                                        label = { Text(option.displayName) },
                                        modifier = Modifier.testTag("onboarding_theme_${option.name}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing.xs))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            if (uiState.stepIndex > 0) {
                DesiSecondaryButton(
                    text = "Back",
                    onClick = onPrevious,
                    modifier = Modifier.weight(1f)
                )
            }
            if (uiState.stepIndex < 2) {
                DesiPrimaryButton(
                    text = "Continue",
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    onClick = onNext,
                    modifier = Modifier.weight(1f),
                    testTag = "onboarding_next_button"
                )
            } else {
                DesiPrimaryButton(
                    text = "Start Playing",
                    icon = Icons.Rounded.CheckCircle,
                    onClick = onFinish,
                    modifier = Modifier.weight(1f),
                    testTag = "onboarding_finish_button"
                )
            }
        }
    }
}

@Composable
private fun OnboardingFeatureRow(
    icon: ImageVector,
    title: String,
    description: String
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
