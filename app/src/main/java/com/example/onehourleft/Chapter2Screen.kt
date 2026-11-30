package com.example.onehourleft

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

// ───────── 챕터 2: 버스 정류장 줄서기 ─────────
// 버스가 없는 정류장에서 푸앙이들이 줄 서서 기다리고, 잠시 뒤 버스가 왼쪽에서 들어와 선다.
// 버스가 서면 줄 맨 뒤에서 시작해, 좌우로 움직일 수 있다. 15초가 지나면 움직일 수 없고, 어디에 서 있었는지에 따라 결과가 갈린다.
//  1) 새치기: 줄 앞쪽으로 끼어들어 앞에서 4번째 안에 서 있으면, 앞문이 열리고 줄 앞에서부터 차례로 같이 탄다. (성공)
//  2) 기다리기: 끼어들지 않고 줄 맨 뒤에서 기다리면, 뒷문(가운데 문)이 열려 푸앙이 한 마리가 내리고 나 혼자 뒷문으로 탄다. (성공)
//  3) 줄 중간에 어중간하게 서 있으면 앞문이 열려 푸앙이들만 타고 버스가 가득 차 실패한다.
// 성공하면 화면이 하얘졌다가 푸앙이로 가득 찬 버스가 나오고, 버스가 오른쪽으로 출발한다.
// 끼어들면 내가 밀친 푸앙이는 깜짝 놀란 표정(surprise_puang), 나머지 푸앙이들은 당황한 표정(embrassed_puang)이 된다.

// 배경 no_bus_street.png(1672×941) 안의 좌표는 모두 이 이미지 픽셀 단위이고,
// 화면(Figma 프레임 824×412)에는 이미지를 화면에 꽉 채워 늘이는 것과 같은 비율로 환산한다.
private const val IMG_W = 1672f
private const val IMG_H = 941f
private const val FRAME_W = 824f
private const val FRAME_H = 412f
private const val FX = FRAME_W / IMG_W
private const val FY = FRAME_H / IMG_H

/** 줄 선 푸앙이 8마리의 머리 중심 x (왼쪽 = 줄 맨 뒤, 오른쪽 = 맨 앞) */
private val DRAGON_HEAD_X = listOf(658f, 768f, 874f, 982f, 1090f, 1200f, 1314f, 1433f)
private const val FEET_Y = 800f // 푸앙이들의 발 끝 (이미지 y)

private const val DOOR_X = 1280f      // 버스 앞문 중심
private const val REAR_DOOR_X = 611f // 버스 뒷문(가운데 문) 중심
private const val DOOR_BOTTOM_Y = 712f // 문 아래쪽 (내린 푸앙이가 여기서 땅으로 내려선다)

/** 문 영역 (이미지 px): 열릴 때 안쪽을 어둡고 따뜻하게 채우고, 두 짝이 양쪽 가장자리로 접힌다 */
private class DoorRect(val l: Int, val t: Int, val r: Int, val b: Int)
private val FRONT_DOOR = DoorRect(1203, 405, 1357, 704)
private val REAR_DOOR = DoorRect(534, 402, 688, 704)

private const val BUS_CAPACITY = 4    // 버스에 탈 수 있는 인원
private const val PLAYER_MAX_RANK = 4 // 줄 앞에서 이 순번 안이면 같이 탄다 (정원과 같다)

// 플레이어 (이미지 픽셀 기준 x, 화면 기준 크기)
private const val PLAYER_START_X = 470f
private const val PLAYER_MIN_X = 250f
private const val PLAYER_MAX_X = 1560f
private const val PLAYER_SPEED = 400f // 이미지 px/초
private const val PLAYER_W = 70f      // 프레임 단위
private const val PLAYER_H = 125f
private const val PLAYER_FEET_Y = 806f * FY // 푸앙이들(800)보다 아주 조금 앞
private const val WALK_HZ = 2.2f
private const val WALK_BOB = 2.5f

