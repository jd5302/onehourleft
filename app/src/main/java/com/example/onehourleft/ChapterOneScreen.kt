package com.example.onehourleft

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// 시선이 향할 침대 옆 협탁(폰이 있는 곳)의 화면상 위치 비율 — 이미지 오른쪽 아래
private const val PHONE_SPOT_X = 0.97f
private const val PHONE_SPOT_Y = 0.80f

/**
 * 챕터 1 (1인칭, 침대 위)
 * 1) 눈을 떴다 감았다 하며 깨어난다
 * 2) "음..지금 몇 시지?" (대사창, 탭하면 넘어감)
 * 3) 시선이 오른쪽(약 30°)으로 돌아가며 협탁의 폰을 찾고, 손이 폰을 들어 올려 6:00을 보여 준다
 * 4) "아직 학교가려면 멀었네.. 좀 더 잘 수 있겠다.." → 폰을 내리고 다시 눈을 감는다
 * [onSceneEnd]는 눈을 완전히 감은 뒤 호출된다.
 */
@Composable
fun ChapterOneScreen(
    playerName: String,
    onSceneEnd: () -> Unit = {},
) {
    val open = remember { Animatable(0f) }      // 눈: 0 = 감김, 1 = 뜸
    val look = remember { Animatable(0f) }      // 시선 이동: 0 = 정면, 1 = 오른쪽으로 돌아봄
    val phone = remember { Animatable(0f) }     // 폰: 0 = 협탁 위, 1 = 눈앞
    val finished = rememberUpdatedState(onSceneEnd)

    // 대사창 상태
    var line by remember { mutableStateOf<String?>(null) }
    val typed = remember { Animatable(0f) }     // 지금까지 보여 준 글자 수
    val taps = remember { Channel<Unit>(Channel.CONFLATED) }

    LaunchedEffect(Unit) {
        // 대사 한 줄: 한 글자씩 나타나고, 탭하면 전부 보여 주며, 한 번 더 탭하면 넘어간다
        suspend fun say(text: String) {
            line = text
            typed.snapTo(0f)
            taps.tryReceive() // 이전 탭 비우기
            val typing = launch {
                typed.animateTo(text.length.toFloat(), tween(text.length * 70, easing = LinearEasing))
            }
            taps.receive()
            if (typing.isActive) {
                typing.cancel()
                typed.snapTo(text.length.toFloat())
                taps.receive()
            }
            line = null
        }

        // 1) 깨어나기
        delay(700)
        open.animateTo(0.55f, tween(1000, easing = FastOutSlowInEasing))
        delay(250)
        open.animateTo(0f, tween(450, easing = FastOutSlowInEasing))
        delay(450)
        open.animateTo(0.85f, tween(900, easing = FastOutSlowInEasing))
        delay(150)
        open.animateTo(0.08f, tween(300, easing = LinearOutSlowInEasing))
        delay(120)
        open.animateTo(1f, tween(1200, easing = FastOutSlowInEasing))

        // 2) 첫 대사
        delay(400)
        say("음..지금 몇 시지?")

        // 3) 오른쪽으로 시선을 돌려 폰을 찾고, 손이 폰을 들어 올린다
        delay(300)
        look.animateTo(1f, tween(1600, easing = FastOutSlowInEasing))
        delay(300)
        phone.animateTo(1f, tween(1000, easing = FastOutSlowInEasing))
        delay(500)

        // 4) 두 번째 대사 → 폰을 내리고 다시 눈을 감는다
        say("아직 학교가려면 멀었네.. 좀 더 잘 수 있겠다..")
        phone.animateTo(0f, tween(700, easing = FastOutSlowInEasing))
        delay(300)
        open.animateTo(0f, tween(1800, easing = FastOutSlowInEasing))
        delay(600)
        finished.value()
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val w = maxWidth
        val h = maxHeight
        val l = look.value

        // 방 풍경: 눈 뜬 정도에 따라 흐리고, 시선을 돌리면 오른쪽으로 확대/기울어진다
        Image(
            painter = painterResource(R.drawable.bg_room),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .fillMaxSize()
                .blur(18.dp * (1f - open.value))
                .graphicsLayer {
                    transformOrigin = TransformOrigin(PHONE_SPOT_X, PHONE_SPOT_Y)
                    val s = 1f + 0.6f * l
                    scaleX = s
                    scaleY = s
                    rotationZ = -6f * l // 고개를 오른쪽으로 기울이는 느낌
                    translationX = -size.width * 0.04f * l
                },
        )

        // 폰이 나올 때 주변을 어둡게 해서 폰에 집중시킨다
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f * phone.value))
        )

        // 손에 든 폰: 오른쪽 아래에서 손이 폰을 들어 올려 눈앞에 보여 준다 (화면의 시각은 6:00)
        val pv = phone.value
        if (pv > 0f) {
            Image(
                painter = painterResource(R.drawable.phone_hand),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .height(h * 1.0f)
                    .graphicsLayer {
                        // 아래에서 위로 올라오며 살짝 커지고 기울기가 바로잡힌다
                        translationY = size.height * 0.55f * (1f - pv)
                        translationX = size.width * 0.15f * (1f - pv)
                        val sc = 0.85f + 0.15f * pv
                        scaleX = sc
                        scaleY = sc
                        rotationZ = 10f * (1f - pv)
                        alpha = (pv / 0.3f).coerceAtMost(1f)
                    },
            )
        }

        // 대사창: 화면 어디를 탭해도 다음으로 넘어간다
        val current = line
        if (current != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { taps.trySend(Unit) }
            )
            DialogueBox(
                name = playerName,
                text = current.take(typed.value.toInt()),
                complete = typed.value >= current.length,
                screenWidth = w,
                screenHeight = h,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        // 눈꺼풀: 화면 전체를 검게 덮고, 눈 모양(타원)만큼만 뚫는다
        Canvas(Modifier.fillMaxSize()) {
            val o = open.value
            val cx = size.width / 2f
            val cy = size.height / 2f
            val halfH = size.height * 0.75f * o
            val halfW = size.width * 0.75f
            val path = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(Offset.Zero, Size(size.width, size.height)))
                if (halfH > 0.5f) {
                    addOval(Rect(cx - halfW, cy - halfH, cx + halfW, cy + halfH))
                }
            }
            drawPath(path, Color.Black)
        }
    }
}

