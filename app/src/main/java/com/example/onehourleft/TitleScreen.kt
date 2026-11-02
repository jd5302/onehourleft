package com.example.onehourleft

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

// 피그마 시안(1648 x 824) 기준 비율로 배치한 타이틀 화면
private val TitleGradient = Brush.horizontalGradient(
    listOf(Color(0xFF0A1FFF), Color(0xFF3D8BFF), Color(0xFF5CE1FF))
)

@Composable
fun TitleScreen(
    onNewGame: () -> Unit,
    onLoadGame: () -> Unit,
    onLeave: () -> Unit,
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

        // 타이틀 (x 0.232~0.768, y 0.083~0.263)
        WhiteBox(
            w, h, x = 0.232f, y = 0.083f, width = 0.536f, height = 0.18f,
            modifier = Modifier,
        ) {
            Text(
                text = "1HOUR LEFT",
                // TODO: Idiqlat 폰트 파일(res/font/idiqlat.ttf)을 넣으면 FontFamily(Font(R.font.idiqlat))로 교체
                style = TextStyle(
                    brush = TitleGradient,
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 8.sp,
                ),
            )
        }

        BounceButton(
            w, h, x = 0.362f, y = 0.404f, width = 0.279f, height = 0.138f,
            onClick = onNewGame,
        ) { ButtonText(R.drawable.btn_text_new_game) }

        BounceButton(
            w, h, x = 0.362f, y = 0.653f, width = 0.279f, height = 0.138f,
            onClick = onLoadGame,
        ) { ButtonText(R.drawable.btn_text_load_game) }

        BounceButton(
            w, h, x = 0.049f, y = 0.819f, width = 0.138f, height = 0.081f,
            onClick = onLeave,
        ) { ButtonText(R.drawable.btn_text_leave) }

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
private fun ButtonText(resId: Int) {
    Image(
        painter = painterResource(resId),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 2.dp),
    )
}

@Composable
private fun WhiteBox(
    w: Dp, h: Dp, x: Float, y: Float, width: Float, height: Float,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .offset(w * x, h * y)
            .then(modifier)
            .size(w * width, h * height)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** 누르면 잠깐 커졌다가 작아진 뒤 onClick 실행 */
@Composable
private fun BounceButton(
    w: Dp, h: Dp, x: Float, y: Float, width: Float, height: Float,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    WhiteBox(
        w, h, x, y, width, height,
        modifier = Modifier
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (scale.isRunning) return@clickable
                scope.launch {
                    scale.animateTo(1.12f, tween(100))
                    scale.animateTo(1f, tween(100))
                    onClick()
                }
            },
        content = content,
    )
}
