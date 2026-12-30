package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Low-latency, offline-safe PCM sound effects synthesizer for Laddoo Blast.
 *
 * Synthesizes crisp, bubbly candy-game audio waveforms in memory via AudioTrack:
 * - Move / swap bubble swoosh
 * - Invalid swap bouncy boing
 * - Crush / match pop with combo-escalating musical chimes
 * - Special booster blast & hammer smash crunch
 * - Reward fanfare arpeggio
 * - Level Win celebratory melody & Out of Moves soft sigh
 * - Tactile UI click
 */
class SoundEffects {
    private val sampleRate = 22_050
    @Volatile var enabled: Boolean = true

    private val moveClip by lazy { synthesizeSweep(300.0, 560.0, 95, 0.28, addBubble = true) }
    private val invalidClip by lazy { synthesizeDoubleBoing() }
    private val hammerClip by lazy { synthesizeCrunch(170) }
    private val specialBlastClip by lazy { synthesizeSpecialBlast() }
    private val rewardClip by lazy {
        synthesizeArpeggio(
            freqs = listOf(659.25, 830.61, 987.77, 1318.51),
            noteMs = 85,
            tailMs = 240,
            volume = 0.36
        )
    }
    private val winClip by lazy {
        synthesizeArpeggio(
            freqs = listOf(523.25, 659.25, 783.99, 1046.50),
            noteMs = 110,
            tailMs = 360,
            volume = 0.38
        )
    }
    private val loseClip by lazy {
        synthesizeArpeggio(
            freqs = listOf(349.23, 293.66),
            noteMs = 170,
            tailMs = 260,
            volume = 0.26
        )
    }
    private val clickClip by lazy { synthesizeSweep(720.0, 980.0, 40, 0.16, addBubble = false) }

    // Musical pentatonic scale for escalating combo crushes (C5, D5, E5, G5, A5, C6)
    private val crushScale = listOf(523.25, 587.33, 659.25, 783.99, 880.0, 1046.50)
    private val crushClips by lazy {
        crushScale.map { freq -> synthesizeCandyCrush(freq) }
    }

    suspend fun playMove() = playPcm(moveClip)

    suspend fun playInvalidSwap() = playPcm(invalidClip)

    suspend fun playMatch(combo: Int) {
        val idx = (combo - 1).coerceIn(0, crushClips.lastIndex)
        playPcm(crushClips[idx])
    }

    suspend fun playSpecialBlast() = playPcm(specialBlastClip)

    suspend fun playHammerSmash() = playPcm(hammerClip)

    suspend fun playReward() = playPcm(rewardClip)

    suspend fun playWin() = playPcm(winClip)

    suspend fun playLose() = playPcm(loseClip)

    suspend fun playClick() = playPcm(clickClip)

    private suspend fun playPcm(samples: ShortArray) = withContext(Dispatchers.Default) {
        if (!enabled || samples.isEmpty()) return@withContext
        var track: AudioTrack? = null
        try {
            val byteSize = samples.size * 2
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(byteSize)
                .build()

            track.write(samples, 0, samples.size)
            track.play()

            val durationMs = (samples.size * 1000L) / sampleRate + 60L
            kotlinx.coroutines.delay(durationMs)
        } catch (_: Throwable) {
            // Safe no-op in headless/JVM/muted environments
        } finally {
            runCatching {
                track?.stop()
                track?.release()
            }
        }
    }

