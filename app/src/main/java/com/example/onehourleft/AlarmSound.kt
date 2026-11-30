package com.example.onehourleft

import android.content.Context
import android.media.MediaPlayer
import android.util.Log

/**
 * 프롤로그의 알람 소리 (res/raw/iphone_radial.mp3). [start]하면 처음부터 계속 반복해서 울리고, [stop]하면 멈춘다.
 * 앱을 켤 때 [init]으로 한 번 연결해 두고, 앱이 가려지면 멈췄다가 돌아오면 이어서 울린다. (호출은 MainActivity 생명주기에서)
 */
object AlarmSound {
    private var appContext: Context? = null
    private var player: MediaPlayer? = null
    private var wantPlaying = false   // 지금 울려야 하는 상태인가 (화면이 가려졌다 돌아오면 이어서 울리려고 기억)
    private var appVisible = true

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    /** 알람을 처음부터 울리기 시작한다 (이미 울리고 있으면 그대로 둔다). */
    fun start() {
        if (wantPlaying) return
        wantPlaying = true
        apply()
    }

    /** 알람을 끈다. 다음에 [start]하면 처음부터 다시 울린다. */
    fun stop() {
        wantPlaying = false
        player?.let {
            if (it.isPlaying) it.pause()
            it.seekTo(0)
        }
    }

    fun onAppResume() {
        appVisible = true
        apply()
    }

    fun onAppPause() {
        appVisible = false
        player?.let { if (it.isPlaying) it.pause() }
    }

    fun release() {
        wantPlaying = false
        player?.release()
        player = null
    }

    private fun apply() {
        if (!wantPlaying || !appVisible) return
        val ctx = appContext ?: return
        if (player == null) {
            player = MediaPlayer.create(ctx, R.raw.iphone_radial)?.apply {
                isLooping = true
                setVolume(VOLUME, VOLUME)
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "알람 재생 오류 what=$what extra=$extra")
                    false
                }
            }
            if (player == null) Log.e(TAG, "MediaPlayer.create 실패: iphone_radial을 열 수 없습니다")
        }
        player?.let { if (!it.isPlaying) it.start() }
    }

    private const val TAG = "AlarmSound"
    private const val VOLUME = 1f
}
