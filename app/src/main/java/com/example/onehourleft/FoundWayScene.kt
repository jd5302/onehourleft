package com.example.onehourleft

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.times
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

/** 물건을 골랐을 때 가운데에서 보여 줄 움직임 (챕터별 전용 애니메이션이 정해지면 교체) */
enum class PickEffect { SHAKE, BOUNCE, BOB }

/**
 * 장면 속에 놓인 물건 하나. 위치/크기는 Figma 프레임(824×412) 기준 px이며,
 * 박스 안에서 회전한 이미지는 회전 전 이미지의 좌상단/크기로 넣는다.
 */
class SceneItem(
    val id: String,
    val res: Int,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val rotation: Float = 0f,
    val alpha: Float = 1f,
    val effect: PickEffect,
    val flash: Color,
)

// Figma 프레임(pixel 3a XL api 34) 기준 크기 — 모든 위치/크기는 이 값에 대한 비율로 환산한다
private const val FRAME_W = 824f
private const val FRAME_H = 412f

// 선택 연출 전체 길이(ms)와, 물건이 화면 가운데로 모이는 구간의 비율
private const val PICK_MS = 2400
private const val GATHER_END = 0.4f

/**
 * 걷는 모습 프레임들. [walkFrames]는 모두 오른쪽을 보는 그림이라 왼쪽으로 갈 때는 좌우 반전해서 쓴다.
 * [backFrames]는 뒷모습(위로 올라갈 때), [front]는 정면 한 장(아래로 내려올 때 — 걸을 때는 통통 튀기만 한다).
 */
class PlayerSprite(val walkFrames: List<Int>, val backFrames: List<Int>, val front: Int)

// 조이스틱 모드 캐릭터 (Figma 프레임 px). 이미지는 세로로 긴 비율(약 3:4)
private const val PLAYER_W = 102f  // 처음 112 → 90으로 줄였다가 조금 다시 키움
private const val PLAYER_H = 146f
private const val PLAYER_START_X = 349f
private const val PLAYER_START_Y = 200f
private const val PLAYER_SPEED = 170f // px/초
private const val PLAYER_HIT_INSET = 25f // 캐릭터 판정 박스는 그림보다 작게 (몸통 쪽)
private const val NEAR_PAD = 14f // 이 거리 안이면 "가까이 갔다": 물건이 커지고 선택 버튼이 나온다

// 걸어 다닐 수 있는 바닥: 캐릭터 발(그림 아래 가운데)의 y가 이 값보다 아래여야 한다. 침대/책상/옷장/서랍장 위로는 못 올라간다.
// (배경 bg_room 그림에서 가구가 바닥과 만나는 선을 재서 구간별로 정했다)
private fun floorMinY(footX: Float): Float = when {
    footX < 72f -> 378f    // 왼쪽 서랍장 앞
    footX < 140f -> 350f   // 열린 문 안쪽
    footX < 200f -> 358f   // 문짝 앞 매트
    footX < 285f -> 325f   // 옷장 앞
    footX < 470f -> 305f   // 책상과 의자 앞
    footX < 768f -> 378f   // 침대 앞
    else -> 410f           // 침대 옆 협탁 앞
}

private fun canStand(x: Float, y: Float): Boolean = y + PLAYER_H >= floorMinY(x + PLAYER_W / 2f)

// 걷는 애니메이션
private const val WALK_HZ = 2.2f // 초당 걷기 주기(프레임 전체를 한 바퀴 도는 횟수). 클수록 빨리 걷는다
private const val WALK_BOB = 2.5f // 걸을 때 통통 튀는 높이 (Figma px). 0이면 프레임만 바뀐다

/**
 * "Found way to go" 장면: 배경 위에 놓인 [items] 중 하나를 탭하면
 * 물건이 가운데로 모여 연출을 보여 준 뒤 [onPicked]에 그 물건의 id를 넘긴다.
 * (결과 화면으로 넘기는 일은 호출한 쪽이 한다)
 */
