package com.example.onehourleft

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.times
import kotlin.math.abs
import kotlin.math.exp

// ───────── 챕터 5: 교수님 필기 찍기 ─────────
// 수업 시간. 교수님이 스크린에 띄운 필기(왼쪽 단 / 오른쪽 단)를 폰 카메라로 찍으려는데, 앞자리 푸앙이가 큰 등으로 가리고 있다.
// 조이스틱으로 폰을 왼쪽/오른쪽으로 돌리면, 앞의 푸앙이도 같은 쪽으로 머리를 기울여 그쪽 필기를 계속 가린다.
//   (폰을 왼쪽으로 돌리면 푸앙이도 왼쪽으로, 오른쪽으로 돌리면 오른쪽으로)
//
// 눈치: 처음 7초 동안은 푸앙이가 폰을 바로바로 따라와서 어느 쪽을 찍어도 가려진다.
//       그런데 7초쯤부터 푸앙이가 오른쪽으로만 고개를 기울이게 된다. (폰을 왼쪽으로 돌려도 왼쪽으로는 따라오지 않는다)
//       그러면 왼쪽 필기가 드러나므로, 자연스럽게 왼쪽을 찍으면 성공한다.
//       오른쪽을 찍으면 푸앙이 머리에 그대로 가려진다. 성공하면 "교수님만 찍힌" 사진이 나온다.

// 모든 좌표는 ch5를 절반으로 줄인 1376×768 이미지 기준 픽셀이다 (ch5_bg / ch5_puang / ch5_hand 모두 같은 좌표계)
private const val E_W = 1376f
private const val E_H = 768f

// 층 위치 (왼쪽 위 x, y)
private const val PUANG_X = 493f
private const val PUANG_Y = 147f
private const val HAND_X = 498f
private const val HAND_Y = 408f

// 푸앙이 몸 기울기: 의자에 앉은 자리(그림 맨 아래 가운데)를 축으로 기울인다 (1 = 오른쪽 끝, -1 = 왼쪽 끝).
// 옆으로 밀지 않으므로 엉덩이는 의자 위에 그대로 있고 몸만 기운다.
// (예전에는 12°로 기울이면서 40px 옆으로 밀었는데, 그러면 몸 전체가 의자에서 벗어났다. 머리가 움직이는 거리는 예전과 같게 18.5°)
private val PUANG_PIVOT = Offset(694f, 695f)
private const val PUANG_TILT_DEG = 18.5f

// 폰을 돌릴 때: 손이 옆으로 밀리고 기울어진다
private val HAND_PIVOT = Offset(610f, 768f)
private const val HAND_SHIFT = 60f
private const val HAND_TURN_DEG = 6f
private const val TURN_SPEED = 1.5f // 조이스틱을 끝까지 밀었을 때 초당 돌아가는 양 (-1 ~ 1 범위)

// 푸앙이가 폰을 따라오는 방식
private const val DELAY_S = 0.25f          // 폰이 가리킨 곳을 이만큼 늦게 바라본다 (거의 바로 따라온다)
private const val FOLLOW_SMOOTH = 8f       // 머리가 움직이는 부드러움
private const val RIGHT_ONLY_AT_S = 7f     // 이때쯤부터 푸앙이가 오른쪽으로만 기울인다
private const val RIGHT_ONLY_RAMP_S = 1f   // 바뀌는 데 걸리는 시간 (6.5 ~ 7.5초)
private const val RIGHT_REST = 1.15f       // 그 뒤로는 이만큼 오른쪽으로 확 기울어 있다 (예전 0.6 → 왼쪽 필기가 확실히 보이게)

// 폰 촬영 화면(손 층의 좌표계, 손과 함께 움직임): 이 안에 지금 장면이 비친다
private const val VF_L = 628f
private const val VF_T = 436f
private const val VF_R = 748f
private const val VF_B = 620f
private const val VF_ZOOM = 0.6f
private const val VF_CENTER_X = 679f // 보여 줄 장면의 중심 (스크린 가운데)
private const val VF_CENTER_Y = 232f
private const val VF_PAN = 240f      // 폰을 왼쪽 끝까지 돌리면 촬영 화면이 교수님 쪽까지 간다 (오른쪽 끝이면 오른쪽 학생들 쪽)

