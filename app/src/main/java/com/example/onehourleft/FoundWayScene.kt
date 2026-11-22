package com.example.onehourleft

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
 * "Found way to go" 장면: 배경 위에 놓인 [items] 중 하나를 탭하면
 * 물건이 가운데로 모여 연출을 보여 준 뒤 [onPicked]에 그 물건의 id를 넘긴다.
 * (결과 화면으로 넘기는 일은 호출한 쪽이 한다)
 */
@Composable
fun FoundWayScene(
    background: Int,
    bannerColor: Color,
    bannerGradient: List<Color>,
    items: List<SceneItem>,
    onPicked: (id: String) -> Unit,
) {
    var picked by remember { mutableStateOf<String?>(null) }
    val p = remember { Animatable(0f) } // 선택 연출 진행도 0 → 1

    LaunchedEffect(picked) {
        val id = picked ?: return@LaunchedEffect
        p.snapTo(0f)
        p.animateTo(1f, tween(PICK_MS, easing = LinearEasing))
        onPicked(id)
    }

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
                .size(457 * u, 58 * v)
                .clip(RoundedCornerShape(14 * u))
                .background(bannerColor),
            contentAlignment = Alignment.TopCenter,
        ) {
            Text(
                text = "Found way to go",
                textAlign = TextAlign.Center,
                modifier = Modifier.offset(y = 4 * v),
                style = TextStyle(
                    brush = Brush.linearGradient(bannerGradient),
                    fontFamily = FontFamily.Serif, // Figma 폰트(Idiqlat Light)가 프로젝트에 없어 대체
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
                onClick = { if (picked == null) picked = item.id })
        }

        // 고른 뒤: 배경이 어두워진다
        val sel = items.firstOrNull { it.id == picked }
        if (sel != null) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f * gather)))
            // 고른 물건: 화면 가운데로 모여 커지고, 물건마다 다른 연출을 한다
            SceneItemImage(sel, u, v, maxWidth, maxHeight, picked = true, gather = gather, after = after,
                dimOthers = 0f, onClick = {})

            // 연출 후반 효과: 물건마다 정해진 색으로 번쩍인다
            val flashAlpha = when (sel.effect) {
                PickEffect.SHAKE -> abs(sin(after * 5f * PI.toFloat())) * 0.45f
                PickEffect.BOUNCE -> sin(after * PI.toFloat()) * 0.4f
                PickEffect.BOB -> abs(sin(after * 3f * PI.toFloat())) * 0.4f
            }
            if (after > 0f) {
                Box(Modifier.fillMaxSize().background(sel.flash.copy(alpha = flashAlpha * (1f - fadeOut(after)))))
            }
            // 마지막에 검게 페이드아웃 → 결과 화면(검은 배경)으로 자연스럽게 이어진다
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = fadeOut(after))))
        }
    }
}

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
    onClick: () -> Unit,
) {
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
                    when (item.effect) {
                        // 부르르 떤다
                        PickEffect.SHAKE -> rot += 12f * sin(after * 40f) * (1f - after * 0.3f)
                        // 통통 튄다
                        PickEffect.BOUNCE -> {
                            ty -= abs(sin(after * 3f * PI.toFloat())) * 40.dp.toPx()
                            sc *= 1f + 0.1f * sin(after * 6f * PI.toFloat())
                        }
                        // 아래로 내려갔다 올라오기를 반복한다
                        PickEffect.BOB -> ty += sin(after * 4f * PI.toFloat()) * 50.dp.toPx()
                    }
                    translationX = dx.toPx() * gather
                    translationY = ty
                    scaleX = sc
                    scaleY = sc
                    rotationZ = rot
                    alpha = 1f
                } else {
                    rotationZ = item.rotation
                    alpha = item.alpha * (1f - 0.6f * dimOthers)
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    )
}
