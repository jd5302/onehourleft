package com.example.onehourleft

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.times
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

// ───────────────────────────────────────────────────────────────────────────────────────────────
// 챕터 5 — Dodge Puang! (복도에서 서 있는 푸앙이를 피해 강의실로)
//
//  1) 도입: 복도 앞에 선 주인공 뒷모습과 대화창 ("사람들이 길을 막고 있다. 돌아서 가 보자!"). 화면을 누르면 시작.
//  2) 게임: 복도를 옆에서 본 장면 (Figma 824×412 프레임 두 장을 이어 붙인 가로로 긴 복도).
//     가상 조이스틱으로 복도 바닥 위를 걸어 726호 문 앞까지 가서 OPEN 버튼으로 들어간다. 복도를 오가는 푸앙이에게 닿으면 실패.
//     제한시간 안에 못 가면 화면이 하얘지며 실패.
//  3) 문을 열고 들어가면 "CHAPTER 5 COMPLETE / LET'S GO TO CLASS" 화면 → 챕터 6.
// 좌표는 모두 Figma 프레임(824×412) 기준이고, 복도 전체(월드)는 가로 두 장 = 1648.
// ───────────────────────────────────────────────────────────────────────────────────────────────

private const val F_W = 824f
private const val F_H = 412f
private const val WORLD_W = F_W * 2f

// 복도 바닥: 발이 닿는 y의 범위
private const val FLOOR_TOP = 328f     // 복도 바닥 타일이 시작되는 선(문 아래)보다 아래만 걸을 수 있다
private const val FLOOR_BOTTOM = 404f
private const val SCALE_FAR = 0.88f   // 바닥 안쪽(위)일수록 조금 작게
private const val SCALE_NEAR = 1.0f

// 플레이어 / 푸앙이 그림 크기 (프레임 단위, 크기 1.0일 때)
private const val PLAYER_W = 100f
private const val PLAYER_H = 150f
private const val PUANG_W = 82f
private const val PUANG_H = 142f

private const val START_X = 70f
private const val DOOR_X = F_W + 697f          // 726호 문 가운데 (두 번째 복도 그림에서 재 본 값)
private const val DOOR_REACH = 75f             // 문 가운데에서 이 거리 안이면 OPEN 버튼이 나온다
private const val MAX_X = DOOR_X + 40f         // 이보다 오른쪽(복도 끝)으로는 갈 수 없다
private const val ENTER_MS = 800L              // OPEN을 누른 뒤 문으로 들어가는(어두워지는) 시간
private const val SPEED_X = 200f
private const val SPEED_Y = 105f
private const val WALK_HZ = 2.2f

// 닿는 판정: 발밑 타원 두 개가 겹치면 부딪힌 것 (반지름 = 플레이어 + 푸앙이)
private const val HIT_RX = 26f
private const val HIT_RY = 10f

private const val LIMIT_MS = 20_000L      // 이 시간이 지나면 화면이 완전히 하얘진다 (끝나기 2초 전부터 서서히)
private const val STUN_MS = 800L          // 부딪히면 이만큼 잠깐 멈춘다 (쿵!)
private const val INVULN_MS = 1200L       // 멈춘 뒤 이 시간 동안은 또 부딪히지 않는다
private const val KNOCKBACK = 36f         // 부딪히면 푸앙이 반대쪽으로 이만큼 밀려난다

private const val MSG_LATE = "Class started before you got through."
private const val STORY = "What room was it again...? Oh right, Room 726!"

/** 복도를 오가는 푸앙이: 중심 [x]에서 좌우로 [amp]만큼 왔다 갔다 한다. 속도[speed](프레임 단위/초)는 푸앙이마다 다르다. */
private class PuangSpot(val res: Int, val x: Float, val y: Float, val amp: Float, val speed: Float, val phase: Float)

private fun puangX(p: PuangSpot, elapsedMs: Long): Float =
    p.x + p.amp * sin(p.speed / p.amp * (elapsedMs / 1000f) + p.phase)

/** 지금 오른쪽으로 가는 중인가 */
private fun puangFacingRight(p: PuangSpot, elapsedMs: Long): Boolean =
    kotlin.math.cos(p.speed / p.amp * (elapsedMs / 1000f) + p.phase) >= 0f

