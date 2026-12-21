package com.example.core.model

enum class ThemePreference(val displayName: String) {
    DARK("Royal Navy (Dark)"),
    LIGHT("Warm Ivory (Light)"),
    SYSTEM("Follow System");

    companion object {
        fun fromName(name: String?): ThemePreference =
            entries.firstOrNull { it.name == name } ?: DARK
    }
}

enum class AppLanguage(
    val code: String,
    val displayName: String,
    val isActiveInBundle1: Boolean
) {
    ENGLISH("en", "English", true),
    TELUGU("te", "తెలుగు (Planned)", false),
    HINDI("hi", "हिन्दी (Planned)", false),
    TAMIL("ta", "தமிழ் (Planned)", false),
    KANNADA("kn", "ಕನ್ನಡ (Planned)", false);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class PlayerAvatar(val id: String, val displayName: String) {
    TIGER_CREST("tiger_crest", "Tiger Crest"),
    ROYAL_ELEPHANT("royal_elephant", "Royal Elephant"),
    LOTUS_SEAL("lotus_seal", "Lotus Seal"),
    PEACOCK_CROWN("peacock_crown", "Peacock Crown"),
    CHAKRA_SHIELD("chakra_shield", "Chakra Shield"),
    WOODEN_DIE("wooden_die", "Carved Die"),
    COWRIE_SHELL("cowrie_shell", "Cowrie Shell"),
    TEMPLE_ARCH("temple_arch", "Temple Arch");

    companion object {
        fun fromId(id: String?): PlayerAvatar =
            entries.firstOrNull { it.id == id } ?: TIGER_CREST
    }
}

enum class DeleteProfileMode {
    ANONYMIZE_HISTORY,
    DELETE_WITH_HISTORY
}

data class PlayerProfile(
    val playerId: String,
    val nickname: String,
    val avatar: PlayerAvatar,
    val preferredColorToken: String = "AMBER_GOLD",
    val isGuest: Boolean = false,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

data class UserPreferences(
    val activePlayerId: String,
    val themePreference: ThemePreference,
    val soundEnabled: Boolean,
    val hapticsEnabled: Boolean,
    val language: AppLanguage,
    val animationsEnabled: Boolean = true,
    val animationIntensity: com.example.core.animation.AnimationIntensity = com.example.core.animation.AnimationIntensity.STANDARD,
    val confirmExitEnabled: Boolean = true,
    val confirmRestartEnabled: Boolean = true,
    val sfxVolume: Float = 0.75f,
    val musicEnabled: Boolean = false,
    val musicVolume: Float = 0.35f,
    val hasCompletedOnboarding: Boolean = false,
    val favoriteGameIds: Set<String> = emptySet()
)
