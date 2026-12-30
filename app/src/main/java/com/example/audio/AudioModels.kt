package com.example.audio

/**
 * Separate mixer channels required by the Laddoo Blast professional audio engine.
 */
enum class AudioChannel(val displayName: String) {
    MASTER("Master Volume"),
    MUSIC("Background Music"),
    GAMEPLAY_SFX("Gameplay SFX"),
    COMBO_SFX("Combo SFX"),
    REWARD_SFX("Reward SFX"),
    UI_SFX("UI SFX"),
    AMBIENT("Ambient Audio")
}

/**
 * All 25 distinct sound events — every single one synthesizes its own unique clip.
 */
enum class SoundEvent(
    val channel: AudioChannel,
    val priority: Int,         // 1 (lowest) .. 10 (critical — never dropped)
    val minIntervalMs: Long,   // anti-spam rate limit
    val baseVolume: Float,
    val pitchJitter: Float = 0.0f,
    val volumeJitter: Float = 0.0f,
    val triggersDucking: Boolean = false
) {
    // Lifecycle & UI
    GAME_LAUNCH(AudioChannel.UI_SFX, priority = 8, minIntervalMs = 500, baseVolume = 0.85f, triggersDucking = true),
    BUTTON_TAP(AudioChannel.UI_SFX, priority = 2, minIntervalMs = 45, baseVolume = 0.55f, pitchJitter = 0.03f, volumeJitter = 0.05f),
    PAUSE(AudioChannel.UI_SFX, priority = 6, minIntervalMs = 120, baseVolume = 0.65f),
    RESUME(AudioChannel.UI_SFX, priority = 6, minIntervalMs = 120, baseVolume = 0.65f),

    // Tile interactions
    TILE_SELECT(AudioChannel.GAMEPLAY_SFX, priority = 3, minIntervalMs = 50, baseVolume = 0.55f, pitchJitter = 0.04f, volumeJitter = 0.06f),
    TILE_SWAP(AudioChannel.GAMEPLAY_SFX, priority = 4, minIntervalMs = 60, baseVolume = 0.65f, pitchJitter = 0.03f, volumeJitter = 0.05f),
    INVALID_SWAP(AudioChannel.GAMEPLAY_SFX, priority = 5, minIntervalMs = 90, baseVolume = 0.68f, pitchJitter = 0.02f),

    // Match tiers
    MATCH_3(AudioChannel.GAMEPLAY_SFX, priority = 6, minIntervalMs = 70, baseVolume = 0.78f, pitchJitter = 0.025f, volumeJitter = 0.05f),
    MATCH_4(AudioChannel.GAMEPLAY_SFX, priority = 7, minIntervalMs = 70, baseVolume = 0.86f, pitchJitter = 0.02f, volumeJitter = 0.04f),
    MATCH_5(AudioChannel.GAMEPLAY_SFX, priority = 9, minIntervalMs = 90, baseVolume = 0.94f, triggersDucking = true),
    SPECIAL_CREATE(AudioChannel.GAMEPLAY_SFX, priority = 8, minIntervalMs = 90, baseVolume = 0.85f),

    // Special explosions & boosters
    LADDOO_EXPLOSION(AudioChannel.GAMEPLAY_SFX, priority = 9, minIntervalMs = 90, baseVolume = 0.92f, pitchJitter = 0.02f, triggersDucking = true),
    RAINBOW_EXPLOSION(AudioChannel.GAMEPLAY_SFX, priority = 10, minIntervalMs = 100, baseVolume = 0.96f, triggersDucking = true),
    ROCKET_ACTIVATE(AudioChannel.GAMEPLAY_SFX, priority = 8, minIntervalMs = 80, baseVolume = 0.88f, pitchJitter = 0.02f),
    HAMMER_ACTIVATE(AudioChannel.GAMEPLAY_SFX, priority = 8, minIntervalMs = 90, baseVolume = 0.9f),

    // Cascades & combos
    CASCADE(AudioChannel.COMBO_SFX, priority = 6, minIntervalMs = 90, baseVolume = 0.7f, pitchJitter = 0.015f),
    COMBO_MULTIPLIER(AudioChannel.COMBO_SFX, priority = 8, minIntervalMs = 95, baseVolume = 0.85f),
    SCORE_INCREASE(AudioChannel.COMBO_SFX, priority = 1, minIntervalMs = 140, baseVolume = 0.36f, pitchJitter = 0.04f),

    // Rewards & progression
    COIN_COLLECT(AudioChannel.REWARD_SFX, priority = 6, minIntervalMs = 60, baseVolume = 0.76f, pitchJitter = 0.03f),
    STAR_COLLECT(AudioChannel.REWARD_SFX, priority = 8, minIntervalMs = 110, baseVolume = 0.86f),
    BOOSTER_COLLECT(AudioChannel.REWARD_SFX, priority = 8, minIntervalMs = 110, baseVolume = 0.86f),
    LEVEL_COMPLETED(AudioChannel.REWARD_SFX, priority = 10, minIntervalMs = 400, baseVolume = 0.96f, triggersDucking = true),
    LEVEL_FAILED(AudioChannel.REWARD_SFX, priority = 10, minIntervalMs = 400, baseVolume = 0.86f, triggersDucking = true),
    REWARD_CHEST(AudioChannel.REWARD_SFX, priority = 10, minIntervalMs = 250, baseVolume = 0.94f, triggersDucking = true),
    DAILY_REWARD(AudioChannel.REWARD_SFX, priority = 10, minIntervalMs = 250, baseVolume = 0.94f, triggersDucking = true)
}

/**
 * Six distinct original Indian-inspired seamless looping background music compositions.
 */
enum class MusicTrack(val displayName: String, val bpm: Int) {
    MAIN_MENU("Courtyard Welcome", bpm = 96),
    NORMAL_GAMEPLAY("Sweet Breeze", bpm = 112),
    DIFFICULT_LEVELS("Festive Pulse", bpm = 128),
    SPECIAL_EVENTS("Grand Thali Fair", bpm = 122),
    VICTORY("Utsav Celebration", bpm = 118),
    GAME_OVER("Evening Glow", bpm = 76)
}

enum class AmbientTrack(val displayName: String) {
    COURTYARD_BREEZE("Courtyard Chimes & Breeze")
}

data class AudioSettings(
    val masterVolume: Float = 0.9f,
    val musicVolume: Float = 0.55f,
    val sfxVolume: Float = 0.88f,
    val gameplaySfxVolume: Float = 0.95f,
    val comboSfxVolume: Float = 0.9f,
    val rewardSfxVolume: Float = 0.95f,
    val uiSfxVolume: Float = 0.8f,
    val ambientVolume: Float = 0.32f,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
)

/**
 * Pure, testable decision snapshot returned by AudioMixer before playback.
 */
data class VoiceDecision(
    val allowed: Boolean,
    val reason: String,
    val effectiveVolume: Float = 0f,
    val pitchFactor: Float = 1f,
    val evictedVoiceId: Int? = null
)
