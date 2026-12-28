package com.example.kingdom.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class SoundEffect {
    CLICK, BUILD, COIN, SWORD, BOW, HORN, VICTORY, FISH,
    FOOTSTEP, HORSE, WATER, BIRD, HAMMER, ARROW_HIT, DOOR
}

/**
 * Procedural, asset-free medieval audio for PAADSHAHI.
 *
 * The engine deliberately keeps the public API small so existing game screens can keep
 * calling updateSettings/startMusic/stopMusic/play/release without migration.
 */
class KingdomAudio {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null

    @Volatile private var sfxEnabled = true
    @Volatile private var sfxVolume = 0.8f
    @Volatile private var musicEnabled = true
    @Volatile private var musicVolume = 0.45f

    fun updateSettings(
        soundEnabled: Boolean,
        sfxVol: Float,
        musicOn: Boolean,
        musicVol: Float,
    ) {
        sfxEnabled = soundEnabled
        sfxVolume = sfxVol.coerceIn(0f, 1f)
        musicEnabled = musicOn
        musicVolume = musicVol.coerceIn(0f, 1f)
        if (musicEnabled && musicVolume > 0.01f) startMusic() else stopMusic()
    }

    @Synchronized
    fun startMusic() {
        if (!musicEnabled || musicVolume <= 0.01f || musicJob?.isActive == true) return
        musicJob = scope.launch {
            var track: AudioTrack? = null
            try {
                val sampleRate = 44100
                val minBuffer = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_STEREO,
                    AudioFormat.ENCODING_PCM_16BIT,
                )
                if (minBuffer <= 0) return@launch
                val chunkFrames = 4410 // 100 ms; keeps cancellation and volume changes responsive
                val createdTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuffer, chunkFrames * 4 * 2))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                track = createdTrack
                val audioTrack = createdTrack
                if (audioTrack.state != AudioTrack.STATE_INITIALIZED) return@launch
                audioTrack.setVolume(1f)
                audioTrack.play()

                // A gentle Dorian/Hijaz-flavoured court theme: plucked string, low drone,
                // restrained frame-drum accents and a second answering melody.
                val melodyA = doubleArrayOf(
                    293.66, 311.13, 369.99, 392.00, 440.00, 392.00, 369.99, 311.13,
                    293.66, 369.99, 440.00, 466.16, 440.00, 392.00, 369.99, 293.66,
                )
                val melodyB = doubleArrayOf(
                    440.00, 466.16, 587.33, 466.16, 440.00, 392.00, 369.99, 392.00,
                    311.13, 369.99, 392.00, 369.99, 311.13, 293.66, 220.00, 293.66,
                )
                val bass = doubleArrayOf(146.83, 146.83, 110.00, 116.54, 130.81, 116.54, 110.00, 146.83)
                val phraseFrames = sampleRate * 3 / 5
                val frames = ShortArray(chunkFrames * 2)
                var absoluteFrame = 0L

