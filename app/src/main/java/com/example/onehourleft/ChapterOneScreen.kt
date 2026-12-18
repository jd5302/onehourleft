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
import androidx.compose.foundation.layout.width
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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// 시선이 향할 침대 옆 협탁(폰이 있는 곳)의 화면상 위치 비율 — 이미지 오른쪽 아래
private const val PHONE_SPOT_X = 0.97f
private const val PHONE_SPOT_Y = 0.80f

/**
 * 챕터 1 (1인칭, 침대 위)
 * 1) 눈을 떴다 감았다 하며 깨어난다
 * 2) "음..지금 몇 시지?" (대사창, 탭하면 넘어감)
 * 3) 시선이 오른쪽(약 30°)으로 돌아가며 협탁의 폰을 찾고, 손이 폰을 들어 올려 6:00을 보여 준다
 * 4) "아직 학교가려면 멀었네.. 좀 더 잘 수 있겠다.." → 폰을 내리고 다시 눈을 감는다
 * 5) 시간이 흐른 뒤 다시 눈을 뜬다 (배경: bg_room, 옆으로 돌아보는 화면 회전 없음). 폰을 들어 8:00을 보고 화들짝 놀란다
 *    "학교 가는 데 한 시간 걸리는데.. 큰일났다!" → 게임 시작
 * [onSceneEnd]는 마지막 대사가 끝난 뒤(= 게임 시작 시점) 호출된다.
 */