    private fun synthesizeSweep(
        startFreq: Double,
        endFreq: Double,
        durationMs: Int,
        volume: Double,
        addBubble: Boolean
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * t.pow(0.75)
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(PI * t) * (1.0 - 0.15 * t)
            var s = sin(phase) * env
            if (addBubble) {
                s += 0.35 * sin(phase * 1.98) * env
            }
            out[i] = (s * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeDoubleBoing(): ShortArray {
        val first = synthesizeSweep(260.0, 175.0, 85, 0.25, addBubble = false)
        val second = synthesizeSweep(210.0, 130.0, 110, 0.25, addBubble = false)
        val gap = ShortArray((sampleRate * 25) / 1000)
        return first + gap + second
    }

    private fun synthesizeCandyCrush(baseFreq: Double): ShortArray {
        val durationMs = 210
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(baseFreq.toInt())
        var p1 = 0.0
        var p2 = 0.0
        for (i in 0 until count) {
            val tSec = i.toDouble() / sampleRate
            val t = i.toDouble() / count

            // Initial crisp candy crunch burst (first 28ms)
            val noiseEnv = exp(-tSec * 90.0)
            val crunch = (rng.nextDouble() * 2.0 - 1.0) * noiseEnv * 0.42

            // Sweet sparkling chime harmonic
            val popFreq = baseFreq * (1.0 + 0.18 * exp(-tSec * 38.0))
            p1 += 2.0 * PI * popFreq / sampleRate
            p2 += 2.0 * PI * (popFreq * 2.0) / sampleRate
            val chimeEnv = exp(-tSec * 14.0) * (1.0 - exp(-tSec * 400.0))
            val chime = (sin(p1) * 0.72 + sin(p2) * 0.28) * chimeEnv

            val mixed = (crunch + chime) * (1.0 - t * 0.15)
            out[i] = (mixed * 0.38 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeSpecialBlast(): ShortArray {
        val durationMs = 340
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(77)
        var phase = 0.0
        var sparkle = 0.0
        for (i in 0 until count) {
            val tSec = i.toDouble() / sampleRate
            val t = i.toDouble() / count
            val boomFreq = 190.0 * exp(-tSec * 6.0) + 55.0
            phase += 2.0 * PI * boomFreq / sampleRate
            sparkle += 2.0 * PI * (920.0 + 680.0 * t) / sampleRate

            val noise = (rng.nextDouble() * 2.0 - 1.0) * exp(-tSec * 16.0) * 0.35
            val boom = sin(phase) * exp(-tSec * 9.0) * 0.55
            val shimmer = sin(sparkle) * exp(-tSec * 7.5) * sin(PI * t) * 0.32
            out[i] = ((noise + boom + shimmer) * 0.44 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeCrunch(durationMs: Int): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(31)
        var phase = 0.0
        for (i in 0 until count) {
            val tSec = i.toDouble() / sampleRate
            phase += 2.0 * PI * (240.0 * exp(-tSec * 12.0) + 80.0) / sampleRate
            val thump = sin(phase) * exp(-tSec * 18.0) * 0.6
            val crack = (rng.nextDouble() * 2.0 - 1.0) * exp(-tSec * 36.0) * 0.55
            out[i] = ((thump + crack) * 0.42 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeArpeggio(
        freqs: List<Double>,
        noteMs: Int,
        tailMs: Int,
        volume: Double
    ): ShortArray {
        val noteSamples = (sampleRate * noteMs) / 1000
        val tailSamples = (sampleRate * tailMs) / 1000
        val total = freqs.size * noteSamples + tailSamples
        val out = FloatArray(total)

        freqs.forEachIndexed { idx, freq ->
            val start = idx * noteSamples
            val noteLen = noteSamples + tailSamples
            var p1 = 0.0
            var p2 = 0.0
            for (j in 0 until noteLen) {
                val pos = start + j
                if (pos >= total) break
                val tSec = j.toDouble() / sampleRate
                p1 += 2.0 * PI * freq / sampleRate
                p2 += 2.0 * PI * (freq * 2.0) / sampleRate
                val env = exp(-tSec * 6.5) * (1.0 - exp(-tSec * 280.0))
                out[pos] += ((sin(p1) * 0.78 + sin(p2) * 0.22) * env).toFloat()
            }
        }

        val maxAmp = out.maxOfOrNull { kotlin.math.abs(it) }?.takeIf { it > 0.001f } ?: 1f
        return ShortArray(total) { i ->
            ((out[i] / maxAmp) * volume * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    fun release() {
        // Static per-playback AudioTracks are released immediately after playing.
    }
}
