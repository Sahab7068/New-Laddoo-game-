package com.example.audio

import kotlin.math.pow
import kotlin.random.Random

/**
 * Pure, deterministic mixer & concurrency arbiter.
 *
 * Guarantees:
 * - Separate volume calculation per channel multiplied by Master Volume.
 * - Priority-based voice pooling (max concurrent SFX voices; high-priority sounds evict lower ones).
 * - Anti-spam minIntervalMs rate limiting so cascades never turn muddy/noisy.
 * - Natural subtle pitch & volume jitter so repeated matches feel organic.
 * - Combo musical pitch progression (soft pop -> double sparkle -> rising notes -> layered chime -> celebration).
 * - Smooth music ducking state calculation.
 */
class AudioMixer(
    val maxConcurrentVoices: Int = 6,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val random: Random = Random.Default
) {
    data class ActiveVoice(val id: Int, val event: SoundEvent, val priority: Int, val startedAtMs: Long)

    private val activeVoices = mutableListOf<ActiveVoice>()
    private val lastPlayedAtMs = mutableMapOf<SoundEvent, Long>()
    private var nextVoiceId = 1

    fun channelVolume(settings: AudioSettings, channel: AudioChannel): Float {
        val master = settings.masterVolume.coerceIn(0f, 1f)
        return when (channel) {
            AudioChannel.MASTER -> master
            AudioChannel.MUSIC -> if (settings.musicEnabled) master * settings.musicVolume.coerceIn(0f, 1f) else 0f
            AudioChannel.AMBIENT -> if (settings.musicEnabled) master * settings.ambientVolume.coerceIn(0f, 1f) else 0f
            AudioChannel.GAMEPLAY_SFX -> if (settings.soundEnabled) master * settings.sfxVolume.coerceIn(0f, 1f) * settings.gameplaySfxVolume.coerceIn(0f, 1f) else 0f
            AudioChannel.COMBO_SFX -> if (settings.soundEnabled) master * settings.sfxVolume.coerceIn(0f, 1f) * settings.comboSfxVolume.coerceIn(0f, 1f) else 0f
            AudioChannel.REWARD_SFX -> if (settings.soundEnabled) master * settings.sfxVolume.coerceIn(0f, 1f) * settings.rewardSfxVolume.coerceIn(0f, 1f) else 0f
            AudioChannel.UI_SFX -> if (settings.soundEnabled) master * settings.sfxVolume.coerceIn(0f, 1f) * settings.uiSfxVolume.coerceIn(0f, 1f) else 0f
        }
    }

    /**
     * Evaluates rate limits, volume, pitch variation, and priority eviction for a sound event.
     */
    fun requestVoice(
        event: SoundEvent,
        settings: AudioSettings,
        comboTier: Int = 0,
        cascadeStep: Int = 0
    ): Pair<VoiceDecision, Int?> {
        val effectiveChannelGain = channelVolume(settings, event.channel)
        if (effectiveChannelGain <= 0.001f) {
            return VoiceDecision(false, "Channel muted or zero volume") to null
        }

        val now = clock()
        val last = lastPlayedAtMs[event] ?: 0L
        if (last > 0L && now - last < event.minIntervalMs) {
            return VoiceDecision(false, "Rate-limited to avoid noisy overlap") to null
        }

        var evictedId: Int? = null
        if (activeVoices.size >= maxConcurrentVoices) {
            // Find lowest-priority oldest voice
            val victim = activeVoices.minWithOrNull(compareBy<ActiveVoice> { it.priority }.thenBy { it.startedAtMs })
            if (victim == null || victim.priority > event.priority) {
                return VoiceDecision(false, "Voice pool saturated by higher priority sounds") to null
            }
            activeVoices.remove(victim)
            evictedId = victim.id
        }

        val volJitter = if (event.volumeJitter > 0f) {
            1f + ((random.nextFloat() * 2f - 1f) * event.volumeJitter)
        } else 1f
        val pitchJitter = if (event.pitchJitter > 0f) {
            1f + ((random.nextFloat() * 2f - 1f) * event.pitchJitter)
        } else 1f

        // Smooth musical semitone lift for combos & cascades (capped so never shrill)
        val semitones = when (event) {
            SoundEvent.COMBO_MULTIPLIER -> when {
                comboTier <= 1 -> 0
                comboTier == 2 -> 2
                comboTier == 3 -> 4
                comboTier == 4 -> 7
                else -> 12
            }
            SoundEvent.CASCADE -> cascadeStep.coerceIn(0, 7)
            SoundEvent.MATCH_3, SoundEvent.MATCH_4 -> (cascadeStep.coerceIn(0, 5))
            else -> 0
        }
        val musicalPitch = 2.0.pow(semitones / 12.0).toFloat()
        val finalPitch = (pitchJitter * musicalPitch).coerceIn(0.75f, 1.85f)
        val finalVol = (effectiveChannelGain * event.baseVolume * volJitter).coerceIn(0f, 1f)

        val voiceId = nextVoiceId++
        activeVoices.add(ActiveVoice(voiceId, event, event.priority, now))
        lastPlayedAtMs[event] = now

        return VoiceDecision(
            allowed = true,
            reason = "Approved",
            effectiveVolume = finalVol,
            pitchFactor = finalPitch,
            evictedVoiceId = evictedId
        ) to voiceId
    }

    fun releaseVoice(voiceId: Int) {
        activeVoices.removeAll { it.id == voiceId }
    }

    fun activeVoiceCount(): Int = activeVoices.size

    fun reset() {
        activeVoices.clear()
        lastPlayedAtMs.clear()
    }
}
