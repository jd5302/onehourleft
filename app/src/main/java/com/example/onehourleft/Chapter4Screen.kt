package com.example.onehourleft

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.times
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

// ───────── 챕터 4: 엘리베이터 ─────────
// 310관 엘리베이터 앞. 왼쪽은 홀수층, 오른쪽은 짝수층 엘리베이터다.
//  - 홀수층(왼쪽): 푸앙이들로 꽉 찼지만 가운데에 딱 한 사람이 설 자리가 있다.
//      그 자리에 타면 푸앙이들이 깜짝 놀란(당황한) 표정으로 바뀌고, 엘리베이터 위 빨간 표시등 옆에 "만원"이 켜진다.
//      만원이라 이 엘리베이터는 출발하지 않는다. (문이 닫히려다 다시 열리기를 되풀이한다)
//  - 짝수층(오른쪽): 푸앙이들이 계속 내린다. 10초쯤 지나면 줄 서 있던 푸앙이들도 엘리베이터 안의 푸앙이들도 모두 사라져
//      텅 빈 엘리베이터에 혼자 탈 수 있다.
// 15초가 지났을 때 텅 빈 짝수층 엘리베이터에 타 있으면 성공. 홀수층(만원)에 타 있거나 바닥에 남아 있으면 실패.

// 모든 좌표는 elevator_2 등을 절반으로 줄인 1376×768 이미지(elev_bg.png) 기준 픽셀이다.
private const val E_W = 1376f
private const val E_H = 768f

// 엘리베이터 안쪽 영역 (이미지 px)
private const val L_X0 = 348
private const val L_Y0 = 170
private const val L_W = 275
private const val L_H = 482
private const val R_X0 = 900
private const val R_Y0 = 170
private const val R_W = 290
private const val R_H = 482

// 홀수층(왼쪽) 가운데 빈 자리
private const val SLOT_X = 515f
private const val SLOT_Y = 640f      // 그 자리에 섰을 때 발 위치
private const val SLOT_HALF = 26f    // 이 폭 안으로만 들어갈 수 있다
// 짝수층(오른쪽): 텅 비면 안쪽 어디든 들어갈 수 있다
private const val R_IN_Y = 636f
private const val R_MIN_X = 955f
private const val R_MAX_X = 1135f

// 바닥 / 이동
private const val FLOOR_TOP = 664f    // 엘리베이터 문 앞 바닥의 위쪽 끝 (이보다 위는 엘리베이터 안)
private const val FLOOR_BOTTOM = 752f
private const val MIN_X = 40f
private const val MAX_X = 1336f
private const val MID_X = 688f        // 두 엘리베이터 사이: 이보다 왼쪽에서 들어가면 홀수층, 오른쪽이면 짝수층
private const val START_X = 700f
private const val START_Y = 735f
private const val SPEED_X = 320f      // 이미지 px/초
private const val SPEED_Y = 200f

// 플레이어 크기: 멀리(위쪽) 있을수록 작게 그린다
private const val PLAYER_W = 142f
private const val PLAYER_H = 262f
private const val SCALE_FAR = 0.82f
private const val SCALE_NEAR = 1.05f
private const val WALK_HZ = 2.2f
private const val WALK_BOB = 5f

// 타임라인 (ms)
private const val PLAY_MS = TIME_LIMIT_MS            // 이때 문이 닫힌다
private const val LEFT_QUEUE_LEAVE_S = 8.6f           // (오른쪽) 줄 서 있던 푸앙이들이 떠나기 시작
private const val RIGHT_EMPTY_FROM_S = 9.6f           // (오른쪽) 엘리베이터 안이 비워지기 시작 → 10.4초에 텅 빔
private const val RIGHT_EMPTY_TO_S = 10.4f
private const val RIGHT_ENTER_MS = 10_400L            // 이때부터 오른쪽 엘리베이터에 탈 수 있다
private const val STREAM_STOP_S = 6.1f                // 이후로는 새로 내리는 푸앙이가 없다 (내리는 데 3.4초가 걸려 9.6초 전에 모두 사라진다)
private const val CLOSE_MS = 1200L
private const val END_HOLD_MS = 1000L

