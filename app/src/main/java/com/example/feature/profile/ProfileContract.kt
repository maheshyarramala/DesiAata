package com.example.feature.profile

import com.example.core.model.AppLanguage
import com.example.core.model.DeleteProfileMode
import com.example.core.model.MembershipTier
import com.example.core.model.PlayerAvatar
import com.example.core.model.PlayerProfile
import com.example.core.model.PlayerStatistics
import com.example.core.model.ThemePreference
import com.example.core.model.UserPreferences
import com.example.domain.ads.ConsentState
import com.example.domain.monetization.BoardTheme
import com.example.domain.monetization.EntitlementSnapshot

data class ProfileUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val playerProfile: PlayerProfile? = null,
    val allProfiles: List<PlayerProfile> = emptyList(),
    val preferences: UserPreferences? = null,
    val statistics: PlayerStatistics = PlayerStatistics(),
    val unlockedAchievementCount: Int = 0,
    val totalAchievementCount: Int = 22,
    val membershipPlans: List<MembershipTier> = emptyList(),
    val entitlement: EntitlementSnapshot = EntitlementSnapshot(),
    val consentState: ConsentState = ConsentState(),
    val nicknameDraft: String = "",
    val isEditingNickname: Boolean = false,
    val showCreateProfileDialog: Boolean = false,
    val createNicknameDraft: String = "",
    val createAvatarDraft: PlayerAvatar = PlayerAvatar.ROYAL_ELEPHANT,
    val createColorTokenDraft: String = "PEACOCK_TEAL",
    val createIsGuestDraft: Boolean = false,
    val deleteCandidateProfile: PlayerProfile? = null,
    val statusMessage: String? = null
)

sealed interface ProfileUiEvent {
    data object StartEditingNickname : ProfileUiEvent
    data object CancelEditingNickname : ProfileUiEvent
    data class NicknameDraftChanged(val value: String) : ProfileUiEvent
    data object SaveNickname : ProfileUiEvent
    data class SelectAvatar(val avatar: PlayerAvatar) : ProfileUiEvent
    data class SelectColorToken(val colorToken: String) : ProfileUiEvent
    data class SwitchProfile(val playerId: String) : ProfileUiEvent
    data object OpenCreateProfileDialog : ProfileUiEvent
    data object DismissCreateProfileDialog : ProfileUiEvent
    data class CreateNicknameDraftChanged(val value: String) : ProfileUiEvent
    data class CreateAvatarDraftSelected(val avatar: PlayerAvatar) : ProfileUiEvent
    data class CreateColorDraftSelected(val colorToken: String) : ProfileUiEvent
    data class CreateGuestDraftChanged(val isGuest: Boolean) : ProfileUiEvent
    data object ConfirmCreateProfile : ProfileUiEvent
    data class RequestDeleteProfile(val profile: PlayerProfile) : ProfileUiEvent
    data object DismissDeleteDialog : ProfileUiEvent
    data class ConfirmDeleteProfile(val mode: DeleteProfileMode) : ProfileUiEvent
    data class SelectTheme(val theme: ThemePreference) : ProfileUiEvent
    data class ToggleSound(val enabled: Boolean) : ProfileUiEvent
    data class SfxVolumeChanged(val volume: Float) : ProfileUiEvent
    data class ToggleMusic(val enabled: Boolean) : ProfileUiEvent
    data class MusicVolumeChanged(val volume: Float) : ProfileUiEvent
    data class ToggleHaptics(val enabled: Boolean) : ProfileUiEvent
    data class ToggleAnimations(val enabled: Boolean) : ProfileUiEvent
    data class SelectAnimationIntensity(val intensity: com.example.core.animation.AnimationIntensity) : ProfileUiEvent
    data class ToggleConfirmExit(val enabled: Boolean) : ProfileUiEvent
    data class ToggleConfirmRestart(val enabled: Boolean) : ProfileUiEvent
    data class SelectLanguage(val language: AppLanguage) : ProfileUiEvent
    data object RestorePurchases : ProfileUiEvent
    data class OpenPrivacyChoices(val activity: android.app.Activity) : ProfileUiEvent
    data class SelectBoardTheme(val theme: BoardTheme) : ProfileUiEvent
    data object DismissStatusMessage : ProfileUiEvent
}
