package com.example.onehourleft

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.times
import kotlin.math.PI
import kotlin.math.sin

// ───────────────────────────────────────────────────────────────────────────────────────────────
// 챕터 7 — 교수님 눈을 피해 졸고 있는 푸앙이 깨우기 (1인칭: 나는 맨 뒷자리에서 푸앙이들의 뒷모습을 본다)
//
//  교수님은 칠판에 글씨를 쓰다가(BOARD), 곧 돌아보려는 듯 고개를 틀고(TURNING), 학생들 쪽을 본다(FACING).
//  푸앙이들은 의자에서 꾸벅꾸벅 졸기 시작하는데(머리만 좌우/앞뒤로 흔들리고 z z z가 올라온다),
//  교수님이 학생들 쪽을 볼 때 졸고 있는 푸앙이가 있으면 들켜서 호통을 맞고(SCOLD) 실패.
//  한 번에 졸고 있는 푸앙이는 한두 명뿐이다. 교수님이 돌아보기 전에 어깨를 톡톡(탭) 쳐서 깨우고, [WAKES_NEEDED]번 깨우면 화면이 하얘지며 성공.
//  눈치 점수는 졸기 시작한 푸앙이를 깨우기까지 걸린 시간(평균).
// 좌표는 Figma 프레임(827×404, professor_class) 기준.
// ───────────────────────────────────────────────────────────────────────────────────────────────

private const val F_W = 827f
private const val F_H = 404f

private const val WAKES_NEEDED = 4        // 이만큼 깨우면 성공
private const val MAX_SLEEPERS = 2       // 한 번에 조는 푸앙이는 최대 이만큼
private const val WHITE_MS = 900L        // 성공하면 화면이 하얘지는 시간
private const val GAZE_SPAN_MS = 120_000L // 교수님 시선 일정을 짜 두는 길이
private const val WAKE_FROM = 0.15f        // 졸음이 이만큼은 돼야 깨워진다 (너무 일찍 건드리면 "응?" 하고 만다)
private const val SLEEPY_AT = 0.30f        // 이때부터 졸고 있다고 본다 (z z z가 보이고, 깨우기까지 걸린 시간을 재기 시작)
private const val CAUGHT_AT = 0.50f        // 교수님이 볼 때 졸음이 이 이상이면 들킨다
private const val JOLT_MS = 450L           // 깨어나며 움찔하는 시간
private const val WAKE_FX_MS = 800L        // 깨어날 때 효과(효과선 + 느낌표)가 보이는 시간
private const val CAUGHT_HOLD_MS = 1_700L  // 들킨 뒤 호통 장면을 보여 주는 시간
private const val MSG_CAUGHT = "The professor caught a sleeping Puang."
private const val HINT = "Wake sleeping Puangs before the professor turns around!"

// 교수님의 한 주기: 칠판 → (돌아보려는 모습) → 학생들 쪽 → 다시 칠판. 칠판 시간은 매번 조금씩 다르다.
private enum class Gaze { BOARD, TURNING, FACING }
private const val TURNING_MS = 1_100L
private const val FACING_MS = 2_300L
private val BOARD_MS = listOf(4_500L, 4_000L, 5_000L, 3_500L, 4_500L, 3_500L)

private class GazeStep(val gaze: Gaze, val startMs: Long)

private val GAZE_STEPS: List<GazeStep> = buildList {
    var t = 0L
    var i = 0
    while (t < GAZE_SPAN_MS) {
        add(GazeStep(Gaze.BOARD, t)); t += BOARD_MS[i % BOARD_MS.size]
        add(GazeStep(Gaze.TURNING, t)); t += TURNING_MS
        add(GazeStep(Gaze.FACING, t)); t += FACING_MS
        i++
    }
}

private fun gazeAt(ms: Long): Gaze = GAZE_STEPS.lastOrNull { it.startMs <= ms }?.gaze ?: Gaze.BOARD

// 교수님 그림 (연단 뒤에서 머리 위쪽부터 허리까지만 보인다). 그림 하나당 머리 가운데 x(그림 px)
private const val PROF_CX = 318f          // 연단 가운데
private const val PROF_TOP = 150f         // 머리 꼭대기 y
private const val PODIUM_Y = 212.5f       // 연단 윗면: 이 아래는 가려진다
private const val PROF_UNIT = 0.23f       // 그림 1px당 프레임 단위 (전신 높이 약 125)