private const val MSG_LEFT_BEHIND = "The elevator left without you."
private const val MSG_TOO_FULL = "The elevator was too full to leave."

@Composable
fun Chapter4Screen(
    isBoy: Boolean = true,
    onResult: (ChapterResult) -> Unit = {},
    onFinished: () -> Unit = {},
) {
    var result by remember { mutableStateOf<Boolean?>(null) } // null = 플레이 중, true = 성공, false = 실패
    var failures by remember { mutableIntStateOf(0) }
    var failMessage by remember { mutableStateOf(MSG_LEFT_BEHIND) }

    when (result) {
        true -> ChapterClearScreen(
            chapterLabel = "CHAPTER 4 COMPLETE",
            title = "READY FOR CLASS",
            onGo = onFinished, // 챕터 5로
        )
        false -> GameOverScreen(
            message = failMessage,
            onOkay = { result = null }, // 장면이 새로 만들어져 처음부터 다시
        )
        null -> ElevatorScene(isBoy) { success, reactionMs, tooFull ->
            failMessage = if (tooFull) MSG_TOO_FULL else MSG_LEFT_BEHIND
            if (success) {
                onResult(ChapterResult(4, success = true, reactionMs = reactionMs, attempts = failures + 1))
            } else {
                failures += 1
                onResult(ChapterResult(4, success = false, reactionMs = reactionMs, attempts = failures))
            }
            result = success
        }
    }
}

// ───────── 줄 서 있는 푸앙이: 평상시 모습(A)과 놀란 모습(B)을 오려 둔 그림 ─────────

/** 그림 한 장과 그것이 놓이는 자리(왼쪽 위 x, y)와 크기 */
private class Pose(val res: Int, val x: Float, val y: Float, val w: Float, val h: Float)

/**
 * 줄 선 푸앙이 한 마리 자리: [calm]에서 [shock]으로 바뀔 때 자리와 모습이 함께 부드럽게 바뀐다.
 * [rightSide]면 오른쪽 줄(10초쯤 떠난다). [edge]는 그림이 화면 가장자리에서 잘려 있는 쪽(-1 = 왼쪽, 1 = 오른쪽, 0 = 없음):
 * 잘린 면이 화면 안으로 들어와 보이지 않도록 살짝 바깥으로 밀어 두고 기울이지 않는다.
 */
private class QueueSlot(val calm: Pose, val shock: Pose, val rightSide: Boolean, val edge: Int = 0)

private val QUEUE = listOf(
    QueueSlot(Pose(R.drawable.queue_a_l1, 0f, 459f, 100f, 217f), Pose(R.drawable.queue_b_l1, 0f, 460f, 48f, 218f), false, edge = -1),
    QueueSlot(Pose(R.drawable.queue_a_l2, 100f, 459f, 122f, 217f), Pose(R.drawable.queue_b_l2, 48f, 458f, 131f, 222f), false),
    QueueSlot(Pose(R.drawable.queue_a_l3, 222f, 457f, 120f, 219f), Pose(R.drawable.queue_b_l3, 217f, 456f, 149f, 222f), false),
    QueueSlot(Pose(R.drawable.queue_a_r1, 1185f, 459f, 118f, 217f), Pose(R.drawable.queue_b_r1, 1191f, 459f, 120f, 221f), true),
    QueueSlot(Pose(R.drawable.queue_a_r2, 1303f, 459f, 73f, 215f), Pose(R.drawable.queue_b_r2, 1311f, 460f, 65f, 221f), true, edge = 1),
)

// 오른쪽에서 내리는 푸앙이: 엘리베이터 안쪽에서 정면으로 한 걸음씩 나서고(queue_a_l2), 문턱을 넘어 바닥에 내려서며
// 오른쪽으로 몸을 돌려 옆모습(puang.png)으로 걸어서 떠난다.
private const val STREAM_COUNT = 4
private const val STREAM_PERIOD_S = 3.4f
private const val STREAM_GAP_S = 0.85f
private const val STREAM_X0 = 1045f   // 문 가운데
private const val STREAM_H = 215f     // 문턱 앞(크기 1.0)에서의 키
private const val FRONT_SRC_W = 122f  // queue_a_l2.png
private const val FRONT_SRC_H = 217f
private const val PUANG_SRC_W = 109f  // puang.png
private const val PUANG_SRC_H = 237f

