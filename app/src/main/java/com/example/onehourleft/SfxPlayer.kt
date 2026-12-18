package com.example.onehourleft

import android.content.Context
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer
import android.util.Log
import androidx.annotation.RawRes

/**
 * 길이가 있는 효과음(예: 챕터 1의 gta_sound, shining)을 한 번 재생한다. 소리가 끝나면 알아서 정리된다.
 * 앱을 켤 때 [init]으로 연결해 두고, 앱이 가려지면 멈췄다가 돌아오면 이어서 재생한다. (호출은 MainActivity 생명주기에서)
 * 아주 짧은 효과음(버튼, shock)은 SoundPool을 쓰는 ButtonSound/ShockSound가 맡는다.
 */
object SfxPlayer {
    private var appContext: Context? = null
    private val active = mutableListOf<MediaPlayer>()
    private val pausedByApp = mutableListOf<MediaPlayer>()
    private val boosters = mutableMapOf<MediaPlayer, LoudnessEnhancer>() // 증폭 중인 소리

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    /**
     * 소리를 미리 불러만 두고 재생은 나중에 한다. 버튼을 누르는 순간 바로 소리를 내야 할 때 쓴다.
     * 쓰지 않고 장면이 끝나면 [Prepared.releaseIfUnused]로 정리한다.
     */
    fun prepare(@RawRes resId: Int, loop: Boolean = false, volume: Float = 1f, boostDb: Float = 0f): Prepared {
        val ctx = appContext ?: return Prepared(null)
        val p = MediaPlayer.create(ctx, resId)
        if (p == null) {
            Log.e(TAG, "MediaPlayer.create 실패: 리소스 $resId 를 열 수 없습니다")
            return Prepared(null)
        }
        p.isLooping = loop
        p.setVolume(volume, volume)
        // 볼륨(최대 1.0)보다 더 키워야 하는 소리는 소리 자체를 증폭한다 ([boostDb] 데시벨만큼)
        if (boostDb > 0f) {
            try {
                boosters[p] = LoudnessEnhancer(p.audioSessionId).apply {
                    setTargetGain((boostDb * 100f).toInt()) // 단위: 밀리벨
                    enabled = true
                }
            } catch (e: Exception) {
                Log.e(TAG, "소리 증폭 실패: ${e.message}")
            }
        }
        p.setOnCompletionListener { discard(it) }
        p.setOnErrorListener { mp, what, extra ->
            Log.e(TAG, "재생 오류 what=$what extra=$extra")
            discard(mp)
            true
        }
        active.add(p)
        return Prepared(p)
    }

    /**
     * [resId] 소리를 처음부터 재생한다. [loop]가 true면 [stopAll]로 멈출 때까지 계속 반복한다
     * (영상 장면이 끝날 때 VideoCutscene이 멈춰 준다).
     */
    fun play(@RawRes resId: Int, loop: Boolean = false, volume: Float = 1f, boostDb: Float = 0f): Prepared =
        prepare(resId, loop, volume, boostDb).also { it.start() }

    /** [prepare]로 불러 둔 소리 하나. */
    class Prepared internal constructor(private val player: MediaPlayer?) {
        private var started = false

        /** 지금 재생을 시작한다 (한 번만). */
        fun start() {
            val p = player ?: return
            if (started) return
            started = true
            try { p.start() } catch (_: IllegalStateException) { }
        }

        /** 아직 살아 있나 (장면이 바뀌며 [stopAll]로 정리됐으면 false) */
        fun isActive(): Boolean = player?.let { it in SfxPlayer.active } ?: false

        /** 재생 중이든 아니든 바로 멈추고 정리한다 (반복 재생하던 소리를 끌 때). */
        fun stop() {
            player?.let { SfxPlayer.discard(it) }
        }

        /** 한 번도 재생하지 않았으면 정리한다. 이미 재생을 시작했으면 끝까지 울리도록 그대로 둔다. */
        fun releaseIfUnused() {
            val p = player ?: return
            if (!started) SfxPlayer.discard(p)
        }
    }

    /** 재생 중인 효과음을 모두 멈춘다. (장면이 끝날 때) */
    fun stopAll() {
        active.toList().forEach { discard(it) }
    }

    fun onAppPause() {
        active.forEach { if (it.isPlaying) { it.pause(); pausedByApp.add(it) } }
    }

    fun onAppResume() {
        pausedByApp.toList().forEach { if (it in active) it.start() }
        pausedByApp.clear()
    }

    fun release() {
        stopAll()
        pausedByApp.clear()
    }

    private fun discard(p: MediaPlayer) {
        active.remove(p)
        pausedByApp.remove(p)
        boosters.remove(p)?.let { try { it.release() } catch (_: Exception) { } }
        try { p.release() } catch (_: Exception) { }
    }

    private const val TAG = "SfxPlayer"
}
