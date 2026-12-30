package com.example.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Original, professionally mixed PCM audio synthesizer for Laddoo Blast.
 *
 * Every single one of the 25 SoundEvents, 6 MusicTracks, and the Ambient courtyard bed
 * has its own distinct harmonic synthesis recipe inspired by warm Indian casual puzzle audio
 * (plucked santoor/sitar-like tones, soft tabla/dholak percussion, tanpura drone, crisp sparkles).
 * Soft tanh limiting keeps every clip comfortable and free of harsh clipping.
 */
object SoundSynthesizer {
    const val SAMPLE_RATE = 22_050

    fun synthesizeSfx(event: SoundEvent, comboTier: Int = 1): ShortArray {
        val raw: FloatArray = when (event) {
            SoundEvent.GAME_LAUNCH -> makeChordSweep(listOf(293.66, 440.0, 587.33, 739.99), 65, 380, warm = true)
            SoundEvent.BUTTON_TAP -> makePop(660.0, 880.0, 38, noiseMix = 0.08)
            SoundEvent.PAUSE -> makePitchGlide(520.0, 310.0, 125)
            SoundEvent.RESUME -> makePitchGlide(330.0, 560.0, 125)

            SoundEvent.TILE_SELECT -> makePop(540.0, 720.0, 48, noiseMix = 0.06)
            SoundEvent.TILE_SWAP -> makeBubbleWhoosh(290.0, 540.0, 105)
            SoundEvent.INVALID_SWAP -> makeDoubleBoing()

            SoundEvent.MATCH_3 -> makeMatch3PopSparkle()
            SoundEvent.MATCH_4 -> makeMatch4PopChime()
            SoundEvent.MATCH_5 -> makeMatch5MagicalAccent()
            SoundEvent.SPECIAL_CREATE -> makeShimmerArpeggio(listOf(587.33, 783.99, 987.77, 1174.66), 45, 220)

            SoundEvent.LADDOO_EXPLOSION -> makeWarmThaliExplosion()
            SoundEvent.RAINBOW_EXPLOSION -> makeRainbowBurst()
            SoundEvent.ROCKET_ACTIVATE -> makeRocketSwipe()
            SoundEvent.HAMMER_ACTIVATE -> makeHammerCrunch()

            SoundEvent.CASCADE -> makeCascadeChime()
            SoundEvent.COMBO_MULTIPLIER -> makeComboTierSound(comboTier)
            SoundEvent.SCORE_INCREASE -> makePop(880.0, 1120.0, 42, noiseMix = 0.04)

            SoundEvent.COIN_COLLECT -> makeCoinClink()
            SoundEvent.STAR_COLLECT -> makeStarChime()
            SoundEvent.BOOSTER_COLLECT -> makeChordSweep(listOf(523.25, 659.25, 783.99), 50, 260, warm = false)
            SoundEvent.LEVEL_COMPLETED -> makeVictoryFanfare()
            SoundEvent.LEVEL_FAILED -> makeGentleFail()
            SoundEvent.REWARD_CHEST -> makeChestReveal()
            SoundEvent.DAILY_REWARD -> makeDailyRewardFanfare()
        }
        return softLimitToPcm(raw, peakTarget = 0.82f)
    }