// 복도 바닥(y 330~402)에만 있는 푸앙이들. 위쪽/가운데/아래쪽 줄에 서서 왔다 갔다 하므로, 타이밍을 보고 지나가야 한다.
private val PUANGS = listOf(
    PuangSpot(R.drawable.ch5n_puang_phone, 330f, 345f, 70f, 38f, 0.0f),
    PuangSpot(R.drawable.ch5n_puang_backpack, 490f, 394f, 80f, 62f, 1.7f),
    PuangSpot(R.drawable.ch5n_puang_glasses, 810f, 396f, 90f, 78f, 0.6f),
    PuangSpot(R.drawable.ch5n_puang_jacket, 970f, 342f, 80f, 52f, 2.4f),
    PuangSpot(R.drawable.ch5n_puang_walking, 1130f, 392f, 100f, 90f, 4.0f),
    PuangSpot(R.drawable.ch5n_puang_backpack, 1290f, 348f, 70f, 44f, 5.2f),
    // 가운데 줄: 위/아래 줄 사이(가운데)로만 걸어가면 아무와도 안 부딪혔던 것을 막는다
    PuangSpot(R.drawable.ch5n_puang_walking, 410f, 370f, 55f, 50f, 2.0f),
    PuangSpot(R.drawable.ch5n_puang_glasses, 730f, 368f, 65f, 58f, 4.4f),
    PuangSpot(R.drawable.ch5n_puang_reading, 1050f, 372f, 60f, 34f, 0.9f),
)

@Composable
fun Chapter5Screen(
    isBoy: Boolean = true,
    onResult: (ChapterResult) -> Unit = {},
    onFinished: () -> Unit = {},
) {
    var intro by remember { mutableStateOf(true) }
    var result by remember { mutableStateOf<Boolean?>(null) } // null = 플레이 중, true = 성공, false = 실패
    var failures by remember { mutableIntStateOf(0) }
    var failMessage by remember { mutableStateOf(MSG_LATE) }

    when (result) {
        true -> ChapterClearScreen(
            chapterLabel = "CHAPTER 5 COMPLETE",
            title = "LET'S GO TO CLASS",
            onGo = onFinished, // 챕터 6으로
        )
        false -> GameOverScreen(
            message = failMessage,
            onOkay = { result = null }, // 장면이 새로 만들어져 처음부터 다시 (도입은 건너뛴다)
        )
        null -> if (intro) {
            IntroScene(isBoy) { intro = false }
        } else {
            HallwayScene(isBoy) { success, reactionMs, late ->
                failMessage = MSG_LATE
                if (success) {
                    onResult(ChapterResult(5, success = true, reactionMs = reactionMs, attempts = failures + 1))
                } else {
                    failures += 1
                    onResult(ChapterResult(5, success = false, reactionMs = reactionMs, attempts = failures))
                }
                result = success
            }
        }
    }
}

// ───────── 도입 ─────────

@Composable
private fun IntroScene(isBoy: Boolean, onDone: () -> Unit) {
    var shown by remember { mutableIntStateOf(0) } // 지금까지 나온 글자 수
    LaunchedEffect(Unit) {
        while (shown < STORY.length) {
            delay(32)
            shown++
        }
    }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                if (shown < STORY.length) shown = STORY.length else onDone() // 첫 탭은 글을 끝까지, 다음 탭은 시작
            },
    ) {
        val u = maxWidth / F_W
        val v = maxHeight / F_H
        Image(
            painter = painterResource(R.drawable.ch5n_intro_bg),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        // 주인공 뒷모습 (Figma 프레임 그대로: 왼쪽 위에서 시작해 대화창 뒤로 이어진다)
        Image(
            painter = painterResource(if (isBoy) R.drawable.ch5n_boy_back else R.drawable.ch5n_girl_back),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            alignment = Alignment.TopStart,
            modifier = Modifier.offset(0.dp, 62f * v).size(316f * u, 350f * v),
        )
        // 대화창: 반투명 흰 바탕에 파란 테두리
        val boxShape = RoundedCornerShape(12f * u)
        Box(
            Modifier
                .offset(120f * u, 274f * v)
                .size(585f * u, 100f * v)
                .background(Color.White.copy(alpha = 0.78f), boxShape)
                .border(2.dp, Color(0xFF3B9CFF), boxShape),
        ) {
            Text(
                text = STORY.take(shown),
                color = GameBlue,
                fontFamily = GameFont,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontSize = (15f * u.value).sp, lineHeight = (19f * u.value).sp),
                modifier = Modifier.fillMaxSize().padding(horizontal = 18f * u, vertical = 12f * v),
            )
        }
    }
}