@Composable
fun FoundWayScene(
    background: Int,
    bannerColor: Color,
    bannerTextColor: Color,
    items: List<SceneItem>,
    onPicked: (id: String) -> Unit,
    /** null이 아니면 조이스틱 모드: 이 캐릭터 이미지를 움직여 물건에 닿으면 고른다. null이면 기존처럼 탭. */
    player: PlayerSprite? = null,
    /** 조이스틱 모드에서 화면이 완전히 하얘졌을 때 */
    onTimeout: () -> Unit = {},
    /** 물건을 고른 순간까지 걸린 시간(ms). [onPicked]보다 먼저 호출된다. */
    onReaction: (Long) -> Unit = {},
    timeLimitMs: Long = TIME_LIMIT_MS,
) {
    var picked by remember { mutableStateOf<String?>(null) }
    val p = remember { Animatable(0f) } // 선택 연출 진행도 0 → 1

    // 조이스틱 모드 상태 (위치는 Figma 프레임 px 기준, 캐릭터 중심이 아니라 좌상단)
    var dir by remember { mutableStateOf(Offset.Zero) }
    var pos by remember { mutableStateOf(Offset(PLAYER_START_X, PLAYER_START_Y)) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var nearId by remember { mutableStateOf<String?>(null) } // 캐릭터가 가까이 간 물건 (커지고, 선택 버튼이 나온다)
    var facingRight by remember { mutableStateOf(true) }
    var facingBack by remember { mutableStateOf(false) }
    var facingFront by remember { mutableStateOf(false) }
    var walkPhase by remember { mutableFloatStateOf(0f) }
    // 걸음 위상(0~2π가 한 걸음 주기) → 프레임 번호. 번호가 바뀔 때만 다시 그린다.
    val frameCount = player?.walkFrames?.size ?: 1
    val walkFrame by remember(frameCount) {
        derivedStateOf { ((walkPhase / (2f * PI.toFloat())) * frameCount).toInt().mod(frameCount) }
    }
    val currentOnTimeout by rememberUpdatedState(onTimeout)
    val currentOnReaction by rememberUpdatedState(onReaction)

    LaunchedEffect(picked) {
        val id = picked ?: return@LaunchedEffect
        p.snapTo(0f)
        p.animateTo(1f, tween(PICK_MS, easing = LinearEasing))
        onPicked(id)
    }

    // 이동 + 가까운 물건 찾기 + 제한시간 (조이스틱 모드). 물건은 닿기만 해서는 안 골라지고, 왼쪽 아래 버튼을 눌러야 골라진다.
    LaunchedEffect(player) {
        if (player == null) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (picked == null) {
            val now = withFrameNanos { it }
            val dt = (now - last) / 1_000_000_000f
            last = now
            elapsedMs += (dt * 1000f).toLong()

            // 가구 위로는 올라갈 수 없다: 못 가는 쪽이면 가로/세로 한쪽만이라도 움직인다 (벽/가구를 따라 미끄러진다)
            val nx = (pos.x + dir.x * PLAYER_SPEED * dt).coerceIn(0f, FRAME_W - PLAYER_W)
            val ny = (pos.y + dir.y * PLAYER_SPEED * dt).coerceIn(0f, FRAME_H - PLAYER_H)
            pos = when {
                canStand(nx, ny) -> Offset(nx, ny)
                canStand(nx, pos.y) -> Offset(nx, pos.y)
                canStand(pos.x, ny) -> Offset(pos.x, ny)
                else -> pos
            }
            // 걷는 모습: 움직이는 동안만 걸음 위상이 올라가고, 좌우로 바라보는 방향을 기억한다
            val moving = dir.getDistance() > 0.1f
            WalkSound.update(moving, dir.getDistance() > WalkSound.RUN_THRESHOLD) // 걷는 소리 (끝까지 밀면 빠른 소리)
            if (moving) walkPhase += dt * WALK_HZ * 2f * PI.toFloat() else walkPhase = 0f // 멈추면 첫 프레임(서 있는 자세)
            if (dir.x > 0.15f) facingRight = true else if (dir.x < -0.15f) facingRight = false
            // 위쪽으로 주로 움직이면 뒷모습, 그 외(좌우/아래)는 옆모습
            if (moving) {
                facingBack = dir.y < -0.15f && abs(dir.y) > abs(dir.x)
                facingFront = dir.y > 0.15f && abs(dir.y) > abs(dir.x) // 아래로 내려오면 정면
            }

            nearId = items.firstOrNull {
                rectsOverlap(
                    pos.x + PLAYER_HIT_INSET, pos.y + PLAYER_HIT_INSET,
                    PLAYER_W - 2 * PLAYER_HIT_INSET, PLAYER_H - 2 * PLAYER_HIT_INSET,
                    it.x - NEAR_PAD, it.y - NEAR_PAD, it.w + 2 * NEAR_PAD, it.h + 2 * NEAR_PAD,
                )
            }?.id
            if (elapsedMs >= timeLimitMs) {
                currentOnTimeout()
                break
            }
        }
        WalkSound.stop()
    }
    DisposableEffect(Unit) { onDispose { WalkSound.stop() } }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        // Figma 프레임 → 화면 환산 (크기는 가로 기준, 위치는 가로/세로 각각)
        val u = maxWidth / FRAME_W
        val v = maxHeight / FRAME_H
        val pv = p.value
        val gather = FastOutSlowInEasing.transform((pv / GATHER_END).coerceIn(0f, 1f)) // 모이는 정도
        val after = ((pv - GATHER_END) / (1f - GATHER_END)).coerceIn(0f, 1f)            // 모인 뒤 연출 진행도

        Image(
            painter = painterResource(background),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )

        // 제목 배너
        Box(
            Modifier
                .offset(x = 184 * u, y = 58 * v)
                // 높이는 글자 크기(u 기준)에 맞춰 딱 맞게: 예전에는 58 * v라 화면이 세로로 길면 아래가 많이 남았다
                .size(457 * u, 44 * u)
                .clip(RoundedCornerShape(14 * u))
                .background(bannerColor),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Find a way to go",
                textAlign = TextAlign.Center,
                style = TextStyle(
                    color = bannerTextColor, // 단색 글씨
                    fontFamily = GameFont, // Figma 폰트(Idiqlat Light)가 프로젝트에 없어 대체
                    fontWeight = FontWeight.Light,
                    fontSize = (30 * u.value).sp,
                    letterSpacing = (4.2f * u.value).sp,
                ),
            )
        }

        // 고르지 않은 물건들 (고르는 순간 희미해진다)
        items.filter { it.id != picked }.forEach { item ->
            SceneItemImage(item, u, v, maxWidth, maxHeight, picked = false, gather = 0f, after = 0f,
                dimOthers = if (picked != null) gather else 0f,
                highlight = player != null && picked == null && nearId == item.id,
                clickable = player == null,
                onClick = { if (picked == null) picked = item.id })
        }

        // 조이스틱 모드: 캐릭터, 점점 하얘지는 화면, 조이스틱
        if (player != null) {
            if (picked == null) {
                Image(
                    painter = painterResource(
                        if (facingFront) player.front else (if (facingBack) player.backFrames else player.walkFrames)[walkFrame],
                    ),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .offset { IntOffset((pos.x * u.toPx()).roundToInt(), (pos.y * v.toPx()).roundToInt()) }
                        .size(PLAYER_W * u, PLAYER_H * v)
                        .graphicsLayer {
                            // 왼쪽으로 갈 때는 좌우 반전, 걸을 때는 살짝 통통 튄다 (발이 땅에 닿는 순간 제일 낮게)
                            scaleX = if (facingBack || facingFront || facingRight) 1f else -1f
                            translationY = -abs(sin(walkPhase)) * WALK_BOB * v.toPx()
                            transformOrigin = TransformOrigin(0.5f, 1f)
                        },
                )
            }
            // 시간이 지날수록 하얘진다 (상태를 그리기 단계에서만 읽어 매 프레임 재구성을 피한다)
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = if (picked == null) whiteAlpha(elapsedMs, timeLimitMs) else 0f }
                    .background(Color.White),
            )
            if (picked == null) {
                Joystick(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 20.dp),
                    onDirection = { dir = it },
                )
                // 물건 가까이 가면 왼쪽 아래에 선택 버튼이 나온다
                val near = nearId
                if (near != null) {
                    SelectButton(
                        u = u,
                        modifier = Modifier.align(Alignment.BottomStart).padding(start = 24.dp, bottom = 20.dp),
                        onClick = {
                            currentOnReaction(elapsedMs)
                            picked = near
                        },
                    )
                }
            }
        }

        // 고른 뒤: 배경이 어두워진다
        val sel = items.firstOrNull { it.id == picked }
        if (sel != null) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f * gather)))
            // 고른 물건: 화면 가운데로 모여 커지고, 물건마다 다른 연출을 한다
            SceneItemImage(sel, u, v, maxWidth, maxHeight, picked = true, gather = gather, after = after,
                dimOthers = 0f, clickable = false, onClick = {})

            // 마지막에 검게 페이드아웃 → 결과 화면(검은 배경)으로 자연스럽게 이어진다
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = fadeOut(after))))
        }
    }
}

