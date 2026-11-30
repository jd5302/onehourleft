package com.example.onehourleft

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch

/** 누르면 살짝 커졌다가 원래 크기로 돌아온 뒤 onClick을 실행한다. (TitleScreen 버튼과 같은 효과) */
fun Modifier.bounceClickable(onClick: () -> Unit): Modifier = composed {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    this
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
        }
}
