package com.example.onehourleft

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

private const val START_TEXT = "TAP TO START"

@Composable
fun StartScreen(onTap: () -> Unit) {
    val blink by rememberInfiniteTransition(label = "tap-to-start").animateFloat(
        initialValue = 1f,
        targetValue = 0.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "blink-alpha",
    )

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                ButtonSound.play()
                onTap()
            }
    ) {
        val w = maxWidth
        val h = maxHeight

        Image(
            painter = painterResource(R.drawable.bg_library),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        Image(
            painter = painterResource(R.drawable.mascot_dragon),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .offset(w * 0.895f, h * 0.02f)
                .size(w * 0.103f, h * 0.22f),
        )

        Text(
            text = START_TEXT,
            color = GameCream,
            softWrap = false,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = -(h * 0.12f))
                .graphicsLayer { alpha = blink },
            style = TextStyle(
                fontFamily = GameFont,
                fontSize = (h.value * 0.085f).sp,
                letterSpacing = (h.value * 0.01f).sp,
                shadow = Shadow(
                    color = Color(0xCC123A8C),
                    offset = Offset(0f, 4f),
                    blurRadius = (h.value * 0.04f),
                ),
            ),
        )
    }
}
