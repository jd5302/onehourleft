package com.example.onehourleft

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log

/**
 * 버튼을 누를 때 나는 소리 (res/raw/button_sound.mp3).
 * 짧은 효과음을 바로 재생하려고 SoundPool을 쓴다. 앱을 켤 때 [init]으로 한 번 불러 두고, 버튼에서 [play]를 부른다.
 */
object ButtonSound {
    private var pool: SoundPool? = null
    private var soundId = 0
    private var loaded = false

    fun init(context: Context) {
        if (pool != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val p = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attrs).build()
        p.setOnLoadCompleteListener { _, _, status ->
            loaded = status == 0
            if (!loaded) Log.e(TAG, "button_sound 불러오기 실패 status=$status")
        }
        soundId = p.load(context.applicationContext, R.raw.button_sound, 1)
        pool = p
    }

    /** 버튼 소리를 한 번 낸다. 아직 불러오는 중이면 조용히 넘어간다. */
    fun play() {
        val p = pool ?: return
        if (loaded) p.play(soundId, VOLUME, VOLUME, 1, 0, 1f)
    }

    fun release() {
        pool?.release()
        pool = null
        loaded = false
    }

    private const val TAG = "ButtonSound"
    private const val VOLUME = 1f
}