// 타임라인 (ms): 플레이 → 문 열림 → 차례로 탑승 → 문 닫힘 → 잠깐 머문 뒤 결과
// 시작: 버스 없이 기다림(WAIT) → 버스가 왼쪽에서 들어와 섬(ARRIVE) → 플레이(TIME_LIMIT_MS) → 탑승
private const val WAIT_MS = 1200L
private const val ARRIVE_MS = 2600L
private const val INTRO_MS = WAIT_MS + ARRIVE_MS
private const val PLAY_MS = INTRO_MS + TIME_LIMIT_MS // 이 시각부터 움직일 수 없고 문이 열린다
// bus_1_bus.png(사람들이 탄 버스만 오려 낸 그림)가 놓이는 자리 (이미지 px)
private const val BUS1_X = 0f
private const val BUS1_Y = 286f
private const val BUS1_W = 1446f
private const val BUS1_H = 486f
private const val DOOR_OPEN_MS = 700L
private const val BOARD_STEP_MS = 650L // 한 명 타고 다음 사람이 타기까지
private const val BOARD_WALK_MS = 600L // 문까지 걸어가 들어가는 시간
private const val DOOR_CLOSE_MS = 600L
// (뒷문) 문이 열리면 푸앙이가 땅으로 내려서고, 그 뒤 내가 걸어가 혼자 탄다
private const val EXIT_MS = 600L           // 푸앙이가 문에서 땅으로 내려서는 시간
private const val REAR_PLAYER_MS = 1100L   // 내가 문까지 걸어가 타는 시간
private const val EXIT_WALK_SPEED = 0.33f  // 내린 푸앙이가 왼쪽으로 걸어가는 속도 (이미지 px/ms)
private const val END_HOLD_MS = 700L   // (실패) 문이 닫힌 뒤 결과 화면까지
// (성공) 문이 닫힌 뒤: 하얘짐 → 푸앙이로 가득 찬 버스 → 오른쪽으로 출발
private const val WHITE_IN_MS = 600L
private const val WHITE_OUT_MS = 500L
private const val FULL_BUS_HOLD_MS = 700L
private const val DEPART_MS = 1800L
private const val DEPART_END_HOLD_MS = 300L
private const val DEPART_DISTANCE = 1700f // 출발할 때 버스가 오른쪽으로 가는 거리 (이미지 px, 화면 밖으로 나갈 만큼)
// bus_2_bus.png(버스만 오려 낸 그림)가 no_bus_street.png(버스가 빠진 거리) 위에서 놓이는 자리 (이미지 px)
private const val BUS2_X = 12f
private const val BUS2_Y = 287f
private const val BUS2_W = 1437f
private const val BUS2_H = 485f

private const val MSG_FULL = "The bus was already full."

@Composable
fun Chapter2Screen(
    isBoy: Boolean = true,
    onResult: (ChapterResult) -> Unit = {},
    onNextChapter: () -> Unit = {},
) {
    var result by remember { mutableStateOf<Boolean?>(null) } // null = 플레이 중, true = 성공, false = 실패
    var failures by remember { mutableIntStateOf(0) }

    when (result) {
        true -> ChapterClearScreen(
            chapterLabel = "CHAPTER 2 COMPLETE",
            title = "READY TO GO TO THE NEXT STATION",
            onGo = onNextChapter,
        )
        false -> GameOverScreen(
            message = MSG_FULL,
            onOkay = { result = null }, // 장면이 새로 만들어져 처음부터 다시
        )
        null -> BusQueueScene(isBoy) { success, reactionMs ->
            if (success) {
                onResult(ChapterResult(2, success = true, reactionMs = reactionMs, attempts = failures + 1))
            } else {
                failures += 1
                onResult(ChapterResult(2, success = false, reactionMs = reactionMs, attempts = failures))
            }
            result = success
        }
    }
}

// ───────── 푸앙이 모습 ─────────

private enum class Mood { NORMAL, SURPRISED, EMBARRASSED }

/**
 * 푸앙이 그림 하나. 그림마다 크기와 발 위치가 달라서, 캐릭터 몸의 키가 같아지도록([scale]) 발 끝이 줄 위에 오도록 맞춘다.
 * [anchorX]/[feetY]는 그림 안에서 머리 중심 x와 발 끝 y (그림 픽셀), [scale]은 그림 픽셀 → bus_1 이미지 픽셀 비율.
 */