    /**
     * Synthesizes a seamless looping Indian-inspired music bed (~6–8 seconds per track).
     */
    fun synthesizeMusicLoop(track: MusicTrack): ShortArray {
        val beatSec = 60.0 / track.bpm
        val beatsPerLoop = when (track) {
            MusicTrack.VICTORY, MusicTrack.GAME_OVER -> 8
            else -> 16
        }
        val durationSec = beatSec * beatsPerLoop
        val total = (SAMPLE_RATE * durationSec).toInt()
        val mix = FloatArray(total)

        // Raag Yaman / Bilawal / Bhupali inspired friendly scales (Hz)
        val melody: List<Pair<Int, Double>>
        val droneRoot: Double
        val includePercussion: Boolean
        val percussionAccent: Float

        when (track) {
            MusicTrack.MAIN_MENU -> {
                droneRoot = 146.83 // D3 tanpura
                melody = listOf(
                    0 to 293.66, 2 to 369.99, 4 to 440.0, 6 to 369.99,
                    8 to 493.88, 10 to 440.0, 12 to 369.99, 14 to 329.63
                )
                includePercussion = true
                percussionAccent = 0.22f
            }
            MusicTrack.NORMAL_GAMEPLAY -> {
                droneRoot = 130.81 // C3
                melody = listOf(
                    0 to 261.63, 1 to 329.63, 2 to 392.0, 4 to 440.0, 6 to 392.0,
                    8 to 523.25, 9 to 493.88, 10 to 440.0, 12 to 392.0, 14 to 329.63
                )
                includePercussion = true
                percussionAccent = 0.28f
            }
            MusicTrack.DIFFICULT_LEVELS -> {
                droneRoot = 164.81 // E3
                melody = listOf(
                    0 to 329.63, 1 to 392.0, 2 to 440.0, 3 to 493.88, 4 to 523.25,
                    6 to 493.88, 8 to 392.0, 10 to 440.0, 11 to 493.88, 12 to 587.33,
                    14 to 493.88, 15 to 440.0
                )
                includePercussion = true
                percussionAccent = 0.36f
            }
            MusicTrack.SPECIAL_EVENTS -> {
                droneRoot = 146.83 // D3
                melody = listOf(
                    0 to 587.33, 2 to 659.25, 4 to 739.99, 6 to 880.0,
                    8 to 739.99, 10 to 659.25, 12 to 587.33, 14 to 493.88
                )
                includePercussion = true
                percussionAccent = 0.30f
            }
            MusicTrack.VICTORY -> {
                droneRoot = 130.81
                melody = listOf(
                    0 to 523.25, 1 to 659.25, 2 to 783.99, 4 to 1046.50, 6 to 783.99
                )
                includePercussion = true
                percussionAccent = 0.25f
            }
            MusicTrack.GAME_OVER -> {
                droneRoot = 110.0 // A2 warm reflective
                melody = listOf(
                    0 to 329.63, 2 to 293.66, 4 to 261.63, 6 to 220.0
                )
                includePercussion = false
                percussionAccent = 0f
            }
        }

        // 1. Warm tanpura-style fifth drone (seamless integer cycles)
        for (i in 0 until total) {
            val t = i.toDouble() / SAMPLE_RATE
            val root = sin(2.0 * PI * droneRoot * t) * 0.14
            val fifth = sin(2.0 * PI * (droneRoot * 1.5) * t) * 0.08
            val shimmer = 0.85 + 0.15 * sin(2.0 * PI * (t / durationSec))
            mix[i] += ((root + fifth) * shimmer).toFloat()
        }

        // 2. Plucked santoor/sitar-character melody notes
        for ((beat, freq) in melody) {
            val startIdx = (beat * beatSec * SAMPLE_RATE).toInt()
            val noteLen = (beatSec * 1.9 * SAMPLE_RATE).toInt()
            for (j in 0 until noteLen) {
                val pos = (startIdx + j) % total // wrap seamlessly for loop continuity!
                val tSec = j.toDouble() / SAMPLE_RATE
                val env = exp(-tSec * 4.2) * (1.0 - exp(-tSec * 180.0))
                val pluck = sin(2.0 * PI * freq * tSec) * 0.65 +
                    sin(2.0 * PI * (freq * 2.0) * tSec) * 0.22 +
                    sin(2.0 * PI * (freq * 3.0) * tSec) * 0.10
                mix[pos] += (pluck * env * 0.30).toFloat()
            }
        }

        // 3. Soft tabla/dholak-inspired pulse percussion
        if (includePercussion) {
            val rng = Random(track.ordinal + 101)
            for (b in 0 until beatsPerLoop) {
                val startIdx = (b * beatSec * SAMPLE_RATE).toInt()
                val isBayan = (b % 4 == 0)
                val isDaya = (b % 2 == 1)
                val hitLen = (SAMPLE_RATE * 0.16).toInt()
                var phase = 0.0
                for (j in 0 until hitLen) {
                    val pos = (startIdx + j) % total
                    val tSec = j.toDouble() / SAMPLE_RATE
                    val sample = if (isBayan) {
                        val f = 115.0 + 35.0 * exp(-tSec * 18.0)
                        phase += 2.0 * PI * f / SAMPLE_RATE
                        sin(phase) * exp(-tSec * 16.0) * 0.85
                    } else if (isDaya) {
                        val f = 290.0 * exp(-tSec * 10.0) + 195.0
                        phase += 2.0 * PI * f / SAMPLE_RATE
                        sin(phase) * exp(-tSec * 24.0) * 0.55 +
                            (rng.nextDouble() * 2.0 - 1.0) * exp(-tSec * 65.0) * 0.18
                    } else {
                        (rng.nextDouble() * 2.0 - 1.0) * exp(-tSec * 85.0) * 0.22
                    }
                    mix[pos] += (sample * percussionAccent).toFloat()
                }
            }
        }

        return softLimitToPcm(mix, peakTarget = 0.62f)
    }

