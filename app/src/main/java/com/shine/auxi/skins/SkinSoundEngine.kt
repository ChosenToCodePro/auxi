package com.shine.auxi.skins

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import com.shine.auxi.SoundProfiles
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Plays only the sound definitions supplied by the currently active skin. */
class SkinSoundEngine(
    private val skin: AuxiSkin,
    context: Context
) {
    private val context = context.applicationContext
    private val lock = Any()
    private val callbackHandler = Handler(Looper.getMainLooper())
    private val activeEffects = mutableMapOf<SoundProfiles, MutableSet<AudioTrack>>()
    private val activeMediaEffects = mutableMapOf<SoundProfiles, MutableSet<MediaPlayer>>()
    private var backgroundTrack: AudioTrack? = null
    private var enabled = false
    private var foreground = false
    private var released = false

    fun setEnabled(value: Boolean) = synchronized(lock) {
        enabled = value
        if (value) startBackgroundMusicLocked() else stopAllLocked()
    }

    fun setForeground(value: Boolean) = synchronized(lock) {
        foreground = value
        if (value) startBackgroundMusicLocked() else stopAllLocked()
    }

    fun play(profile: SoundProfiles) = synchronized(lock) {
        if (released || !enabled || !foreground || profile == SoundProfiles.BGMUSIC) return
        val definition = skin.soundProfile(profile) ?: return

        val canOverlap = profile == SoundProfiles.INCREMENT || profile == SoundProfiles.DECREMENT
        if (!canOverlap) {
            val existingTracks = activeEffects[profile].orEmpty()
            val existingPlayers = activeMediaEffects[profile].orEmpty()
            if (existingTracks.any { it.playState == AudioTrack.PLAYSTATE_PLAYING } ||
                existingPlayers.any { it.isPlaying }
            ) {
                return
            }
            activeEffects.remove(profile)
            activeMediaEffects.remove(profile)
            existingTracks.forEach { runCatching { it.release() } }
            existingPlayers.forEach { runCatching { it.release() } }
        }

        definition.rawResourceId?.let { resourceId ->
            playResourceLocked(profile, resourceId, definition.gain)
            return
        }

        val samples = synthesize(definition)
        if (samples.isEmpty()) return
        val track = createTrack(samples, isMusic = false) ?: return
        track.setVolume(definition.gain.coerceIn(0f, 1f))
        activeEffects.getOrPut(profile) { mutableSetOf() }.add(track)
        updateBackgroundVolumeLocked()
        track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
            override fun onMarkerReached(trackFromCallback: AudioTrack) {
                synchronized(lock) {
                    activeEffects[profile]?.let { tracks ->
                        if (!tracks.remove(trackFromCallback)) return@synchronized
                        if (tracks.isEmpty()) activeEffects.remove(profile)
                        runCatching { trackFromCallback.release() }
                        updateBackgroundVolumeLocked()
                    }
                }
            }
            override fun onPeriodicNotification(trackFromCallback: AudioTrack) = Unit
        }, callbackHandler)
        track.notificationMarkerPosition = samples.size
        track.play()
    }

    fun release(): Unit = synchronized(lock) {
        if (released) return
        released = true
        stopAllLocked()
    }
    private fun startBackgroundMusicLocked() {
        if (released || !enabled || !foreground || backgroundTrack != null) return
        val definition = skin.soundProfile(SoundProfiles.BGMUSIC) ?: return
        if (!definition.loops) return
        val samples = synthesize(definition)
        if (samples.isEmpty()) return
        val track = createTrack(samples, isMusic = true) ?: return
        if (runCatching { track.setLoopPoints(0, samples.size, -1) }.isFailure) {
            runCatching { track.release() }
            return
        }
        backgroundTrack = track
        updateBackgroundVolumeLocked(definition.gain)
        track.play()
    }

    private fun updateBackgroundVolumeLocked(baseGain: Float? = null) {
        val track = backgroundTrack ?: return
        val configuredGain = baseGain
            ?: skin.soundProfile(SoundProfiles.BGMUSIC)?.gain
            ?: return
        val ducking = if (activeEffects.isEmpty() && activeMediaEffects.isEmpty()) 1f else 0.24f
        runCatching { track.setVolume((configuredGain * ducking).coerceIn(0f, 1f)) }
    }

    private fun playResourceLocked(profile: SoundProfiles, resourceId: Int, gain: Float) {
        val player = runCatching { MediaPlayer.create(context, resourceId) }.getOrNull() ?: return
        player.setVolume(gain.coerceIn(0f, 1f), gain.coerceIn(0f, 1f))
        val players = activeMediaEffects.getOrPut(profile) { mutableSetOf() }
        players.add(player)
        updateBackgroundVolumeLocked()
        player.setOnCompletionListener { completedPlayer ->
            synchronized(lock) {
                val activePlayers = activeMediaEffects[profile]
                if (activePlayers?.remove(completedPlayer) == true) {
                    if (activePlayers.isEmpty()) activeMediaEffects.remove(profile)
                    runCatching { completedPlayer.release() }
                    updateBackgroundVolumeLocked()
                }
            }
        }
        runCatching { player.start() }.onFailure {
            activeMediaEffects[profile]?.let { activePlayers ->
                activePlayers.remove(player)
                if (activePlayers.isEmpty()) activeMediaEffects.remove(profile)
            }
            runCatching { player.release() }
            updateBackgroundVolumeLocked()
        }
    }

    private fun stopAllLocked() {
        activeEffects.values.flatten().forEach { track ->
            runCatching { track.stop() }
            runCatching { track.release() }
        }
        activeEffects.clear()
        activeMediaEffects.values.flatten().forEach { player ->
            runCatching { player.stop() }
            runCatching { player.release() }
        }
        activeMediaEffects.clear()
        backgroundTrack?.let { track ->
            runCatching { track.stop() }
            runCatching { track.release() }
        }
        backgroundTrack = null
    }

    private fun createTrack(samples: ShortArray, isMusic: Boolean): AudioTrack? {
        val attributes = AudioAttributes.Builder()
            .setUsage(if (isMusic) AudioAttributes.USAGE_GAME else AudioAttributes.USAGE_GAME)
            .setContentType(if (isMusic) AudioAttributes.CONTENT_TYPE_MUSIC else AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val format = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        return runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(samples.size * Short.SIZE_BYTES)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
                .also { track ->
                    check(track.state == AudioTrack.STATE_INITIALIZED)
                    val written = track.write(samples, 0, samples.size, AudioTrack.WRITE_BLOCKING)
                    check(written == samples.size)
                }
        }.getOrElse { null }
    }

    private fun synthesize(definition: SkinSoundDefinition): ShortArray {
        val totalFrames = definition.notes.sumOf { note ->
            (SAMPLE_RATE * note.durationMillis.coerceAtLeast(1) / 1_000)
        }
        if (totalFrames <= 0) return ShortArray(0)
        val result = ShortArray(totalFrames)
        var frameOffset = 0
        definition.notes.forEach { note ->
            val frames = SAMPLE_RATE * note.durationMillis.coerceAtLeast(1) / 1_000
            val attackFrames = max(1, (frames * 0.08f).toInt())
            val releaseFrames = max(1, (frames * 0.24f).toInt())
            var phase = 0.0
            val noise = Random.Default
            for (frame in 0 until frames) {
                val progress = frame.toFloat() / max(frames - 1, 1)
                val frequency = note.startFrequencyHz +
                    (note.endFrequencyHz - note.startFrequencyHz) * progress
                phase += 2.0 * PI * frequency / SAMPLE_RATE
                val envelope = min(1f, frame.toFloat() / attackFrames) *
                    min(1f, (frames - frame).toFloat() / releaseFrames)
                val fundamental = sin(phase)
                val wave = when (note.waveform) {
                    SkinSoundWaveform.SINE -> fundamental.toFloat()
                    SkinSoundWaveform.PLUCK -> (
                        fundamental * 0.78 + sin(phase * 2.01) * 0.22
                    ).toFloat() * exp(-progress * 3.2f)
                    SkinSoundWaveform.CHIME -> (
                        fundamental * 0.58 + sin(phase * 2.73) * 0.28 + sin(phase * 4.17) * 0.14
                    ).toFloat() * exp(-progress * 1.8f)
                    SkinSoundWaveform.SOFT_NOISE -> {
                        val hiss = noise.nextFloat() * 2f - 1f
                        (fundamental.toFloat() * 0.56f + hiss * 0.18f)
                    }
                }
                val value = (wave * envelope * note.gain)
                    .coerceIn(-1f, 1f)
                result[frameOffset + frame] = (value * Short.MAX_VALUE).toInt().toShort()
            }
            frameOffset += frames
        }
        return result
    }

    private companion object {
        const val SAMPLE_RATE = 22_050
    }
}