private class Look(val res: Int, val w: Float, val h: Float, val anchorX: Float, val feetY: Float, val scale: Float)

private val NORMAL_LOOK = Look(R.drawable.puang, 109f, 237f, 52f, 237f, 1f)
// surprise_puang: 몸(뿔 끝~발 끝) 높이 약 943px → 237px로 맞춘다
private val SURPRISED_LOOK = Look(R.drawable.surprise_puang, 1196f, 1315f, 580f, 1243f, 237f / 943f)
// embrassed_puang: 몸(뿔 끝~발 끝) 높이 약 1352px → 237px로 맞춘다
private val EMBARRASSED_LOOK = Look(R.drawable.embrassed_puang, 1024f, 1536f, 490f, 1475f, 237f / 1352f)

private fun lookOf(mood: Mood) = when (mood) {
    Mood.NORMAL -> NORMAL_LOOK
    Mood.SURPRISED -> SURPRISED_LOOK
    Mood.EMBARRASSED -> EMBARRASSED_LOOK
}

// ───────── 탑승 계획 ─────────

private enum class Route { FRONT, REAR }

/**
 * 시간이 다 되는 순간 확정되는 탑승 계획. [id] -1 = 플레이어, 0~7 = 푸앙이.
 *  - 줄 맨 뒤에서 기다렸다면([Route.REAR]): 뒷문이 열려 푸앙이 한 마리가 내리고 나 혼자 탄다. (성공)
 *  - 그 외는 앞문([Route.FRONT]): 줄 앞(오른쪽)에서부터 [BUS_CAPACITY]명이 타는데, 플레이어는 앞에서
 *    [PLAYER_MAX_RANK]번째 안일 때만 같이 탄다. (밖이면 실패)
 */
private class BoardingPlan(playerX: Float) {
    val playerStartX = playerX
    val route: Route
    val boarders: List<Pair<Int, Float>> // 앞문으로 타는 (id, 출발 x). 뒷문 탑승이면 비어 있다
    val success: Boolean

    init {
        val ahead = DRAGON_HEAD_X.count { it > playerX }
        if (ahead == DRAGON_HEAD_X.size) {
            route = Route.REAR
            boarders = emptyList()
            success = true
        } else {
            route = Route.FRONT
            val order = (DRAGON_HEAD_X.mapIndexed { i, x -> i to x } + (-1 to playerX)).sortedByDescending { it.second }
            val playerRank = order.indexOfFirst { it.first == -1 } + 1
            val eligible = if (playerRank <= PLAYER_MAX_RANK) order else order.filter { it.first != -1 }
            boarders = eligible.take(BUS_CAPACITY)
            success = boarders.any { it.first == -1 }
        }
    }

    /** 플레이어가 향하는 문의 x */
    val doorX get() = if (route == Route.REAR) REAR_DOOR_X else DOOR_X

    private fun startMs(j: Int) = PLAY_MS + DOOR_OPEN_MS + j * BOARD_STEP_MS // 앞문: j번째로 타는 사람이 출발하는 시각
    private val exitStartMs get() = PLAY_MS + DOOR_OPEN_MS                     // 뒷문: 푸앙이가 내려서기 시작
    private val rearPlayerStartMs get() = exitStartMs + EXIT_MS               // 뒷문: 내가 걷기 시작

    /** [id]가 타는 진행도 0~1 (타지 않는 대상은 항상 0) */
    fun progress(id: Int, elapsedMs: Long): Float {
        if (route == Route.REAR) {
            return if (id == -1) ((elapsedMs - rearPlayerStartMs).toFloat() / REAR_PLAYER_MS).coerceIn(0f, 1f) else 0f
        }
        val j = boarders.indexOfFirst { it.first == id }
        if (j < 0) return 0f
        return ((elapsedMs - startMs(j)).toFloat() / BOARD_WALK_MS).coerceIn(0f, 1f)
    }

    fun startX(id: Int): Float =
        if (id == -1 && route == Route.REAR) playerStartX else boarders.first { it.first == id }.second