@Composable
private fun ElevatorScene(
    isBoy: Boolean,
    onFinished: (success: Boolean, reactionMs: Long, tooFull: Boolean) -> Unit,
) {
    val sprite = remember(isBoy) { playerSprite(isBoy) }
    var dir by remember { mutableStateOf(Offset.Zero) }
    var px by remember { mutableFloatStateOf(START_X) }
    var py by remember { mutableFloatStateOf(START_Y) } // 발 위치
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var facingRight by remember { mutableStateOf(true) }
    var facingBack by remember { mutableStateOf(false) }
    var facingFront by remember { mutableStateOf(false) }
    var walkPhase by remember { mutableFloatStateOf(0f) }
    var shockP by remember { mutableFloatStateOf(0f) } // 0 = 평상시 표정, 1 = 놀란 표정 (홀수층에 타면 올라간다)
    val finish by rememberUpdatedState(onFinished)

    val frameCount = sprite.walkFrames.size
    val walkFrame by remember(frameCount) {
        derivedStateOf { ((walkPhase / (2f * PI.toFloat())) * frameCount).toInt().mod(frameCount) }
    }
    val inside by remember { derivedStateOf { py < FLOOR_TOP - 3f } }                  // 어느 쪽이든 엘리베이터 안
    val insideLeft by remember { derivedStateOf { py < FLOOR_TOP - 3f && px < MID_X } } // 홀수층 안
    val playing by remember { derivedStateOf { elapsedMs < PLAY_MS } }

    // 장면이 끝나면 (또는 화면을 떠나면) 반복하던 소리를 모두 정리한다
    DisposableEffect(Unit) { onDispose { WalkSound.stop(); SfxPlayer.stopAll() } }

    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        var insideSince = -1L
        SfxPlayer.play(R.raw.ch4_hall_ambience, loop = true, volume = 0.6f) // 복도 소리: 장면 내내 반복
        var murmur: SfxPlayer.Prepared? = null                              // 홀수층(왼쪽) 안에 있는 동안만 웅성웅성
        val lastExitCycle = IntArray(STREAM_COUNT) { -1 }                   // 내리는 푸앙이마다 발소리를 낸 마지막 차례
        var doorSoundPlayed = false
        while (true) {
            val now = withFrameNanos { it }
            val dt = (now - last) / 1_000_000_000f
            last = now
            elapsedMs += (dt * 1000f).toLong()

            if (elapsedMs < PLAY_MS) {
                val rightOpen = elapsedMs >= RIGHT_ENTER_MS
                val moving = abs(dir.x) > 0.1f || abs(dir.y) > 0.1f
                var x = px + dir.x * SPEED_X * dt
                var y = py + dir.y * SPEED_Y * dt
                // 엘리베이터 안에서는 그 안에서만 움직인다 (홀수층은 빈 자리 한 칸, 짝수층은 안쪽)
                if (py < FLOOR_TOP - 0.5f) {
                    x = if (px < MID_X) x.coerceIn(SLOT_X - SLOT_HALF, SLOT_X + SLOT_HALF) else x.coerceIn(R_MIN_X, R_MAX_X)
                }
                x = x.coerceIn(MIN_X, MAX_X)
                val inLeftDoor = abs(x - SLOT_X) <= SLOT_HALF
                val inRightDoor = rightOpen && x in R_MIN_X..R_MAX_X
                val minY = when {
                    inLeftDoor -> SLOT_Y
                    inRightDoor -> R_IN_Y
                    else -> FLOOR_TOP
                }
                y = y.coerceIn(minY, FLOOR_BOTTOM)
                px = x
                py = y

                if (moving) walkPhase += dt * WALK_HZ * 2f * PI.toFloat() else walkPhase = 0f
                WalkSound.update(moving, hypot(dir.x, dir.y) > WalkSound.RUN_THRESHOLD) // 발소리 (끝까지 밀면 빠른 소리)
                if (dir.x > 0.15f) facingRight = true else if (dir.x < -0.15f) facingRight = false
                if (moving) {
                    facingBack = dir.y < -0.15f && abs(dir.y) > abs(dir.x) * 0.8f
                    facingFront = dir.y > 0.15f && abs(dir.y) > abs(dir.x) * 0.8f // 아래로 내려오면 정면
                }

                // 성공하는 곳은 텅 빈 짝수층(오른쪽)뿐이라, 거기에 들어온 시각만 기억한다
                if (py < FLOOR_TOP - 3f && px >= MID_X) { if (insideSince < 0) insideSince = elapsedMs } else insideSince = -1L
            } else {
                walkPhase = 0f
                WalkSound.stop()
            }

            // 왼쪽 엘리베이터 안에 있는 동안 웅성거림 반복, 나오면 멈춘다 (문이 닫히면 안에 있어도 멈춘다)
            val wantMurmur = elapsedMs < PLAY_MS + CLOSE_MS && py < FLOOR_TOP - 3f && px < MID_X
            if (wantMurmur && murmur == null) murmur = SfxPlayer.play(R.raw.ch4_murmur, loop = true)
            else if (!wantMurmur && murmur != null) { murmur.stop(); murmur = null }

            // 오른쪽 엘리베이터에서 푸앙이가 한 명 내리기 시작할 때마다 뒤뚱뒤뚱 발소리
            val sec = elapsedMs / 1000f
            for (i in 0 until STREAM_COUNT) {
                val t = sec - i * STREAM_GAP_S
                if (t < 0f) continue
                val cycle = (t / STREAM_PERIOD_S).toInt()
                val startS = cycle * STREAM_PERIOD_S + i * STREAM_GAP_S
                if (startS > STREAM_STOP_S) continue
                if (cycle > lastExitCycle[i]) {
                    lastExitCycle[i] = cycle
                    SfxPlayer.play(R.raw.puang_goofy_walk, volume = 0.5f)
                }
            }

            // 문이 닫히기 시작하는 순간 문 닫히는 소리
            if (!doorSoundPlayed && elapsedMs >= PLAY_MS) {
                doorSoundPlayed = true
                SfxPlayer.play(R.raw.ch4_elevator_close)
            }

            // 홀수층(왼쪽)에 타면 푸앙이들이 놀라고, 내리면 다시 진정된다
            val target = if (py < FLOOR_TOP - 3f && px < MID_X) 1f else 0f
            shockP = if (target > shockP) (shockP + dt / 0.35f).coerceAtMost(1f) else (shockP - dt / 0.6f).coerceAtLeast(0f)

            if (elapsedMs >= PLAY_MS + CLOSE_MS + END_HOLD_MS) {
                val inLeft = py < FLOOR_TOP - 3f && px < MID_X
                val ok = py < FLOOR_TOP - 3f && px >= MID_X
                finish(ok, if (ok && insideSince >= 0) insideSince else TIME_LIMIT_MS, inLeft)
                break
            }
        }
    }

    // 그림들: 배경은 푸앙이가 없는 엘리베이터(elev_bg), 엘리베이터 안쪽/줄 서 있는 푸앙이들은 따로 오려 둔 그림
    val bgImg = ImageBitmap.imageResource(R.drawable.elev_bg)
    val shockInside = ImageBitmap.imageResource(R.drawable.elev_left_shock)
    val emptyInside = ImageBitmap.imageResource(R.drawable.elev_right_empty)
    val puangImg = ImageBitmap.imageResource(R.drawable.puang)               // 옆모습 (걸어서 떠날 때)
    val frontImg = ImageBitmap.imageResource(R.drawable.queue_a_l2)          // 정면 (엘리베이터에서 나설 때)
    val calmPoses = QUEUE.map { ImageBitmap.imageResource(it.calm.res) }
    val shockPoses = QUEUE.map { ImageBitmap.imageResource(it.shock.res) }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val u = maxWidth / E_W
        val v = maxHeight / E_H

        Image(
            painter = painterResource(R.drawable.elev_bg),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )

        Canvas(Modifier.fillMaxSize()) {
            val t = elapsedMs / 1000f
            scale(size.width / E_W, size.height / E_H, pivot = Offset.Zero) {
                drawInsides(bgImg, shockInside, emptyInside, t, shockP)
                drawExitingPuangs(frontImg, puangImg, t)
                drawQueue(calmPoses, shockPoses, t, shockP)
                // 오른쪽 엘리베이터가 비면 그 문 앞이 은은히 반짝여서 알려 준다
                if (elapsedMs < PLAY_MS && py >= FLOOR_TOP - 3f) {
                    if (elapsedMs >= RIGHT_ENTER_MS) {
                        val a = 0.25f + 0.2f * sin(t * 4f)
                        drawOval(Color.White.copy(alpha = a), Offset(1045f - 110f, FLOOR_TOP - 6f), Size(220f, 22f), style = Stroke(width = 3f))
                    }
                }
            }
        }

        // 엘리베이터 안에 있을 때는 문이 플레이어를 덮고, 바닥에 있을 때는 플레이어가 문 앞에 보여야 한다
        if (inside) {
            PlayerLayer(sprite, { px }, { py }, { facingRight }, { facingBack || py < FLOOR_TOP - 0.5f }, { false }, { walkFrame }, { walkPhase }, u, v)
            DoorsLayer({ elapsedMs }, { insideLeft })
        } else {
            DoorsLayer({ elapsedMs }, { insideLeft })
            PlayerLayer(sprite, { px }, { py }, { facingRight }, { facingBack }, { facingFront }, { walkFrame }, { walkPhase }, u, v)
        }

        // 홀수층에 타자마자: 빨간 표시등 옆에 "만원"이 켜진다 (사람이 꽉 찼다는 뜻)
        FullSign(insideLeft, { elapsedMs }, u, v)

        if (playing) {
            Joystick(
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 20.dp),
                onDirection = { dir = it }, // 위로 올리면 엘리베이터 안으로 들어간다
            )
        }
    }
}

