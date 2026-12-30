package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager as SystemAudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.LinkedHashMap
import java.util.concurrent.ConcurrentHashMap

/**
 * Centralized Professional AudioEngine for Laddoo Blast.
 *
 * Combines:
 * - All 10 bundled real MP3 SFX assets (res/raw/) played via SoundPool (short snappy SFX)
 *   and MediaPlayer (longer stereo explosions/celebrations with auto-release & fade safety)
 * - Original synthesized PCM waveforms for UI/cascade/combo tiers + 6 Indian-inspired BGM loops
 *   + Ambient courtyard breeze
 * - 7 independent mixer channels, priority-based voice limiting, LRU clip cache, ducking,
 *   fade-in/out, AudioFocus, pause/resume, and optional Android haptic feedback
 */
class GameAudioManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    val mixer = AudioMixer(maxConcurrentVoices = 6)
    val haptics = HapticManager(context)

    private val systemAudio = context.getSystemService(Context.AUDIO_SERVICE) as? SystemAudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = true
    private var focusDucked = false

    private val _settings = MutableStateFlow(AudioSettings())
    val settings: StateFlow<AudioSettings> = _settings.asStateFlow()

    private val _currentTrack = MutableStateFlow<MusicTrack?>(null)
    val currentTrack: StateFlow<MusicTrack?> = _currentTrack.asStateFlow()

    // SoundPool for ultra-low-latency short uploaded MP3 SFX (<= 1.5s)
    private val soundPool: SoundPool? = try {
        SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
    } catch (_: Throwable) {
        null
    }

    private val loadedSampleIds = ConcurrentHashMap<Int, Int>()     // rawResId -> soundPoolId
    private val readySamples = ConcurrentHashMap.newKeySet<Int>()   // soundPoolIds fully decoded
    private val activeMediaPlayers = mutableSetOf<MediaPlayer>()
    private val mediaLock = Any()

    // Mapping of SoundEvent -> bundled real MP3 raw resource (short SoundPool clips)
    private val shortRawMap = mapOf(
        SoundEvent.MATCH_3 to R.raw.sfx_crack,
        SoundEvent.MATCH_4 to R.raw.sfx_crack,
        SoundEvent.HAMMER_ACTIVATE to R.raw.sfx_crack,
        SoundEvent.MATCH_5 to R.raw.sfx_colour_bomb,
        SoundEvent.RAINBOW_EXPLOSION to R.raw.sfx_colour_bomb,
        SoundEvent.REWARD_CHEST to R.raw.sfx_chest_open,
        SoundEvent.SPECIAL_CREATE to R.raw.sfx_chest_open,
        SoundEvent.BOOSTER_COLLECT to R.raw.sfx_chest_open,
        SoundEvent.STAR_COLLECT to R.raw.sfx_dragon_happy,
        SoundEvent.COIN_COLLECT to R.raw.sfx_dragon_happy,
        SoundEvent.INVALID_SWAP to R.raw.sfx_cute_bleat,
        SoundEvent.LEVEL_FAILED to R.raw.sfx_cute_bleat
    )

    // Mapping of SoundEvent -> bundled longer real MP3 raw resource (full stereo MediaPlayer)
    private val longRawMap = mapOf(
        SoundEvent.GAME_LAUNCH to R.raw.sfx_eoe_popup,
        SoundEvent.TILE_SWAP to R.raw.sfx_conveyor_move,
        SoundEvent.LADDOO_EXPLOSION to R.raw.sfx_heavy_crush,
        SoundEvent.ROCKET_ACTIVATE to R.raw.sfx_heavy_crush,
        SoundEvent.DAILY_REWARD to R.raw.sfx_celebration,
        SoundEvent.LEVEL_COMPLETED to R.raw.sfx_win_screen
    )

    // Memory-efficient LRU clip cache for synthesized fallback / combo / UI clips
    private val clipCache = object : LinkedHashMap<Pair<SoundEvent, Int>, ShortArray>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Pair<SoundEvent, Int>, ShortArray>?): Boolean {
            return size > 14
        }
    }

    private val musicTrackCache = object : LinkedHashMap<MusicTrack, ShortArray>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<MusicTrack, ShortArray>?): Boolean {
            return size > 2
        }
    }

    private var ambientClip: ShortArray? = null
    private var musicTrackPlayer: AudioTrack? = null
    private var ambientPlayer: AudioTrack? = null
    private val musicMutex = Mutex()
    private var duckJob: Job? = null
    private var fadeJob: Job? = null
    @Volatile private var duckFactor: Float = 1f
    @Volatile private var pausedByLifecycle: Boolean = false

    private val focusChangeListener = SystemAudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            SystemAudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                focusDucked = false
                applyMusicAndAmbientVolumes()
                if (!pausedByLifecycle) resumeMusic()
            }
            SystemAudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                focusDucked = true
                applyMusicAndAmbientVolumes()
            }
            SystemAudioManager.AUDIOFOCUS_LOSS,
            SystemAudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasAudioFocus = false
                pauseMusic()
            }
        }
    }

    init {
        requestAudioFocus()

        soundPool?.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) readySamples.add(sampleId)
        }
        // Preload all short uploaded MP3 SFX into SoundPool
        shortRawMap.values.distinct().forEach { rawId ->
            runCatching {
                soundPool?.load(context, rawId, 1)?.let { sampleId ->
                    loadedSampleIds[rawId] = sampleId
                }
            }
        }

        // Preload frequently used synthesized fallback/UI/cascade clips asynchronously
        scope.launch(Dispatchers.Default) {
            listOf(
                SoundEvent.BUTTON_TAP,
                SoundEvent.TILE_SELECT,
                SoundEvent.CASCADE,
                SoundEvent.COMBO_MULTIPLIER
            ).forEach { event ->
                synchronized(clipCache) {
                    clipCache[event to 1] = SoundSynthesizer.synthesizeSfx(event, 1)
                }
            }
        }
    }

    fun applySettings(newSettings: AudioSettings) {
        _settings.value = newSettings
        haptics.enabled = newSettings.hapticsEnabled
        applyMusicAndAmbientVolumes()
        if (!newSettings.musicEnabled) {
            pauseMusic()
        } else if (!pausedByLifecycle && _currentTrack.value != null) {
            playMusic(_currentTrack.value!!)
        }
    }

    fun play(event: SoundEvent, comboTier: Int = 1, cascadeStep: Int = 0) {
        val currentSettings = _settings.value
        val (decision, voiceId) = mixer.requestVoice(event, currentSettings, comboTier, cascadeStep)
        if (!decision.allowed || voiceId == null) return

        if (event.triggersDucking) {
            duckMusicTemporarily(durationMs = if (event == SoundEvent.LEVEL_COMPLETED) 2400L else 1100L)
        }

        // 1. Combo 5+ plays the user's real Celebration MP3!
        if (event == SoundEvent.COMBO_MULTIPLIER && comboTier >= 5) {
            playRawViaMediaPlayer(R.raw.sfx_celebration, decision.effectiveVolume, voiceId, maxDurationMs = 3_600L)
            return
        }

        // 2. Check short SoundPool-backed real MP3 SFX
        val shortRaw = shortRawMap[event]
        if (shortRaw != null && tryPlaySoundPool(shortRaw, decision.effectiveVolume, decision.pitchFactor, event.priority)) {
            scope.launch(Dispatchers.Default) {
                delay(240L)
                mixer.releaseVoice(voiceId)
            }
            return
        }

        // 3. Check longer MediaPlayer-backed real MP3 SFX
        val longRaw = longRawMap[event]
        if (longRaw != null) {
            val maxDur = if (event == SoundEvent.TILE_SWAP) 650L else 4_900L
            playRawViaMediaPlayer(longRaw, decision.effectiveVolume, voiceId, maxDurationMs = maxDur)
            return
        }

        // 4. Fallback to original synthesized PCM SFX (UI taps, cascade chimes, combo 1-4, etc.)
        scope.launch(Dispatchers.Default) {
            val cacheKey = event to (if (event == SoundEvent.COMBO_MULTIPLIER) comboTier.coerceIn(1, 5) else 1)
            val pcm = synchronized(clipCache) {
                clipCache.getOrPut(cacheKey) {
                    SoundSynthesizer.synthesizeSfx(event, cacheKey.second)
                }
            }
            playStaticVoice(pcm, decision.effectiveVolume, decision.pitchFactor)
            mixer.releaseVoice(voiceId)
        }
    }

    private fun tryPlaySoundPool(rawResId: Int, volume: Float, pitch: Float, priority: Int): Boolean {
        val pool = soundPool ?: return false
        val sampleId = loadedSampleIds[rawResId] ?: return false
        if (!readySamples.contains(sampleId)) return false
        val rate = pitch.coerceIn(0.65f, 1.85f)
        val vol = volume.coerceIn(0f, 1f)
        return try {
            pool.play(sampleId, vol, vol, priority, 0, rate) != 0
        } catch (_: Throwable) {
            false
        }
    }

    private fun playRawViaMediaPlayer(rawResId: Int, volume: Float, voiceId: Int, maxDurationMs: Long) {
        scope.launch(Dispatchers.Main.immediate) {
            var player: MediaPlayer? = null
            try {
                // Cap simultaneous MediaPlayer instances for smooth low-end device performance
                synchronized(mediaLock) {
                    if (activeMediaPlayers.size >= 3) {
                        activeMediaPlayers.firstOrNull()?.let { oldest ->
                            runCatching { oldest.stop(); oldest.release() }
                            activeMediaPlayers.remove(oldest)
                        }
                    }
                }
                player = MediaPlayer.create(context, rawResId) ?: run {
                    mixer.releaseVoice(voiceId)
                    return@launch
                }
                val vol = volume.coerceIn(0f, 1f)
                player.setVolume(vol, vol)
                synchronized(mediaLock) { activeMediaPlayers.add(player) }

                val ref = player
                ref.setOnCompletionListener { mp ->
                    synchronized(mediaLock) { activeMediaPlayers.remove(mp) }
                    runCatching { mp.release() }
                    mixer.releaseVoice(voiceId)
                }
                ref.setOnErrorListener { mp, _, _ ->
                    synchronized(mediaLock) { activeMediaPlayers.remove(mp) }
                    runCatching { mp.release() }
                    mixer.releaseVoice(voiceId)
                    true
                }
                ref.start()

                // Auto-trim very long clips when appropriate (e.g., quick tile swap)
                if (maxDurationMs < 4_500L) {
                    launch {
                        delay(maxDurationMs)
                        synchronized(mediaLock) {
                            if (activeMediaPlayers.remove(ref)) {
                                runCatching {
                                    ref.setVolume(0f, 0f)
                                    ref.stop()
                                    ref.release()
                                }
                                mixer.releaseVoice(voiceId)
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
                player?.let { mp ->
                    synchronized(mediaLock) { activeMediaPlayers.remove(mp) }
                    runCatching { mp.release() }
                }
                mixer.releaseVoice(voiceId)
            }
        }
    }

    fun playMusic(track: MusicTrack) {
        if (_currentTrack.value == track && musicTrackPlayer?.playState == AudioTrack.PLAYSTATE_PLAYING) {
            return
        }
        _currentTrack.value = track
        if (!_settings.value.musicEnabled || pausedByLifecycle) return

        scope.launch(Dispatchers.Default) {
            musicMutex.withLock {
                requestAudioFocus()
                fadeOutAndReleaseMusic()
                val pcm = synchronized(musicTrackCache) {
                    musicTrackCache.getOrPut(track) { SoundSynthesizer.synthesizeMusicLoop(track) }
                }
                val player = buildLoopingTrack(pcm, initialGain = 0f)
                musicTrackPlayer = player
                runCatching { player?.play() }
                fadeMusicVolumeTo(targetFactor = 1f, durationMs = 450L)
                ensureAmbientRunning()
            }
        }
    }

    private fun ensureAmbientRunning() {
        if (!_settings.value.musicEnabled || pausedByLifecycle) return
        if (ambientPlayer?.playState == AudioTrack.PLAYSTATE_PLAYING) return
        val pcm = ambientClip ?: SoundSynthesizer.synthesizeAmbientLoop().also { ambientClip = it }
        val gain = mixer.channelVolume(_settings.value, AudioChannel.AMBIENT) * (if (focusDucked) 0.4f else 1f)
        ambientPlayer?.let { runCatching { it.stop(); it.release() } }
        ambientPlayer = buildLoopingTrack(pcm, initialGain = gain)
        runCatching { ambientPlayer?.play() }
    }

    fun onAppPaused() {
        pausedByLifecycle = true
        pauseMusic()
        synchronized(mediaLock) {
            activeMediaPlayers.forEach { mp -> runCatching { if (mp.isPlaying) mp.pause() } }
        }
    }

    fun onAppResumed() {
        pausedByLifecycle = false
        if (_settings.value.musicEnabled && hasAudioFocus) {
            val track = _currentTrack.value ?: MusicTrack.MAIN_MENU
            playMusic(track)
        }
    }

    fun pauseMusic() {
        runCatching { musicTrackPlayer?.pause() }
        runCatching { ambientPlayer?.pause() }
    }

    fun resumeMusic() {
        if (!_settings.value.musicEnabled || pausedByLifecycle || !hasAudioFocus) return
        runCatching { musicTrackPlayer?.play() }
        runCatching { ambientPlayer?.play() }
        applyMusicAndAmbientVolumes()
    }

    private fun duckMusicTemporarily(durationMs: Long) {
        duckJob?.cancel()
        duckJob = scope.launch(Dispatchers.Default) {
            duckFactor = 0.34f
            applyMusicAndAmbientVolumes()
            delay(durationMs)
            val steps = 8
            for (s in 1..steps) {
                duckFactor = 0.34f + (0.66f * s / steps)
                applyMusicAndAmbientVolumes()
                delay(55L)
            }
            duckFactor = 1f
            applyMusicAndAmbientVolumes()
        }
    }

    private fun fadeMusicVolumeTo(targetFactor: Float, durationMs: Long) {
        fadeJob?.cancel()
        fadeJob = scope.launch(Dispatchers.Default) {
            val steps = 10
            val stepDelay = (durationMs / steps).coerceAtLeast(16L)
            for (s in 1..steps) {
                val frac = s.toFloat() / steps
                val vol = mixer.channelVolume(_settings.value, AudioChannel.MUSIC) *
                    duckFactor * (if (focusDucked) 0.4f else 1f) * (frac * targetFactor)
                runCatching { musicTrackPlayer?.setVolume(vol.coerceIn(0f, 1f)) }
                delay(stepDelay)
            }
        }
    }

    private fun fadeOutAndReleaseMusic() {
        val old = musicTrackPlayer ?: return
        musicTrackPlayer = null
        runCatching {
            old.setVolume(0f)
            old.stop()
            old.release()
        }
    }

    private fun applyMusicAndAmbientVolumes() {
        val focusMult = if (focusDucked) 0.4f else 1f
        val musicGain = mixer.channelVolume(_settings.value, AudioChannel.MUSIC) * duckFactor * focusMult
        val ambientGain = mixer.channelVolume(_settings.value, AudioChannel.AMBIENT) * duckFactor * focusMult
        runCatching { musicTrackPlayer?.setVolume(musicGain.coerceIn(0f, 1f)) }
        runCatching { ambientPlayer?.setVolume(ambientGain.coerceIn(0f, 1f)) }
    }

    private suspend fun playStaticVoice(samples: ShortArray, volume: Float, pitchFactor: Float) {
        var track: AudioTrack? = null
        try {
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
                        .setSampleRate(SoundSynthesizer.SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * 2)
                .build()

            track.write(samples, 0, samples.size)
            track.setVolume(volume.coerceIn(0f, 1f))
            if (pitchFactor != 1f) {
                runCatching {
                    val targetRate = (SoundSynthesizer.SAMPLE_RATE * pitchFactor).toInt().coerceIn(8000, 48000)
                    track.setPlaybackRate(targetRate)
                }
            }
            track.play()
            val durMs = ((samples.size * 1000L) / (SoundSynthesizer.SAMPLE_RATE * pitchFactor).toLong()) + 55L
            delay(durMs.coerceIn(40L, 1800L))
        } catch (_: Throwable) {
            // Safe no-op in headless/JVM/muted environments
        } finally {
            runCatching {
                track?.stop()
                track?.release()
            }
        }
    }

    private fun buildLoopingTrack(samples: ShortArray, initialGain: Float): AudioTrack? {
        return try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SoundSynthesizer.SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * 2)
                .build()
                .apply {
                    write(samples, 0, samples.size)
                    setLoopPoints(0, samples.size, -1)
                    setVolume(initialGain.coerceIn(0f, 1f))
                }
        } catch (_: Throwable) {
            null
        }
    }

    private fun requestAudioFocus() {
        val am = systemAudio ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = focusRequest ?: AudioFocusRequest.Builder(SystemAudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(focusChangeListener)
                    .build()
                    .also { focusRequest = it }
                hasAudioFocus = am.requestAudioFocus(req) == SystemAudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                hasAudioFocus = am.requestAudioFocus(
                    focusChangeListener,
                    SystemAudioManager.STREAM_MUSIC,
                    SystemAudioManager.AUDIOFOCUS_GAIN
                ) == SystemAudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        }
    }

    fun release() {
        duckJob?.cancel()
        fadeJob?.cancel()
        fadeOutAndReleaseMusic()
        runCatching { ambientPlayer?.stop(); ambientPlayer?.release() }
        ambientPlayer = null
        synchronized(mediaLock) {
            activeMediaPlayers.forEach { mp -> runCatching { mp.stop(); mp.release() } }
            activeMediaPlayers.clear()
        }
        runCatching { soundPool?.release() }
        clipCache.clear()
        musicTrackCache.clear()
        mixer.reset()
        focusRequest?.let { req ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                runCatching { systemAudio?.abandonAudioFocusRequest(req) }
            }
        }
    }
}