    /** (뒷문) 내린 푸앙이가 문에서 땅으로 내려서는 진행도 0~1 */
    fun exitProgress(elapsedMs: Long): Float = ((elapsedMs - exitStartMs).toFloat() / EXIT_MS).coerceIn(0f, 1f)
    /** (뒷문) 땅에 내려선 뒤 걸어간 시간(ms) */
    fun exitWalkMs(elapsedMs: Long): Long = (elapsedMs - exitStartMs - EXIT_MS).coerceAtLeast(0L)

    private val closeStartMs get() =
        if (route == Route.REAR) rearPlayerStartMs + REAR_PLAYER_MS + 150
        else startMs(boarders.size - 1) + BOARD_WALK_MS + 150
    private val boardEndMs get() = closeStartMs + DOOR_CLOSE_MS + 300           // 문이 완전히 닫힌 시각
    /** (성공) 이 시각부터 푸앙이로 가득 찬 버스 장면을 보여 준다 (그 직전에 화면이 완전히 하얗다) */
    val fullFromMs get() = boardEndMs + WHITE_IN_MS
    private val flashEndMs get() = fullFromMs + WHITE_OUT_MS
    private val departStartMs get() = flashEndMs + FULL_BUS_HOLD_MS
    val endMs get() = if (success) departStartMs + DEPART_MS + DEPART_END_HOLD_MS else boardEndMs + END_HOLD_MS

    /** 장면이 바뀔 때의 하얀 화면 투명도 (성공했을 때만) */
    fun flashAlpha(elapsedMs: Long): Float = when {
        !success || elapsedMs < boardEndMs -> 0f
        elapsedMs < fullFromMs -> (elapsedMs - boardEndMs).toFloat() / WHITE_IN_MS
        elapsedMs < flashEndMs -> 1f - (elapsedMs - fullFromMs).toFloat() / WHITE_OUT_MS
        else -> 0f
    }

    /** 버스가 오른쪽으로 간 거리 (이미지 px). 천천히 출발해서 점점 빨라진다. */
    fun busOffset(elapsedMs: Long): Float {
        if (elapsedMs < departStartMs) return 0f
        val p = ((elapsedMs - departStartMs).toFloat() / DEPART_MS).coerceIn(0f, 1f)
        return DEPART_DISTANCE * p * p
    }

    /** [door] 0 = 앞문, 1 = 뒷문: 문이 열린 정도 0(닫힘)~1(활짝). 이번에 쓰는 문이 아니면 항상 0 */
    fun doorOpen(elapsedMs: Long, door: Int): Float {
        val mine = (door == 0 && route == Route.FRONT) || (door == 1 && route == Route.REAR)
        if (!mine) return 0f
        return when {
            elapsedMs < PLAY_MS -> 0f
            elapsedMs < PLAY_MS + DOOR_OPEN_MS -> (elapsedMs - PLAY_MS).toFloat() / DOOR_OPEN_MS
            elapsedMs < closeStartMs -> 1f
            elapsedMs < closeStartMs + DOOR_CLOSE_MS -> 1f - (elapsedMs - closeStartMs).toFloat() / DOOR_CLOSE_MS
            else -> 0f
        }
    }
}

// ───────── 장면 ─────────

