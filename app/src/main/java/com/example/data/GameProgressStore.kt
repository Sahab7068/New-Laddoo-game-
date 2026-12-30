package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ads.AudienceMode
import com.example.audio.AudioSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.laddooDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "laddoo_blast_progress"
)

data class SavedProgress(
    val coins: Int = 200,
    val hammers: Int = 3,
    val eventPoints: Int = 0,
    val highestUnlockedLevel: Int = 1,
    val levelStars: Map<Int, Int> = emptyMap(),
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val masterVolume: Float = 0.9f,
    val musicVolume: Float = 0.55f,
    val sfxVolume: Float = 0.88f,
    val ambientVolume: Float = 0.32f,
    val lastDailyRewardDay: Long = 0L,
    val audienceMode: AudienceMode = AudienceMode.GENERAL,
    val totalCompletedLevels: Int = 0,
    val lastInterstitialAtMs: Long = 0L,
    val lastAppOpenAtMs: Long = 0L,
    val completedAtLastInterstitial: Int = 0
) {
    fun toAudioSettings(): AudioSettings = AudioSettings(
        masterVolume = masterVolume,
        musicVolume = musicVolume,
        sfxVolume = sfxVolume,
        ambientVolume = ambientVolume,
        soundEnabled = soundEnabled,
        musicEnabled = musicEnabled,
        hapticsEnabled = hapticsEnabled
    )
}

class GameProgressStore(private val context: Context) {

    private object Keys {
        val COINS = intPreferencesKey("coins")
        val HAMMERS = intPreferencesKey("hammers")
        val EVENT_POINTS = intPreferencesKey("event_points")
        val HIGHEST_LEVEL = intPreferencesKey("highest_level")
        val LEVEL_STARS = stringPreferencesKey("level_stars_csv")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val MASTER_VOLUME = floatPreferencesKey("master_volume")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val AMBIENT_VOLUME = floatPreferencesKey("ambient_volume")
        val LAST_DAILY_REWARD_DAY = longPreferencesKey("last_daily_reward_day")
        val AUDIENCE_MODE = stringPreferencesKey("audience_mode")
        val TOTAL_COMPLETED = intPreferencesKey("total_completed_levels")
        val LAST_INTERSTITIAL_AT = longPreferencesKey("last_interstitial_at_ms")
        val LAST_APP_OPEN_AT = longPreferencesKey("last_app_open_at_ms")
        val COMPLETED_AT_LAST_INTERSTITIAL = intPreferencesKey("completed_at_last_interstitial")
    }

    val progress: Flow<SavedProgress> = context.laddooDataStore.data.map { prefs ->
        val mode = prefs[Keys.AUDIENCE_MODE]?.let { raw ->
            runCatching { AudienceMode.valueOf(raw) }.getOrNull()
        } ?: AudienceMode.GENERAL
        SavedProgress(
            coins = prefs[Keys.COINS] ?: 200,
            hammers = prefs[Keys.HAMMERS] ?: 3,
            eventPoints = prefs[Keys.EVENT_POINTS] ?: 0,
            highestUnlockedLevel = prefs[Keys.HIGHEST_LEVEL] ?: 1,
            levelStars = parseStarsCsv(prefs[Keys.LEVEL_STARS].orEmpty()),
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            masterVolume = prefs[Keys.MASTER_VOLUME] ?: 0.9f,
            musicVolume = prefs[Keys.MUSIC_VOLUME] ?: 0.55f,
            sfxVolume = prefs[Keys.SFX_VOLUME] ?: 0.88f,
            ambientVolume = prefs[Keys.AMBIENT_VOLUME] ?: 0.32f,
            lastDailyRewardDay = prefs[Keys.LAST_DAILY_REWARD_DAY] ?: 0L,
            audienceMode = mode,
            totalCompletedLevels = prefs[Keys.TOTAL_COMPLETED] ?: 0,
            lastInterstitialAtMs = prefs[Keys.LAST_INTERSTITIAL_AT] ?: 0L,
            lastAppOpenAtMs = prefs[Keys.LAST_APP_OPEN_AT] ?: 0L,
            completedAtLastInterstitial = prefs[Keys.COMPLETED_AT_LAST_INTERSTITIAL] ?: 0
        )
    }

