package com.example.domain.player

import com.example.core.model.AppLanguage
import com.example.core.model.DeleteProfileMode
import com.example.core.model.PlayerAvatar
import com.example.core.model.PlayerProfile
import com.example.core.model.ThemePreference
import com.example.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface PlayerRepository {
    suspend fun ensureDefaultPlayerExists()
    fun observeActivePlayer(): Flow<PlayerProfile>
    fun observeAllProfiles(): Flow<List<PlayerProfile>>
    fun observeUserPreferences(): Flow<UserPreferences>
    suspend fun createProfile(
        nickname: String,
        avatar: PlayerAvatar,
        preferredColorToken: String = "AMBER_GOLD",
        isGuest: Boolean = false
    ): PlayerProfile
    suspend fun switchActiveProfile(playerId: String)
    suspend fun updateProfile(
        playerId: String,
        nickname: String,
        avatar: PlayerAvatar,
        preferredColorToken: String
    )
    suspend fun deleteProfile(playerId: String, mode: DeleteProfileMode)
    suspend fun updateNickname(nickname: String)
    suspend fun updateAvatar(avatar: PlayerAvatar)
    suspend fun updatePreferredColorToken(colorToken: String)
    suspend fun updateThemePreference(theme: ThemePreference)
    suspend fun updateSoundEnabled(enabled: Boolean)
    suspend fun updateHapticsEnabled(enabled: Boolean)
    suspend fun updateLanguage(language: AppLanguage)
    suspend fun updateAnimationsEnabled(enabled: Boolean)
    suspend fun updateAnimationIntensity(intensity: com.example.core.animation.AnimationIntensity)
    suspend fun updateConfirmExitEnabled(enabled: Boolean)
    suspend fun updateConfirmRestartEnabled(enabled: Boolean)
    suspend fun updateSfxVolume(volume: Float)
    suspend fun updateMusicEnabled(enabled: Boolean)
    suspend fun updateMusicVolume(volume: Float)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun toggleFavoriteGame(gameIdKey: String)
}