private class ProfPose(val res: Int, val headX: Float)
private val POSE_BOARD = ProfPose(R.drawable.ch7_prof_back, 87.5f)       // 칠판에 글씨 쓰는 뒷모습
private val POSE_TURNING = ProfPose(R.drawable.ch7_prof_turning, 116.0f)  // 고개를 돌려 이쪽을 보려는 옆모습
private val POSE_FACING = ProfPose(R.drawable.ch7_prof_facing, 154.5f)   // 학생들 쪽을 보며 설명
private val POSE_SCOLD = ProfPose(R.drawable.ch7_prof_scold, 139.8f)     // 들켰을 때 호통

/** 푸앙이 한 마리: 의자 등받이 위쪽 가운데 [cx], 등받이 윗선 [chairTop], 그림 크기 [w](정사각형), 졸음이 가득 차기까지 [periodS]초 */
private class Seat(val cx: Float, val chairTop: Float, val w: Float, val kind: Int, val periodS: Float, val d0: Float, val phase: Float)

private val SEATS = listOf(
    Seat(96f, 246f, 84f, 0, 14f, 0.30f, 0.0f),
    Seat(181f, 246f, 84f, 1, 18f, 0.05f, 1.3f),
    Seat(372f, 246f, 84f, 2, 12f, 0.20f, 2.6f),
    Seat(467f, 246f, 84f, 3, 20f, 0.00f, 0.7f),
    Seat(660f, 246f, 84f, 0, 15f, 0.35f, 3.9f),
    Seat(752f, 246f, 84f, 1, 16f, 0.10f, 2.1f),
    Seat(511f, 293f, 150f, 2, 19f, 0.00f, 4.8f),
    Seat(34f, 292f, 110f, 3, 22f, 0.25f, 5.5f),
)

/** 푸앙이 그림 종류별 머리 아래(목) 위치: 그림 크기(360px)에 대한 비율 (머리가 이 점을 축으로 기운다) */
private class Neck(val fx: Float, val fy: Float)
private val NECKS = listOf(
    Neck(179.9f / 360f, 232.0f / 360f),   // glasses
    Neck(179.7f / 360f, 236.8f / 360f),   // beanie
    Neck(178.3f / 360f, 226.2f / 360f),   // plain
    Neck(178.7f / 360f, 227.7f / 360f),   // sweater
)

/** 머리+어깨가 의자 위로 보이는 만큼 (그림 높이에 대한 비율). 그 아래는 의자 등받이에 가려진다. */
private const val SHOW = 0.72f

private class Ripple(val x: Float, val y: Float, val startMs: Long, val ok: Boolean)

@Composable
fun Chapter7Screen(
    onResult: (ChapterResult) -> Unit = {},
    onFinished: () -> Unit = {},
) {
    var result by remember { mutableStateOf<Boolean?>(null) } // null = 플레이 중, true = 성공, false = 실패
    var failures by remember { mutableIntStateOf(0) }

    when (result) {
        true -> ChapterClearScreen(
            chapterLabel = "CHAPTER 7 COMPLETE",
            title = "EVERYONE STAYED AWAKE",
            onGo = onFinished, // 마지막 챕터: 눈치 리포트로
        )
        false -> GameOverScreen(
            message = MSG_CAUGHT,
            onOkay = { result = null }, // 장면이 새로 만들어져 처음부터 다시
        )
        null -> ClassScene { success, reactionMs ->
            if (success) {
                onResult(ChapterResult(7, success = true, reactionMs = reactionMs, attempts = failures + 1))
            } else {
                failures += 1
                onResult(ChapterResult(7, success = false, reactionMs = reactionMs, attempts = failures))
            }
            result = success
        }
    }
}