@Composable
private fun BusQueueScene(
    isBoy: Boolean,
    onFinished: (success: Boolean, reactionMs: Long) -> Unit,
) {
    val sprite = remember(isBoy) { playerSprite(isBoy) }
    var dir by remember { mutableStateOf(Offset.Zero) }            // 좌우(x)만 사용한다
    var playerX by remember { mutableFloatStateOf(PLAYER_START_X) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var facingRight by remember { mutableStateOf(true) }
    var walkPhase by remember { mutableFloatStateOf(0f) }
    var plan by remember { mutableStateOf<BoardingPlan?>(null) }
    val finish by rememberUpdatedState(onFinished)

    val frameCount = sprite.walkFrames.size
    val walkFrame by remember(frameCount) {
        derivedStateOf { ((walkPhase / (2f * PI.toFloat())) * frameCount).toInt().mod(frameCount) }
    }
    val playing by remember { derivedStateOf { elapsedMs in INTRO_MS until PLAY_MS } } // 버스가 선 뒤부터 탑승 전까지만 움직일 수 있다
    // 성공하면: 줄 서 있던 장면 대신 '푸앙이로 가득 찬 버스' 장면(no_bus_street, bus_2_bus)을 보여 준다
    val showFull by remember { derivedStateOf { plan?.let { it.success && elapsedMs >= it.fullFromMs } ?: false } }

    // 끼어들기 반응: 줄 안으로 들어오면, 내 바로 뒤로 밀려난 푸앙이는 깜짝 놀라고 나머지는 당황한다
    val moods by remember {
        derivedStateOf {
            val px = playerX
            val inside = px > DRAGON_HEAD_X.first()
            val pushed = DRAGON_HEAD_X.indices.lastOrNull { DRAGON_HEAD_X[it] < px }
            List(DRAGON_HEAD_X.size) { i ->
                when {
                    !inside || pushed == null -> Mood.NORMAL
                    i == pushed -> Mood.SURPRISED
                    else -> Mood.EMBARRASSED
                }
            }
        }
    }

    DisposableEffect(Unit) { onDispose { WalkSound.stop() } } // 장면을 떠나면 발소리를 끈다

    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        var frontSinceMs = -1L // 앞에서 PLAYER_MAX_RANK번째 안에 들어온 시각 (밀려나면 -1)
        var busSoundPlayed = false      // 버스가 들어오는 소리를 냈는가
        var departSoundPlayed = false   // 버스가 출발하는 소리를 냈는가
        var boardSoundPlayed = false    // 푸앙이들이 버스에 타는(뒷문이면 내리는) 발소리를 냈는가
        var lastPushIdx = -1            // 내 바로 뒤로 밀려난 푸앙이 번호 (푸앙이를 한 마리 지나칠 때마다 밀치는 소리)
        while (true) {
            val now = withFrameNanos { it }
            val dt = (now - last) / 1_000_000_000f
            last = now
            elapsedMs += (dt * 1000f).toLong()

            // 버스가 왼쪽에서 들어오기 시작하는 순간 도착 소리 (소리를 버스가 서는 2.6초에 맞춰 잘라 두었다)
            if (!busSoundPlayed && elapsedMs >= WAIT_MS) {
                busSoundPlayed = true
                SfxPlayer.play(R.raw.ch2_bus_arrive)
            }

            if (elapsedMs < INTRO_MS) {
                walkPhase = 0f // 버스가 들어오는 동안은 줄 끝에서 기다린다
            } else if (elapsedMs < PLAY_MS) {
                val moving = abs(dir.x) > 0.1f
                playerX = (playerX + dir.x * PLAYER_SPEED * dt).coerceIn(PLAYER_MIN_X, PLAYER_MAX_X)
                if (moving) walkPhase += dt * WALK_HZ * 2f * PI.toFloat() else walkPhase = 0f
                if (dir.x > 0.15f) facingRight = true else if (dir.x < -0.15f) facingRight = false
                val ahead = DRAGON_HEAD_X.count { it > playerX }
                if (ahead < PLAYER_MAX_RANK) { if (frontSinceMs < 0) frontSinceMs = elapsedMs } else frontSinceMs = -1L
                // 푸앙이를 한 마리 지나칠 때마다 쿵 소리: 줄 앞쪽으로 끼어들 때(왼쪽 → 오른쪽)도, 뒤로 빠질 때(오른쪽 → 왼쪽)도 난다
                val pushedIdx = DRAGON_HEAD_X.indices.lastOrNull { DRAGON_HEAD_X[it] < playerX } ?: -1
                if (pushedIdx != lastPushIdx) Chapter2Sounds.push() // body_fall_sound와 ch2_push 중 무작위
                lastPushIdx = pushedIdx
            } else {
                if (plan == null) plan = BoardingPlan(playerX) // 여기서부터 직접 움직일 수 없다
                // 내가 문으로 걸어가는 동안만 걷는 모습
                val pp = plan?.progress(-1, elapsedMs) ?: 0f
                if (pp > 0f && pp < 0.6f) walkPhase += dt * WALK_HZ * 2f * PI.toFloat() else walkPhase = 0f
            }

            // 걸을 때(조이스틱으로 움직일 때, 문으로 걸어갈 때) 발소리를 반복한다. 조이스틱을 끝까지 밀면 빠른 소리
            WalkSound.update(walkPhase > 0f, abs(dir.x) > WalkSound.RUN_THRESHOLD && elapsedMs < PLAY_MS)

            val p = plan
            // 문이 열리고 푸앙이들이 움직이기 시작하는 순간 뒤뚱뒤뚱 발소리 (3.5초 길이 한 번)
            if (p != null && !boardSoundPlayed && elapsedMs >= PLAY_MS + DOOR_OPEN_MS) {
                boardSoundPlayed = true
                SfxPlayer.play(R.raw.bus_closed) // 버스 문이 열리는 소리
                SfxPlayer.play(R.raw.puang_goofy_walk)
            }
            // 푸앙이로 가득 찬 버스가 오른쪽으로 출발하기 시작하는 순간 출발 소리
            if (p != null && p.success && !departSoundPlayed && p.busOffset(elapsedMs) > 0f) {
                departSoundPlayed = true
                SfxPlayer.play(R.raw.ch2_bus_depart)
            }
            if (p != null && elapsedMs >= p.endMs) {
                val reaction = when {
                    !p.success -> TIME_LIMIT_MS
                    p.route == Route.REAR -> TIME_LIMIT_MS // 끝까지 기다렸다
                    frontSinceMs >= 0 -> frontSinceMs - INTRO_MS
                    else -> TIME_LIMIT_MS
                }
                finish(p.success, reaction)
                break
            }
        }
    }

    val busBitmap = ImageBitmap.imageResource(R.drawable.bus_1_bus)

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val u = maxWidth / FRAME_W
        val v = maxHeight / FRAME_H

        if (showFull) {
            Image(
                painter = painterResource(R.drawable.no_bus_street),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
            Image(
                painter = painterResource(R.drawable.bus_2_bus),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .offset {
                        val dx = plan?.busOffset(elapsedMs) ?: 0f
                        IntOffset(((BUS2_X + dx) * FX * u.toPx()).roundToInt(), (BUS2_Y * FY * v.toPx()).roundToInt())
                    }
                    .size(BUS2_W * FX * u, BUS2_H * FY * v)
                    .graphicsLayer {
                        // 출발할 때 살짝 덜컹거린다
                        val moving = (plan?.busOffset(elapsedMs) ?: 0f) > 0f
                        if (moving) translationY = sin(elapsedMs / 45f) * 1.5f * density
                    },
            )
        } else {
        Image(
            painter = painterResource(R.drawable.no_bus_street),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        // 버스: 처음에는 화면 왼쪽 밖에 있다가 들어와서 천천히 선다
        Image(
            painter = painterResource(R.drawable.bus_1_bus),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .offset {
                    IntOffset(
                        ((BUS1_X + arrivalOffset(elapsedMs)) * FX * u.toPx()).roundToInt(),
                        (BUS1_Y * FY * v.toPx()).roundToInt(),
                    )
                }
                .size(BUS1_W * FX * u, BUS1_H * FY * v)
                .graphicsLayer {
                    // 달리는 동안은 덜컹거리고, 서면서 잦아든다
                    if (elapsedMs in WAIT_MS until INTRO_MS) {
                        val left = 1f - (elapsedMs - WAIT_MS).toFloat() / ARRIVE_MS
                        translationY = sin(elapsedMs / 55f) * 1.6f * density * left
                    }
                },
        )

        // 버스 문(앞문/뒷문): 열리면 안쪽이 보이고, 두 짝이 양쪽 가장자리로 접힌다 (원본 그림의 문 부분을 잘라 그린다)
        Canvas(Modifier.fillMaxSize()) {
            val sx = size.width / IMG_W
            val sy = size.height / IMG_H
            listOf(FRONT_DOOR, REAR_DOOR).forEachIndexed { idx, d ->
                val q = plan?.doorOpen(elapsedMs, idx) ?: 0f
                if (q > 0f) {
                    val top = d.t * sy
                    val bottom = d.b * sy
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFF7A5028), Color(0xFF3A2410), Color(0xFF241408)),
                            startY = top, endY = bottom,
                        ),
                        topLeft = Offset(d.l * sx, top),
                        size = Size((d.r - d.l) * sx, bottom - top),
                    )
                    val half = (d.r - d.l) / 2
                    val k = 1f - 0.88f * q // 열릴수록 좁아진다
                    val srcH = d.b - d.t
                    val dstW = (half * sx * k).roundToInt().coerceAtLeast(1)
                    val dstH = (srcH * sy).roundToInt()
                    drawImage(
                        busBitmap, IntOffset(d.l - BUS1_X.toInt(), d.t - BUS1_Y.toInt()), IntSize(half, srcH),
                        IntOffset((d.l * sx).roundToInt(), top.roundToInt()), IntSize(dstW, dstH),
                    )
                    drawImage(
                        busBitmap, IntOffset(d.l + half - BUS1_X.toInt(), d.t - BUS1_Y.toInt()), IntSize(half, srcH),
                        IntOffset((d.r * sx).roundToInt() - dstW, top.roundToInt()), IntSize(dstW, dstH),
                    )
                }
            }
        }

        // 줄 서 있는 푸앙이 8마리 (모두 따로 그려서 표정을 바꾸고 탈 수 있다)
        DRAGON_HEAD_X.forEachIndexed { index, _ ->
            QueuePuang(index, moods[index], { plan }, { elapsedMs }, u, v)
        }

        // (뒷문) 버스에서 내리는 푸앙이
        ExitPuang({ plan }, { elapsedMs }, u, v)

        // 플레이어
        Image(
            painter = painterResource(sprite.walkFrames[walkFrame]),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .offset {
                    val pl = plan
                    val p = pl?.progress(-1, elapsedMs) ?: 0f
                    val x = if (p > 0f) lerp(pl!!.startX(-1), pl.doorX, p) else playerX
                    IntOffset(
                        (x * FX * u.toPx() - PLAYER_W * u.toPx() / 2f).roundToInt(),
                        ((PLAYER_FEET_Y - PLAYER_H) * v.toPx()).roundToInt(),
                    )
                }
                .size(PLAYER_W * u, PLAYER_H * v)
                .graphicsLayer {
                    val pl = plan
                    val p = pl?.progress(-1, elapsedMs) ?: 0f
                    val facing = if (p > 0f) pl!!.doorX >= pl.startX(-1) else facingRight
                    scaleX = if (facing) 1f else -1f
                    translationY = -abs(sin(walkPhase)) * WALK_BOB * v.toPx()
                    applyBoarding(p, v.toPx() * 70f * FY)
                    transformOrigin = TransformOrigin(0.5f, 1f)
                },
        )

        if (playing) {
            Joystick(
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 20.dp),
                onDirection = { dir = Offset(it.x, 0f) }, // 위/아래는 쓰지 않는다
            )
        }
        } // else (showFull)

        // 장면이 바뀔 때 하얘졌다가 돌아온다 (성공했을 때만)
        androidx.compose.foundation.layout.Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = plan?.flashAlpha(elapsedMs) ?: 0f }
                .background(Color.White),
        )
    }
}

