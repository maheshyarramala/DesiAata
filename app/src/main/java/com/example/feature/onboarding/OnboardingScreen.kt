package com.example.feature.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.designsystem.DesiAataThemeTokens
import com.example.core.designsystem.components.DesiPrimaryButton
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
    var showPersonalize by rememberSaveable { mutableStateOf(false) }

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

        // Single bold hero welcome splash
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(
                    width = 1.4.dp,
                    brush = Brush.verticalGradient(
                        listOf(extended.goldAccent.copy(alpha = 0.72f), extended.goldAccent.copy(alpha = 0.22f))
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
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
                            0.0f to Color(0x18101827),
                            0.45f to Color(0x55101827),
                            1.0f to Color(0xF2101827)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WelcomeHighlightChip(icon = Icons.Rounded.OfflineBolt, label = "Offline")
                    WelcomeHighlightChip(icon = Icons.Rounded.Groups, label = "2–4 Players")
                    WelcomeHighlightChip(icon = Icons.Rounded.SmartToy, label = "Smart AI")
                }
                Text(
                    text = "Classic Indian Boards.\nReady to Play.",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFFFF4D6)
                )
                Text(
                    text = "8 timeless heritage games with 3D boards and instant local play.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD6DCE6)
                )
            }
        }

        // One-tap entry into the games
        DesiPrimaryButton(
            text = "Play Now",
            icon = Icons.Rounded.PlayArrow,
            onClick = onFinish,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            testTag = "onboarding_finish_button"
        )

        // Optional personalization stays tucked away unless tapped
        TextButton(
            onClick = { showPersonalize = !showPersonalize },
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .testTag("onboarding_personalize_toggle")
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(if (showPersonalize) "Hide Profile Options" else "Personalize Name & Theme (Optional)")
        }

        AnimatedVisibility(
            visible = showPersonalize,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(spacing.md),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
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
                        text = "Crest",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    .padding(4.dp)
                                    .testTag("onboarding_avatar_${avatar.id}")
                            ) {
                                PlayerAvatarBadge(
                                    avatar = avatar,
                                    isSelected = selected,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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

@Composable
private fun WelcomeHighlightChip(
    icon: ImageVector,
    label: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xCC1B2435),
        border = BorderStroke(1.dp, Color(0xFFF3CC76).copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFF3CC76),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color(0xFFFFF4D6)
            )
        }
    }
}