    suspend fun recordLevelWin(
        levelNumber: Int,
        stars: Int,
        coinsEarned: Int,
        isBonusChallenge: Boolean
    ) {
        context.laddooDataStore.edit { prefs ->
            val currentCoins = prefs[Keys.COINS] ?: 200
            prefs[Keys.COINS] = currentCoins + coinsEarned
            if (!isBonusChallenge) {
                val map = parseStarsCsv(prefs[Keys.LEVEL_STARS].orEmpty()).toMutableMap()
                val prev = map[levelNumber] ?: 0
                if (stars > prev) map[levelNumber] = stars
                prefs[Keys.LEVEL_STARS] = toStarsCsv(map)

                val highest = prefs[Keys.HIGHEST_LEVEL] ?: 1
                if (levelNumber >= highest && levelNumber < 15) {
                    prefs[Keys.HIGHEST_LEVEL] = levelNumber + 1
                }
            }
        }
    }

    suspend fun grantBonusReward(coins: Int, hammers: Int, eventPoints: Int) {
        context.laddooDataStore.edit { prefs ->
            prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 200) + coins
            prefs[Keys.HAMMERS] = (prefs[Keys.HAMMERS] ?: 3) + hammers
            prefs[Keys.EVENT_POINTS] = (prefs[Keys.EVENT_POINTS] ?: 0) + eventPoints
        }
    }

    suspend fun claimDailyReward(todayEpochDay: Long, coins: Int = 100, hammers: Int = 1): Boolean {
        var claimed = false
        context.laddooDataStore.edit { prefs ->
            val last = prefs[Keys.LAST_DAILY_REWARD_DAY] ?: 0L
            if (last < todayEpochDay) {
                prefs[Keys.LAST_DAILY_REWARD_DAY] = todayEpochDay
                prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 200) + coins
                prefs[Keys.HAMMERS] = (prefs[Keys.HAMMERS] ?: 3) + hammers
                claimed = true
            }
        }
        return claimed
    }

    suspend fun consumeHammer(): Boolean {
        var used = false
        context.laddooDataStore.edit { prefs ->
            val count = prefs[Keys.HAMMERS] ?: 3
            if (count > 0) {
                prefs[Keys.HAMMERS] = count - 1
                used = true
            }
        }
        return used
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.laddooDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.laddooDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.laddooDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun saveAudioSettings(settings: AudioSettings) {
        context.laddooDataStore.edit { prefs ->
            prefs[Keys.MASTER_VOLUME] = settings.masterVolume.coerceIn(0f, 1f)
            prefs[Keys.MUSIC_VOLUME] = settings.musicVolume.coerceIn(0f, 1f)
            prefs[Keys.SFX_VOLUME] = settings.sfxVolume.coerceIn(0f, 1f)
            prefs[Keys.AMBIENT_VOLUME] = settings.ambientVolume.coerceIn(0f, 1f)
            prefs[Keys.SOUND_ENABLED] = settings.soundEnabled
            prefs[Keys.MUSIC_ENABLED] = settings.musicEnabled
            prefs[Keys.HAPTICS_ENABLED] = settings.hapticsEnabled
        }
    }

    suspend fun setAudienceMode(mode: AudienceMode) {
        context.laddooDataStore.edit { it[Keys.AUDIENCE_MODE] = mode.name }
    }

    suspend fun saveAdFrequency(
        totalCompleted: Int,
        lastInterstitialAt: Long,
        lastAppOpenAt: Long,
        completedAtLastInterstitial: Int
    ) {
        context.laddooDataStore.edit { prefs ->
            prefs[Keys.TOTAL_COMPLETED] = totalCompleted
            prefs[Keys.LAST_INTERSTITIAL_AT] = lastInterstitialAt
            prefs[Keys.LAST_APP_OPEN_AT] = lastAppOpenAt
            prefs[Keys.COMPLETED_AT_LAST_INTERSTITIAL] = completedAtLastInterstitial
        }
    }

    private fun parseStarsCsv(raw: String): Map<Int, Int> {
        if (raw.isBlank()) return emptyMap()
        return raw.split(",")
            .mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) {
                    val lvl = parts[0].toIntOrNull()
                    val s = parts[1].toIntOrNull()
                    if (lvl != null && s != null) lvl to s else null
                } else null
            }.toMap()
    }

    private fun toStarsCsv(map: Map<Int, Int>): String {
        return map.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }
    }
}