/** (뒷문) 버스 뒷문이 열리면 내리는 푸앙이: 문에서 땅으로 내려서서 왼쪽으로 걸어간다. */
@Composable
private fun ExitPuang(
    plan: () -> BoardingPlan?,
    elapsed: () -> Long,
    u: Dp,
    v: Dp,
) {
    val look = NORMAL_LOOK
    Image(
        painter = painterResource(look.res),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier
            .offset {
                val pl = plan()
                val t = elapsed()
                val x = REAR_DOOR_X - EXIT_WALK_SPEED * (pl?.exitWalkMs(t) ?: 0L)
                val feet = lerp(DOOR_BOTTOM_Y, FEET_Y, pl?.exitProgress(t) ?: 0f)
                IntOffset(
                    ((x - look.anchorX) * FX * u.toPx()).roundToInt(),
                    ((feet - look.feetY) * FY * v.toPx()).roundToInt(),
                )
            }
            .size(look.w * FX * u, look.h * FY * v)
            .graphicsLayer {
                val pl = plan()
                val t = elapsed()
                val e = pl?.exitProgress(t) ?: 0f
                val active = pl != null && pl.route == Route.REAR
                alpha = if (active) (e * 4f).coerceIn(0f, 1f) else 0f
                val s = 0.7f + 0.3f * e                       // 문 안쪽(멀리)에서 땅으로 내려오며 커진다
                scaleX = -s                                   // 왼쪽으로 간다 (그림은 오른쪽을 본다)
                scaleY = s
                val walked = pl?.exitWalkMs(t) ?: 0L
                if (walked > 0L) translationY = -abs(sin(walked / 120f)) * 6f * density // 걸을 때 통통
                transformOrigin = TransformOrigin(look.anchorX / look.w, look.feetY / look.h)
            },
    )
}