@Composable
private fun ClassScene(onFinished: (success: Boolean, reactionMs: Long) -> Unit) {
    val drowsy = remember { mutableStateListOf<Float>().apply { SEATS.forEach { add(0f) } } }
    val sleeping = remember { mutableStateListOf<Boolean>().apply { SEATS.forEach { add(false) } } }   // 지금 졸고 있는(졸음이 차오르는) 푸앙이
    val wakeAt = remember { mutableStateListOf<Long>().apply { SEATS.forEach { add(-10_000L) } } }   // 깨운 시각 (움찔 연출용)
    val grumpyAt = remember { mutableStateListOf<Long>().apply { SEATS.forEach { add(-10_000L) } } } // 아직 안 졸았는데 건드린 시각
    val ripples = remember { mutableStateListOf<Ripple>() }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var caughtIdx by remember { mutableIntStateOf(-1) }            // 들킨 푸앙이 (-1 = 아직)
    var caughtAt by remember { mutableLongStateOf(0L) }
    var wakes by remember { mutableIntStateOf(0) }                 // 지금까지 깨운 횟수
    var whiteAt by remember { mutableLongStateOf(-1L) }            // 다 깨워서 화면이 하얘지기 시작한 시각
    var nextSleeperAt by remember { mutableLongStateOf(1_200L) }   // 다음 졸 푸앙이를 정하는 시각
    var lastWoke by remember { mutableIntStateOf(-1) }             // 방금 깨운 푸앙이 (바로 또 졸지는 않는다)
    val sleepySince = remember { LongArray(SEATS.size) { -1L } }
    val delays = remember { mutableListOf<Long>() }                  // 깨울 때마다 "졸기 시작한 뒤 걸린 시간"

    // 강의 소리를 수업 내내 반복하고, 장면이 끝나면 멈춘다
    DisposableEffect(Unit) {
        SfxPlayer.play(R.raw.professor_lecture, loop = true)
        onDispose { SfxPlayer.stopAll() }
    }

    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = (now - last) / 1_000_000_000f
            last = now
            elapsedMs += (dt * 1000f).toLong()

            for (i in SEATS.indices) {
                if (!sleeping[i]) continue
                val d = (drowsy[i] + dt / SEATS[i].periodS).coerceAtMost(1f)
                drowsy[i] = d
                if (d >= SLEEPY_AT && sleepySince[i] < 0) sleepySince[i] = elapsedMs
            }
            ripples.removeAll { elapsedMs - it.startMs > 700 }

            // 졸고 있는 푸앙이가 모자라면 다른 한 마리가 졸기 시작한다 (한 번에 최대 2마리)
            if (whiteAt < 0 && caughtIdx < 0 && elapsedMs >= nextSleeperAt && sleeping.count { it } < MAX_SLEEPERS) {
                val pool = SEATS.indices.filter { !sleeping[it] && it != lastWoke }
                if (pool.isNotEmpty()) {
                    val pick = pool.random()
                    sleeping[pick] = true
                    drowsy[pick] = 0.05f
                    sleepySince[pick] = -1L
                }
                nextSleeperAt = elapsedMs + 2_500L
            }

            if (whiteAt >= 0) {
                // 다 깨웠다: 화면이 하얘진 뒤 성공
                if (elapsedMs - whiteAt >= WHITE_MS) {
                    val avg = if (delays.isEmpty()) 0L else delays.average().toLong()
                    onFinished(true, avg)
                    return@LaunchedEffect
                }
            } else if (caughtIdx < 0) {
                // 교수님이 학생들 쪽을 볼 때 졸고 있는 푸앙이가 있으면 들킨다
                if (gazeAt(elapsedMs) == Gaze.FACING) {
                    val idx = SEATS.indices.firstOrNull { sleeping[it] && drowsy[it] >= CAUGHT_AT }
                    if (idx != null) { caughtIdx = idx; caughtAt = elapsedMs }
                }
            } else if (elapsedMs - caughtAt >= CAUGHT_HOLD_MS) {
                onFinished(false, 4_000L)
                return@LaunchedEffect
            }
        }
    }

    // 프레임 좌표 (x, y)를 탭했을 때: 앞줄(의자가 아래쪽인) 푸앙이부터 머리/어깨 부근이 맞는지 본다
    fun tapAt(fx: Float, fy: Float) {
        if (caughtIdx >= 0 || whiteAt >= 0) return
        val hit = SEATS.indices.sortedByDescending { SEATS[it].chairTop }.firstOrNull {
            val s = SEATS[it]
            val top = s.chairTop - SHOW * s.w
            fx in (s.cx - s.w * 0.46f)..(s.cx + s.w * 0.46f) && fy in top..(s.chairTop + 6f)
        }
        if (hit == null) {
            ripples.add(Ripple(fx, fy, elapsedMs, false))
            return
        }
        ripples.add(Ripple(fx, fy, elapsedMs, true))
        ButtonSound.play() // 톡톡
        if (sleeping[hit] && drowsy[hit] >= WAKE_FROM) {
            delays.add(if (sleepySince[hit] >= 0) elapsedMs - sleepySince[hit] else 0L)
            drowsy[hit] = 0f
            sleeping[hit] = false
            sleepySince[hit] = -1L
            wakeAt[hit] = elapsedMs
            lastWoke = hit
            wakes += 1
            nextSleeperAt = elapsedMs + 1_500L
            if (wakes >= WAKES_NEEDED) whiteAt = elapsedMs
        } else {
            grumpyAt[hit] = elapsedMs // 아직 안 졸았는데 건드렸다: "응?" 하고 몸을 비튼다
        }
    }

    val heads = listOf(
        ImageBitmap.imageResource(R.drawable.ch7_puang_glasses_head),
        ImageBitmap.imageResource(R.drawable.ch7_puang_beanie_head),
        ImageBitmap.imageResource(R.drawable.ch7_puang_plain_head),
        ImageBitmap.imageResource(R.drawable.ch7_puang_sweater_head),
    )
    val bodies = listOf(
        ImageBitmap.imageResource(R.drawable.ch7_puang_glasses_body),
        ImageBitmap.imageResource(R.drawable.ch7_puang_beanie_body),
        ImageBitmap.imageResource(R.drawable.ch7_puang_plain_body),
        ImageBitmap.imageResource(R.drawable.ch7_puang_sweater_body),
    )
    val profBoard = ImageBitmap.imageResource(POSE_BOARD.res)
    val profTurning = ImageBitmap.imageResource(POSE_TURNING.res)
    val profFacing = ImageBitmap.imageResource(POSE_FACING.res)
    val profScold = ImageBitmap.imageResource(POSE_SCOLD.res)
    val order = remember { SEATS.indices.sortedBy { SEATS[it].chairTop } } // 뒷줄부터 그린다

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val u = maxWidth / F_W
        val v = maxHeight / F_H
        Image(
            painter = painterResource(R.drawable.ch7_bg),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        Canvas(
            Modifier.fillMaxSize().pointerInput(Unit) {
                detectTapGestures { p -> tapAt(p.x / size.width * F_W, p.y / size.height * F_H) }
            },
        ) {
            scale(size.width / F_W, size.height / F_H, pivot = Offset.Zero) {
                val t = elapsedMs / 1000f
                val gaze = gazeAt(elapsedMs)
                // 교수님 (연단 뒤)
                if (caughtIdx >= 0) {
                    drawProfessor(profScold, POSE_SCOLD.headX, t, shake = 1.2f)
                } else when (gaze) {
                    Gaze.BOARD -> drawProfessor(profBoard, POSE_BOARD.headX, t, shake = 0.5f)
                    Gaze.TURNING -> drawProfessor(profTurning, POSE_TURNING.headX, t, shake = 0f)
                    Gaze.FACING -> drawProfessor(profFacing, POSE_FACING.headX, t, shake = 0f)
                }
                // 푸앙이들
                for (i in order) {
                    val s = SEATS[i]
                    drawSeat(s, NECKS[s.kind], heads[s.kind], bodies[s.kind], drowsy[i], t, elapsedMs - wakeAt[i], elapsedMs - grumpyAt[i], danger = i == caughtIdx)
                }
                for (r in ripples) drawRipple(r, elapsedMs)
            }
        }

        // 깨운 횟수 막대 (끝까지 차면 성공)
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(top = 8f * v)
                .size(maxWidth * (wakes.toFloat() / WAKES_NEEDED).coerceIn(0f, 1f), 6f * v)
                .background(Color.White.copy(alpha = 0.85f)),
        )
        // 교수님 상태 알림
        val gazeNow = gazeAt(elapsedMs)
        val banner = when {
            caughtIdx >= 0 -> "Caught!"
            gazeNow == Gaze.TURNING -> "The professor is turning around!"
            gazeNow == Gaze.FACING -> "The professor is watching..."
            elapsedMs < 5_000L -> HINT
            else -> null
        }
        if (banner != null) {
            val danger = caughtIdx >= 0 || gazeNow != Gaze.BOARD
            Text(
                text = banner,
                color = if (danger) Color(0xFFFFE066) else Color.White,
                fontFamily = GameFont,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontSize = (16f * u.value).sp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 20f * v)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 14f * u, vertical = 5f * v),
            )
        }
        Text(
            text = "Awake $wakes/$WAKES_NEEDED",
            color = Color.White,
            fontFamily = GameFont,
            fontWeight = FontWeight.Bold,
            style = TextStyle(fontSize = (14f * u.value).sp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 20f * v, end = 12f * u)
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 10f * u, vertical = 4f * v),
        )
        // 다 깨우면 화면이 하얘진다
        if (whiteAt >= 0) {
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = ((elapsedMs - whiteAt).toFloat() / WHITE_MS).coerceIn(0f, 1f))))
        }
    }
}