/** 비주얼 노벨식 대사창: 화면 아래를 가로로 덮는 반투명 검은 띠 + 왼쪽 위 이름 + 따옴표 대사 */
@Composable
private fun DialogueBox(
    name: String,
    text: String,
    complete: Boolean,
    screenWidth: Dp,
    screenHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val fontSize = (screenWidth.value * 0.022f).sp
    val blink by rememberInfiniteTransition(label = "next").animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "nextAlpha",
    )

    Box(
        modifier
            .fillMaxWidth()
            .height(screenHeight * 0.33f)
            .background(Color.Black.copy(alpha = 0.68f))
            .padding(horizontal = screenWidth * 0.045f, vertical = screenHeight * 0.06f),
    ) {
        Column {
            // 이름
            Text(
                text = name,
                color = Color.White,
                style = TextStyle(fontSize = fontSize * 0.95f, fontWeight = FontWeight.Medium),
            )
            Spacer(Modifier.height(screenHeight * 0.045f))
            // 대사 (따옴표로 감싼다)
            Text(
                text = "\u201C$text" + if (complete) "\u201D" else "",
                color = Color.White,
                style = TextStyle(fontSize = fontSize, lineHeight = fontSize * 1.5f),
            )
        }
        if (complete) {
            Text(
                text = "⌄",
                color = Color.White,
                fontSize = fontSize,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .alpha(blink),
            )
        }
    }
}