/** 빨간 표시등(▲) 바로 옆에 뜨는 "만원" 표시. 엘리베이터 표시등과 같은 검은 패널에 빨간 글씨로 깜빡인다. */
@Composable
private fun FullSign(show: Boolean, elapsed: () -> Long, u: Dp, v: Dp) {
    if (!show) return
    Box(
        Modifier
            .offset(560f * u, 100f * v)
            .size(88f * u, 44f * v)
            .graphicsLayer { alpha = 0.78f + 0.22f * sin(elapsed() / 140f) }
            .background(Color(0xFF1B1717), RoundedCornerShape(6.dp))
            .border(2.dp, Color(0xFF8C8F96), RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "만원",
            style = TextStyle(
                color = Color(0xFFFF4B3E),
                fontFamily = GameFont,
                fontSize = (30f * u.value).sp,
                letterSpacing = (2f * u.value).sp,
            ),
        )
    }
}

/**
 * 두 엘리베이터 안쪽. 안의 푸앙이들은 가만히 있고, 홀수층에 타면 놀란 표정으로 바뀐다([shockP]).
 * 짝수층은 [RIGHT_EMPTY_FROM_S]~[RIGHT_EMPTY_TO_S]초 사이에 안이 텅 빈 모습으로 바뀐다.
 */
