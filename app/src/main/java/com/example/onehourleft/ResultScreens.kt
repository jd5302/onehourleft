package com.example.onehourleft

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.times

// Figma 프레임(824×412) 기준 좌표를 화면 크기에 맞게 환산하는 결과 화면들.
// Figma 폰트(Pixelify Sans, Pirata One, Piedra, Gorditas, iceSimin)는 프로젝트에 없어서 시스템 폰트로 대체했다.
// 대체 폰트가 더 넓어 문구가 잘리므로, 긴 글자는 화면 폭(FIT_W)에 맞게 자동으로 줄인다.

private const val FW = 824f
private const val FH = 412f
private const val FIT_W = 760f // 글자가 차지해도 되는 최대 폭(Figma px)

private val RED = listOf(Color(0xFFFF0004), Color(0xFFB4B4B4))
private val BLUE = listOf(Color(0xFF312AFF), Color(0xFFC0FFFF))
private val GOLD = listOf(Color(0xFFFFFF00), Color(0xFFFFA37C))

/** GAME OVER. [message]는 아래 사유 문구, [onOkay]는 "OKAY...." 버튼 */
@Composable
fun GameOverScreen(
    message: String,
    onOkay: () -> Unit,
) {
    FrameScreen { u, v ->
        FrameText(message, u, v, top = 192f, size = 30f, tracking = 4.2f, em = 0.66f,
            colors = RED, font = FontFamily.Monospace, weight = FontWeight.Normal)
        FrameText("GAME OVER", u, v, top = 105f, size = 65f, tracking = 9.1f,
            colors = RED, font = FontFamily.Monospace, weight = FontWeight.Bold)
        FrameButton("OKAY....", u, v, top = 263f, width = 170f, height = 49f, onClick = onOkay)
    }
}

/** 챕터 클리어. [chapterLabel]은 위쪽 작은 글자, [title]은 큰 제목, [onGo]는 "LET's GO" 버튼 */
@Composable
fun ChapterClearScreen(
    chapterLabel: String,
    title: String,
    onGo: () -> Unit,
) {
    FrameScreen { u, v ->
        FrameText(chapterLabel, u, v, top = 66f, size = 30f, tracking = 4.2f, em = 0.72f,
            colors = BLUE, font = FontFamily.Serif, weight = FontWeight.Black)
        FrameText(title, u, v, top = 112f, size = 44f, tracking = 5f, em = 0.72f,
            colors = BLUE, font = FontFamily.Serif, weight = FontWeight.Bold)
        // 아래로 비치는 반사
        FrameText(title, u, v, top = 145f, size = 44f, tracking = 5f, em = 0.72f,
            colors = BLUE.map { it.copy(alpha = 0.3f) }, font = FontFamily.Serif, weight = FontWeight.Bold,
            mirror = true)
        FrameButton("LET’s GO", u, v, top = 262f, width = 185f, height = 50f, onClick = onGo)
    }
}

/** 숨겨진 길. [message]는 아래 문구, [onYeah]는 "OH YEAH!" 버튼 */
@Composable
fun HiddenWayScreen(
    message: String,
    onYeah: () -> Unit,
) {
    val goldDim = GOLD.map { it.copy(alpha = 0.3f) }
    FrameScreen { u, v ->
        // 뒤에 살짝 어긋난 흐린 복사본 (Figma의 그림자 같은 겹침)
        FrameText("HIDDEN WAY", u, v, top = 100f, size = 65f, tracking = 9.1f, dx = 10f,
            colors = goldDim, font = FontFamily.Serif, weight = FontWeight.Bold)
        FrameText("HIDDEN WAY", u, v, top = 105f, size = 65f, tracking = 9.1f,
            colors = GOLD, font = FontFamily.Serif, weight = FontWeight.Bold)
        FrameText(message, u, v, top = 194f, size = 30f, tracking = 4.2f, dx = 3f, em = 0.68f,
            colors = goldDim, font = FontFamily.Serif, weight = FontWeight.Black)
        FrameText(message, u, v, top = 196f, size = 30f, tracking = 4.2f, em = 0.68f,
            colors = GOLD, font = FontFamily.Serif, weight = FontWeight.Black)
        FrameButton("OH YEAH!", u, v, top = 262f, width = 185f, height = 50f, onClick = onYeah)
    }
}

// ---------------------------------------------------------------------------------------------

@Composable
private fun FrameScreen(content: @Composable BoxScope.(u: Dp, v: Dp) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        content(maxWidth / FW, maxHeight / FH)
    }
}

/**
 * 가로 가운데 정렬, 위에서 [top](Figma px)만큼 떨어진 그라데이션 글자.
 * [em]은 글자 하나의 대략적인 폭(글자 크기 대비)이며, 글자 전체 폭이 [FIT_W]를 넘으면 크기와 자간을 같은 비율로 줄인다.
 */
@Composable
private fun BoxScope.FrameText(
    text: String,
    u: Dp,
    v: Dp,
    top: Float,
    size: Float,
    tracking: Float,
    colors: List<Color>,
    font: FontFamily,
    weight: FontWeight,
    dx: Float = 0f,
    em: Float = 0.7f,
    mirror: Boolean = false,
) {
    val fit = minOf(1f, FIT_W / (text.length * size * (em + tracking / size)))
    Box(Modifier.fillMaxWidth().offset(y = top * v), contentAlignment = Alignment.TopCenter) {
        Text(
            text = text,
            softWrap = false,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .offset(x = dx * u)
                .graphicsLayer { if (mirror) scaleY = -1f },
            style = TextStyle(
                brush = Brush.linearGradient(colors),
                fontFamily = font,
                fontWeight = weight,
                fontSize = (size * fit * u.value).sp,
                letterSpacing = (tracking * fit * u.value).sp,
            ),
        )
    }
}

/** 흰색 둥근 버튼 + 검은 글자 */
@Composable
private fun BoxScope.FrameButton(
    label: String,
    u: Dp,
    v: Dp,
    top: Float,
    width: Float,
    height: Float,
    onClick: () -> Unit,
) {
    Box(Modifier.fillMaxWidth().offset(y = top * v), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier
                .size(width * u, height * v)
                .clip(RoundedCornerShape(14 * u))
                .background(Color.White)
                .clickable(onClick = { ButtonSound.play(); onClick() }),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                color = Color.Black,
                softWrap = false,
                style = TextStyle(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = (30 * u.value).sp,
                    letterSpacing = (4.2f * u.value).sp,
                ),
            )
        }
    }
}