// ───────── 게임: 복도 ─────────

@Composable
private fun HallwayScene(isBoy: Boolean, onFinished: (success: Boolean, reactionMs: Long, late: Boolean) -> Unit) {
    val sprite = remember(isBoy) { playerSprite(isBoy) }
    var dir by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var px by remember { mutableFloatStateOf(START_X) }
    var py by remember { mutableFloatStateOf(368f) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var facingRight by remember { mutableStateOf(true) }
    var walkPhase by remember { mutableFloatStateOf(0f) }
    var bumped by remember { mutableStateOf(false) }
    var openAt by remember { mutableLongStateOf(-1L) }   // OPEN을 누른 시각 (-1 = 아직)
    val nearDoor by remember { derivedStateOf { abs(px - DOOR_X) <= DOOR_REACH } }
    val camX by remember { derivedStateOf { (px - F_W / 2f).coerceIn(0f, WORLD_W - F_W) } }
    val frameCount = sprite.walkFrames.size
    val walkFrame by remember(frameCount) {
        derivedStateOf { ((walkPhase / (2f * PI.toFloat())) * frameCount).toInt().mod(frameCount) }
    }

    DisposableEffect(Unit) { onDispose { WalkSound.stop() } }

    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        var stunUntil = -1L    // 이 시각까지 멈춰 있다
        var invulnUntil = -1L  // 이 시각까지는 또 부딪히지 않는다
        while (true) {
            val now = withFrameNanos { it }
            val dt = (now - last) / 1_000_000_000f
            last = now
            elapsedMs += (dt * 1000f).toLong()

            // 부딪힌 직후에는 잠깐 멈춘다 (쿵!). 이 동안 조이스틱은 먹지 않는다.
            val entering = openAt >= 0
            val stunned = elapsedMs < stunUntil || entering
            val bumpedNow = elapsedMs < stunUntil
            if (bumped != bumpedNow) bumped = bumpedNow
            val dx = if (stunned) 0f else dir.x
            val dy = if (stunned) 0f else dir.y
            val moving = abs(dx) > 0.1f || abs(dy) > 0.1f
            px = (px + dx * SPEED_X * dt).coerceIn(30f, MAX_X)
            py = (py + dy * SPEED_Y * dt).coerceIn(FLOOR_TOP, FLOOR_BOTTOM)
            if (moving) walkPhase += dt * WALK_HZ * 2f * PI.toFloat() else walkPhase = 0f
            if (dx > 0.15f) facingRight = true else if (dx < -0.15f) facingRight = false

            // 걸음 소리: 걷는 동안 반복, 조이스틱을 끝까지 밀면 빠른 소리
            WalkSound.update(moving, !stunned && dir.getDistance() > WalkSound.RUN_THRESHOLD)

            // 복도를 오가는 푸앙이에게 닿았나: 게임 오버는 아니고, 쿵 소리와 함께 잠깐 멈추고 뒤로 밀려난다
            if (!stunned && elapsedMs >= invulnUntil) {
                val hit = PUANGS.firstOrNull {
                    val rx = (px - puangX(it, elapsedMs)) / HIT_RX
                    val ry = (py - it.y) / HIT_RY
                    rx * rx + ry * ry < 1f
                }
                if (hit != null) {
                    Chapter2Sounds.push() // 쿵
                    val away = if (px >= puangX(hit, elapsedMs)) 1f else -1f
                    px = (px + away * KNOCKBACK).coerceIn(30f, MAX_X)
                    stunUntil = elapsedMs + STUN_MS
                    invulnUntil = stunUntil + INVULN_MS
                    bumped = true
                }
            }
            // 문 안으로 들어가는 중: 잠깐 어두워진 뒤 성공 (눈치 점수는 OPEN을 누른 시각 기준)
            if (entering && elapsedMs >= openAt + ENTER_MS) {
                WalkSound.stop()
                onFinished(true, openAt, false)
                break
            }
            if (!entering && elapsedMs >= LIMIT_MS) {
                WalkSound.stop()
                onFinished(false, LIMIT_MS, true)
                break
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val u = maxWidth / F_W
        val v = maxHeight / F_H

        // 복도 배경 두 장을 이어 붙여 카메라가 따라간다
        Box(Modifier.fillMaxSize().clipToBounds()) {
            val shift: Modifier = Modifier.offset { IntOffset((-camX * u.toPx()).roundToInt(), 0) }
            Image(
                painter = painterResource(R.drawable.ch5n_hall_1),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = shift.size(F_W * u, F_H * v),
            )
            Image(
                painter = painterResource(R.drawable.ch5n_hall_2),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = shift.offset(F_W * u, 0.dp).size(F_W * u, F_H * v),
            )

            // 서 있는 푸앙이와 플레이어를 발 y가 작은(멀리 있는) 순서로 그려 앞뒤가 맞게 한다
            val order = remember { PUANGS.sortedBy { it.y } }
            val playerBehindCount by remember { derivedStateOf { order.count { it.y < py } } }
            order.forEachIndexed { i, p ->
                if (i == playerBehindCount) PlayerImage(sprite, { px }, { py }, { camX }, { facingRight }, { walkFrame }, { walkPhase }, { bumped }, u, v)
                StandingPuang(p, { elapsedMs }, { camX }, u, v)
            }
            if (playerBehindCount >= order.size) {
                PlayerImage(sprite, { px }, { py }, { camX }, { facingRight }, { walkFrame }, { walkPhase }, { bumped }, u, v)
            }
        }

        // 제한시간: 화면이 점점 하얘진다
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (openAt < 0) whiteAlpha(elapsedMs, LIMIT_MS) else 0f }.background(Color.White))
        // 문으로 들어갈 때 화면이 서서히 어두워진다
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (openAt < 0) 0f else ((elapsedMs - openAt).toFloat() / ENTER_MS).coerceIn(0f, 1f) }.background(Color.Black))

        // 726호 문 앞에 서면 왼쪽 아래에 OPEN 버튼이 나온다
        if (nearDoor && openAt < 0) {
            SelectButton(
                u = u,
                label = "OPEN",
                clickSound = false,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 24.dp, bottom = 20.dp),
                onClick = {
                    SfxPlayer.play(R.raw.door_open)
                    dir = androidx.compose.ui.geometry.Offset.Zero
                    openAt = elapsedMs
                },
            )
        }

        Joystick(
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 20.dp),
            onDirection = { dir = it },
        )
    }
}

