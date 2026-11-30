package com.example.onehourleft

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val DESIGN_W = 824f
private const val DESIGN_H = 412f

/** "WHAT IS YOUR NAME?" 화면 (피그마 77:36). NAME 칸은 입력창이다. */
@Composable
fun NameScreen(
    onBack: () -> Unit,
    onNext: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    // 0 = 없음, 1 = 영어/한글이 아닌 글자, 2 = 12글자 초과
    var error by rememberSaveable { mutableStateOf(0) }

    // 경고는 잠깐 떴다가 사라진다 (같은 오류가 반복돼도 다시 뜨도록 횟수를 함께 키로 쓴다)
    var errorCount by remember { mutableStateOf(0) }
    LaunchedEffect(errorCount) {
        if (errorCount > 0) {
            delay(1500)
            error = 0
        }
    }
    fun submit() {
        val n = name.trim()
        val e = when {
            n.isEmpty() -> 0
            !n.all { it in 'a'..'z' || it in 'A'..'Z' || it in '가'..'힣' } -> 1 // 영어와 한글(완성된 글자)만
            n.length > 12 -> 2
            else -> -1
        }
        if (e == -1) onNext(n) else if (e > 0) { error = e; errorCount++ }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White).clipToBounds()) {
        val w = maxWidth
        val h = maxHeight
        fun x(v: Float): Dp = w * (v / DESIGN_W)
        fun y(v: Float): Dp = h * (v / DESIGN_H)
        fun fs(v: Float): TextUnit = (w.value * v / DESIGN_W).sp

        Image(
            painter = painterResource(R.drawable.bg_library),
            contentDescription = null,
            contentScale = ContentScale.FillBounds, // 화면 전체를 꽉 채움
            modifier = Modifier.fillMaxSize().alpha(0.7f),
        )
        Box(Modifier.size(x(824f), y(412f)).background(Color.Black.copy(alpha = 0.13f)))
        Image(
            painter = painterResource(R.drawable.mascot_dragon_load),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.offset(x(734f), y(0f)).size(x(90f), y(108f)),
        )

        // 질문
        LoadButton(
            x(186f), y(141f), x(452f), y(58f),
            text = "WHAT IS YOUR NAME?", fontSize = fs(30f), spacing = fs(4.2f),
            onClick = null,
        )

        // 이름 입력칸 (비어 있으면 "NAME" 안내 문구)
        val style = TextStyle(
            brush = LoadGradient,
            fontSize = fs(30f),
            fontWeight = FontWeight.Bold,
            fontFamily = GameFont, // TODO: Idiqlat 폰트
            letterSpacing = fs(4.2f),
            textAlign = TextAlign.Center,
        )
        Box(
            Modifier
                .offset(x(251.5f), y(244f))
                .size(x(321f), y(49f))
                .clip(RoundedCornerShape(14.dp))
                .creamCard(RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            BasicTextField(
                value = name,
                onValueChange = { name = it.replace("\n", "").take(30) },
                singleLine = true,
                textStyle = style,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    submit()
                }),
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (name.isEmpty()) Text("NAME", style = style, maxLines = 1)
                        inner()
                    }
                },
            )
        }

        // 오류 안내: 입력칸 아래에 잠깐 표시
        if (error != 0) {
            val red = Brush.horizontalGradient(listOf(Color(0xFFFF0004), Color(0xFFB4B4B4)))
            if (error == 1) {
                LoadButton(
                    x(132f), y(299f), x(560f), y(38f),
                    text = "ENGLISH OR KOREAN ONLY!", fontSize = fs(24f), spacing = fs(3.4f),
                    onClick = null, brush = red,
                )
            } else {
                LoadButton(
                    x(105f), y(299f), x(612f), y(38f),
                    text = "Only 12 characters are allowed", fontSize = fs(24f), spacing = fs(3.4f),
                    onClick = null, brush = red,
                )
            }
        }

        LoadButton(
            x(40f), y(337f), x(115f), y(35f),
            text = "BACK", fontSize = fs(28f), spacing = fs(3.92f),
            onClick = onBack,
        )
        LoadButton(
            x(669f), y(337f), x(115f), y(35f),
            text = "NEXT", fontSize = fs(28f), spacing = fs(3.92f),
            onClick = { submit() },
        )
    }
}