// 판정: 폰이 오른쪽으로 이만큼 이상 향하면 "오른쪽을 찍는다", 왼쪽으로 조금이라도([AIM_LEFT_MIN]) 향하면 "왼쪽을 찍는다"고 본다.
// 그 사이(화면 가운데쯤)를 찍으면 양쪽 중 더 잘 보이는 쪽으로 판정한다. 찍는 쪽 필기가 이 비율 이상 보이면 성공
private const val AIM_MIN = 0.4f
private const val AIM_LEFT_MIN = 0.15f
private const val CLEAR_VISIBLE = 0.70f

/** 폰이 [aim]을 향해 찍었을 때, 푸앙이 기울기가 [follow]라면 필기가 잘 보이는가 */
private fun shotIsClear(aim: Float, follow: Float): Boolean {
    val visible = when {
        aim <= -AIM_LEFT_MIN -> visibleOf(VISIBLE_LEFT, follow)   // 왼쪽 (조금만 기울여도 된다)
        aim >= AIM_MIN -> visibleOf(VISIBLE_RIGHT, follow)        // 오른쪽
        else -> maxOf(visibleOf(VISIBLE_LEFT, follow), visibleOf(VISIBLE_RIGHT, follow)) // 가운데
    }
    return visible >= CLEAR_VISIBLE
}

/**
 * 푸앙이가 기울어진 정도(-1 ~ 1)에 따라 보이는 필기의 비율. ch5_puang를 기울여 직접 재 본 값이다 (9칸: -1, -0.75, ... , 1).
 * 푸앙이가 왼쪽으로 기울면 오른쪽 필기가 드러나고, 오른쪽으로 기울면 왼쪽 필기가 드러난다.
 */
private val VISIBLE_LEFT = floatArrayOf(0.479f, 0.543f, 0.550f, 0.491f, 0.541f, 0.600f, 0.724f, 0.866f, 0.962f)
private val VISIBLE_RIGHT = floatArrayOf(0.866f, 0.733f, 0.586f, 0.523f, 0.470f, 0.520f, 0.549f, 0.477f, 0.450f)

private fun visibleOf(table: FloatArray, f: Float): Float {
    val x = ((f.coerceIn(-1f, 1f) + 1f) * 4f)
    val i = x.toInt().coerceIn(0, 7)
    val t = x - i
    return table[i] + (table[i + 1] - table[i]) * t
}

private const val SHOT_HOLD_MS = 1400L        // 실패: 한마디 보여 주고 결과 화면까지
private const val PHOTO_HOLD_MS = 3800L       // 성공: 찍힌 사진(교수님만!)을 보여 주는 시간
private const val FLASH_MS = 350L

private const val MSG_BLOCKED = "All you got was a photo of a Puang's head."
private const val MSG_TIMEOUT = "The professor has moved on to the next page."

@Composable
fun Chapter6Screen(
    onResult: (ChapterResult) -> Unit = {},
    onFinished: () -> Unit = {},
) {
    var result by remember { mutableStateOf<Boolean?>(null) } // null = 플레이 중, true = 성공, false = 실패
    var failures by remember { mutableIntStateOf(0) }
    var failMessage by remember { mutableStateOf(MSG_BLOCKED) }

    when (result) {
        true -> ChapterClearScreen(
            chapterLabel = "CHAPTER 6 COMPLETE",
            title = "LET'S WAKE OUR FRIENDS!",
            onGo = onFinished, // 마지막 챕터: 눈치 리포트로
        )
        false -> GameOverScreen(
            message = failMessage,
            onOkay = { result = null }, // 장면이 새로 만들어져 처음부터 다시
        )
        null -> NotesScene { success, reactionMs, timedOut ->
            failMessage = if (timedOut) MSG_TIMEOUT else MSG_BLOCKED
            if (success) {
                onResult(ChapterResult(6, success = true, reactionMs = reactionMs, attempts = failures + 1))
            } else {
                failures += 1
                onResult(ChapterResult(6, success = false, reactionMs = reactionMs, attempts = failures))
            }
            result = success
        }
    }
}