                while (isActive && musicEnabled && musicVolume > 0.01f) {
                    val phraseStep = ((absoluteFrame / phraseFrames).toInt() % 32)
                    val notes = if (phraseStep < 16) melodyA else melodyB
                    val note = notes[phraseStep % 16]
                    val bassNote = bass[(phraseStep / 4) % bass.size]
                    val stepFrame = (absoluteFrame % phraseFrames).toInt()
                    val volume = musicVolume.coerceIn(0f, 1f) * 0.19
                    for (frame in 0 until chunkFrames) {
                        val localFrame = stepFrame + frame
                        val t = localFrame.toDouble() / sampleRate
                        val noteEnv = exp(-t * 4.2) * (1.0 - exp(-t * 100.0))
                        val pluck = sin(2.0 * PI * note * t) +
                            0.42 * sin(2.0 * PI * note * 2.01 * t) +
                            0.17 * sin(2.0 * PI * note * 3.98 * t)
                        val drone = sin(2.0 * PI * bassNote * (absoluteFrame + frame) / sampleRate) * 0.18 +
                            sin(2.0 * PI * bassNote * 1.5 * (absoluteFrame + frame) / sampleRate) * 0.07

                        val beatFrame = localFrame % (sampleRate * 3 / 10)
                        val beatT = beatFrame.toDouble() / sampleRate
                        val beatInBar = (phraseStep * 2 + localFrame / (sampleRate * 3 / 10)) % 8
                        var drum = 0.0
                        if (beatInBar == 0 || beatInBar == 4) {
                            val low = 58.0 + 34.0 * exp(-beatT * 24.0)
                            drum += sin(2.0 * PI * low * beatT) * exp(-beatT * 17.0) * 0.23
                        } else if (beatInBar == 2L || beatInBar == 6L) {
                            drum += (sin(2.0 * PI * 410.0 * beatT) +
                                0.35 * sin(2.0 * PI * 820.0 * beatT)) * exp(-beatT * 48.0) * 0.075
                        }
                        val sample = ((pluck * noteEnv * 0.58) + drone + drum) * volume
                        val left = (sample * 0.96 * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        val right = (sample * 0.88 * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        frames[frame * 2] = left.toShort()
                        frames[frame * 2 + 1] = right.toShort()
                    }
                    val written = audioTrack.write(frames, 0, frames.size, AudioTrack.WRITE_BLOCKING)
                    if (written < 0) break
                    absoluteFrame += chunkFrames
                }
            } catch (_: Exception) {
                // Audio hardware may be unavailable (emulator, focus change, device shutdown).
            } finally {
                runCatching { track?.pause() }
                runCatching { track?.flush() }
                runCatching { track?.stop() }
                runCatching { track?.release() }
            }
        }
    }

    @Synchronized
    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    fun play(effect: SoundEffect) {
        if (!sfxEnabled || sfxVolume <= 0.01f) return
        scope.launch {
            var track: AudioTrack? = null
            try {
                val sampleRate = 24000
                val duration = when (effect) {
                    SoundEffect.CLICK -> 0.055
                    SoundEffect.BUILD, SoundEffect.HAMMER -> 0.30
                    SoundEffect.COIN -> 0.22
                    SoundEffect.FISH, SoundEffect.WATER -> 0.32
                    SoundEffect.SWORD, SoundEffect.ARROW_HIT -> 0.18
                    SoundEffect.BOW -> 0.20
                    SoundEffect.HORN -> 0.72
                    SoundEffect.VICTORY -> 1.05
                    SoundEffect.FOOTSTEP -> 0.12
                    SoundEffect.HORSE -> 0.34
                    SoundEffect.BIRD -> 0.42
                    SoundEffect.DOOR -> 0.38
                }
                val count = (sampleRate * duration).toInt()
                val pcm = ShortArray(count)
                val volume = sfxVolume.coerceIn(0f, 1f) * 0.30
                val frequencies = when (effect) {
                    SoundEffect.CLICK -> doubleArrayOf(660.0, 880.0)
                    SoundEffect.BUILD, SoundEffect.HAMMER -> doubleArrayOf(145.0, 220.0, 175.0)
                    SoundEffect.COIN -> doubleArrayOf(784.0, 987.0, 1174.0)
                    SoundEffect.FISH, SoundEffect.WATER -> doubleArrayOf(390.0, 520.0, 660.0)
                    SoundEffect.SWORD -> doubleArrayOf(1250.0, 760.0, 430.0)
                    SoundEffect.ARROW_HIT -> doubleArrayOf(190.0, 330.0, 145.0)
                    SoundEffect.BOW -> doubleArrayOf(280.0, 430.0)
                    SoundEffect.HORN -> doubleArrayOf(146.83, 196.0, 220.0)
                    SoundEffect.VICTORY -> doubleArrayOf(293.66, 369.99, 440.0, 587.33)
                    SoundEffect.FOOTSTEP -> doubleArrayOf(82.0, 115.0)
                    SoundEffect.HORSE -> doubleArrayOf(95.0, 145.0, 210.0)
                    SoundEffect.BIRD -> doubleArrayOf(1450.0, 1880.0, 1660.0)
                    SoundEffect.DOOR -> doubleArrayOf(105.0, 155.0, 78.0)
                }
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val progress = i.toDouble() / count
                    val noteIndex = (progress * frequencies.size).toInt().coerceIn(0, frequencies.lastIndex)
                    val freq = frequencies[noteIndex]
                    val envelope = when (effect) {
                        SoundEffect.HORN, SoundEffect.VICTORY -> (1.0 - exp(-t * 22.0)) * exp(-t * 2.2)
                        SoundEffect.FOOTSTEP, SoundEffect.HAMMER, SoundEffect.ARROW_HIT -> exp(-t * 19.0)
                        else -> exp(-t * 8.5)
                    }
                    val fundamental = sin(2.0 * PI * freq * t)
                    val harmonic = sin(2.0 * PI * freq * 2.0 * t) * 0.28
                    val transient = if (effect == SoundEffect.SWORD || effect == SoundEffect.BOW ||
                        effect == SoundEffect.HAMMER || effect == SoundEffect.FOOTSTEP) {
                        sin(2.0 * PI * (1800.0 - 1200.0 * progress) * t) * exp(-t * 34.0) * 0.22
                    } else 0.0
                    val noise = if (effect == SoundEffect.WATER || effect == SoundEffect.BIRD) {
                        sin(2.0 * PI * (freq * 1.37) * t) * 0.18
                    } else 0.0
                    val value = (fundamental + harmonic + transient + noise) * envelope * volume
                    pcm[i] = (value * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }

                val createdTrack = AudioTrack.Builder()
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track = createdTrack
                val audioTrack = createdTrack
                if (audioTrack.state != AudioTrack.STATE_INITIALIZED) return@launch
                audioTrack.write(pcm, 0, pcm.size)
                audioTrack.play()
                delay((duration * 1000).toLong() + 60L)
            } catch (_: Exception) {
                // Ignore transient device/audio failures; never crash gameplay for a sound.
            } finally {
                runCatching { track?.stop() }
                runCatching { track?.release() }
            }
        }
    }

    fun release() {
        stopMusic()
        scope.cancel()
    }
}