@Composable
fun ChapterOneScreen(
    playerName: String,
    onSceneEnd: () -> Unit = {},
) {
    val open = remember { Animatable(0f) }      // 눈: 0 = 감김, 1 = 뜸
    val look = remember { Animatable(0f) }      // 시선 이동: 0 = 정면, 1 = 오른쪽으로 돌아봄
    val phone = remember { Animatable(0f) }     // 폰: 0 = 협탁 위, 1 = 눈앞
    val startle = remember { Animatable(1f) }   // 깜짝 놀람: 0 = 막 놀란 순간, 1 = 진정됨(평소)
    var wokeAgain by remember { mutableStateOf(false) } // 다시 일어난 뒤: 배경 bg_room, 폰 8:00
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

        // 1) 깨어나기: 처음 검정 화면(1.5초) 동안 알람이 울린다
        AlarmSound.start()
        delay(1500)
        open.animateTo(0.55f, tween(1000, easing = FastOutSlowInEasing))
        delay(250)
        open.animateTo(0f, tween(450, easing = FastOutSlowInEasing))
        delay(450)
        open.animateTo(0.85f, tween(900, easing = FastOutSlowInEasing))
        delay(150)
        open.animateTo(0.08f, tween(300, easing = LinearOutSlowInEasing))
        delay(120)
        open.animateTo(1f, tween(1200, easing = FastOutSlowInEasing))

        // 2) 첫 대사: 알람은 이 대사창이 떠 있는 동안 계속 울리다가, 대사창이 닫히면 꺼진다
        delay(400)
        say("Hmm.. what time is it?")
        AlarmSound.stop()

        // 3) 오른쪽으로 시선을 돌려 폰을 찾고, 손이 폰을 들어 올린다
        delay(300)
        look.animateTo(1f, tween(1600, easing = FastOutSlowInEasing))
        delay(300)
        phone.animateTo(1f, tween(1000, easing = FastOutSlowInEasing))
        delay(500)

        // 4) 두 번째 대사 → 폰을 내리고 다시 눈을 감는다
        say("It's still a while before school.. I can sleep a little more..")
        phone.animateTo(0f, tween(700, easing = FastOutSlowInEasing))
        delay(300)
        open.animateTo(0f, tween(1800, easing = FastOutSlowInEasing))
        delay(500)         // 다시 검정 화면: 0.5초 동안은 조용히 있다가
        AlarmSound.start() // 알람이 울리기 시작한다
        delay(1000)

        // 5) 시간이 흐른 뒤 다시 일어난다: 배경이 bg_room으로 바뀌고 눈을 뜬다
        wokeAgain = true
        look.snapTo(0f)
        open.animateTo(0.5f, tween(900, easing = FastOutSlowInEasing))
        delay(200)
        open.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
        delay(400)

        // 폰을 집어 들어 알람 화면(8:00)을 본다 (이번엔 시선을 옆으로 돌리지 않고 정면 그대로)
        phone.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
        delay(700)

        // 6) 깜짝! 화면이 번쩍이며 크게 튀고 흔들린 뒤 대사
        startle.snapTo(0f)
        ShockSound.play() // 화면이 번쩍이며 흔들리는 순간의 놀라는 소리
        launch { startle.animateTo(1f, tween(900, easing = LinearEasing)) }
        delay(300)
        say("Huh..?! It's 8 o'clock?! I'm late!!")
        AlarmSound.stop() // 이 대사창이 꺼지면 알람도 끈다 (대사창이 떠 있는 동안은 계속 울린다)
        delay(200)
        say("It takes an hour to get to school.. I'm in big trouble!")
        delay(300)
        finished.value() // 여기서부터 게임 시작
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val w = maxWidth
        val h = maxHeight
        val l = look.value

        // 깜짝 놀람 연출 값: decay는 놀란 순간 1 → 0으로 빠르게 가라앉고, shake는 그 크기로 좌우 진동한다
        val st = startle.value
        val decay = (1f - st) * (1f - st)
        val shake = sin(st * 70f) * decay

        // 방 풍경: 눈 뜬 정도에 따라 흐리고, 시선을 돌리면 오른쪽으로 확대/기울어진다
        // (처음엔 dawn2, 다시 일어난 뒤에는 bg_room)
        Image(
            painter = painterResource(if (wokeAgain) R.drawable.bg_room else R.drawable.dawn2),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .fillMaxSize()
                .blur(18.dp * (1f - open.value))
                .graphicsLayer {
                    // 화면 중심을 기준으로 확대/회전하고, 폰 쪽으로 쏠리는 이동은 따로 계산한다.
                    // 이미지가 화면을 항상 완전히 덮도록 확대 배율과 이동량을 보정해서 검은 가장자리가 안 보이게 한다.
                    val rot = -6f * l + 1.5f * shake // 고개를 오른쪽으로 기울이는 느낌
                    val rad = Math.toRadians(rot.toDouble())
                    val c = abs(cos(rad)).toFloat()
                    val sn = abs(sin(rad)).toFloat()
                    val halfW = size.width / 2f
                    val halfH = size.height / 2f
                    // 회전한 화면 사각형을 덮으려면 이미지 반폭/반높이가 최소 이만큼 필요하다
                    val needW = halfW * c + halfH * sn
                    val needH = halfW * sn + halfH * c

                    val wanted = 1f + 0.6f * l + 0.08f * decay // 놀라면 화면이 순간 확 커진다
                    val s = maxOf(wanted, needW / halfW, needH / halfH)

                    // PHONE_SPOT 쪽을 기준점으로 확대한 것과 같은 효과를 내는 이동량
                    val tx = (0.5f - PHONE_SPOT_X) * size.width * (s - 1f) + size.width * 0.012f * shake
                    val ty = (0.5f - PHONE_SPOT_Y) * size.height * (s - 1f)
                    val slackW = (halfW * s - needW).coerceAtLeast(0f)
                    val slackH = (halfH * s - needH).coerceAtLeast(0f)

                    // 이미지가 회전해 있으므로, 이동량을 이미지 기준 좌표(회전 반대 방향)로 바꿔서 여유분과 비교한다.
                    // (화면 가로/세로로 따로 자르면 회전한 이미지의 모서리가 화면 안으로 들어와 검은 귀퉁이가 보인다)
                    val cosR = cos(rad).toFloat()
                    val sinR = sin(rad).toFloat()
                    val localX = tx * cosR + ty * sinR
                    val localY = -tx * sinR + ty * cosR
                    var k = 1f
                    if (abs(localX) > slackW) k = minOf(k, slackW / abs(localX))
                    if (abs(localY) > slackH) k = minOf(k, slackH / abs(localY))

                    transformOrigin = TransformOrigin.Center
                    scaleX = s
                    scaleY = s
                    rotationZ = rot
                    translationX = tx * k
                    translationY = ty * k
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
            val phonePainter = painterResource(if (wokeAgain) R.drawable.phone_8_oclock else R.drawable.phone_hand)
            // 높이만 정하면 너비가 원본 픽셀 크기로 정해져서, 화면이 원본보다 큰 기기(패드)에서는 그림이 커지지 않고
            // 가운데에 떠서 손 아래가 잘려 보인다. 그래서 너비도 그림 비율대로 정하고 아래쪽에 붙인다.
            val phoneRatio = phonePainter.intrinsicSize.let { it.width / it.height }
            Image(
                painter = phonePainter,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomCenter,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .height(h * 1.0f)
                    .width(h * phoneRatio)
                    .graphicsLayer {
                        // 아래에서 위로 올라오며 살짝 커지고 기울기가 바로잡힌다
                        translationY = size.height * 0.55f * (1f - pv) - size.height * 0.04f * decay
                        translationX = size.width * 0.15f * (1f - pv) + size.width * 0.04f * shake
                        val sc = 0.85f + 0.15f * pv + 0.12f * decay // 놀라면 폰이 눈앞으로 튀어나온다
                        scaleX = sc
                        scaleY = sc
                        rotationZ = 10f * (1f - pv) + 6f * shake // 손이 덜덜 떨린다
                        alpha = (pv / 0.3f).coerceAtMost(1f)
                    },
            )
        }

        // 놀란 순간 화면이 번쩍인다
        if (decay > 0.01f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.45f * decay * decay))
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