    /**
     * Soft evening courtyard breeze & distant wind-chime ambient loop (~5 seconds).
     */
    fun synthesizeAmbientLoop(): ShortArray {
        val total = SAMPLE_RATE * 5
        val mix = FloatArray(total)
        val rng = Random(999)
        var lp = 0.0
        for (i in 0 until total) {
            val t = i.toDouble() / SAMPLE_RATE
            val white = rng.nextDouble() * 2.0 - 1.0
            lp = lp * 0.96 + white * 0.04
            val swell = 0.55 + 0.45 * sin(2.0 * PI * t / 5.0)
            mix[i] = (lp * 0.25 * swell).toFloat()
        }
        // Subtle distant courtyard chimes
        listOf(0.8 to 1174.66, 2.3 to 1479.98, 3.7 to 1318.51).forEach { (sec, freq) ->
            val start = (sec * SAMPLE_RATE).toInt()
            val len = (SAMPLE_RATE * 1.1).toInt()
            for (j in 0 until len) {
                val pos = (start + j) % total
                val tSec = j.toDouble() / SAMPLE_RATE
                val chime = sin(2.0 * PI * freq * tSec) * exp(-tSec * 3.8) * (1.0 - exp(-tSec * 90.0))
                mix[pos] += (chime * 0.08).toFloat()
            }
        }
        return softLimitToPcm(mix, peakTarget = 0.45f)
    }

    // --- Distinct Individual SFX Recipes ---