@Composable
private fun NotesScene(onFinished: (success: Boolean, reactionMs: Long, timedOut: Boolean) -> Unit) {
    var dir by remember { mutableFloatStateOf(0f) }          // 조이스틱 좌우
    var aim by remember { mutableFloatStateOf(0f) }          // 폰이 돌아간 정도 (-1 왼쪽 ~ 1 오른쪽)
    var follow by remember { mutableFloatStateOf(0f) }       // 푸앙이의 기울기 (폰이 가리킨 곳을 조금 늦게 따라간다)
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var shotAt by remember { mutableLongStateOf(-1L) }       // 촬영 버튼을 누른 시각 (안 눌렀으면 -1)
    var shotClear by remember { mutableStateOf(false) }      // 그 순간 찍으려던 쪽 필기가 잘 보였나
    val finish by rememberUpdatedState(onFinished)
    val shooting by remember { derivedStateOf { shotAt >= 0 } }
    val showVerdict by remember { derivedStateOf { shotAt >= 0 && elapsedMs >= shotAt + FLASH_MS } } // 번쩍임이 가라앉은 뒤

    // 강의 소리를 장면 내내 반복하고, 장면이 끝나면 멈춘다
    DisposableEffect(Unit) {
        SfxPlayer.play(R.raw.professor_lecture, loop = true)
        onDispose { SfxPlayer.stopAll() }
    }

    LaunchedEffect(Unit) {
        // 폰이 어디를 향했는지 기록해 두고, 푸앙이는 그중 조금 전 기록을 따라간다
        val histT = ArrayList<Long>()
        val histA = ArrayList<Float>()
        fun aimAt(tMs: Long): Float {
            if (histT.isEmpty() || tMs <= histT[0]) return histA.firstOrNull() ?: 0f
            var i = histT.size - 1
            while (i > 0 && histT[i] > tMs) i--
            return histA[i]
        }
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = (now - last) / 1_000_000_000f
            last = now
            elapsedMs += (dt * 1000f).toLong()

            if (shotAt < 0) {
                aim = (aim + dir * TURN_SPEED * dt).coerceIn(-1f, 1f)
            }
            histT.add(elapsedMs)
            histA.add(aim)
            while (histT.size > 2 && histT[1] < elapsedMs - 4000) { histT.removeAt(0); histA.removeAt(0) }

            // 처음에는 폰이 가리킨 쪽으로 따라가지만, 7초쯤부터는 오른쪽으로만 기울인다: 폰을 왼쪽으로 돌려도 왼쪽으로는 안 따라온다
            val sec = elapsedMs / 1000f
            val r = ((sec - (RIGHT_ONLY_AT_S - RIGHT_ONLY_RAMP_S / 2f)) / RIGHT_ONLY_RAMP_S).coerceIn(0f, 1f)
            val rightOnly = r * r * (3f - 2f * r)
            val tracked = aimAt(elapsedMs - (DELAY_S * 1000f).toLong())
            val target = tracked + (maxOf(tracked, RIGHT_REST) - tracked) * rightOnly
            follow += (target - follow) * (1f - exp(-FOLLOW_SMOOTH * dt))

            if (shotAt >= 0 && elapsedMs >= shotAt + (if (shotClear) PHOTO_HOLD_MS else SHOT_HOLD_MS)) {
                finish(shotClear, if (shotClear) shotAt else TIME_LIMIT_MS, false)
                break
            }
            if (shotAt < 0 && elapsedMs >= TIME_LIMIT_MS) {
                finish(false, TIME_LIMIT_MS, true)
                break
            }
        }
    }

    val plate = ImageBitmap.imageResource(R.drawable.ch5_bg_nohead) // 졸고 있는 두 푸앙이의 머리를 지운 배경
    val dozerHeads = DOZERS.map { ImageBitmap.imageResource(it.res) }
    val puang = ImageBitmap.imageResource(R.drawable.ch5_puang)
    val hand = ImageBitmap.imageResource(R.drawable.ch5_hand)

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        Canvas(Modifier.fillMaxSize()) {
            scale(size.width / E_W, size.height / E_H, pivot = Offset.Zero) {
                drawClassroom(plate, dozerHeads, puang, follow, elapsedMs / 1000f)
                // 폰을 돌리면 손이 옆으로 밀리고 기울어진다. 촬영 화면에는 지금 장면이 비친다.
                translate(aim * HAND_SHIFT, 0f) {
                    rotate(aim * HAND_TURN_DEG, pivot = HAND_PIVOT) {
                        drawImage(hand, Offset(HAND_X, HAND_Y))
                        clipRect(VF_L, VF_T, VF_R, VF_B) {
                            translate((VF_L + VF_R) / 2f, (VF_T + VF_B) / 2f) {
                                scale(VF_ZOOM, VF_ZOOM, pivot = Offset.Zero) {
                                    translate(-(VF_CENTER_X + aim * VF_PAN), -VF_CENTER_Y) {
                                        drawClassroom(plate, dozerHeads, puang, follow, elapsedMs / 1000f)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 촬영 순간 번쩍
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = if (shotAt >= 0) (1f - (elapsedMs - shotAt) / FLASH_MS.toFloat()).coerceIn(0f, 1f) else 0f
                }
                .background(Color.White),
        )

        // 시간이 다 되어 가면 화면이 하얘진다 (촬영하기 전까지만)
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = if (shotAt < 0) whiteAlpha(elapsedMs) else 0f }
                .background(Color.White),
        )

        if (!shooting) {
            Joystick(
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 20.dp),
                onDirection = { dir = it.x }, // 폰을 왼쪽/오른쪽으로 돌린다 (위/아래는 쓰지 않는다)
            )
            ShutterButton(
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 24.dp, bottom = 20.dp),
                u = maxWidth / 824f,
                onClick = {
                    // 폰이 향한 쪽(왼쪽/가운데/오른쪽) 필기가 푸앙이 머리에 가려지지 않고 잘 보이면 성공
                    shotClear = shotIsClear(aim, follow)
                    shotAt = elapsedMs
                },
            )
        }

        // 찍은 직후: 성공이면 "찍힌 사진"(교수님만 나왔다!)이 톡 떠오르고, 실패면 한마디
        if (showVerdict) {
            if (shotClear) {
                PhotoCard(
                    since = { elapsedMs - (shotAt + FLASH_MS) },
                    maxW = maxWidth,
                    maxH = maxHeight,
                )
            } else {
                Text(
                    text = "...a Puang?",
                    style = TextStyle(
                        brush = Brush.linearGradient(GameGradient),
                        fontFamily = GameFont,
                        fontSize = (maxWidth.value * 0.045f).sp,
                        letterSpacing = (maxWidth.value * 0.004f).sp,
                    ),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = maxHeight * 0.06f)
                        .background(GameCream.copy(alpha = 0.92f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                )
            }
        }
    }
}

/**
 * 방금 찍은 사진: 화면을 어둡게 가라앉히고, 폴라로이드처럼 하얀 테두리 사진이 살짝 기운 채 톡 떠오른다.
 * 노린 건 스크린의 필기인데 찍힌 건 교수님뿐이다. ([since]는 사진이 나타난 뒤 지난 ms)
 */
@Composable
private fun PhotoCard(since: () -> Long, maxW: Dp, maxH: Dp) {
    val photoH = maxH * 0.72f
    val photoW = photoH * (579f / 636f)
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = (since() / 250f).coerceIn(0f, 1f) * 0.6f }.background(Color.Black))
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = (since() / 420f).coerceIn(0f, 1f)
                val e = 1f - (1f - p) * (1f - p) * (1f - p)
                val s = 1.35f - 0.35f * e                          // 크게 튀어나왔다가 자리를 잡는다
                scaleX = s
                scaleY = s
                rotationZ = -5f + 2f * e
                alpha = (p * 3f).coerceIn(0f, 1f)
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(photoW + 24.dp, photoH + 62.dp)
                .background(Color.White, RoundedCornerShape(6.dp))
                .padding(start = 12.dp, end = 12.dp, top = 12.dp),
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(R.drawable.professor),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.size(photoW, photoH),
            )
            Text(
                text = "...only the professor came out.",
                style = TextStyle(
                    brush = Brush.linearGradient(GameGradient),
                    fontFamily = GameFont,
                    fontSize = (maxW.value * 0.022f).sp,
                ),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
            )
        }
    }
}

