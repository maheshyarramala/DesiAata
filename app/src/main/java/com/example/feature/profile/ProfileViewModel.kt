package com.example.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.model.DeleteProfileMode
import com.example.core.model.PlayerAvatar
import com.example.core.model.PlayerProfile
import com.example.core.model.UserPreferences
import com.example.core.monetization.SubscriptionRepository
import com.example.data.ads.AdsManager
import com.example.data.billing.BillingManager
import com.example.domain.achievements.AchievementRepository
import com.example.domain.monetization.BillingRestoreOutcome
import com.example.domain.monetization.FeatureEntitlementMatrix
import com.example.domain.player.PlayerRepository
import com.example.domain.statistics.StatisticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val playerRepository: PlayerRepository,
    private val statisticsRepository: StatisticsRepository,
    private val achievementRepository: AchievementRepository,
    subscriptionRepository: SubscriptionRepository,
    private val billingManager: BillingManager,
    private val adsManager: AdsManager
) : ViewModel() {

    private val isEditingNickname = MutableStateFlow(false)
    private val nicknameDraft = MutableStateFlow("")
    private val statusMessage = MutableStateFlow<String?>(null)

    private val showCreateDialog = MutableStateFlow(false)
    private val createNicknameDraft = MutableStateFlow("")
    private val createAvatarDraft = MutableStateFlow(PlayerAvatar.ROYAL_ELEPHANT)
    private val createColorDraft = MutableStateFlow("PEACOCK_TEAL")
    private val createGuestDraft = MutableStateFlow(false)
    private val deleteCandidate = MutableStateFlow<PlayerProfile?>(null)

    private val dialogStateFlow = combine(
        showCreateDialog,
        createNicknameDraft,
        createAvatarDraft,
        createColorDraft,
        combine(createGuestDraft, deleteCandidate) { g, d -> g to d }
    ) { showCreate, nick, avatar, color, (isGuest, deleteTarget) ->
        DialogDraftState(
            showCreate = showCreate,
            nickname = nick,
            avatar = avatar,
            colorToken = color,
            isGuest = isGuest,
            deleteCandidate = deleteTarget
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ProfileUiState> = combine(
        playerRepository.observeActivePlayer(),
        playerRepository.observeAllProfiles(),
        playerRepository.observeUserPreferences(),
        combine(isEditingNickname, nicknameDraft, statusMessage) { e, d, m -> Triple(e, d, m) },
        dialogStateFlow
    ) { player, allProfiles, prefs, (editing, draft, message), dialog ->
        ProfileOverlay(
            player = player,
            allProfiles = allProfiles,
            prefs = prefs,
            editing = editing,
            draft = draft,
            message = message,
            dialog = dialog
        )
    }.flatMapLatest { overlay ->
        combine(
            statisticsRepository.observePlayerStatistics(overlay.player.playerId),
            achievementRepository.observeAchievementsForPlayer(overlay.player.playerId),
            billingManager.entitlement,
            adsManager.consentState
        ) { stats, achievements, entitlement, consent ->
            ProfileUiState(
                isLoading = false,
                playerProfile = overlay.player,
                allProfiles = overlay.allProfiles,
                preferences = overlay.prefs,
                statistics = stats,
                unlockedAchievementCount = achievements.count { it.isUnlocked },
                totalAchievementCount = achievements.size.coerceAtLeast(22),
                membershipPlans = subscriptionRepository.getAvailablePlans(),
                entitlement = entitlement,
                consentState = consent,
                nicknameDraft = if (overlay.editing) overlay.draft else overlay.player.nickname,
                isEditingNickname = overlay.editing,
                showCreateProfileDialog = overlay.dialog.showCreate,
                createNicknameDraft = overlay.dialog.nickname,
                createAvatarDraft = overlay.dialog.avatar,
                createColorTokenDraft = overlay.dialog.colorToken,
                createIsGuestDraft = overlay.dialog.isGuest,
                deleteCandidateProfile = overlay.dialog.deleteCandidate,
                statusMessage = overlay.message
            )
        }
    }.catch { throwable ->
        emit(
            ProfileUiState(
                isLoading = false,
                errorMessage = throwable.message ?: "Unable to load player profile."
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState(isLoading = true)
    )

    fun onEvent(event: ProfileUiEvent) {
        when (event) {
            ProfileUiEvent.StartEditingNickname -> {
                nicknameDraft.value = uiState.value.playerProfile?.nickname.orEmpty()
                isEditingNickname.value = true
            }
            ProfileUiEvent.CancelEditingNickname -> {
                isEditingNickname.value = false
            }
            is ProfileUiEvent.NicknameDraftChanged -> {
                nicknameDraft.value = event.value.take(24)
            }
            ProfileUiEvent.SaveNickname -> {
                val trimmed = nicknameDraft.value.trim()
                if (trimmed.isEmpty()) {
                    statusMessage.value = "Nickname cannot be empty."
                    return
                }
                viewModelScope.launch {
                    playerRepository.updateNickname(trimmed)
                    isEditingNickname.value = false
                    statusMessage.value = "Profile nickname saved locally."
                }
            }
            is ProfileUiEvent.SelectAvatar -> {
                viewModelScope.launch {
                    playerRepository.updateAvatar(event.avatar)
                    statusMessage.value = "Avatar updated to ${event.avatar.displayName}."
                }
            }
            is ProfileUiEvent.SelectColorToken -> {
                viewModelScope.launch {
                    playerRepository.updatePreferredColorToken(event.colorToken)
                    statusMessage.value = "Profile crest color updated."
                }
            }
            is ProfileUiEvent.SwitchProfile -> {
                viewModelScope.launch {
                    playerRepository.switchActiveProfile(event.playerId)
                    isEditingNickname.value = false
                    statusMessage.value = "Switched active local profile."
                }
            }
            ProfileUiEvent.OpenCreateProfileDialog -> {
                val state = uiState.value
                val allowed = FeatureEntitlementMatrix.canCreateAdditionalProfile(
                    existingProfileCount = state.allProfiles.size,
                    entitlement = state.entitlement
                )
                if (!allowed) {
                    statusMessage.value = "Free plan supports up to ${FeatureEntitlementMatrix.FREE_LOCAL_PROFILE_LIMIT} local profiles. Your existing profiles stay fully unlocked; upgrade to Premium for unlimited profiles."
                    return
                }
                createNicknameDraft.value = ""
                createAvatarDraft.value = PlayerAvatar.ROYAL_ELEPHANT
                createColorDraft.value = "PEACOCK_TEAL"
                createGuestDraft.value = false
                showCreateDialog.value = true
            }
            ProfileUiEvent.DismissCreateProfileDialog -> {
                showCreateDialog.value = false
            }
            is ProfileUiEvent.CreateNicknameDraftChanged -> {
                createNicknameDraft.value = event.value.take(24)
            }
            is ProfileUiEvent.CreateAvatarDraftSelected -> {
                createAvatarDraft.value = event.avatar
            }
            is ProfileUiEvent.CreateColorDraftSelected -> {
                createColorDraft.value = event.colorToken
            }
            is ProfileUiEvent.CreateGuestDraftChanged -> {
                createGuestDraft.value = event.isGuest
            }
            ProfileUiEvent.ConfirmCreateProfile -> {
                val nick = createNicknameDraft.value.trim()
                if (nick.isEmpty() && !createGuestDraft.value) {
                    statusMessage.value = "Enter a nickname for the new profile."
                    return
                }
                viewModelScope.launch {
                    val created = playerRepository.createProfile(
                        nickname = nick.ifEmpty { "Guest Player" },
                        avatar = createAvatarDraft.value,
                        preferredColorToken = createColorDraft.value,
                        isGuest = createGuestDraft.value
                    )
                    playerRepository.switchActiveProfile(created.playerId)
                    showCreateDialog.value = false
                    statusMessage.value = "Created and switched to ${created.nickname}."
                }
            }
            is ProfileUiEvent.RequestDeleteProfile -> {
                deleteCandidate.value = event.profile
            }
            ProfileUiEvent.DismissDeleteDialog -> {
                deleteCandidate.value = null
            }
            is ProfileUiEvent.ConfirmDeleteProfile -> {
                val target = deleteCandidate.value ?: return
                viewModelScope.launch {
                    playerRepository.deleteProfile(target.playerId, event.mode)
                    deleteCandidate.value = null
                    statusMessage.value = when (event.mode) {
                        DeleteProfileMode.ANONYMIZE_HISTORY ->
                            "Deleted ${target.nickname} while preserving match logs as Former Player."
                        DeleteProfileMode.DELETE_WITH_HISTORY ->
                            "Deleted ${target.nickname} and associated participant history."
                    }
                }
            }
            is ProfileUiEvent.SelectTheme -> {
                viewModelScope.launch {
                    playerRepository.updateThemePreference(event.theme)
                }
            }
            is ProfileUiEvent.ToggleSound -> {
                viewModelScope.launch {
                    playerRepository.updateSoundEnabled(event.enabled)
                }
            }
            is ProfileUiEvent.SfxVolumeChanged -> {
                viewModelScope.launch {
                    playerRepository.updateSfxVolume(event.volume)
                }
            }
            is ProfileUiEvent.ToggleMusic -> {
                viewModelScope.launch {
                    playerRepository.updateMusicEnabled(event.enabled)
                }
            }
            is ProfileUiEvent.MusicVolumeChanged -> {
                viewModelScope.launch {
                    playerRepository.updateMusicVolume(event.volume)
                }
            }
            is ProfileUiEvent.ToggleHaptics -> {
                viewModelScope.launch {
                    playerRepository.updateHapticsEnabled(event.enabled)
                }
            }
            is ProfileUiEvent.ToggleAnimations -> {
                viewModelScope.launch {
                    playerRepository.updateAnimationsEnabled(event.enabled)
                }
            }
            is ProfileUiEvent.SelectAnimationIntensity -> {
                viewModelScope.launch {
                    playerRepository.updateAnimationIntensity(event.intensity)
                    statusMessage.value = "Animation intensity set to ${event.intensity.displayName}."
                }
            }
            is ProfileUiEvent.ToggleConfirmExit -> {
                viewModelScope.launch {
                    playerRepository.updateConfirmExitEnabled(event.enabled)
                }
            }
            is ProfileUiEvent.ToggleConfirmRestart -> {
                viewModelScope.launch {
                    playerRepository.updateConfirmRestartEnabled(event.enabled)
                }
            }
            is ProfileUiEvent.SelectLanguage -> {
                viewModelScope.launch {
                    playerRepository.updateLanguage(event.language)
                    statusMessage.value = if (event.language.isActiveInBundle1) {
                        "Language set to ${event.language.displayName}."
                    } else {
                        "${event.language.displayName} translations are scheduled for a future update. English remains active."
                    }
                }
            }
            ProfileUiEvent.RestorePurchases -> {
                viewModelScope.launch {
                    statusMessage.value = when (val res = billingManager.restorePurchases()) {
                        is BillingRestoreOutcome.Restored -> if (res.snapshot.isPremiumActive) {
                            "Restored ${res.snapshot.activePlan.displayName}."
                        } else {
                            "Subscription status: ${res.snapshot.effectiveState.displayLabel}."
                        }
                        BillingRestoreOutcome.NothingToRestore ->
                            "No active Google Play subscription found for this account."
                        is BillingRestoreOutcome.Error -> res.error.userMessage
                    }
                }
            }
            is ProfileUiEvent.OpenPrivacyChoices -> {
                viewModelScope.launch {
                    val updated = adsManager.openPrivacyOptions(event.activity)
                    statusMessage.value = if (updated.canRequestAds) {
                        "Privacy preferences updated."
                    } else {
                        "Ad consent withdrawn or unavailable."
                    }
                }
            }
            is ProfileUiEvent.SelectBoardTheme -> {
                val now = System.currentTimeMillis()
                if (FeatureEntitlementMatrix.isBoardThemeUnlocked(event.theme, uiState.value.entitlement, now)) {
                    viewModelScope.launch {
                        billingManager.selectBoardTheme(event.theme)
                        statusMessage.value = "Board theme set to ${event.theme.displayName}."
                    }
                } else {
                    statusMessage.value = "${event.theme.displayName} is unlocked with Premium or via a 24-hour ad preview."
                }
            }
            ProfileUiEvent.DismissStatusMessage -> {
                statusMessage.value = null
            }
        }
    }

    private data class DialogDraftState(
        val showCreate: Boolean,
        val nickname: String,
        val avatar: PlayerAvatar,
        val colorToken: String,
        val isGuest: Boolean,
        val deleteCandidate: PlayerProfile?
    )

    private data class ProfileOverlay(
        val player: PlayerProfile,
        val allProfiles: List<PlayerProfile>,
        val prefs: UserPreferences,
        val editing: Boolean,
        val draft: String,
        val message: String?,
        val dialog: DialogDraftState
    )
}
