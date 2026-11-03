package com.example.onehourleft

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.delay

/**
 * 77:103~114 — 확정한 캐릭터가 도서관 앞에 서 있다가, 시계방향으로 돌며 점처럼 작아지고
 * 화면 전체가 함께 어두워진 뒤 [onFinished]를 호출한다. (모두 Compose 애니메이션)
 */
@Composable
fun CharacterRevealScreen(
    isBoy: Boolean,
    isWhiteHair: Boolean,
    onFinished: () -> Unit,
) {
    val characterRes = when {
        isBoy && isWhiteHair -> R.drawable.ch_boy_white
        isBoy -> R.drawable.ch_boy_black
        isWhiteHair -> R.drawable.ch_girl_white
        else -> R.drawable.ch_girl_black
    }
    val currentOnFinished = rememberUpdatedState(onFinished)
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        delay(800) // 잠깐 캐릭터를 보여 준다
        progress.animateTo(1f, tween(1600, easing = FastOutSlowInEasing))
        delay(300) // 완전히 어두운 상태로 잠깐 유지
        currentOnFinished.value()
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val p = progress.value

        Image(
            painter = painterResource(R.drawable.bg_library),
            contentDescription = null,
            contentScale = ContentScale.FillBounds, // 잘리지 않고 화면을 꽉 채운다
            modifier = Modifier.fillMaxSize(),
        )

        // 캐릭터: 시계방향 2바퀴 회전 + 점이 될 때까지 축소
        Image(
            painter = painterResource(characterRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(androidx.compose.ui.Alignment.BottomCenter)
                .offset(y = -maxHeight * 0.04f)
                .height(maxHeight * 0.9f)
                .graphicsLayer {
                    rotationZ = 720f * p // 양수 = 시계방향
                    val s = 1f - p
                    scaleX = s
                    scaleY = s
                },
        )

        // 화면 전체가 같이 어두워진다
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = p))
        )
    }
}
