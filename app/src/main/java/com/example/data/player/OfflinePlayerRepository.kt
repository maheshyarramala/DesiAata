package com.example.data.player

import androidx.room.withTransaction
import com.example.core.common.IoDispatcher
import com.example.core.database.DesiAataDatabase
import com.example.core.database.dao.MatchParticipantDao
import com.example.core.database.dao.PlayerDao
import com.example.core.database.dao.PlayerStatisticsDao
import com.example.core.database.dao.UserSettingsDao
import com.example.core.database.entity.PlayerEntity
import com.example.core.database.entity.PlayerStatisticsEntity
import com.example.core.database.entity.UserSettingsEntity
import com.example.core.datastore.PreferencesDataSource
import com.example.core.model.AppLanguage
import com.example.core.model.DeleteProfileMode
import com.example.core.model.PlayerAvatar
import com.example.core.model.PlayerProfile
import com.example.core.model.ThemePreference
import com.example.core.model.UserPreferences
import com.example.domain.player.PlayerRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflinePlayerRepository @Inject constructor(
    private val database: DesiAataDatabase,
    private val playerDao: PlayerDao,
    private val statisticsDao: PlayerStatisticsDao,
    private val userSettingsDao: UserSettingsDao,
    private val matchParticipantDao: MatchParticipantDao,
    private val preferencesDataSource: PreferencesDataSource,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : PlayerRepository {

    override suspend fun ensureDefaultPlayerExists() {
        withContext(ioDispatcher) {
            val activeId = preferencesDataSource.userPreferences.first().activePlayerId
            val existingActive = playerDao.getPlayerById(activeId)?.takeUnless { it.isDeleted }
            if (existingActive != null) {
                ensureAuxRowsExist(existingActive.playerId)
                return@withContext
            }

            val firstActive = playerDao.getActivePlayers().firstOrNull()
            if (firstActive != null) {
                ensureAuxRowsExist(firstActive.playerId)
                syncSettingsToDataStore(firstActive.playerId)
                return@withContext
            }

            val fallbackId = PreferencesDataSource.DEFAULT_PLAYER_ID
            createProfileInternal(
                playerId = fallbackId,
                nickname = DEFAULT_NICKNAME,
                avatar = PlayerAvatar.TIGER_CREST,
                preferredColorToken = "AMBER_GOLD",
                isGuest = false
            )
            syncSettingsToDataStore(fallbackId)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeActivePlayer(): Flow<PlayerProfile> =
        preferencesDataSource.userPreferences
            .flatMapLatest { prefs ->
                playerDao.observePlayer(prefs.activePlayerId).map { entity ->
                    entity?.takeUnless { it.isDeleted }?.toDomain()
                        ?: defaultFallbackProfile(prefs.activePlayerId)
                }
            }

    override fun observeAllProfiles(): Flow<List<PlayerProfile>> =
        playerDao.observeActivePlayers().map { list ->
            list.map { it.toDomain() }
        }

    override fun observeUserPreferences(): Flow<UserPreferences> =
        preferencesDataSource.userPreferences

    override suspend fun createProfile(
        nickname: String,
        avatar: PlayerAvatar,
        preferredColorToken: String,
        isGuest: Boolean
    ): PlayerProfile = withContext(ioDispatcher) {
        val sanitized = nickname.trim().take(24).ifEmpty {
            if (isGuest) "Guest Player" else DEFAULT_NICKNAME
        }
        val playerId = if (isGuest) {
            "guest_${UUID.randomUUID().toString().take(8)}"
        } else {
            "profile_${UUID.randomUUID().toString().take(12)}"
        }
        val entity = createProfileInternal(
            playerId = playerId,
            nickname = sanitized,
            avatar = avatar,
            preferredColorToken = preferredColorToken.ifBlank { "AMBER_GOLD" },
            isGuest = isGuest
        )
        entity.toDomain()
    }

    override suspend fun switchActiveProfile(playerId: String) {
        withContext(ioDispatcher) {
            val target = playerDao.getPlayerById(playerId)?.takeUnless { it.isDeleted } ?: return@withContext
            ensureAuxRowsExist(target.playerId)
            syncSettingsToDataStore(target.playerId)
        }
    }

    override suspend fun updateProfile(
        playerId: String,
        nickname: String,
        avatar: PlayerAvatar,
        preferredColorToken: String
    ) {
        val sanitized = nickname.trim().take(24)
        if (sanitized.isEmpty()) return
        withContext(ioDispatcher) {
            val existing = playerDao.getPlayerById(playerId)?.takeUnless { it.isDeleted } ?: return@withContext
            playerDao.updatePlayer(
                existing.copy(
                    nickname = sanitized,
                    avatarId = avatar.id,
                    preferredColorToken = preferredColorToken.ifBlank { existing.preferredColorToken },
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun deleteProfile(playerId: String, mode: DeleteProfileMode) {
        withContext(ioDispatcher) {
            val activeId = preferencesDataSource.userPreferences.first().activePlayerId
            database.withTransaction {
                when (mode) {
                    DeleteProfileMode.ANONYMIZE_HISTORY -> {
                        matchParticipantDao.anonymizePlayerParticipants(playerId)
                    }
                    DeleteProfileMode.DELETE_WITH_HISTORY -> {
                        matchParticipantDao.deleteParticipantsForPlayer(playerId)
                    }
                }
                playerDao.deletePlayerById(playerId)
            }

            if (activeId == playerId) {
                val remaining = playerDao.getActivePlayers()
                val nextId = if (remaining.isNotEmpty()) {
                    remaining.first().playerId
                } else {
                    createProfileInternal(
                        playerId = PreferencesDataSource.DEFAULT_PLAYER_ID,
                        nickname = DEFAULT_NICKNAME,
                        avatar = PlayerAvatar.TIGER_CREST,
                        preferredColorToken = "AMBER_GOLD",
                        isGuest = false
                    ).playerId
                }
                ensureAuxRowsExist(nextId)
                syncSettingsToDataStore(nextId)
            }
        }
    }

    override suspend fun updateNickname(nickname: String) {
        val sanitized = nickname.trim().take(24)
        if (sanitized.isEmpty()) return
        withContext(ioDispatcher) {
            val activeId = resolveActivePlayerId()
            val existing = playerDao.getPlayerById(activeId) ?: return@withContext
            playerDao.updatePlayer(
                existing.copy(
                    nickname = sanitized,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun updateAvatar(avatar: PlayerAvatar) {
        withContext(ioDispatcher) {
            val activeId = resolveActivePlayerId()
            val existing = playerDao.getPlayerById(activeId) ?: return@withContext
            playerDao.updatePlayer(
                existing.copy(
                    avatarId = avatar.id,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun updatePreferredColorToken(colorToken: String) {
        withContext(ioDispatcher) {
            val activeId = resolveActivePlayerId()
            val existing = playerDao.getPlayerById(activeId) ?: return@withContext
            playerDao.updatePlayer(
                existing.copy(
                    preferredColorToken = colorToken.ifBlank { existing.preferredColorToken },
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun updateThemePreference(theme: ThemePreference) {
        withContext(ioDispatcher) {
            preferencesDataSource.setThemePreference(theme)
            val activeId = resolveActivePlayerId()
            val existing = userSettingsDao.getSettings(activeId) ?: return@withContext
            userSettingsDao.updateSettings(
                existing.copy(
                    themePreference = theme.name,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun updateSoundEnabled(enabled: Boolean) {
        withContext(ioDispatcher) {
            preferencesDataSource.setSoundEnabled(enabled)
            val activeId = resolveActivePlayerId()
            val existing = userSettingsDao.getSettings(activeId) ?: return@withContext
            userSettingsDao.updateSettings(
                existing.copy(
                    soundEnabled = enabled,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun updateHapticsEnabled(enabled: Boolean) {
        withContext(ioDispatcher) {
            preferencesDataSource.setHapticsEnabled(enabled)
            val activeId = resolveActivePlayerId()
            val existing = userSettingsDao.getSettings(activeId) ?: return@withContext
            userSettingsDao.updateSettings(
                existing.copy(
                    hapticsEnabled = enabled,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun updateLanguage(language: AppLanguage) {
        withContext(ioDispatcher) {
            preferencesDataSource.setLanguage(language)
            val activeId = resolveActivePlayerId()
            val existing = userSettingsDao.getSettings(activeId) ?: return@withContext
            userSettingsDao.updateSettings(
                existing.copy(
                    languageCode = language.code,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun updateAnimationsEnabled(enabled: Boolean) {
        withContext(ioDispatcher) {
            preferencesDataSource.setAnimationsEnabled(enabled)
            val activeId = resolveActivePlayerId()
            val existing = userSettingsDao.getSettings(activeId) ?: return@withContext
            userSettingsDao.updateSettings(
                existing.copy(
                    animationsEnabled = enabled,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun updateAnimationIntensity(intensity: com.example.core.animation.AnimationIntensity) {
        withContext(ioDispatcher) {
            preferencesDataSource.setAnimationIntensity(intensity)
        }
    }

    override suspend fun updateConfirmExitEnabled(enabled: Boolean) {
        withContext(ioDispatcher) {
            preferencesDataSource.setConfirmExitEnabled(enabled)
            val activeId = resolveActivePlayerId()
            val existing = userSettingsDao.getSettings(activeId) ?: return@withContext
            userSettingsDao.updateSettings(
                existing.copy(
                    confirmExitEnabled = enabled,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun updateConfirmRestartEnabled(enabled: Boolean) {
        withContext(ioDispatcher) {
            preferencesDataSource.setConfirmRestartEnabled(enabled)
            val activeId = resolveActivePlayerId()
            val existing = userSettingsDao.getSettings(activeId) ?: return@withContext
            userSettingsDao.updateSettings(
                existing.copy(
                    confirmRestartEnabled = enabled,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun updateSfxVolume(volume: Float) {
        withContext(ioDispatcher) {
            preferencesDataSource.setSfxVolume(volume)
        }
    }

    override suspend fun updateMusicEnabled(enabled: Boolean) {
        withContext(ioDispatcher) {
            preferencesDataSource.setMusicEnabled(enabled)
        }
    }

    override suspend fun updateMusicVolume(volume: Float) {
        withContext(ioDispatcher) {
            preferencesDataSource.setMusicVolume(volume)
        }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        withContext(ioDispatcher) {
            preferencesDataSource.setOnboardingCompleted(completed)
        }
    }

    override suspend fun toggleFavoriteGame(gameIdKey: String) {
        withContext(ioDispatcher) {
            preferencesDataSource.toggleFavoriteGame(gameIdKey)
        }
    }

    private suspend fun resolveActivePlayerId(): String {
        ensureDefaultPlayerExists()
        return preferencesDataSource.userPreferences.first().activePlayerId
    }

    private suspend fun createProfileInternal(
        playerId: String,
        nickname: String,
        avatar: PlayerAvatar,
        preferredColorToken: String,
        isGuest: Boolean
    ): PlayerEntity {
        val now = System.currentTimeMillis()
        val entity = PlayerEntity(
            playerId = playerId,
            nickname = nickname,
            avatarId = avatar.id,
            preferredColorToken = preferredColorToken,
            isGuest = isGuest,
            isDeleted = false,
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
        database.withTransaction {
            playerDao.insertPlayer(entity)
            ensureAuxRowsExist(playerId, now)
        }
        return entity
    }

    private suspend fun ensureAuxRowsExist(playerId: String, now: Long = System.currentTimeMillis()) {
        if (statisticsDao.getStatistics(playerId) == null) {
            statisticsDao.upsertStatistics(
                PlayerStatisticsEntity(
                    playerId = playerId,
                    totalMatches = 0,
                    wins = 0,
                    losses = 0,
                    draws = 0,
                    winPercentage = 0f,
                    mostPlayedGameId = null,
                    bestWinStreak = 0,
                    currentWinStreak = 0,
                    updatedAtEpochMs = now
                )
            )
        }
        if (userSettingsDao.getSettings(playerId) == null) {
            val currentPrefs = preferencesDataSource.userPreferences.first()
            userSettingsDao.upsertSettings(
                UserSettingsEntity(
                    playerId = playerId,
                    themePreference = currentPrefs.themePreference.name,
                    soundEnabled = currentPrefs.soundEnabled,
                    hapticsEnabled = currentPrefs.hapticsEnabled,
                    languageCode = currentPrefs.language.code,
                    animationsEnabled = currentPrefs.animationsEnabled,
                    confirmExitEnabled = currentPrefs.confirmExitEnabled,
                    confirmRestartEnabled = currentPrefs.confirmRestartEnabled,
                    updatedAtEpochMs = now
                )
            )
        }
    }

    private suspend fun syncSettingsToDataStore(playerId: String) {
        val settings = userSettingsDao.getSettings(playerId)
        if (settings != null) {
            preferencesDataSource.applyProfileSettings(
                playerId = playerId,
                theme = ThemePreference.fromName(settings.themePreference),
                soundEnabled = settings.soundEnabled,
                hapticsEnabled = settings.hapticsEnabled,
                language = AppLanguage.fromCode(settings.languageCode),
                animationsEnabled = settings.animationsEnabled,
                confirmExitEnabled = settings.confirmExitEnabled,
                confirmRestartEnabled = settings.confirmRestartEnabled
            )
        } else {
            preferencesDataSource.setActivePlayerId(playerId)
        }
    }

    private fun PlayerEntity.toDomain(): PlayerProfile = PlayerProfile(
        playerId = playerId,
        nickname = nickname,
        avatar = PlayerAvatar.fromId(avatarId),
        preferredColorToken = preferredColorToken,
        isGuest = isGuest,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs
    )

    private fun defaultFallbackProfile(playerId: String): PlayerProfile {
        val now = System.currentTimeMillis()
        return PlayerProfile(
            playerId = playerId,
            nickname = DEFAULT_NICKNAME,
            avatar = PlayerAvatar.TIGER_CREST,
            preferredColorToken = "AMBER_GOLD",
            isGuest = false,
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
    }

    companion object {
        const val DEFAULT_NICKNAME = "Desi Strategist"
    }
}