private fun DrawScope.drawInsides(bg: ImageBitmap, shock: ImageBitmap, empty: ImageBitmap, t: Float, shockP: Float) {
    // 왼쪽(홀수층): 배경 그대로(평상시 표정) 위에 놀란 표정 그림을 겹쳐 서서히 바꾼다
    if (shockP > 0f) {
        drawImage(shock, IntOffset.Zero, IntSize(L_W, L_H), IntOffset(L_X0, L_Y0), IntSize(L_W, L_H), alpha = shockP)
    }
    // 오른쪽(짝수층): 시간이 되면 텅 빈 모습으로 바뀐다
    val emptyP = ((t - RIGHT_EMPTY_FROM_S) / (RIGHT_EMPTY_TO_S - RIGHT_EMPTY_FROM_S)).coerceIn(0f, 1f)
    if (emptyP > 0f) {
        drawImage(empty, IntOffset.Zero, IntSize(R_W, R_H), IntOffset(R_X0, R_Y0), IntSize(R_W, R_H), alpha = emptyP)
    }
}

/**
 * 엘리베이터 앞에 줄 서 있는 푸앙이들. 숨 쉬듯 들썩이고 몸을 살짝 흔든다.
 * 홀수층에 사람이 타면([shockP]) 놀란 모습으로 바뀌면서 자리가 자연스럽게 움직이고, 더 크게 들썩인다.
 * 오른쪽 줄은 [LEFT_QUEUE_LEAVE_S]초부터 하나둘 오른쪽으로 걸어서 떠난다.
 */
