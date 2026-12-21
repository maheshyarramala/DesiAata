package com.example.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AppLanguage
import com.example.core.model.GameId
import com.example.core.model.ThemePreference
import com.example.core.model.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.desiAataDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "desiaata_preferences"
)

@Singleton
class PreferencesDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore: DataStore<Preferences>
        get() = context.desiAataDataStore

    val userPreferences: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserPreferences(
                activePlayerId = prefs[KEY_ACTIVE_PLAYER_ID] ?: DEFAULT_PLAYER_ID,
                themePreference = ThemePreference.fromName(prefs[KEY_THEME_PREFERENCE]),
                soundEnabled = prefs[KEY_SOUND_ENABLED] ?: true,
                hapticsEnabled = prefs[KEY_HAPTICS_ENABLED] ?: true,
                language = AppLanguage.fromCode(prefs[KEY_LANGUAGE_CODE]),
                animationsEnabled = prefs[KEY_ANIMATIONS_ENABLED] ?: true,
                animationIntensity = com.example.core.animation.AnimationIntensity.fromName(prefs[KEY_ANIMATION_INTENSITY]),
                confirmExitEnabled = prefs[KEY_CONFIRM_EXIT_ENABLED] ?: true,
                confirmRestartEnabled = prefs[KEY_CONFIRM_RESTART_ENABLED] ?: true,
                sfxVolume = (prefs[KEY_SFX_VOLUME] ?: 0.75f).coerceIn(0f, 1f),
                musicEnabled = prefs[KEY_MUSIC_ENABLED] ?: false,
                musicVolume = (prefs[KEY_MUSIC_VOLUME] ?: 0.35f).coerceIn(0f, 1f),
                hasCompletedOnboarding = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
                favoriteGameIds = prefs[KEY_FAVORITE_GAMES] ?: emptySet()
            )
        }

    fun observeTutorialProgressRaw(): Flow<Map<String, String>> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            GameId.entries.associate { gameId ->
                gameId.stableKey to (prefs[tutorialKey(gameId.stableKey)] ?: "NOT_STARTED:0")
            }
        }

    suspend fun setTutorialProgressRaw(gameIdKey: String, encoded: String) {
        dataStore.edit { prefs ->
            prefs[tutorialKey(gameIdKey)] = encoded
        }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        dataStore.edit { prefs -> prefs[KEY_THEME_PREFERENCE] = theme.name }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_SOUND_ENABLED] = enabled }
    }

    suspend fun setSfxVolume(volume: Float) {
        dataStore.edit { prefs -> prefs[KEY_SFX_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_MUSIC_ENABLED] = enabled }
    }

    suspend fun setMusicVolume(volume: Float) {
        dataStore.edit { prefs -> prefs[KEY_MUSIC_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_HAPTICS_ENABLED] = enabled }
    }

    suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { prefs -> prefs[KEY_LANGUAGE_CODE] = language.code }
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_ANIMATIONS_ENABLED] = enabled }
    }

    suspend fun setAnimationIntensity(intensity: com.example.core.animation.AnimationIntensity) {
        dataStore.edit { prefs -> prefs[KEY_ANIMATION_INTENSITY] = intensity.name }
    }

    suspend fun setConfirmExitEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_CONFIRM_EXIT_ENABLED] = enabled }
    }

    suspend fun setConfirmRestartEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_CONFIRM_RESTART_ENABLED] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { prefs -> prefs[KEY_ONBOARDING_COMPLETED] = completed }
    }

    suspend fun toggleFavoriteGame(gameIdKey: String) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_FAVORITE_GAMES] ?: emptySet()
            prefs[KEY_FAVORITE_GAMES] = if (gameIdKey in current) {
                current - gameIdKey
            } else {
                current + gameIdKey
            }
        }
    }

    suspend fun setActivePlayerId(playerId: String) {
        dataStore.edit { prefs -> prefs[KEY_ACTIVE_PLAYER_ID] = playerId }
    }

    suspend fun getQuickMatchPreferences(): com.example.domain.competitive.QuickMatchPreferences =
        dataStore.data.catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .map { prefs ->
                val gameId = GameId.fromKey(prefs[KEY_QM_GAME_ID].orEmpty()) ?: GameId.PULI_MEKA
                val mode = com.example.core.model.MatchMode.entries.firstOrNull {
                    it.name == prefs[KEY_QM_MODE]
                } ?: com.example.core.model.MatchMode.HUMAN_VS_AI
                val diff = com.example.domain.ai.AIDifficulty.fromStorageKey(prefs[KEY_QM_DIFFICULTY])
                    ?: com.example.domain.ai.AIDifficulty.MEDIUM
                com.example.domain.competitive.QuickMatchPreferences(
                    gameId = gameId,
                    matchMode = mode,
                    aiDifficulty = diff,
                    rulesetId = prefs[KEY_QM_RULESET_ID]?.takeIf { it.isNotBlank() }
                )
            }.first()

    suspend fun saveQuickMatchPreferences(qm: com.example.domain.competitive.QuickMatchPreferences) {
        dataStore.edit { prefs ->
            prefs[KEY_QM_GAME_ID] = qm.gameId.stableKey
            prefs[KEY_QM_MODE] = qm.matchMode.name
            prefs[KEY_QM_DIFFICULTY] = qm.aiDifficulty.name
            prefs[KEY_QM_RULESET_ID] = qm.rulesetId.orEmpty()
        }
    }

    suspend fun applyProfileSettings(
        playerId: String,
        theme: ThemePreference,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean,
        language: AppLanguage,
        animationsEnabled: Boolean,
        confirmExitEnabled: Boolean,
        confirmRestartEnabled: Boolean
    ) {
        dataStore.edit { prefs ->
            prefs[KEY_ACTIVE_PLAYER_ID] = playerId
            prefs[KEY_THEME_PREFERENCE] = theme.name
            prefs[KEY_SOUND_ENABLED] = soundEnabled
            prefs[KEY_HAPTICS_ENABLED] = hapticsEnabled
            prefs[KEY_LANGUAGE_CODE] = language.code
            prefs[KEY_ANIMATIONS_ENABLED] = animationsEnabled
            prefs[KEY_CONFIRM_EXIT_ENABLED] = confirmExitEnabled
            prefs[KEY_CONFIRM_RESTART_ENABLED] = confirmRestartEnabled
        }
    }

    val backupPreferences: Flow<com.example.domain.backup.BackupMetaPreferences> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs ->
            com.example.domain.backup.BackupMetaPreferences(
                lastBackupEpochMs = prefs[KEY_LAST_BACKUP_EPOCH_MS],
                lastBackupSizeBytes = prefs[KEY_LAST_BACKUP_SIZE_BYTES] ?: 0L,
                lastBackupSummary = prefs[KEY_LAST_BACKUP_SUMMARY],
                lastBackupFileName = prefs[KEY_LAST_BACKUP_FILE_NAME],
                lastBackupInternalPath = prefs[KEY_LAST_BACKUP_INTERNAL_PATH],
                reminderEnabled = prefs[KEY_BACKUP_REMINDER_ENABLED] ?: false,
                reminderIntervalDays = (prefs[KEY_BACKUP_REMINDER_DAYS] ?: 7).coerceIn(1, 90)
            )
        }

    suspend fun getBackupPreferences(): com.example.domain.backup.BackupMetaPreferences =
        backupPreferences.first()

    suspend fun saveLastBackupRecord(
        epochMs: Long,
        sizeBytes: Long,
        summary: String,
        fileName: String,
        internalPath: String?
    ) {
        dataStore.edit { prefs ->
            prefs[KEY_LAST_BACKUP_EPOCH_MS] = epochMs
            prefs[KEY_LAST_BACKUP_SIZE_BYTES] = sizeBytes
            prefs[KEY_LAST_BACKUP_SUMMARY] = summary
            prefs[KEY_LAST_BACKUP_FILE_NAME] = fileName
            if (internalPath != null) {
                prefs[KEY_LAST_BACKUP_INTERNAL_PATH] = internalPath
            }
        }
    }

    suspend fun saveBackupReminderSettings(enabled: Boolean, intervalDays: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_BACKUP_REMINDER_ENABLED] = enabled
            prefs[KEY_BACKUP_REMINDER_DAYS] = intervalDays.coerceIn(1, 90)
        }
    }

    suspend fun restoreGlobalPreferencesFromBackup(
        userPrefs: UserPreferences,
        tutorialRaw: Map<String, String>,
        quickMatch: com.example.domain.competitive.QuickMatchPreferences
    ) {
        dataStore.edit { prefs ->
            prefs[KEY_ACTIVE_PLAYER_ID] = userPrefs.activePlayerId
            prefs[KEY_THEME_PREFERENCE] = userPrefs.themePreference.name
            prefs[KEY_SOUND_ENABLED] = userPrefs.soundEnabled
            prefs[KEY_SFX_VOLUME] = userPrefs.sfxVolume.coerceIn(0f, 1f)
            prefs[KEY_MUSIC_ENABLED] = userPrefs.musicEnabled
            prefs[KEY_MUSIC_VOLUME] = userPrefs.musicVolume.coerceIn(0f, 1f)
            prefs[KEY_HAPTICS_ENABLED] = userPrefs.hapticsEnabled
            prefs[KEY_LANGUAGE_CODE] = userPrefs.language.code
            prefs[KEY_ANIMATIONS_ENABLED] = userPrefs.animationsEnabled
            prefs[KEY_ANIMATION_INTENSITY] = userPrefs.animationIntensity.name
            prefs[KEY_CONFIRM_EXIT_ENABLED] = userPrefs.confirmExitEnabled
            prefs[KEY_CONFIRM_RESTART_ENABLED] = userPrefs.confirmRestartEnabled
            prefs[KEY_ONBOARDING_COMPLETED] = userPrefs.hasCompletedOnboarding
            prefs[KEY_FAVORITE_GAMES] = userPrefs.favoriteGameIds
            prefs[KEY_QM_GAME_ID] = quickMatch.gameId.stableKey
            prefs[KEY_QM_MODE] = quickMatch.matchMode.name
            prefs[KEY_QM_DIFFICULTY] = quickMatch.aiDifficulty.name
            prefs[KEY_QM_RULESET_ID] = quickMatch.rulesetId.orEmpty()
            tutorialRaw.forEach { (gameKey, encoded) ->
                if (GameId.fromKey(gameKey) != null) {
                    prefs[tutorialKey(gameKey)] = encoded
                }
            }
        }
    }

    // --- Bundle 9: Entitlement cache, Board Theme & Ad Pacing ---

    val cachedEntitlement: Flow<com.example.domain.monetization.CachedEntitlement> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs ->
            val stateName = prefs[KEY_ENTITLEMENT_STATE]
            val parsedState = com.example.domain.monetization.EntitlementState.entries
                .firstOrNull { it.name == stateName }
                ?: com.example.domain.monetization.EntitlementState.FREE
            com.example.domain.monetization.CachedEntitlement(
                state = parsedState,
                productId = prefs[KEY_ENTITLEMENT_PRODUCT_ID]?.takeIf { it.isNotBlank() },
                lastVerifiedEpochMs = prefs[KEY_ENTITLEMENT_VERIFIED_MS] ?: 0L,
                expiryEpochMs = prefs[KEY_ENTITLEMENT_EXPIRY_MS] ?: 0L,
                autoRenewing = prefs[KEY_ENTITLEMENT_AUTO_RENEW] ?: false,
                pendingAcknowledgement = prefs[KEY_ENTITLEMENT_PENDING_ACK] ?: false,
                selectedBoardThemeKey = prefs[KEY_BOARD_THEME]
                    ?: com.example.domain.monetization.BoardTheme.CLASSIC_TEAK.storageKey,
                temporaryThemeUnlockKey = prefs[KEY_TEMP_THEME_KEY]?.takeIf { it.isNotBlank() },
                temporaryThemeUnlockExpiryMs = prefs[KEY_TEMP_THEME_EXPIRY_MS] ?: 0L
            )
        }

    suspend fun getCachedEntitlement(): com.example.domain.monetization.CachedEntitlement =
        cachedEntitlement.first()

    suspend fun saveCachedEntitlement(cached: com.example.domain.monetization.CachedEntitlement) {
        dataStore.edit { prefs ->
            prefs[KEY_ENTITLEMENT_STATE] = cached.state.name
            prefs[KEY_ENTITLEMENT_PRODUCT_ID] = cached.productId.orEmpty()
            prefs[KEY_ENTITLEMENT_VERIFIED_MS] = cached.lastVerifiedEpochMs
            prefs[KEY_ENTITLEMENT_EXPIRY_MS] = cached.expiryEpochMs
            prefs[KEY_ENTITLEMENT_AUTO_RENEW] = cached.autoRenewing
            prefs[KEY_ENTITLEMENT_PENDING_ACK] = cached.pendingAcknowledgement
        }
    }

    suspend fun saveSelectedBoardTheme(themeKey: String) {
        dataStore.edit { prefs -> prefs[KEY_BOARD_THEME] = themeKey }
    }

    suspend fun saveTemporaryThemeUnlock(themeKey: String, expiryEpochMs: Long) {
        dataStore.edit { prefs ->
            prefs[KEY_TEMP_THEME_KEY] = themeKey
            prefs[KEY_TEMP_THEME_EXPIRY_MS] = expiryEpochMs
        }
    }

    suspend fun getLastInterstitialShownEpochMs(): Long =
        dataStore.data.catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .map { it[KEY_LAST_INTERSTITIAL_MS] ?: 0L }
            .first()

    suspend fun setLastInterstitialShownEpochMs(epochMs: Long) {
        dataStore.edit { prefs -> prefs[KEY_LAST_INTERSTITIAL_MS] = epochMs }
    }

    suspend fun getCompletedMatchesSinceInterstitial(): Int =
        dataStore.data.catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .map { it[KEY_MATCHES_SINCE_INTERSTITIAL] ?: 0 }
            .first()

    suspend fun setCompletedMatchesSinceInterstitial(count: Int) {
        dataStore.edit { prefs -> prefs[KEY_MATCHES_SINCE_INTERSTITIAL] = count.coerceAtLeast(0) }
    }

    suspend fun getClaimedRewardIds(): Set<String> =
        dataStore.data.catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .map { it[KEY_CLAIMED_REWARD_IDS] ?: emptySet() }
            .first()

    suspend fun addClaimedRewardId(rewardId: String) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_CLAIMED_REWARD_IDS] ?: emptySet()
            // Keep bounded history so preferences never grow unbounded.
            prefs[KEY_CLAIMED_REWARD_IDS] = (current + rewardId).toList().takeLast(50).toSet()
        }
    }

    companion object {
        const val DEFAULT_PLAYER_ID = "local_player_primary"
        private val KEY_ACTIVE_PLAYER_ID = stringPreferencesKey("active_player_id")
        private val KEY_THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        private val KEY_SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        private val KEY_SFX_VOLUME = floatPreferencesKey("sfx_volume")
        private val KEY_MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        private val KEY_MUSIC_VOLUME = floatPreferencesKey("music_volume")
        private val KEY_HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        private val KEY_LANGUAGE_CODE = stringPreferencesKey("language_code")
        private val KEY_ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        private val KEY_ANIMATION_INTENSITY = stringPreferencesKey("animation_intensity")
        private val KEY_CONFIRM_EXIT_ENABLED = booleanPreferencesKey("confirm_exit_enabled")
        private val KEY_CONFIRM_RESTART_ENABLED = booleanPreferencesKey("confirm_restart_enabled")
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        private val KEY_FAVORITE_GAMES = stringSetPreferencesKey("favorite_game_ids")
        private val KEY_QM_GAME_ID = stringPreferencesKey("quick_match_game_id")
        private val KEY_QM_MODE = stringPreferencesKey("quick_match_mode")
        private val KEY_QM_DIFFICULTY = stringPreferencesKey("quick_match_difficulty")
        private val KEY_QM_RULESET_ID = stringPreferencesKey("quick_match_ruleset_id")
        private val KEY_LAST_BACKUP_EPOCH_MS = longPreferencesKey("last_backup_epoch_ms")
        private val KEY_LAST_BACKUP_SIZE_BYTES = longPreferencesKey("last_backup_size_bytes")
        private val KEY_LAST_BACKUP_SUMMARY = stringPreferencesKey("last_backup_summary")
        private val KEY_LAST_BACKUP_FILE_NAME = stringPreferencesKey("last_backup_file_name")
        private val KEY_LAST_BACKUP_INTERNAL_PATH = stringPreferencesKey("last_backup_internal_path")
        private val KEY_BACKUP_REMINDER_ENABLED = booleanPreferencesKey("backup_reminder_enabled")
        private val KEY_BACKUP_REMINDER_DAYS = intPreferencesKey("backup_reminder_days")
        private val KEY_ENTITLEMENT_STATE = stringPreferencesKey("b9_entitlement_state")
        private val KEY_ENTITLEMENT_PRODUCT_ID = stringPreferencesKey("b9_entitlement_product_id")
        private val KEY_ENTITLEMENT_VERIFIED_MS = longPreferencesKey("b9_entitlement_verified_ms")
        private val KEY_ENTITLEMENT_EXPIRY_MS = longPreferencesKey("b9_entitlement_expiry_ms")
        private val KEY_ENTITLEMENT_AUTO_RENEW = booleanPreferencesKey("b9_entitlement_auto_renew")
        private val KEY_ENTITLEMENT_PENDING_ACK = booleanPreferencesKey("b9_entitlement_pending_ack")
        private val KEY_BOARD_THEME = stringPreferencesKey("b9_selected_board_theme")
        private val KEY_TEMP_THEME_KEY = stringPreferencesKey("b9_temp_theme_unlock_key")
        private val KEY_TEMP_THEME_EXPIRY_MS = longPreferencesKey("b9_temp_theme_unlock_expiry_ms")
        private val KEY_LAST_INTERSTITIAL_MS = longPreferencesKey("b9_last_interstitial_ms")
        private val KEY_MATCHES_SINCE_INTERSTITIAL = intPreferencesKey("b9_matches_since_interstitial")
        private val KEY_CLAIMED_REWARD_IDS = stringSetPreferencesKey("b9_claimed_reward_ids")
        private fun tutorialKey(gameIdKey: String) = stringPreferencesKey("tutorial_progress_$gameIdKey")
    }
}
