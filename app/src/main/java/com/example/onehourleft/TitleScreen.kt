package com.example.onehourleft

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

// 배경(중앙도서관 사진)의 하늘색/건물 색에 맞춘 팔레트: 깊은 네이비 → 하늘색, 따뜻한 크림색 흰색
private val Navy = Color(0xFF123A8C)
private val SkyBlue = Color(0xFF2F8FE8)
private val Cream = Color(0xFFFFFBF2)
private val TitleGradient = Brush.horizontalGradient(listOf(Navy, Color(0xFF1F63D0), SkyBlue))
private val PrimaryFill = Brush.horizontalGradient(listOf(Color(0xFF1F55C4), Color(0xFF3A93F0)))
private val CardBorder = Color(0x552F8FE8)

// 피그마 시안(1648 x 824) 기준 비율로 배치한 타이틀 화면
@Composable
fun TitleScreen(
    onNewGame: () -> Unit,
    onLoadGame: () -> Unit,
    onLeave: () -> Unit,
    onLeaderboard: () -> Unit,
    onLogOut: () -> Unit = {},
    accountEmail: String? = null,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth
        val h = maxHeight

        Image(
            painter = painterResource(R.drawable.bg_library),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        if (!accountEmail.isNullOrBlank()) {
            Box(
                Modifier
                    .offset(w * 0.25f, h * 0.022f)
                    .size(w * 0.5f, h * 0.055f)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x88123A8C)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = accountEmail,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = w * 0.02f),
                    style = TextStyle(
                        fontFamily = GameFont,
                        fontSize = (h.value * 0.036f).sp,
                        letterSpacing = (h.value * 0.003f).sp,
                    ),
                )
            }
        }

        // 타이틀 (x 0.232~0.768, y 0.083~0.263): 크림색 둥근 카드 + 네이비→하늘색 글자
        Card(w, h, x = 0.232f, y = 0.083f, width = 0.536f, height = 0.18f, modifier = Modifier) {
            Text(
                text = "1HOUR LEFT",
                style = TextStyle(
                    brush = TitleGradient,
                    fontFamily = GameFont,
                    fontSize = (h.value * 0.105f).sp,
                    letterSpacing = (h.value * 0.012f).sp,
                    shadow = Shadow(Color(0x33123A8C), Offset(0f, 3f), 6f),
                ),
            )
        }

        // NEW GAME: 가장 눈에 띄는 주 버튼 (파랑 그라데이션 바탕 + 흰 글자)
        BounceButton(
            w, h, x = 0.362f, y = 0.404f, width = 0.279f, height = 0.138f,
            fill = PrimaryFill, onClick = onNewGame,
        ) { ButtonLabel("NEW GAME", h, Color.White) }

        // LOAD GAME: 보조 버튼 (크림색 바탕 + 네이비 글자)
        BounceButton(
            w, h, x = 0.362f, y = 0.653f, width = 0.279f, height = 0.138f,
            onClick = onLoadGame,
        ) { ButtonLabel("LOAD GAME", h, Navy) }

        // LEAVE: 작고 차분한 버튼
        BounceButton(
            w, h, x = 0.049f, y = 0.819f, width = 0.138f, height = 0.081f,
            fill = Brush.horizontalGradient(listOf(Color(0xE6FFFFFF), Color(0xE6FFFFFF))),
            onClick = onLeave,
        ) { ButtonLabel("LEAVE", h, Color(0xFF5B6B8C), sizeRatio = 0.04f) }

        BounceButton(
            w, h, x = 0.813f, y = 0.819f, width = 0.138f, height = 0.081f,
            fill = Brush.horizontalGradient(listOf(Color(0xE6FFFFFF), Color(0xE6FFFFFF))),
            onClick = onLogOut,
        ) { ButtonLabel("LOG OUT", h, Color(0xFF5B6B8C), sizeRatio = 0.04f) }

        // 리더보드 아이콘 (왼쪽 위): 누르면 랭킹 TOP10 화면으로
        BounceButton(
            w, h, x = 0.02f, y = 0.035f, width = 0.065f, height = 0.13f,
            onClick = onLeaderboard,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_leaderboard),
                contentDescription = "Leaderboard",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(h * 0.09f),
            )
        }

        // 마스코트 (오른쪽 위)
        Image(
            painter = painterResource(R.drawable.mascot_dragon),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .offset(w * 0.895f, h * 0.02f)
                .size(w * 0.103f, h * 0.22f),
        )
    }
}

@Composable
private fun ButtonLabel(text: String, h: Dp, color: Color, sizeRatio: Float = 0.062f) {
    Text(
        text = text,
        color = color,
        softWrap = false,
        style = TextStyle(
            fontFamily = GameFont,
            fontSize = (h.value * sizeRatio).sp,
            letterSpacing = (h.value * sizeRatio * 0.12f).sp,
        ),
    )
}

/** 크림색(또는 [fill]) 둥근 카드: 부드러운 그림자와 연한 하늘색 테두리로 배경 사진 위에서 또렷하게 보인다. */
@Composable
private fun Card(
    w: Dp, h: Dp, x: Float, y: Float, width: Float, height: Float,
    modifier: Modifier,
    fill: Brush? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = Modifier
            .offset(w * x, h * y)
            .then(modifier)
            .size(w * width, h * height)
            .shadow(10.dp, shape, ambientColor = Color(0x66123A8C), spotColor = Color(0x66123A8C))
            .clip(shape)
            .then(if (fill != null) Modifier.background(fill) else Modifier.background(Cream))
            .border(2.dp, if (fill != null) Color(0x66FFFFFF) else CardBorder, shape),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** 누르면 잠깐 커졌다가 작아진 뒤 onClick 실행 */
@Composable
private fun BounceButton(
    w: Dp, h: Dp, x: Float, y: Float, width: Float, height: Float,
    onClick: () -> Unit,
    fill: Brush? = null,
    content: @Composable () -> Unit,
) {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    Card(
        w, h, x, y, width, height,
        fill = fill,
        modifier = Modifier
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (scale.isRunning) return@clickable
                ButtonSound.play()
                scope.launch {
                    scale.animateTo(1.12f, tween(100))
                    scale.animateTo(1f, tween(100))
                    onClick()
                }
            },
        content = content,
    )
}