/** 줄 서 있는(또는 버스에 타는) 푸앙이 한 마리. 표정에 따라 그림이 바뀌고, 밀려난 푸앙이는 살짝 뒤로 물러난다. */
@Composable
private fun QueuePuang(
    index: Int,
    mood: Mood,
    plan: () -> BoardingPlan?,
    elapsed: () -> Long,
    u: Dp,
    v: Dp,
) {
    val look = lookOf(mood)
    val headX = DRAGON_HEAD_X[index]
    val shift by animateFloatAsState(if (mood == Mood.SURPRISED) -26f else 0f, label = "pushShift")
    val pop = remember(mood) { Animatable(if (mood == Mood.NORMAL) 1f else 1.25f) } // 표정이 바뀔 때 톡 튄다
    LaunchedEffect(mood) { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 600f)) }

    Image(
        painter = painterResource(look.res),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier
            .offset {
                val pl = plan()
                val p = pl?.progress(index, elapsed()) ?: 0f
                val x = (if (p > 0f) lerp(pl!!.startX(index), DOOR_X, p) else headX) + shift
                IntOffset(
                    ((x - look.anchorX * look.scale) * FX * u.toPx()).roundToInt(),
                    ((FEET_Y - look.feetY * look.scale) * FY * v.toPx()).roundToInt(),
                )
            }
            .size(look.w * look.scale * FX * u, look.h * look.scale * FY * v)
            .graphicsLayer {
                val pl = plan()
                val p = pl?.progress(index, elapsed()) ?: 0f
                val movingLeft = p > 0f && DOOR_X < pl!!.startX(index)
                val s = pop.value
                scaleX = (if (movingLeft) -1f else 1f) * s
                scaleY = s
                applyBoarding(p, v.toPx() * 70f * FY)
                transformOrigin = TransformOrigin(look.anchorX / look.w, look.feetY / look.h) // 발 끝을 기준으로
            },
    )
}

