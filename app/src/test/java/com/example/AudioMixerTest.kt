package com.example

import com.example.audio.AudioChannel
import com.example.audio.AudioMixer
import com.example.audio.AudioSettings
import com.example.audio.MusicTrack
import com.example.audio.SoundEvent
import com.example.audio.SoundSynthesizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AudioMixerTest {

    @Test
    fun `all 7 audio channels exist and respect master and mute controls`() {
        assertEquals(7, AudioChannel.entries.size)
        val mixer = AudioMixer()
        val settings = AudioSettings(masterVolume = 0.5f, musicVolume = 0.8f, sfxVolume = 0.6f, ambientVolume = 0.4f)

        assertEquals(0.4f, mixer.channelVolume(settings, AudioChannel.MUSIC), 0.001f)
        assertEquals(0.2f, mixer.channelVolume(settings, AudioChannel.AMBIENT), 0.001f)
        assertTrue(mixer.channelVolume(settings, AudioChannel.GAMEPLAY_SFX) > 0f)

        val muted = settings.copy(soundEnabled = false, musicEnabled = false)
        assertEquals(0f, mixer.channelVolume(muted, AudioChannel.MUSIC), 0.001f)
        assertEquals(0f, mixer.channelVolume(muted, AudioChannel.AMBIENT), 0.001f)
        assertEquals(0f, mixer.channelVolume(muted, AudioChannel.GAMEPLAY_SFX), 0.001f)
        assertEquals(0f, mixer.channelVolume(muted, AudioChannel.COMBO_SFX), 0.001f)
        assertEquals(0f, mixer.channelVolume(muted, AudioChannel.REWARD_SFX), 0.001f)
        assertEquals(0f, mixer.channelVolume(muted, AudioChannel.UI_SFX), 0.001f)
    }

    @Test
    fun `priority voice pool evicts low priority sound for critical event`() {
        var now = 10_000L
        val mixer = AudioMixer(maxConcurrentVoices = 2, clock = { now }, random = Random(1))
        val settings = AudioSettings()

        val (d1, _) = mixer.requestVoice(SoundEvent.SCORE_INCREASE, settings)
        assertTrue(d1.allowed)
        now += 200L
        val (d2, _) = mixer.requestVoice(SoundEvent.BUTTON_TAP, settings)
        assertTrue(d2.allowed)
        assertEquals(2, mixer.activeVoiceCount())

        // High priority explosion must evict lowest priority voice (SCORE_INCREASE)
        val (d3, _) = mixer.requestVoice(SoundEvent.RAINBOW_EXPLOSION, settings)
        assertTrue(d3.allowed)
        assertNotNull(d3.evictedVoiceId)
        assertEquals(2, mixer.activeVoiceCount())
    }

    @Test
    fun `anti spam interval blocks duplicate rapid sound events`() {
        var now = 5_000L
        val mixer = AudioMixer(clock = { now })
        val settings = AudioSettings()

        assertTrue(mixer.requestVoice(SoundEvent.MATCH_3, settings).first.allowed)
        now += 20L // shorter than 70ms minIntervalMs
        assertFalse(mixer.requestVoice(SoundEvent.MATCH_3, settings).first.allowed)
        now += 80L
        assertTrue(mixer.requestVoice(SoundEvent.MATCH_3, settings).first.allowed)
    }

    @Test
    fun `combo pitch strictly progresses across tiers`() {
        var now = 1_000L
        val mixer = AudioMixer(clock = { now }, random = Random(42))
        val settings = AudioSettings()

        val pitches = (1..5).map { tier ->
            now += 250L
            mixer.requestVoice(SoundEvent.COMBO_MULTIPLIER, settings, comboTier = tier).first.pitchFactor
        }
        assertTrue("Combo 2 > Combo 1", pitches[1] > pitches[0])
        assertTrue("Combo 3 > Combo 2", pitches[2] > pitches[1])
        assertTrue("Combo 4 > Combo 3", pitches[3] > pitches[2])
        assertTrue("Combo 5+ > Combo 4", pitches[4] > pitches[3])
    }

    @Test
    fun `all 25 sound events and 6 music tracks synthesize cleanly`() {
        assertEquals(25, SoundEvent.entries.size)
        SoundEvent.entries.forEach { event ->
            val pcm = SoundSynthesizer.synthesizeSfx(event, comboTier = 3)
            assertTrue("${event.name} clip must be non-empty", pcm.isNotEmpty())
        }

        assertEquals(6, MusicTrack.entries.size)
        MusicTrack.entries.forEach { track ->
            val pcm = SoundSynthesizer.synthesizeMusicLoop(track)
            assertTrue("${track.name} loop must be non-empty", pcm.isNotEmpty())
        }

        assertTrue(SoundSynthesizer.synthesizeAmbientLoop().isNotEmpty())
    }
}