private fun depthScale(y: Float) =
    SCALE_FAR + (SCALE_NEAR - SCALE_FAR) * ((y - FLOOR_TOP) / (FLOOR_BOTTOM - FLOOR_TOP)).coerceIn(0f, 1f)

@Composable
private fun StandingPuang(p: PuangSpot, elapsed: () -> Long, camX: () -> Float, u: Dp, v: Dp) {
    Image(
        painter = painterResource(p.res),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .offset { IntOffset(((puangX(p, elapsed()) - camX() - PUANG_W / 2f) * u.toPx()).roundToInt(), ((p.y - PUANG_H) * v.toPx()).roundToInt()) }
            .size(PUANG_W * u, PUANG_H * v)
            .graphicsLayer {
                val s = depthScale(p.y)
                scaleX = (if (puangFacingRight(p, elapsed())) 1f else -1f) * s // 가는 쪽을 본다
                scaleY = s
                translationY = -abs(sin(elapsed() / 1000f * 9f + p.phase)) * 3f * v.toPx() // 걸을 때 통통
                transformOrigin = TransformOrigin(0.5f, 1f) // 발 끝을 기준으로
            },
    )
}

@Composable
private fun PlayerImage(
    sprite: PlayerSprite,
    x: () -> Float,
    y: () -> Float,
    camX: () -> Float,
    facingRight: () -> Boolean,
    frame: () -> Int,
    phase: () -> Float,
    bumped: () -> Boolean,
    u: Dp,
    v: Dp,
) {
    Image(
        painter = painterResource(sprite.walkFrames[frame()]),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .offset { IntOffset(((x() - camX() - PLAYER_W / 2f) * u.toPx()).roundToInt(), ((y() - PLAYER_H) * v.toPx()).roundToInt()) }
            .size(PLAYER_W * u, PLAYER_H * v)
            .graphicsLayer {
                val s = depthScale(y())
                scaleX = (if (facingRight()) 1f else -1f) * s
                scaleY = s
                translationY = -abs(sin(phase())) * 5f * v.toPx()
                rotationZ = if (bumped()) -8f else 0f // 부딪히면 살짝 뒤로 젖혀진다
                transformOrigin = TransformOrigin(0.5f, 1f)
            },
    )
}