/**
 * 졸고 있는 앞자리 푸앙이의 머리. 책상이 같이 움직이지 않도록, 배경에서 머리(뿔 포함)만 오려 둔 그림([res])을 따로 움직인다.
 * 배경은 그 머리를 지운 그림(ch5_bg_nohead)을 쓴다. [left]/[top]은 오려 낸 그림이 놓이는 자리, [neck]은 고개를 숙이는 축.
 */
private class Dozer(val res: Int, val left: Float, val top: Float, val neck: Offset, val phaseS: Float)
private val DOZERS = listOf(
    Dozer(R.drawable.ch5_dozer_a, 120f, 355f, Offset(190f, 486f), 0f),
    Dozer(R.drawable.ch5_dozer_b, 1100f, 355f, Offset(1175f, 486f), 1.3f),
)
private const val NOD_PERIOD_S = 3.4f
private const val NOD_DEG = 5f
private const val NOD_DROP = 7f

/** 졸음 고개짓 0~1: 꾸벅꾸벅 천천히 숙였다가(2초) 깜짝 놀라 휙 올라오고(0.35초) 잠시 쉰다. */
private fun nodAmount(seconds: Float, phaseS: Float): Float {
    val t = ((seconds - phaseS) % NOD_PERIOD_S + NOD_PERIOD_S) % NOD_PERIOD_S
    return when {
        t < 2.0f -> { val q = t / 2.0f; q * q }
        t < 2.35f -> 1f - (t - 2.0f) / 0.35f
        else -> 0f
    }
}

