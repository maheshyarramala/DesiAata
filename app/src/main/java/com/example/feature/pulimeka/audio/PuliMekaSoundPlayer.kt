package com.example.feature.pulimeka.audio

import com.example.core.audio.DesiAataSoundEngine
import com.example.core.audio.DesiSoundEffect
import javax.inject.Inject
import javax.inject.Singleton

enum class PuliMekaSoundEffect {
    MOVE,
    PLACE_GOAT,
    CAPTURE,
    INVALID_MOVE,
    VICTORY,
    SELECT,
    DICE_ROLL,
    COWRIE_TOSS,
    TURN_CHANGE,
    AI_TURN,
    DEFEAT
}

/**
 * Compatibility bridge delegating legacy Puli Meka & Traditional game sound calls
 * to the centralized Bundle 6 [DesiAataSoundEngine].
 */
@Singleton
class PuliMekaSoundPlayer @Inject constructor(
    private val soundEngine: DesiAataSoundEngine
) {
    fun play(effect: PuliMekaSoundEffect, enabled: Boolean) {
        val mapped = when (effect) {
            PuliMekaSoundEffect.MOVE -> DesiSoundEffect.PIECE_MOVE
            PuliMekaSoundEffect.PLACE_GOAT -> DesiSoundEffect.TOKEN_PLACEMENT
            PuliMekaSoundEffect.CAPTURE -> DesiSoundEffect.CAPTURE
            PuliMekaSoundEffect.INVALID_MOVE -> DesiSoundEffect.INVALID_MOVE
            PuliMekaSoundEffect.VICTORY -> DesiSoundEffect.MATCH_VICTORY
            PuliMekaSoundEffect.SELECT -> DesiSoundEffect.PIECE_SELECT
            PuliMekaSoundEffect.DICE_ROLL -> DesiSoundEffect.DICE_ROLL
            PuliMekaSoundEffect.COWRIE_TOSS -> DesiSoundEffect.COWRIE_RESULT
            PuliMekaSoundEffect.TURN_CHANGE -> DesiSoundEffect.TURN_CHANGE
            PuliMekaSoundEffect.AI_TURN -> DesiSoundEffect.AI_TURN
            PuliMekaSoundEffect.DEFEAT -> DesiSoundEffect.MATCH_DEFEAT
        }
        soundEngine.play(mapped, overrideEnabled = enabled && soundEngine.sfxEnabled)
    }

    fun release() {
        // SoundEngine lifecycle is managed at singleton scope.
    }
}
