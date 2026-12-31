package com.example.kingdom.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.example.R

enum class SoundEffect {
    CLICK,
    BUILD,
    COIN,
    SWORD,
    BOW,
    HORN,
    VICTORY,
    FISH,
    CHOP,
    MINE,
    HAMMER,
    CATAPULT,
    GATE,
    MARCH,
    BELL,
    DEFEAT,
}

enum class MusicTheme(val titleFa: String, val subtitleFa: String) {
    PEACE("سپیده‌دم دره", "عود، نی و دف آرام دره سبز"),
    ROYAL_COURT("تالار پادشاه", "سنتور و چنگ سلطنتی همراه شیپور"),
    CARAVAN("کاروان بازار", "مقام حجاز، عود شاد و تنبک"),
    WAR("طبل محاصره", "کوبه‌های سنگین جنگ و شیپور صلیبی"),
    NIGHT_VIGIL("نگهبانی شبانه", "تک‌نوازی نی در سکوت و نسیم شب"),
    FINAL_ASSAULT("نبرد سرنوشت", "ریتم ۶/۸ حماسی و دو شیپور نبرد"),
}

enum class AmbienceTheme(val titleFa: String) {
    WORLD("نسیم جنگل و پرندگان"),
    RIVER_MARSH("رودخانه و مرداب قیر"),
    NIGHT("شب و آواز جیرجیرک‌ها"),
    CASTLE_LIFE("هیاهوی قلعه و آهنگری"),
}

/**
 * High-fidelity 48kHz stereo medieval audio engine backed by 26 lossless PCM WAV assets in `res/raw/`:
 * - 6 looping stereo orchestral/Persian-Crusader music movements streamed via MediaPlayer
 * - 4 looping stereo biome ambience soundscapes streamed via MediaPlayer
 * - 16 zero-latency polyphonic stereo foley SFX preloaded into SoundPool
 */
class KingdomAudio(private val context: Context? = null) {
    private val appContext: Context? = context?.applicationContext

    private var musicPlayer: MediaPlayer? = null
    private var ambiencePlayer: MediaPlayer? = null
    private var soundPool: SoundPool? = null
    private val soundIds = mutableMapOf<SoundEffect, Int>()

    @Volatile private var sfxEnabled: Boolean = true
    @Volatile private var sfxVolume: Float = 0.8f
    @Volatile private var musicEnabled: Boolean = true
    @Volatile private var musicVolume: Float = 0.45f
    @Volatile private var currentTheme: MusicTheme = MusicTheme.PEACE
    @Volatile private var manualThemeOverride: MusicTheme? = null
    @Volatile private var currentAmbience: AmbienceTheme = AmbienceTheme.WORLD
    @Volatile private var ambienceActive: Boolean = false
    @Volatile private var loadedTheme: MusicTheme? = null
    @Volatile private var loadedAmbience: AmbienceTheme? = null

    init {
        initSoundPool()
    }

