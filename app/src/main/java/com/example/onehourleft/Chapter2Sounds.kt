package com.example.onehourleft

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import androidx.annotation.RawRes
import kotlin.random.Random

/**
 * 챕터 2의 짧은 효과음들. 연달아 자주 나는 소리라서 재생기를 매번 새로 만들지 않고 SoundPool에 미리 불러 두었다가 바로 재생한다.
 *  - [push]: 푸앙이를 밀칠 때. body_fall_sound와 ch2_push 중 하나를 무작위로 낸다.
 *  - [step]: 캐릭터가 한 걸음 걸을 때 (ch2_puang_walk).
 * 앱을 켤 때 [init]으로 불러 두고, 앱이 끝날 때 [release]한다.
 */
object Chapter2Sounds {
    private var pool: SoundPool? = null
    private val loaded = HashSet<Int>()
    private var pushIds = IntArray(0)
    private var stepId = 0

    fun init(context: Context) {
        if (pool != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val p = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(attrs).build()
        p.setOnLoadCompleteListener { _, id, status ->
            if (status == 0) loaded.add(id) else Log.e(TAG, "소리 불러오기 실패 id=$id status=$status")
        }
        val ctx = context.applicationContext
        fun load(@RawRes res: Int) = p.load(ctx, res, 1)
        pushIds = intArrayOf(load(R.raw.body_fall_sound), load(R.raw.ch2_push))
        stepId = load(R.raw.ch2_puang_walk)
        pool = p
    }

    /** 푸앙이를 밀칠 때: 두 가지 소리 중 하나를 무작위로 낸다. */
    fun push() = play(pushIds[Random.nextInt(pushIds.size)], PUSH_VOLUME)

    /** 걸음 한 번. */
    fun step() = play(stepId, STEP_VOLUME)

    private fun play(id: Int, volume: Float) {
        val p = pool ?: return
        if (id in loaded) p.play(id, volume, volume, 1, 0, 1f)
    }

    fun release() {
        pool?.release()
        pool = null
        loaded.clear()
    }

    private const val TAG = "Chapter2Sounds"
    private const val PUSH_VOLUME = 1f
    private const val STEP_VOLUME = 0.7f
}
