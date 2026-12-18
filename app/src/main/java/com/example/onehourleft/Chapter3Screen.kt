package com.example.onehourleft

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.times
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

// ───────── 챕터 3: 하차벨 ─────────
// 버스 안. 앞자리 푸앙이가 내리려고 하차벨을 누르려 한다. 처음엔 평온하다가, 푸앙이 머리 뒤에서 팔이 올라와
// 벨 쪽으로 쭉 뻗는다. 하지만 팔이 짧아서 닿지 않고, 닿을 듯 말 듯 힘겨워하기를 되풀이한다.
// (장면 전환 없이, 한 장의 배경 위에서 팔만 움직인다)
// 플레이어가 대신 하차벨을 눌러 주면 푸앙이가 고마워하는 장면(smile_puang_bus)으로 바뀌고,
// 10초가 지나 화면이 하얘지면서 미션 성공. 끝까지 안 눌러 주면 실패.

// inbus_2 계열 그림(1672×941) 안의 좌표(이미지 px). 화면에는 이미지를 꽉 채워 늘이는 것과 같은 비율로 환산한다.
private const val IMG_W = 1672f
private const val IMG_H = 941f
private const val FRAME_W = 824f
private const val FRAME_H = 412f
private const val FX = FRAME_W / IMG_W
private const val FY = FRAME_H / IMG_H

// 배경 inbus_2_base.png = inbus_2에서 팔과 노란 효과선을 지운 것. 아래 세 장은 지운 것들을 따로 오려 낸 층이다.
//  - puang_arm.png   : 손~팔 (머리 뒤에 숨는 아랫부분까지)
//  - puang_head.png  : 푸앙이 머리(귀 포함). 팔 위에 덮어서, 팔이 머리 뒤에서 나오는 것처럼 보이게 한다
//  - reach_marks.png : 벨 옆의 노란 효과선
private val ARM_POS = Offset(364f, 250f)
private val HEAD_POS = Offset(396f, 366f)
private val MARKS_POS = Offset(400f, 155f)
private val ARM_PIVOT = Offset(462f, 470f)   // 팔의 뿌리(머리 뒤). 팔은 여기를 중심으로 올라온다
private val MARKS_CENTER = Offset(442f, 206f)

private val BELL = Offset(378f, 222f)        // 하차벨 둥근 버튼
private val BELL_SMILE = Offset(382f, 240f)  // smile_puang_bus에서의 벨 위치

/** 누를 수 있는 영역: 벨 전체를 넉넉하게 (이미지 px) */
private const val HIT_X = 335f
private const val HIT_Y = 20f
private const val HIT_W = 80f
private const val HIT_H = 265f

// 타임라인 (초)
private const val CALM_S = 0.9f      // 처음에는 평온하다
private const val RAISE_S = 1.0f     // 팔이 올라와 뻗는 데 걸리는 시간
private const val STRUGGLE_CYCLE_S = 1.7f // 힘껏 뻗고 → 버티고(부들부들) → 힘이 빠지기의 한 주기

// 벨을 눌러 준 뒤: smile_puang_bus(같은 구도의 전체 화면)로 바뀐다
private const val SMILE_FADE_S = 0.3f // 장면이 바뀌는 데 걸리는 시간
private const val FLASH_S = 1.0f       // 번쩍임/물결이 사라질 때까지
private const val DING_SHOW_S = 1.1f   // "DING DONG!" 이 보이는 시간
private const val DING_FADE_S = 0.4f   // 그 뒤 사라지는 시간

private const val CH3_LIMIT_MS = 10_000L // 챕터 3은 제한시간이 10초 (다른 챕터는 15초)
private const val AFTER_PRESS_MS = 4_000L // 벨을 누른 뒤 이만큼 지나면 다음 화면으로 넘어간다

private const val MSG_MISSED = "The bus drove right past our stop."

@Composable
fun Chapter3Screen(
    onResult: (ChapterResult) -> Unit = {},
    onNextChapter: () -> Unit = {},
) {
    var result by remember { mutableStateOf<Boolean?>(null) } // null = 플레이 중, true = 성공, false = 실패
    var failures by remember { mutableIntStateOf(0) }

    when (result) {
        true -> ChapterClearScreen(
            chapterLabel = "CHAPTER 3 COMPLETE",
            title = "READY TO GO TO Building 310",
            onGo = onNextChapter,
        )
        false -> GameOverScreen(
            message = MSG_MISSED,
            onOkay = { result = null }, // 장면이 새로 만들어져 처음부터 다시
        )
        null -> BusBellScene { success, reactionMs ->
            if (success) {
                onResult(ChapterResult(3, success = true, reactionMs = reactionMs, attempts = failures + 1))
            } else {
                failures += 1
                onResult(ChapterResult(3, success = false, reactionMs = reactionMs, attempts = failures))
            }
            result = success
        }
    }
}