/** 교실 한 장면: 배경 위에 앞자리 푸앙이를 그린다. 푸앙이는 [follow](-1 ~ 1)만큼 머리를 기울인다. 앞의 두 명은 졸고 있다. */
private fun DrawScope.drawClassroom(plate: ImageBitmap, dozerHeads: List<ImageBitmap>, puang: ImageBitmap, follow: Float, seconds: Float) {
    drawImage(plate, Offset.Zero)
    DOZERS.forEachIndexed { i, d ->
        val n = nodAmount(seconds, d.phaseS)
        translate(0f, NOD_DROP * n) {
            rotate(NOD_DEG * n, pivot = d.neck) {
                drawImage(dozerHeads[i], Offset(d.left, d.top))
            }
        }
    }
    rotate(PUANG_TILT_DEG * follow, pivot = PUANG_PIVOT) { // 앉은 자리를 축으로 몸만 기운다 (옆으로 밀지 않는다)
        drawImage(puang, Offset(PUANG_X, PUANG_Y))
    }
}

/** 촬영 버튼: 챕터 1의 SELECT 버튼과 같은 카드 모양. 눌러서 사진을 찍는다. */
@Composable
private fun ShutterButton(modifier: Modifier, u: Dp, onClick: () -> Unit) {
    Box(
        modifier
            .size(150 * u, 52 * u)
            .clip(RoundedCornerShape(14 * u))
            .creamCard(RoundedCornerShape(14 * u))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = { SfxPlayer.play(R.raw.iphone_camera); onClick() }),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "SHOOT",
            softWrap = false,
            style = TextStyle(
                brush = Brush.linearGradient(GameGradient),
                fontFamily = GameFont,
                fontSize = (24 * u.value).sp,
                letterSpacing = (3.4f * u.value).sp,
            ),
        )
    }
}
