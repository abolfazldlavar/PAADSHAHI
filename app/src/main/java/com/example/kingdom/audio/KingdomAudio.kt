package com.example.kingdom.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class SoundEffect { CLICK, BUILD, COIN, SWORD, BOW, HORN, VICTORY, FISH }

/**
 * Lightweight, copyright-free procedural medieval audio engine using Android AudioTrack.
 * Generates warm lute/harp background ambiance and crisp strategy SFX without bloated MP3 assets.
 */
class KingdomAudio {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null

    @Volatile private var sfxEnabled: Boolean = true
    @Volatile private var sfxVolume: Float = 0.8f
    @Volatile private var musicEnabled: Boolean = true
    @Volatile private var musicVolume: Float = 0.45f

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
        if (musicEnabled && musicVolume > 0.01f) {
            startMusic()
        } else {
            stopMusic()
        }
    }

    fun startMusic() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            runCatching {
                val sampleRate = 22050
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(4096)

                val track = AudioTrack.Builder()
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
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()
                // Original Crusader-inspired medieval Hijaz/Dorian arrangement:
                // plucked oud arpeggio + soft frame drum (darbuka) + deep bowed drone
                val oudPhraseA = doubleArrayOf(
                    293.66, 311.13, 369.99, 392.00, 440.00, 392.00, 369.99, 311.13,
                    293.66, 369.99, 440.00, 466.16, 440.00, 392.00, 369.99, 293.66,
                )
                val oudPhraseB = doubleArrayOf(
                    440.00, 466.16, 587.33, 466.16, 440.00, 392.00, 369.99, 392.00,
                    311.13, 369.99, 392.00, 369.99, 311.13, 293.66, 220.00, 293.66,
                )
                val bassNotes = doubleArrayOf(146.83, 146.83, 155.56, 146.83, 110.00, 116.54, 146.83, 146.83)
                val stepDurationSec = 0.40
                val samplesPerStep = (sampleRate * stepDurationSec).toInt()
                val buf = ShortArray(samplesPerStep)
                var step = 0

                while (isActive && musicEnabled) {
                    val phrase = if ((step / 16) % 2 == 0) oudPhraseA else oudPhraseB
                    val oudFreq = phrase[step % phrase.size]
                    val bassFreq = bassNotes[(step / 4) % bassNotes.size]
                    val accentBeat = step % 4 == 0
                    val drumDum = step % 8 == 0 || step % 8 == 3
                    val drumTak = step % 4 == 2 || step % 8 == 6
                    val vol = (musicVolume * 0.24f).coerceIn(0f, 0.36f)

                    for (i in 0 until samplesPerStep) {
                        val t = i.toDouble() / sampleRate
                        // Plucked oud string harmonics with warm body decay
                        val oudEnv = exp(-t * 5.2) * (1.0 - exp(-t * 140.0))
                        val oud = sin(2.0 * PI * oudFreq * t) +
                            0.45 * sin(4.0 * PI * oudFreq * t) +
                            0.20 * sin(6.0 * PI * oudFreq * t)

                        // Deep bowed string drone
                        val droneEnv = (if (accentBeat) 0.85 else 0.65) * exp(-t * 0.9)
                        val drone = 0.38 * sin(2.0 * PI * bassFreq * t) + 0.16 * sin(3.0 * PI * bassFreq * t)

                        // Frame drum (dum & tak) for authentic medieval pulse
                        var perc = 0.0
                        if (drumDum) {
                            val dFreq = 92.0 * exp(-t * 18.0) + 46.0
                            perc += sin(2.0 * PI * dFreq * t) * exp(-t * 16.0) * 0.55
                        }
                        if (drumTak) {
                            perc += (sin(2.0 * PI * 380.0 * t) + 0.5 * sin(2.0 * PI * 760.0 * t)) * exp(-t * 42.0) * 0.24
                        }

                        val sample = (oud * oudEnv * 0.85 + drone * droneEnv + perc) * vol
                        buf[i] = (sample * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                    track.write(buf, 0, buf.size)
                    step++
                }
                track.stop()
                track.release()
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    fun play(effect: SoundEffect) {
        if (!sfxEnabled || sfxVolume <= 0.01f) return
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val (durSec, freqs, decay) = when (effect) {
                    SoundEffect.CLICK -> Triple(0.06, doubleArrayOf(520.0), 30.0)
                    SoundEffect.BUILD -> Triple(0.18, doubleArrayOf(140.0, 220.0), 14.0)
                    SoundEffect.COIN -> Triple(0.16, doubleArrayOf(987.0, 1318.0), 16.0)
                    SoundEffect.FISH -> Triple(0.20, doubleArrayOf(440.0, 660.0), 12.0)
                    SoundEffect.SWORD -> Triple(0.11, doubleArrayOf(820.0, 410.0), 22.0)
                    SoundEffect.BOW -> Triple(0.10, doubleArrayOf(320.0, 600.0), 25.0)
                    SoundEffect.HORN -> Triple(0.55, doubleArrayOf(196.0, 293.66), 3.0)
                    SoundEffect.VICTORY -> Triple(0.65, doubleArrayOf(293.66, 369.99, 440.0, 587.33), 2.5)
                }
                val total = (sampleRate * durSec).toInt()
                val buf = ShortArray(total)
                val vol = sfxVolume * 0.25f
                for (i in 0 until total) {
                    val t = i.toDouble() / sampleRate
                    val stepIdx = (i * freqs.size / total).coerceIn(0, freqs.lastIndex)
                    val f = freqs[stepIdx]
                    val env = exp(-t * decay)
                    val w = sin(2.0 * PI * f * t) + 0.3 * sin(4.0 * PI * f * t)
                    buf[i] = (w * env * vol * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                val track = AudioTrack.Builder()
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
                    .setBufferSizeInBytes(buf.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(buf, 0, buf.size)
                track.play()
                Thread.sleep((durSec * 1000).toLong() + 40L)
                track.release()
            }
        }
    }

    fun release() {
        stopMusic()
    }
}