private fun DrawScope.drawQueue(calm: List<ImageBitmap>, shock: List<ImageBitmap>, t: Float, shockP: Float) {
    val e = shockP * shockP * (3f - 2f * shockP)
    QUEUE.forEachIndexed { i, q ->
        var dx = 0f
        var hop = 0f
        if (q.rightSide) {
            val leave = ((t - LEFT_QUEUE_LEAVE_S - (i - 3) * 0.35f) / 1.4f).coerceIn(0f, 1f) // 줄 순서대로 차례로
            dx = leave * leave * 520f                                                          // 점점 빨라진다
            if (leave > 0f && leave < 1f) hop = abs(sin(t * 10f + i)) * 7f
        }
        // 자리: 평상시 → 놀란 자리로 부드럽게 이동 (발 아래 가운데 기준)
        val cxA = q.calm.x + q.calm.w / 2f
        val cxB = q.shock.x + q.shock.w / 2f
        val botA = q.calm.y + q.calm.h
        val botB = q.shock.y + q.shock.h
        val cx = cxA + (cxB - cxA) * e + dx + q.edge * 12f       // 화면 가장자리에서 잘린 쪽이 안으로 보이지 않게 바깥으로 살짝
        val bottom = botA + (botB - botA) * e
        // 들썩임: 평소엔 천천히, 놀라면 빠르고 크게
        val speed = 2.2f + 3.5f * e
        val ph = t * speed + i * 1.7f
        val up = abs(sin(ph)) * (3f + 5f * e) + hop
        val tilt = if (q.edge != 0) 0f else sin(ph * 0.9f) * (1.2f + 2.4f * e)
        val breathe = 1f + (0.012f + 0.01f * e) * sin(ph * 1.3f)

        // 바닥 그림자 (푸앙이가 뛰면 작아진다)
        val sw = (q.calm.w * 0.85f) * (1f - 0.08f * (up / 8f))
        drawOval(Color(0x2E4A2E14), Offset(cx - sw / 2f, bottom - 9f), Size(sw, 16f))

        fun draw(bmp: ImageBitmap, pose: Pose, alpha: Float) {
            if (alpha <= 0.01f) return
            val left = cx - pose.w / 2f
            val top = bottom - pose.h - up
            rotate(tilt, Offset(cx, bottom - up)) {
                scale(1f, breathe, pivot = Offset(cx, bottom - up)) {
                    drawImage(bmp, Offset(left, top), alpha)
                }
            }
        }
        draw(calm[i], q.calm, 1f - e)
        draw(shock[i], q.shock, e)
    }
}

private fun lerpF(a: Float, b: Float, t: Float) = a + (b - a) * t