/**
 * 버스에 타는 동작: 문 쪽으로 걸어가는 동안 통통 튀고, 마지막에는 위로 올라가며(계단을 오르듯) 작아지고 사라진다.
 * [p]: 0 = 줄에 서 있음, 1 = 탑승 완료. [riseTotalPx]: 마지막에 올라가는 높이(px)
 */
private fun androidx.compose.ui.graphics.GraphicsLayerScope.applyBoarding(p: Float, riseTotalPx: Float) {
    if (p <= 0f) { alpha = 1f; return }
    if (p >= 1f) { alpha = 0f; return }
    val hop = abs(sin(p * PI.toFloat() * 3f)) * 6f * density
    val enter = ((p - 0.6f) / 0.4f).coerceIn(0f, 1f)           // 문에 닿은 뒤 들어가는 구간
    translationY += -hop - enter * riseTotalPx
    scaleX *= 1f - 0.25f * enter
    scaleY *= 1f - 0.25f * enter
    alpha = if (enter > 0.6f) 1f - (enter - 0.6f) / 0.4f else 1f
}

private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

/** 버스가 왼쪽에서 들어오는 동안 원래 자리에서 얼마나 왼쪽에 있는지 (이미지 px, 0이면 도착). 빠르게 들어와 점점 느려진다. */
private fun arrivalOffset(elapsedMs: Long): Float {
    if (elapsedMs >= INTRO_MS) return 0f
    val p = ((elapsedMs - WAIT_MS).toFloat() / ARRIVE_MS).coerceIn(0f, 1f)
    val e = 1f - (1f - p) * (1f - p) * (1f - p)
    return -(BUS1_X + BUS1_W + 40f) * (1f - e)
}
