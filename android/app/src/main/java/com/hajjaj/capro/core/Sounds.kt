package com.hajjaj.capro.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import com.hajjaj.capro.R

// أصوات التطبيق
enum class Sound(val res: Int) {
    Splash(R.raw.splash),
    Shutter(R.raw.shutter),
    Success(R.raw.success),
    Tick(R.raw.tick),
    Error(R.raw.error),
    Delete(R.raw.delete),
    Unlock(R.raw.unlock),
}

object Sounds {
    var enabled = true

    private var pool: SoundPool? = null
    private var audio: AudioManager? = null
    private val ids = mutableMapOf<Sound, Int>()

    fun init(context: Context) {
        if (pool != null) return
        val app = context.applicationContext
        audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        pool = SoundPool.Builder()
            .setMaxStreams(3)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
            .also { p -> Sound.entries.forEach { ids[it] = p.load(app, it.res, 1) } }
    }

    // ما نصدر صوت إذا الجوال على الصامت أو الهزاز
    fun play(sound: Sound) {
        if (!enabled || audio?.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val id = ids[sound] ?: return
        pool?.play(id, 1f, 1f, 1, 0, 1f)
    }
}