/**
 * 짝수층 엘리베이터에서 푸앙이가 끊임없이 내린다. 실제로 내리는 것처럼 세 단계로 걷는다.
 *  1) 엘리베이터 안쪽에서 정면으로 한 걸음씩 앞으로 나선다 (작게 시작해서 점점 커진다)
 *  2) 문턱을 넘어 바닥으로 내려서며 오른쪽으로 몸을 돌린다 (정면 → 옆모습)
 *  3) 오른쪽으로 걸어서 떠난다
 * 걸을 때마다 몸이 뒤뚱뒤뚱 흔들리고 통통 튄다. [STREAM_STOP_S] 이후에는 새로 내리는 푸앙이가 없어서 하나둘 사라진다.
 */
private fun DrawScope.drawExitingPuangs(front: ImageBitmap, side: ImageBitmap, seconds: Float) {
    for (i in 0 until STREAM_COUNT) {
        val t = seconds - i * STREAM_GAP_S
        if (t < 0f) continue
        val cycle = (t / STREAM_PERIOD_S).toInt()
        val startS = cycle * STREAM_PERIOD_S + i * STREAM_GAP_S
        if (startS > STREAM_STOP_S) continue                                   // 더 이상 새로 내리지 않는다
        val p = (t % STREAM_PERIOD_S) / STREAM_PERIOD_S
        val jx = (((cycle * 37 + i * 11) % 5) - 2) * 22f                       // 나올 때마다 조금씩 다른 자리

        val x: Float
        val feet: Float
        val s: Float
        val frontA: Float
        val sideA: Float
        var alpha = 1f
        when {
            p < 0.22f -> {                                                      // 1) 안쪽에서 정면으로 나선다
                val q = p / 0.22f
                x = STREAM_X0 + jx
                feet = lerpF(610f, 655f, q)
                s = lerpF(0.62f, 0.85f, q)
                frontA = 1f
                sideA = 0f
                alpha = (q * 4f).coerceIn(0f, 1f)
            }
            p < 0.40f -> {                                                      // 2) 문턱을 넘어 내려서며 몸을 돌린다
                val q = (p - 0.22f) / 0.18f
                x = STREAM_X0 + jx + 30f * q
                feet = lerpF(655f, 695f, q)
                s = lerpF(0.85f, 1.0f, q)
                sideA = ((q - 0.4f) / 0.6f).coerceIn(0f, 1f)
                frontA = 1f - sideA
            }
            else -> {                                                           // 3) 오른쪽으로 걸어서 떠난다
                val q = (p - 0.40f) / 0.60f
                x = STREAM_X0 + jx + 30f + 560f * q
                feet = lerpF(695f, 722f, q)
                s = lerpF(1.0f, 1.12f, q)
                frontA = 0f
                sideA = 1f
                alpha = ((1f - q) * 6f).coerceIn(0f, 1f)
            }
        }
        val h = STREAM_H * s
        val step = sin(seconds * 10f + i * 1.3f)
        val sway = if (frontA > 0.5f) 6.5f else 5f
        val hop = abs(step) * 8f * s

        // 바닥에 내려선 뒤에는 발 밑에 그림자
        if (feet > 662f) {
            val sw = h * 0.56f * (1f - 0.08f * (hop / 8f))
            drawOval(Color(0x2E4A2E14).copy(alpha = 0.18f * alpha), Offset(x - sw / 2f, feet - 8f), Size(sw, 15f))
        }
        fun drawOne(bmp: ImageBitmap, srcW: Float, srcH: Float, a: Float) {
            if (a <= 0.01f) return
            val w = h * srcW / srcH
            translate(x - w / 2f, feet - h - hop) {
                rotate(step * sway, Offset(w / 2f, h)) {                       // 뒤뚱뒤뚱
                    scale(w / srcW, h / srcH, pivot = Offset.Zero) { drawImage(bmp, alpha = a * alpha) }
                }
            }
        }
        drawOne(front, FRONT_SRC_W, FRONT_SRC_H, frontA)
        drawOne(side, PUANG_SRC_W, PUANG_SRC_H, sideA)
    }
}

