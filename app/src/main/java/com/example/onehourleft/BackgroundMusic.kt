package com.example.onehourleft

import android.content.Context
import android.media.MediaPlayer
import android.util.Log

/**
 * 앱 전체 배경음악 (res/raw/bg_music.mp3). 앱이 켜지면 바로 재생되고, 끝나면 처음부터 계속 반복한다.
 *  - 앱이 가려지면(홈 버튼, 화면 꺼짐) 멈췄다가 돌아오면 이어서 재생한다. (MainActivity 생명주기에서 [start]/[pause] 호출)
 *  - 프롤로그처럼 음악을 꺼야 하는 장면에서는 [setAllowed]로 끄고, 다시 켜면 멈춘 곳에서 이어서 재생한다.
 */
class BackgroundMusic(context: Context) {
    private val appContext = context.applicationContext
    private var player: MediaPlayer? = null
    private var allowed = true      // 지금 장면에서 음악을 틀어도 되는가
    private var appVisible = false  // 앱이 화면에 보이는가

    /** 앱이 화면에 보일 때 (onResume) */
    fun start() {
        appVisible = true
        update()
    }

    /** 앱이 가려질 때 (onPause) */
    fun pause() {
        appVisible = false
        update()
    }

    /** 장면에 따라 음악을 켜고 끈다. 끄면 그 자리에서 멈추고, 켜면 이어서 재생한다. */
    fun setAllowed(value: Boolean) {
        if (allowed == value) return
        allowed = value
        update()
    }

    /** 앱이 완전히 끝날 때 자원을 돌려준다. */
    fun release() {
        player?.release()
        player = null
    }

    private fun update() {
        if (allowed && appVisible) play() else player?.let { if (it.isPlaying) it.pause() }
    }

    private fun play() {
        if (player == null) {
            player = MediaPlayer.create(appContext, R.raw.bg_music)?.apply {
                isLooping = true
                setVolume(VOLUME, VOLUME)
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "재생 오류 what=$what extra=$extra")
                    false
                }
            }
            // 만들어지지 않으면 소리가 안 나는 이유가 여기서 보인다 (Logcat에서 "BGM" 검색)
            if (player == null) Log.e(TAG, "MediaPlayer.create 실패: bg_music을 열 수 없습니다") else Log.i(TAG, "bg_music 준비됨")
        }
        player?.let {
            if (!it.isPlaying) it.start()
            Log.i(TAG, "재생 중=${it.isPlaying} 길이=${it.duration}ms")
        }
    }

    private companion object {
        const val TAG = "BGM"
        // 효과음이 묻히지 않도록 배경음악은 작게 깐다
        const val VOLUME = 0.5f
    }
}