/**
 * 물건 가까이 갔을 때 나오는 선택 버튼. 챕터 1의 "Find a way to go" 배너와 같은 반투명 짙은 갈색 바탕에
 * 크림색 단색 글씨 + 탭(누르기) 아이콘을 써서 배경 그림에 어울리게 했다.
 * 나타날 때 톡 튀어나오고 그 뒤로 숨 쉬듯 살짝 커졌다 작아져서 눈에 띈다.
 */
@Composable
internal fun SelectButton(
    u: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "SELECT",
    clickSound: Boolean = true,
) {
    val pop = remember { Animatable(0.5f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 500f)) }
    val pulse by rememberInfiniteTransition(label = "selectPulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "selectPulse",
    )
    Box(
        modifier
            .graphicsLayer {
                val s = pop.value * pulse
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0f, 1f) // 왼쪽 아래 모서리를 기준으로 커진다
            }
            .size(150 * u, 52 * u)
            .clip(RoundedCornerShape(14 * u))
            .background(BUTTON_BG, RoundedCornerShape(14 * u))
            .border(1.5.dp, BUTTON_INK.copy(alpha = 0.45f), RoundedCornerShape(14 * u))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (clickSound) ButtonSound.play(); onClick() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            softWrap = false,
            style = TextStyle(
                color = BUTTON_INK, // 단색 글씨
                fontFamily = GameFont,
                fontWeight = FontWeight.Bold,
                fontSize = (22 * u.value).sp,
                letterSpacing = (3f * u.value).sp,
            ),
        )
    }
}

