package com.example.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import com.example.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Complete offline sound effect catalog for DesiAata.
 * All audio assets under res/raw/ are original procedural WAV files bundled locally.
 */
enum class DesiSoundEffect(val rawResId: Int) {
    BUTTON_TAP(R.raw.sfx_tap),
    PIECE_SELECT(R.raw.sfx_select),
    PIECE_MOVE(R.raw.sfx_move),
    TOKEN_PLACEMENT(R.raw.sfx_place),
    DICE_ROLL(R.raw.sfx_dice_roll),
    COWRIE_RESULT(R.raw.sfx_cowrie_toss),
    CAPTURE(R.raw.sfx_capture),
    INVALID_MOVE(R.raw.sfx_invalid),
    TURN_CHANGE(R.raw.sfx_turn_change),
    AI_TURN(R.raw.sfx_ai_turn),
    ACHIEVEMENT_UNLOCKED(R.raw.sfx_achievement),
    MATCH_VICTORY(R.raw.sfx_victory),
    MATCH_DEFEAT(R.raw.sfx_defeat)
}

/**
 * Centralized offline audio manager supporting:
 * - Separate SFX enabled/volume controls
 * - Background music architecture (enabled/volume, lifecycle pause/resume, Android AudioFocus)
 * - No automatic audio playback on launch
 */
@Singleton
class DesiAataSoundEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var soundPool: SoundPool? = null
    private val soundIds = mutableMapOf<DesiSoundEffect, Int>()
    private var focusRequest: AudioFocusRequest? = null
    private var isForeground: Boolean = true

    @Volatile
    var sfxEnabled: Boolean = true

    @Volatile
    var sfxVolume: Float = 0.75f

    @Volatile
    var musicEnabled: Boolean = false

    @Volatile
    var musicVolume: Float = 0.35f

    private val audioManager: AudioManager?
        get() = runCatching {
            context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        }.getOrNull()

    private fun ensureLoaded() {
        if (soundPool != null) return
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(attrs)
                .build()
            DesiSoundEffect.entries.forEach { effect ->
                soundIds[effect] = pool.load(context, effect.rawResId, 1)
            }
            soundPool = pool
        }
    }

    fun applySettings(
        sfxEnabled: Boolean,
        sfxVolume: Float,
        musicEnabled: Boolean,
        musicVolume: Float
    ) {
        this.sfxEnabled = sfxEnabled
        this.sfxVolume = sfxVolume.coerceIn(0f, 1f)
        this.musicEnabled = musicEnabled
        this.musicVolume = musicVolume.coerceIn(0f, 1f)
        if (!musicEnabled) {
            pauseMusicForLifecycleOrFocus()
        }
    }

    fun play(effect: DesiSoundEffect, overrideEnabled: Boolean? = null) {
        val allowed = overrideEnabled ?: sfxEnabled
        if (!allowed || !isForeground || sfxVolume <= 0.01f) return
        runCatching {
            ensureLoaded()
            val id = soundIds[effect] ?: return
            if (id != 0) {
                val vol = sfxVolume.coerceIn(0f, 1f)
                soundPool?.play(id, vol, vol, 1, 0, 1.0f)
            }
        }
    }

    fun onAppForeground() {
        isForeground = true
        if (musicEnabled && musicVolume > 0.01f) {
            requestAudioFocusForAmbientMusic()
        }
    }

    fun onAppBackground() {
        isForeground = false
        pauseMusicForLifecycleOrFocus()
    }

    /**
     * Requests transient-may-duck audio focus when optional background music is enabled.
     * No bundled music track is auto-played to respect user silence and copyright policy;
     * this architecture is ready for any future licensed instrumental loop dropped into res/raw.
     */
    private fun requestAudioFocusForAmbientMusic(): Boolean {
        val manager = audioManager ?: return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setOnAudioFocusChangeListener { change ->
                        if (change == AudioManager.AUDIOFOCUS_LOSS ||
                            change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
                        ) {
                            pauseMusicForLifecycleOrFocus()
                        }
                    }
                    .build()
                    .also { focusRequest = it }
                manager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                manager.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        }.getOrDefault(false)
    }

    private fun pauseMusicForLifecycleOrFocus() {
        runCatching {
            val manager = audioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { manager.abandonAudioFocusRequest(it) }
            }
        }
    }

    fun release() {
        pauseMusicForLifecycleOrFocus()
        runCatching { soundPool?.release() }
        soundPool = null
        soundIds.clear()
    }
}