    private fun makePop(startFreq: Double, endFreq: Double, durationMs: Int, noiseMix: Double): FloatArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = FloatArray(count)
        val rng = Random(startFreq.toInt())
        var p = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val f = startFreq + (endFreq - startFreq) * t
            p += 2.0 * PI * f / SAMPLE_RATE
            val env = sin(PI * t) * exp(-t * 2.1)
            val noise = (rng.nextDouble() * 2.0 - 1.0) * noiseMix * exp(-t * 14.0)
            out[i] = ((sin(p) * 0.85 + noise) * env).toFloat()
        }
        return out
    }

    private fun makePitchGlide(startFreq: Double, endFreq: Double, durationMs: Int): FloatArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = FloatArray(count)
        var p = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val f = startFreq + (endFreq - startFreq) * t
            p += 2.0 * PI * f / SAMPLE_RATE
            val env = sin(PI * t)
            out[i] = ((sin(p) * 0.72 + sin(p * 2.0) * 0.16) * env).toFloat()
        }
        return out
    }

    private fun makeBubbleWhoosh(startFreq: Double, endFreq: Double, durationMs: Int): FloatArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = FloatArray(count)
        var p = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val f = startFreq + (endFreq - startFreq) * sin(t * PI * 0.5)
            p += 2.0 * PI * f / SAMPLE_RATE
            val env = sin(PI * t)
            out[i] = ((sin(p) * 0.65 + sin(p * 1.98) * 0.25) * env).toFloat()
        }
        return out
    }

    private fun makeDoubleBoing(): FloatArray {
        val a = makePitchGlide(270.0, 175.0, 80)
        val b = makePitchGlide(220.0, 130.0, 100)
        val gap = FloatArray((SAMPLE_RATE * 22) / 1000)
        return a + gap + b
    }

    private fun makeMatch3PopSparkle(): FloatArray {
        val count = (SAMPLE_RATE * 190) / 1000
        val out = FloatArray(count)
        val rng = Random(303)
        var p1 = 0.0
        var p2 = 0.0
        for (i in 0 until count) {
            val tSec = i.toDouble() / SAMPLE_RATE
            p1 += 2.0 * PI * (523.25 * (1.0 + 0.16 * exp(-tSec * 42.0))) / SAMPLE_RATE
            p2 += 2.0 * PI * 1046.50 / SAMPLE_RATE
            val popNoise = (rng.nextDouble() * 2.0 - 1.0) * exp(-tSec * 95.0) * 0.35
            val pop = sin(p1) * exp(-tSec * 16.0) * (1.0 - exp(-tSec * 380.0))
            val sparkle = sin(p2) * exp(-tSec * 12.0) * 0.28
            out[i] = (popNoise + pop * 0.72 + sparkle).toFloat()
        }
        return out
    }

    private fun makeMatch4PopChime(): FloatArray {
        val base = makeChordSweep(listOf(587.33, 880.0), 40, 250, warm = false)
        val pop = makePop(440.0, 740.0, 65, 0.28)
        for (i in pop.indices) {
            if (i < base.size) base[i] += pop[i] * 0.55f
        }
        return base
    }

    private fun makeMatch5MagicalAccent(): FloatArray {
        return makeShimmerArpeggio(listOf(523.25, 659.25, 783.99, 1046.50, 1318.51), 50, 380)
    }

    private fun makeComboTierSound(comboTier: Int): FloatArray = when {
        comboTier <= 1 -> makePop(480.0, 680.0, 80, 0.15)
        comboTier == 2 -> makeShimmerArpeggio(listOf(659.25, 987.77), 48, 170) // Double sparkle
        comboTier == 3 -> makeShimmerArpeggio(listOf(587.33, 739.99, 880.0), 52, 210) // Rising musical notes
        comboTier == 4 -> makeChordSweep(listOf(523.25, 659.25, 783.99, 1046.50), 35, 320, warm = false) // Layered chime
        else -> makeShimmerArpeggio(listOf(523.25, 659.25, 783.99, 1046.50, 1318.51, 1567.98), 42, 360) // Celebration!
    }

    private fun makeCascadeChime(): FloatArray {
        return makeChordSweep(listOf(523.25, 783.99), 20, 170, warm = false)
    }

    private fun makeWarmThaliExplosion(): FloatArray {
        val count = (SAMPLE_RATE * 320) / 1000
        val out = FloatArray(count)
        val rng = Random(42)
        var p = 0.0
        for (i in 0 until count) {
            val tSec = i.toDouble() / SAMPLE_RATE
            val f = 185.0 * exp(-tSec * 7.0) + 52.0
            p += 2.0 * PI * f / SAMPLE_RATE
            val boom = sin(p) * exp(-tSec * 8.5) * 0.72
            val crackle = (rng.nextDouble() * 2.0 - 1.0) * exp(-tSec * 15.0) * 0.42
            val bell = sin(2.0 * PI * 740.0 * tSec) * exp(-tSec * 9.0) * 0.2
            out[i] = (boom + crackle + bell).toFloat()
        }
        return out
    }

    private fun makeRainbowBurst(): FloatArray {
        val notes = listOf(523.25, 659.25, 783.99, 987.77, 1174.66, 1567.98)
        val shimmer = makeShimmerArpeggio(notes, 42, 420)
        val boom = makeWarmThaliExplosion()
        val len = maxOf(shimmer.size, boom.size)
        return FloatArray(len) { i ->
            (shimmer.getOrElse(i) { 0f } * 0.75f) + (boom.getOrElse(i) { 0f } * 0.48f)
        }
    }

    private fun makeRocketSwipe(): FloatArray {
        val count = (SAMPLE_RATE * 250) / 1000
        val out = FloatArray(count)
        val rng = Random(55)
        var p = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val f = 260.0 + 1350.0 * t * t
            p += 2.0 * PI * f / SAMPLE_RATE
            val env = sin(PI * t)
            val hiss = (rng.nextDouble() * 2.0 - 1.0) * 0.28 * env
            out[i] = ((sin(p) * 0.55 + hiss) * env).toFloat()
        }
        return out
    }

    private fun makeHammerCrunch(): FloatArray {
        val count = (SAMPLE_RATE * 175) / 1000
        val out = FloatArray(count)
        val rng = Random(19)
        var p = 0.0
        for (i in 0 until count) {
            val tSec = i.toDouble() / SAMPLE_RATE
            p += 2.0 * PI * (240.0 * exp(-tSec * 14.0) + 70.0) / SAMPLE_RATE
            out[i] = (sin(p) * exp(-tSec * 18.0) * 0.72 +
                (rng.nextDouble() * 2.0 - 1.0) * exp(-tSec * 36.0) * 0.5).toFloat()
        }
        return out
    }

    private fun makeCoinClink(): FloatArray {
        return makeShimmerArpeggio(listOf(987.77, 1318.51), 50, 220)
    }

    private fun makeStarChime(): FloatArray {
        return makeChordSweep(listOf(659.25, 987.77, 1318.51), 35, 310, warm = false)
    }

    private fun makeVictoryFanfare(): FloatArray {
        return makeShimmerArpeggio(listOf(523.25, 659.25, 783.99, 1046.50, 1318.51), 85, 420)
    }

    private fun makeGentleFail(): FloatArray {
        return makeChordSweep(listOf(392.0, 329.63, 261.63), 130, 300, warm = true)
    }

    private fun makeChestReveal(): FloatArray {
        val creak = makePitchGlide(220.0, 340.0, 110)
        val sparkle = makeShimmerArpeggio(listOf(587.33, 739.99, 880.0, 1174.66, 1479.98), 60, 420)
        return creak + sparkle
    }

    private fun makeDailyRewardFanfare(): FloatArray {
        return makeShimmerArpeggio(listOf(523.25, 659.25, 783.99, 987.77, 1318.51, 1567.98), 70, 460)
    }

    private fun makeShimmerArpeggio(freqs: List<Double>, noteMs: Int, tailMs: Int): FloatArray {
        val noteSamples = (SAMPLE_RATE * noteMs) / 1000
        val tailSamples = (SAMPLE_RATE * tailMs) / 1000
        val total = freqs.size * noteSamples + tailSamples
        val out = FloatArray(total)
        freqs.forEachIndexed { idx, freq ->
            val start = idx * noteSamples
            val len = noteSamples + tailSamples
            for (j in 0 until len) {
                val pos = start + j
                if (pos >= total) break
                val tSec = j.toDouble() / SAMPLE_RATE
                val env = exp(-tSec * 6.5) * (1.0 - exp(-tSec * 300.0))
                out[pos] += ((sin(2.0 * PI * freq * tSec) * 0.72 +
                    sin(2.0 * PI * (freq * 2.0) * tSec) * 0.24) * env).toFloat()
            }
        }
        return out
    }

    private fun makeChordSweep(freqs: List<Double>, stepMs: Int, tailMs: Int, warm: Boolean): FloatArray {
        val step = (SAMPLE_RATE * stepMs) / 1000
        val tail = (SAMPLE_RATE * tailMs) / 1000
        val total = freqs.size * step + tail
        val out = FloatArray(total)
        freqs.forEachIndexed { idx, freq ->
            val start = idx * step
            val len = total - start
            for (j in 0 until len) {
                val tSec = j.toDouble() / SAMPLE_RATE
                val env = exp(-tSec * (if (warm) 4.2 else 5.8)) * (1.0 - exp(-tSec * 220.0))
                val overtone = if (warm) 0.16 else 0.28
                out[start + j] += ((sin(2.0 * PI * freq * tSec) * 0.75 +
                    sin(2.0 * PI * (freq * 2.0) * tSec) * overtone) * env).toFloat()
            }
        }
        return out
    }

    private fun softLimitToPcm(input: FloatArray, peakTarget: Float): ShortArray {
        val maxAbs = input.maxOfOrNull { abs(it) }?.takeIf { it > 0.0001f } ?: 1f
        val scale = 1f / maxAbs
        return ShortArray(input.size) { i ->
            val normalized = tanh((input[i] * scale * 1.15f).toDouble()).toFloat()
            (normalized * peakTarget * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }
}