    private fun initSoundPool() {
        val ctx = appContext ?: return
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(14)
                .setAudioAttributes(attrs)
                .build()
            soundIds[SoundEffect.CLICK] = pool.load(ctx, R.raw.sfx_click, 1)
            soundIds[SoundEffect.BUILD] = pool.load(ctx, R.raw.sfx_build, 1)
            soundIds[SoundEffect.COIN] = pool.load(ctx, R.raw.sfx_coin, 1)
            soundIds[SoundEffect.SWORD] = pool.load(ctx, R.raw.sfx_sword, 1)
            soundIds[SoundEffect.BOW] = pool.load(ctx, R.raw.sfx_bow, 1)
            soundIds[SoundEffect.HORN] = pool.load(ctx, R.raw.sfx_horn, 1)
            soundIds[SoundEffect.VICTORY] = pool.load(ctx, R.raw.sfx_victory, 1)
            soundIds[SoundEffect.FISH] = pool.load(ctx, R.raw.sfx_fish, 1)
            soundIds[SoundEffect.CHOP] = pool.load(ctx, R.raw.sfx_chop, 1)
            soundIds[SoundEffect.MINE] = pool.load(ctx, R.raw.sfx_mine, 1)
            soundIds[SoundEffect.HAMMER] = pool.load(ctx, R.raw.sfx_hammer, 1)
            soundIds[SoundEffect.CATAPULT] = pool.load(ctx, R.raw.sfx_catapult, 1)
            soundIds[SoundEffect.GATE] = pool.load(ctx, R.raw.sfx_gate, 1)
            soundIds[SoundEffect.MARCH] = pool.load(ctx, R.raw.sfx_march, 1)
            soundIds[SoundEffect.BELL] = pool.load(ctx, R.raw.sfx_bell, 1)
            soundIds[SoundEffect.DEFEAT] = pool.load(ctx, R.raw.sfx_defeat, 1)
            soundPool = pool
        }
    }

    fun activeMusicTheme(): MusicTheme = manualThemeOverride ?: currentTheme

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
        syncMusicPlayback()
        syncAmbiencePlayback()
    }

    fun setMusicTheme(
        theme: MusicTheme,
        playWorldAmbience: Boolean,
        ambienceTheme: AmbienceTheme = AmbienceTheme.WORLD,
    ) {
        val themeChanged = theme != currentTheme && manualThemeOverride == null
        currentTheme = theme
        ambienceActive = playWorldAmbience
        val ambChanged = ambienceTheme != currentAmbience
        currentAmbience = ambienceTheme
        if (themeChanged) {
            releaseMusicPlayer()
        }
        if (ambChanged) {
            releaseAmbiencePlayer()
        }
        syncMusicPlayback()
        syncAmbiencePlayback()
    }

    /** Manually lock a soundtrack movement from the Royal Soundtrack Hall, or pass null for Auto. */
    fun setManualMusicTrack(theme: MusicTheme?) {
        if (manualThemeOverride == theme) return
        manualThemeOverride = theme
        releaseMusicPlayer()
        syncMusicPlayback()
    }

    @Volatile private var appInForeground: Boolean = true

    fun startMusic() = syncMusicPlayback()

    fun pauseAll() {
        appInForeground = false
        runCatching {
            if (musicPlayer?.isPlaying == true) musicPlayer?.pause()
        }
        runCatching {
            if (ambiencePlayer?.isPlaying == true) ambiencePlayer?.pause()
        }
        runCatching { soundPool?.autoPause() }
    }

    fun resumeAll() {
        appInForeground = true
        runCatching { soundPool?.autoResume() }
        syncMusicPlayback()
        syncAmbiencePlayback()
    }

    fun stopMusic() {
        releaseMusicPlayer()
        releaseAmbiencePlayer()
        runCatching { soundPool?.autoPause() }
    }

    private fun musicResFor(theme: MusicTheme): Int = when (theme) {
        MusicTheme.PEACE -> R.raw.music_kingdom_peace
        MusicTheme.ROYAL_COURT -> R.raw.music_royal_court
        MusicTheme.CARAVAN -> R.raw.music_market_caravan
        MusicTheme.WAR -> R.raw.music_kingdom_war
        MusicTheme.NIGHT_VIGIL -> R.raw.music_night_vigil
        MusicTheme.FINAL_ASSAULT -> R.raw.music_final_assault
    }

    private fun ambienceResFor(theme: AmbienceTheme): Int = when (theme) {
        AmbienceTheme.WORLD -> R.raw.ambient_world
        AmbienceTheme.RIVER_MARSH -> R.raw.ambient_river_marsh
        AmbienceTheme.NIGHT -> R.raw.ambient_night_cricket
        AmbienceTheme.CASTLE_LIFE -> R.raw.ambient_bazaar_bustle
    }

    private fun syncMusicPlayback() {
        val ctx = appContext ?: return
        if (!appInForeground || !musicEnabled || musicVolume <= 0.01f) {
            runCatching {
                if (musicPlayer?.isPlaying == true) musicPlayer?.pause()
            }
            return
        }
        val target = activeMusicTheme()
        runCatching {
            if (musicPlayer == null || loadedTheme != target) {
                releaseMusicPlayer()
                val mp = MediaPlayer.create(ctx, musicResFor(target)) ?: return
                mp.isLooping = true
                mp.setVolume(musicVolume, musicVolume)
                mp.start()
                musicPlayer = mp
                loadedTheme = target
            } else {
                musicPlayer?.setVolume(musicVolume, musicVolume)
                if (musicPlayer?.isPlaying == false) {
                    musicPlayer?.start()
                }
            }
        }
    }

    private fun syncAmbiencePlayback() {
        val ctx = appContext ?: return
        if (!appInForeground || !ambienceActive || !sfxEnabled || sfxVolume <= 0.01f) {
            runCatching {
                if (ambiencePlayer?.isPlaying == true) ambiencePlayer?.pause()
            }
            return
        }
        runCatching {
            val ambVol = (sfxVolume * 0.24f).coerceIn(0f, 0.34f)
            if (ambiencePlayer == null || loadedAmbience != currentAmbience) {
                releaseAmbiencePlayer()
                val mp = MediaPlayer.create(ctx, ambienceResFor(currentAmbience)) ?: return
                mp.isLooping = true
                mp.setVolume(ambVol, ambVol)
                mp.start()
                ambiencePlayer = mp
                loadedAmbience = currentAmbience
            } else {
                ambiencePlayer?.setVolume(ambVol, ambVol)
                if (ambiencePlayer?.isPlaying == false) {
                    ambiencePlayer?.start()
                }
            }
        }
    }

    fun play(effect: SoundEffect) {
        if (!sfxEnabled || sfxVolume <= 0.01f) return
        val pool = soundPool ?: return
        val id = soundIds[effect] ?: return
        runCatching {
            val rate = when (effect) {
                SoundEffect.CLICK -> 1.0f
                SoundEffect.SWORD, SoundEffect.CHOP, SoundEffect.MINE, SoundEffect.HAMMER ->
                    0.93f + (System.nanoTime() and 7) * 0.02f
                SoundEffect.BOW, SoundEffect.MARCH ->
                    0.95f + (System.nanoTime() and 7) * 0.015f
                else -> 1.0f
            }
            val gain = (sfxVolume * 0.85f).coerceIn(0f, 1f)
            pool.play(id, gain, gain, 1, 0, rate)
        }
    }

    private fun releaseMusicPlayer() {
        runCatching {
            musicPlayer?.stop()
            musicPlayer?.release()
        }
        musicPlayer = null
        loadedTheme = null
    }

    private fun releaseAmbiencePlayer() {
        runCatching {
            ambiencePlayer?.stop()
            ambiencePlayer?.release()
        }
        ambiencePlayer = null
        loadedAmbience = null
    }

    fun release() {
        releaseMusicPlayer()
        releaseAmbiencePlayer()
        runCatching { soundPool?.release() }
        soundPool = null
        soundIds.clear()
    }
}