/** 플레이어. 위쪽(멀리) 있을수록 작게 그린다. */
@Composable
private fun PlayerLayer(
    sprite: PlayerSprite,
    x: () -> Float,
    y: () -> Float,
    facingRight: () -> Boolean,
    facingBack: () -> Boolean,
    facingFront: () -> Boolean,
    frame: () -> Int,
    phase: () -> Float,
    u: Dp,
    v: Dp,
) {
    val back = facingBack()
    val front = facingFront() && !back
    val frames = if (back) sprite.backFrames else sprite.walkFrames
    Image(
        painter = painterResource(if (front) sprite.front else frames[frame()]),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .offset {
                IntOffset(
                    ((x() - PLAYER_W / 2f) * u.toPx()).roundToInt(),
                    ((y() - PLAYER_H) * v.toPx()).roundToInt(),
                )
            }
            .size(PLAYER_W * u, PLAYER_H * v)
            .graphicsLayer {
                val s = SCALE_FAR + (SCALE_NEAR - SCALE_FAR) * ((y() - SLOT_Y) / (FLOOR_BOTTOM - SLOT_Y)).coerceIn(0f, 1f)
                scaleX = (if (back || front || facingRight()) 1f else -1f) * s
                scaleY = s
                translationY = -abs(sin(phase())) * WALK_BOB * v.toPx()
                transformOrigin = TransformOrigin(0.5f, 1f) // 발 끝을 기준으로
            },
    )
}

/**
 * 두 엘리베이터 문: 시간이 다 되면 짝수층(오른쪽)은 닫히고 출발한다. 홀수층(왼쪽)은 사람이 타 있으면([leftFull]) 만원이라
 * 닫히려다 다시 열리기를 두 번 되풀이하고 끝내 출발하지 않는다. (아무도 안 탔으면 같이 닫힌다) 그 전에는 아무것도 그리지 않는다.
 */
@Composable
private fun DoorsLayer(elapsed: () -> Long, leftFull: () -> Boolean) {
    Canvas(Modifier.fillMaxSize()) {
        val e = elapsed()
        if (e >= PLAY_MS) {
            val sec = (e - PLAY_MS) / 1000f
            val p = ((e - PLAY_MS).toFloat() / CLOSE_MS).coerceIn(0f, 1f)
            val cRight = p * p * (3f - 2f * p)
            val cLeft = if (leftFull()) {
                if (sec < 1.9f) 0.42f * abs(sin(PI.toFloat() * sec / 0.95f)) else 0f
            } else cRight
            scale(size.width / E_W, size.height / E_H, pivot = Offset.Zero) {
                drawElevatorDoors(L_X0.toFloat(), L_Y0.toFloat(), L_W.toFloat(), L_H.toFloat(), cLeft)
                drawElevatorDoors(R_X0.toFloat(), R_Y0.toFloat(), R_W.toFloat(), R_H.toFloat(), cRight)
            }
        }
    }
}

/** 금속 문 두 짝이 가운데로 닫힌다 (엘리베이터 안쪽 영역 기준). [c]: 0 = 열림, 1 = 완전히 닫힘 */
private fun DrawScope.drawElevatorDoors(x0: Float, y0: Float, w: Float, h: Float, c: Float) {
    if (c <= 0f) return
    val half = w / 2f
    val pw = half * c
    val metal = listOf(Color(0xFFD3D5DA), Color(0xFFA9ADB5), Color(0xFFC5C8CE))
    drawRect(Brush.horizontalGradient(metal, startX = x0, endX = x0 + half), Offset(x0, y0), Size(pw, h))
    drawRect(Brush.horizontalGradient(metal, startX = x0 + w - half, endX = x0 + w), Offset(x0 + w - pw, y0), Size(pw, h))
    val seam = Color(0xFF5E6168)
    drawRect(seam, Offset(x0 + pw - 4f, y0), Size(4f, h))
    drawRect(seam, Offset(x0 + w - pw, y0), Size(4f, h))
    val shade = Brush.verticalGradient(listOf(Color(0x55000000), Color.Transparent), startY = y0, endY = y0 + 70f)
    drawRect(shade, Offset(x0, y0), Size(pw, 70f))
    drawRect(shade, Offset(x0 + w - pw, y0), Size(pw, 70f))
}