/** 연단 뒤의 교수님: 머리 꼭대기부터 허리까지만 보이고 그 아래는 연단에 가려진다. */
private fun DrawScope.drawProfessor(img: ImageBitmap, headX: Float, t: Float, shake: Float) {
    val dx = shake * sin(t * 9f)                // 글씨 쓰는 듯한 / 호통치는 듯한 떨림
    clipRect(0f, 0f, F_W, PODIUM_Y) {
        translate(PROF_CX - headX * PROF_UNIT + dx, PROF_TOP) {
            scale(PROF_UNIT, PROF_UNIT, pivot = Offset.Zero) { drawImage(img, Offset.Zero) }
        }
    }
}

private fun smooth(x: Float): Float { val c = x.coerceIn(0f, 1f); return c * c * (3f - 2f * c) }

/**
 * 푸앙이 한 마리. 몸은 가만히 있고 머리만 움직인다: 졸수록 머리가 목을 축으로 천천히 좌우로 기울고, 앞으로 꾸벅(눌리듯) 숙였다 돌아온다.
 * 졸음이 깊으면 z z z가 올라오고, 곧 들킬 만큼이면 빨간 느낌표가 깜빡인다. 의자 등받이 아래는 가려진다.
 */
private fun DrawScope.drawSeat(
    s: Seat, neck: Neck, head: ImageBitmap, body: ImageBitmap,
    d: Float, t: Float, sinceWake: Long, sinceGrumpy: Long, danger: Boolean,
) {
    val sleepy = smooth((d - 0.12f) / 0.6f)                              // 0 = 말짱, 1 = 깊이 졸음
    val deep = smooth((d - 0.70f) / 0.30f)                               // 아주 깊이 졸 때 한쪽으로 푹 처짐
    val side = if (sin(s.phase * 3f) >= 0f) 1f else -1f
    var sway = 15f * sleepy * sin(2f * PI.toFloat() / 4.6f * t + s.phase) + 9f * deep * side
    val nodWave = 0.5f + 0.5f * sin(2f * PI.toFloat() / 3.3f * t + s.phase * 1.7f)
    var sy = 1f - 0.09f * sleepy * nodWave                               // 앞으로 숙이면 머리가 눌려 보인다
    var drop = s.w * 0.035f * sleepy * nodWave
    var sx = 1f
    val jolt = (1f - sinceWake.toFloat() / JOLT_MS).coerceIn(0f, 1f)    // 깨어나며 움찔: 머리가 번쩍 들린다
    if (jolt > 0f) {
        sway = 0f; sy = 1f + 0.08f * jolt; sx = 1f + 0.05f * jolt; drop = -s.w * 0.05f * jolt
    }
    val grumpy = (1f - sinceGrumpy.toFloat() / 450f).coerceIn(0f, 1f)   // 잘못 건드리면 고개를 갸웃한다
    if (grumpy > 0f) sway += 8f * sin(grumpy * 20f) * grumpy

    val left = s.cx - s.w / 2f
    val top = s.chairTop - SHOW * s.w
    val k = s.w / body.width
    val neckX = left + neck.fx * s.w
    val neckY = top + neck.fy * s.w

    clipRect(left - s.w, 0f, left + 2 * s.w, s.chairTop + 2f) {          // 등받이 윗선 아래는 그리지 않는다
        translate(left, top) { scale(k, k, pivot = Offset.Zero) { drawImage(body, Offset.Zero) } }
        translate(0f, drop) {
            rotate(sway, pivot = Offset(neckX, neckY)) {
                scale(sx, sy, pivot = Offset(neckX, neckY)) {
                    translate(left, top) { scale(k, k, pivot = Offset.Zero) { drawImage(head, Offset.Zero) } }
                }
            }
        }
    }

    val headTop = top + s.w * 0.02f

    // 깨어나는 순간: 머리 둘레로 놀람 효과선이 퍼지고, 머리 위에 노란 "!"가 톡 튀어나온다
    if (sinceWake in 0L until WAKE_FX_MS) {
        val p = sinceWake.toFloat() / WAKE_FX_MS
        val fade = 1f - smooth((p - 0.55f) / 0.45f)
        val hc = Offset(s.cx, top + s.w * 0.37f)                          // 머리 가운데
        val r0 = s.w * (0.36f + 0.16f * smooth(p / 0.5f))                 // 효과선이 머리에서 바깥으로 퍼진다
        val len = s.w * 0.14f * (1f - 0.4f * p)
        for (n in 0 until 8) {
            val ang = (-90f + (n - 3.5f) * 26f) * PI.toFloat() / 180f     // 머리 위쪽 반원에 부채꼴로
            val dx = kotlin.math.cos(ang); val dy = kotlin.math.sin(ang)
            drawLine(
                Color(0xFFFFE066).copy(alpha = fade),
                Offset(hc.x + dx * r0, hc.y + dy * r0),
                Offset(hc.x + dx * (r0 + len), hc.y + dy * (r0 + len)),
                strokeWidth = s.w * 0.035f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
        }
        val pop = if (p < 0.2f) 0.6f + 0.8f * (p / 0.2f) else 1.4f - 0.4f * smooth((p - 0.2f) / 0.2f) // 톡 커졌다 자리를 잡는다
        drawLabel("!", s.cx + s.w * 0.26f, headTop - s.w * 0.02f, s.w * 0.36f * pop,
            Color(0xFFFFD400).copy(alpha = fade), shadow = Color(0xFF7A4B00).copy(alpha = fade))
    }

    // z z z: 졸리면 머리 위로 하나씩 떠올랐다 사라진다
    if (d >= SLEEPY_AT) {
        val on = smooth((d - SLEEPY_AT) / 0.2f)
        for (n in 0 until 3) {
            val p = ((t * 0.55f + n / 3f + s.phase * 0.13f) % 1f)
            val a = (sin(p * PI.toFloat())) * on
            val size = s.w * (0.13f + 0.10f * p)
            drawLabel(
                "z", s.cx + s.w * (0.16f + 0.14f * p), headTop - s.w * 0.04f - s.w * 0.30f * p,
                size, Color.White.copy(alpha = a), shadow = Color(0xFF2B4C9B).copy(alpha = a),
            )
        }
    }
    // 곧 들킬 만큼 졸고 있는 푸앙이: 빨간 느낌표 (들켰을 땐 계속 켜 둔다)
    if (danger || (d >= CAUGHT_AT && ((t * 5f).toInt() % 2 == 0))) {
        drawLabel("!", s.cx - s.w * 0.30f, headTop + s.w * 0.12f, s.w * 0.32f, Color(0xFFFF2D2D), shadow = Color.White)
    }
}

private fun DrawScope.drawLabel(text: String, x: Float, y: Float, size: Float, color: Color, shadow: Color) {
    drawIntoCanvas { c ->
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            textSize = size
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
        }
        paint.color = shadow.toArgb()
        c.nativeCanvas.drawText(text, x + 1.2f, y + 1.2f, paint)
        paint.color = color.toArgb()
        c.nativeCanvas.drawText(text, x, y, paint)
    }
}

/** 어깨를 톡톡 친 곳에 퍼지는 동그라미 */
private fun DrawScope.drawRipple(r: Ripple, nowMs: Long) {
    val p = ((nowMs - r.startMs) / 700f).coerceIn(0f, 1f)
    val c = (if (r.ok) Color.White else Color(0xFFB9D6F7)).copy(alpha = 1f - p)
    drawCircle(c, radius = 8f + 26f * p, center = Offset(r.x, r.y), style = Stroke(width = 2.5f))
    drawCircle(c, radius = 4f + 14f * p, center = Offset(r.x, r.y), style = Stroke(width = 2f))
}
