package com.example.onehourleft

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 가상 조이스틱. 누르고 끌면 [onDirection]에 길이 0~1의 방향 벡터(오른쪽 +x, 아래 +y)를 넘기고,
 * 손을 떼면 (0, 0)을 넘긴다.
 */
@Composable
fun Joystick(
    modifier: Modifier = Modifier,
    diameter: Dp = 120.dp,
    onDirection: (Offset) -> Unit,
) {
    var knob by remember { mutableStateOf(Offset.Zero) } // -1..1

    Canvas(
        modifier
            .size(diameter)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.width / 2f

                    fun update(p: Offset) {
                        val raw = (p - center) / radius
                        val len = raw.getDistance()
                        val n = if (len > 1f) raw / len else raw
                        knob = n
                        onDirection(n)
                    }

                    update(down.position)
                    down.consume()
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        update(ch.position)
                        ch.consume()
                    }
                    knob = Offset.Zero
                    onDirection(Offset.Zero)
                }
            },
    ) {
        val r = size.width / 2f
        drawCircle(Color.White.copy(alpha = 0.25f), radius = r)
        drawCircle(Color.White.copy(alpha = 0.6f), radius = r, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
        drawCircle(
            Color.White.copy(alpha = 0.8f),
            radius = r * 0.38f,
            center = center + knob * (r * 0.62f),
        )
    }
}