// 선택/OPEN 버튼 색: 챕터 1 배너와 같은 반투명 짙은 갈색 + 크림색
private val BUTTON_BG = Color(0x8C2A1C12)
private val BUTTON_INK = Color(0xFFFFF1DC)

/** 연출의 마지막 20% 동안 0 → 1 */
private fun fadeOut(after: Float): Float = ((after - 0.8f) / 0.2f).coerceIn(0f, 1f)

@Composable
private fun SceneItemImage(
    item: SceneItem,
    u: Dp,
    v: Dp,
    screenW: Dp,
    screenH: Dp,
    picked: Boolean,
    gather: Float,
    after: Float,
    dimOthers: Float,
    clickable: Boolean,
    onClick: () -> Unit,
    highlight: Boolean = false,
) {
    val hl by animateFloatAsState(if (highlight) 1.35f else 1f, label = "itemHighlight") // 가까이 가면 살짝 커진다
    val w = item.w * u
    val h = item.h * u
    val x = item.x * u
    val y = item.y * v
    // 이 물건의 중심에서 화면 중심까지의 거리 (모일 때의 이동량)
    val dx = screenW / 2 - (x + w / 2)
    val dy = screenH / 2 - (y + h / 2)
    val targetScale = 170f / max(item.w, item.h) // 가운데에서는 Figma 기준 긴 변 170px 정도로 커진다

    Image(
        painter = painterResource(item.res),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .offset(x = x, y = y)
            .size(w, h)
            .graphicsLayer {
                if (picked) {
                    var ty = dy.toPx() * gather
                    var rot = item.rotation * (1f - gather) // 가운데로 오며 똑바로 선다
                    var sc = 1f + (targetScale - 1f) * gather
                    // 색 효과 없이, 가운데로 모여 커진 채로 살짝 더 커졌다 돌아온다
                    sc *= 1f + 0.12f * sin(after * PI.toFloat())
                    translationX = dx.toPx() * gather
                    translationY = ty
                    scaleX = sc
                    scaleY = sc
                    rotationZ = rot
                    alpha = 1f
                } else {
                    rotationZ = item.rotation
                    scaleX = hl
                    scaleY = hl
                    alpha = item.alpha * (1f - 0.6f * dimOthers)
                }
            }
            .clickable(
                enabled = clickable,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    )
}
