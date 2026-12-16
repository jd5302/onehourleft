package com.example.onehourleft

import android.net.Uri
import android.util.Log
import android.widget.VideoView
import androidx.annotation.RawRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * 화면 가득 동영상(res/raw의 mp4)을 한 번 재생하고, 끝나면 [onFinished]를 부른다. 영상은 소리 없이(무음) 재생하고,
 * 소리는 [onStarted]/[cues]에서 효과음으로 따로 낸다.
 *  - [onStarted]: 영상이 실제로 재생되기 시작한 순간 한 번
 *  - [cues]: (영상 시작 후 ms, 할 일) 목록. 영상 재생 위치가 그 시각에 닿으면 한 번씩 실행된다.
 * 영상의 비율이 화면과 다르면 검은 여백을 두고 비율을 지킨다. 끝나기 직전 [FADE_OUT_MS]ms 동안 서서히 검게 사라진다.
 */
@Composable
fun VideoCutscene(
    @RawRes resId: Int,
    onStarted: () -> Unit = {},
    cues: List<Pair<Int, () -> Unit>> = emptyList(),
    onFinished: () -> Unit,
    speed: Float = 1f,
    /** true면 오른쪽 위에 SKIP 버튼을 보여 준다. 누르면 바로 [onFinished] (소리도 함께 멈춘다) */
    skippable: Boolean = false,
) {
    val started by rememberUpdatedState(onStarted)
    val finished by rememberUpdatedState(onFinished)
    val currentCues by rememberUpdatedState(cues)
    var view by remember { mutableStateOf<VideoView?>(null) }
    var fade by remember { mutableFloatStateOf(0f) }   // 끝날 때 0 → 1 (검게)
    var done by remember { mutableStateOf(false) }

    fun finishOnce() {
        if (done) return
        done = true
        finished()
    }

    // 재생 위치를 지켜보며 효과음 시점(cues)과 끝나기 전 페이드를 처리한다
    LaunchedEffect(view) {
        val v = view ?: return@LaunchedEffect
        val fired = BooleanArray(currentCues.size)
        while (isActive && !done) {
            val pos = v.currentPosition
            val dur = v.duration
            currentCues.forEachIndexed { i, cue ->
                if (i < fired.size && !fired[i] && pos >= cue.first) {
                    fired[i] = true
                    cue.second()
                }
            }
            fade = if (dur > 0) ((pos - (dur - FADE_OUT_MS)).toFloat() / FADE_OUT_MS).coerceIn(0f, 1f) else 0f
            delay(30)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            view?.stopPlayback()
            SfxPlayer.stopAll()
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val vv = VideoView(ctx)
                vv.setVideoURI(Uri.parse("android.resource://${ctx.packageName}/$resId"))
                vv.setOnPreparedListener { mp ->
                    mp.isLooping = false
                    mp.setVolume(0f, 0f)
                    if (speed != 1f) {
                        try {
                            mp.playbackParams = mp.playbackParams.setSpeed(speed)
                        } catch (e: Exception) {
                            Log.e(TAG, "재생 속도 설정 실패", e)
                        }
                    }
                    vv.start()
                    started()
                }
                vv.setOnCompletionListener { finishOnce() }
                vv.setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "영상 재생 오류 what=$what extra=$extra")
                    finishOnce() // 영상이 안 나와도 게임이 멈추지 않게 다음으로 넘어간다
                    true
                }
                view = vv
                vv
            },
        )
        // 끝나기 직전에 서서히 검게
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = fade }.background(Color.Black))

        if (skippable) {
            val shape = RoundedCornerShape(14.dp)
            Text(
                "SKIP",
                color = GameCream,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = GameFont,
                letterSpacing = 2.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 16.dp, end = 20.dp)
                    .clip(shape)
                    .background(Color(0x8C000000))
                    .border(1.5.dp, GameCream.copy(alpha = 0.6f), shape)
                    .clickable {
                        ButtonSound.play()
                        view?.stopPlayback()
                        SfxPlayer.stopAll()
                        finishOnce()
                    }
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            )
        }
    }
}

private const val TAG = "VideoCutscene"
private const val FADE_OUT_MS = 500