/** 0 → 1 로 가며 끝에서 살짝 넘쳤다 돌아오는 곡선 (팔을 쭉 뻗는 느낌) */
private fun easeOutBack(x: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val t = x - 1f
    return 1f + c3 * t * t * t + c1 * t * t
}

@Composable
private fun BusBellScene(onFinished: (success: Boolean, reactionMs: Long) -> Unit) {
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var pressedAt by remember { mutableLongStateOf(-1L) } // 하차벨을 누른 시각 (안 눌렀으면 -1)
    val finish by rememberUpdatedState(onFinished)
    val pressed by remember { derivedStateOf { pressedAt >= 0 } }

    // 소리: 시작하면 버스 안내방송(ch3_announce, 챕터 길이 10초에 맞춰 잘라 둠)이 나오고, 벨을 누르는 순간 ch3_bell이 난다.
    // 벨 소리는 누르는 순간 바로 나도록 미리 불러 둔다. 배경음악은 챕터 3에서도 그대로 유지된다.
    val bellSound = remember { SfxPlayer.prepare(R.raw.ch3_bell) }
    val announce = remember { SfxPlayer.prepare(R.raw.ch3_announce) }
    LaunchedEffect(Unit) { announce.start() }
    DisposableEffect(Unit) {
        onDispose {
            bellSound.releaseIfUnused() // 안 눌렀으면 정리, 눌렀으면 끝까지 울리도록 둔다
            announce.stop()             // 벨을 눌러 일찍 넘어가도 안내방송이 다음 화면까지 이어지지 않게
        }
    }

    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            elapsedMs += (now - last) / 1_000_000L
            last = now
            // 벨을 눌렀으면 누른 뒤 4초가 지나면 바로 다음으로 넘어간다 (제한시간을 다 기다리지 않는다)
            if (pressedAt >= 0 && elapsedMs >= pressedAt + AFTER_PRESS_MS) {
                finish(true, pressedAt)
                break
            }
            if (pressedAt < 0 && elapsedMs >= CH3_LIMIT_MS) {
                finish(false, CH3_LIMIT_MS)
                break
            }
        }
    }

    // "DING DONG!" 이 톡 튀어나온다
    val pop = remember { Animatable(0f) }
    LaunchedEffect(pressed) { if (pressed) pop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 500f)) }

    val armImg = ImageBitmap.imageResource(R.drawable.puang_arm)
    val headImg = ImageBitmap.imageResource(R.drawable.puang_head)
    val marksImg = ImageBitmap.imageResource(R.drawable.reach_marks)

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val u = maxWidth / FRAME_W
        val v = maxHeight / FRAME_H

        Image(
            painter = painterResource(R.drawable.inbus_2_base),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )

        // 팔을 뻗는 푸앙이
        Canvas(Modifier.fillMaxSize()) {
            val t = elapsedMs / 1000f
            scale(size.width / IMG_W, size.height / IMG_H, pivot = Offset.Zero) {
                val raiseP = ((t - CALM_S) / RAISE_S).coerceIn(0f, 1f)
                if (raiseP > 0f) {
                    // ① 머리 뒤에서 팔이 올라와 벨 쪽으로 쭉 뻗는다
                    val e = easeOutBack(raiseP)
                    var rot = -40f * (1f - e)           // 옆쪽 낮은 곳에서 위로 들어 올린다
                    var len = 0.25f + 0.75f * e          // 짧게 나왔다가 끝까지 늘어난다
                    var tremble = 0f
                    var effort = 0f                      // 0 = 힘 뺌, 1 = 힘껏
                    // ② 다 뻗은 뒤: 힘껏 뻗고 → 부들부들 버티고 → 힘이 빠지기를 되풀이한다 (끝내 닿지는 않는다)
                    val tt = t - (CALM_S + RAISE_S)
                    if (tt > 0f) {
                        val cyc = tt % STRUGGLE_CYCLE_S
                        effort = when {
                            cyc < 0.55f -> 1f - (1f - cyc / 0.55f) * (1f - cyc / 0.55f)
                            cyc < 1.15f -> 1f
                            else -> 1f - ((cyc - 1.15f) / 0.55f).let { it * it * (3f - 2f * it) }
                        }
                        if (cyc in 0.45f..1.2f) tremble = sin(tt * 45f)
                        len = 1f + 0.03f * effort
                        rot = -1.2f * effort + 0.6f * tremble
                    }
                    val alpha = (raiseP * 8f).coerceIn(0f, 1f)
                    translate(1.4f * tremble, 0f) {
                        rotate(rot, ARM_PIVOT) {
                            scale(1f, len, ARM_PIVOT) { drawImage(armImg, ARM_POS, alpha) }
                        }
                    }
                }
                // 머리를 팔 위에 덮는다 (팔이 머리 뒤에서 나오는 것처럼 보이게)
                drawImage(headImg, HEAD_POS)

                // ③ 팔이 다 올라오면 노란 효과선이 톡 튀어나오고, 힘을 쓸 때 더 커진다
                val marksP = ((t - CALM_S - RAISE_S * 0.8f) / 0.35f).coerceIn(0f, 1f)
                if (marksP > 0f) {
                    val tt = (t - CALM_S - RAISE_S).coerceAtLeast(0f)
                    val cyc = tt % STRUGGLE_CYCLE_S
                    val strain = if (tt > 0f && cyc in 0.3f..1.2f) 0.12f else 0f
                    val pop = if (marksP < 1f) 0.4f + 0.7f * marksP else 1.1f - 0.1f * (marksP) + strain
                    scale(pop, pop, MARKS_CENTER) { drawImage(marksImg, MARKS_POS, marksP) }
                }

                // 아직 안 눌렀으면 하차벨 둘레가 은은히 깜빡여서 눌러야 할 곳을 알려 준다
                if (pressedAt < 0) {
                    drawCircle(Color.White.copy(alpha = 0.55f), 34f + 5f * sin(t * 4.5f), BELL, style = Stroke(width = 4f))
                }
            }
        }

        // 벨을 눌러 주면: 푸앙이가 뒤돌아 웃으며 고마워하는 장면(smile_puang_bus)으로 바뀐다. 벨에는 불이 들어와 있다.
        if (pressed) {
            Image(
                painter = painterResource(R.drawable.smile_puang_bus),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = (elapsedMs - pressedAt) / 1000f
                        alpha = (s / SMILE_FADE_S).coerceIn(0f, 1f)
                        val pop = if (s < 0.5f) 1f + 0.05f * (1f - s / 0.5f) else 1f // 기뻐서 살짝 커졌다 돌아온다
                        scaleX = pop
                        scaleY = pop
                        transformOrigin = TransformOrigin(0.33f, 0.55f) // 푸앙이 얼굴 쪽
                    },
            )
            // 딩동! 하는 순간에만 번쩍이고 물결이 한 번 퍼진 뒤 사라진다
            Canvas(Modifier.fillMaxSize()) {
                val since = (elapsedMs - pressedAt) / 1000f
                if (since < FLASH_S) {
                    scale(size.width / IMG_W, size.height / IMG_H, pivot = Offset.Zero) { drawBellFlash(BELL_SMILE, since) }
                }
            }
        }

        // 하차벨 누르기
        Box(
            Modifier
                .offset(HIT_X * FX * u, HIT_Y * FY * v)
                .size(HIT_W * FX * u, HIT_H * FY * v)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    if (pressedAt < 0) {
                        pressedAt = elapsedMs
                        bellSound.start() // 하차벨을 누른 순간 딩동 소리
                    }
                },
        )

        if (pressed) {
            Text(
                text = "DING DONG!",
                style = TextStyle(
                    brush = Brush.linearGradient(GameGradient),
                    fontFamily = GameFont,
                    fontSize = (30 * u.value).sp,
                    letterSpacing = (3 * u.value).sp,
                ),
                modifier = Modifier
                    .offset { IntOffset((205 * u.toPx()).roundToInt(), (20 * v.toPx()).roundToInt()) }
                    .graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                        // 잠깐 보였다가 사라진다
                        val since = (elapsedMs - pressedAt) / 1000f
                        alpha = (1f - (since - DING_SHOW_S) / DING_FADE_S).coerceIn(0f, 1f)
                    }
                    .background(GameCream.copy(alpha = 0.92f), RoundedCornerShape((14 * u.value).dp))
                    .padding(horizontal = (14 * u.value).dp, vertical = (4 * u.value).dp),
            )
        }

        // 화면이 하얘지며 넘어간다: 벨을 눌렀으면 누른 뒤 4초가 다 되어 갈 때, 안 눌렀으면 10초가 다 되어 갈 때
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val endMs = if (pressedAt >= 0) pressedAt + AFTER_PRESS_MS else CH3_LIMIT_MS
                    alpha = whiteAlpha(elapsedMs, endMs)
                }
                .background(Color.White),
        )
    }
}

/**
 * 하차벨이 눌린 순간의 불빛과 퍼지는 물결. [since]는 누른 뒤 지난 초이고, [FLASH_S]초 안에 모두 사라진다.
 * ([center]는 현재 좌표계의 벨 위치)
 */
private fun DrawScope.drawBellFlash(center: Offset, since: Float) {
    val fade = (1f - since / FLASH_S).coerceIn(0f, 1f)
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color(0xFFFFF3B0).copy(alpha = 0.95f * fade),
            0.5f to Color(0xFFFF8A4A).copy(alpha = 0.5f * fade),
            1f to Color.Transparent,
            center = center, radius = 90f,
        ),
        radius = 90f, center = center,
    )
    for (i in 0..1) { // 물결 두 개가 차례로 한 번씩만 퍼진다
        val p = ((since - i * 0.25f) / 0.8f).coerceIn(0f, 1f)
        if (p in 0.001f..0.999f) {
            drawCircle(
                Color(0xFFFFE08A).copy(alpha = (1f - p) * 0.85f),
                radius = 20f + 120f * p, center = center, style = Stroke(width = 7f),
            )
        }
    }
}
