package com.example.onehourleft

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 피그마 시안(824 x 412) 좌표를 화면 크기로 환산하는 도우미 */
class DesignScope(private val w: Dp, private val h: Dp) {
    fun x(v: Float): Dp = w * (v / 824f)
    fun y(v: Float): Dp = h * (v / 412f)
    fun fs(v: Float): TextUnit = (w.value * v / 824f).sp
}

/** 배경 + 어두운 오버레이 + 마스코트 + (선택) BACK 버튼이 공통인 프레임 */
@Composable
private fun CharacterFrame(
    onBack: (() -> Unit)?,
    content: @Composable DesignScope.() -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White).clipToBounds()) {
        val d = DesignScope(maxWidth, maxHeight)
        with(d) {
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
            content()
            if (onBack != null) {
                LoadButton(
                    x(40f), y(337f), x(115f), y(35f),
                    text = "BACK", fontSize = fs(28f), spacing = fs(3.92f),
                    onClick = onBack,
                )
            }
        }
    }
}

/** 77:151 — 캐릭터를 꾸밀지 묻는 화면 */
@Composable
fun CustomizePromptScreen(
    onBack: () -> Unit,
    onYes: () -> Unit,
    onNo: () -> Unit,
) {
    CharacterFrame(onBack) {
        Box(
            Modifier
                .offset(x(123f), y(105f))
                .size(x(579f), y(108f))
                .clip(RoundedCornerShape(14.dp))
                .creamCard(RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Would you like to Customize\nyour CHARACTER?",
                maxLines = 2,
                style = TextStyle(
                    brush = LoadGradient,
                    fontSize = fs(30f),
                    fontWeight = FontWeight.Bold,
                    fontFamily = GameFont,
                    letterSpacing = fs(4.2f),
                    textAlign = TextAlign.Center,
                ),
            )
        }
        LoadButton(
            x(155f), y(269f), x(170f), y(49f),
            text = "YES", fontSize = fs(30f), spacing = fs(4.2f), onClick = onYes,
        )
        LoadButton(
            x(499f), y(269f), x(170f), y(49f),
            text = "NO", fontSize = fs(30f), spacing = fs(4.2f), onClick = onNo,
        )
    }
}

/** 77:139 — 남자/여자 선택 */
@Composable
fun GenderScreen(
    onBack: () -> Unit,
    onSelect: (isBoy: Boolean) -> Unit,
) {
    CharacterFrame(onBack) {
        LoadButton(
            x(203f), y(58f), x(418f), y(58f),
            text = "Are you BOY or GIRL?", fontSize = fs(30f), spacing = fs(4.2f), onClick = null,
        )
        CharacterChoice(R.drawable.char_boy_black, x(203f), y(138f), x(201f), y(201f)) { onSelect(true) }
        CharacterChoice(R.drawable.char_girl_black, x(420f), y(138f), x(201f), y(201f)) { onSelect(false) }
    }
}

/** 77:127(남) / 77:115(여) — 머리색 선택. 왼쪽 = 검은색, 오른쪽 = 흰색 */
@Composable
fun HairColorScreen(
    isBoy: Boolean,
    onBack: () -> Unit,
    onSelect: (isWhite: Boolean) -> Unit,
) {
    CharacterFrame(onBack) {
        LoadButton(
            x(184.5f), y(58f), x(457f), y(58f),
            text = "What is your hear color", fontSize = fs(30f), spacing = fs(4.2f), onClick = null,
        )
        CharacterChoice(
            if (isBoy) R.drawable.char_boy_black else R.drawable.char_girl_black,
            x(203f), y(138f), x(201f), y(201f),
        ) { onSelect(false) }
        CharacterChoice(
            if (isBoy) R.drawable.char_boy_white else R.drawable.char_girl_white,
            x(420f), y(138f), if (isBoy) x(201f) else x(203f), if (isBoy) y(201f) else y(203f),
        ) { onSelect(true) }
    }
}

/** 77:90 — 고른 캐릭터가 맞는지 확인하는 화면. NO = 머리색 다시 고르기, YES = 확정 */
@Composable
fun ConfirmCharacterScreen(
    isBoy: Boolean,
    isWhiteHair: Boolean,
    onNo: () -> Unit,
    onYes: () -> Unit,
) {
    CharacterFrame(onBack = null) {
        LoadButton(
            x(184.5f), y(58f), x(457f), y(58f),
            text = "Is this YOU?", fontSize = fs(30f), spacing = fs(4.2f), onClick = null,
        )
        val res = when {
            isBoy && isWhiteHair -> R.drawable.char_boy_white
            isBoy -> R.drawable.char_boy_black
            isWhiteHair -> R.drawable.char_girl_white
            else -> R.drawable.char_girl_black
        }
        Image(
            painter = painterResource(res),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .offset(x(312f), y(138f))
                .size(x(201f), y(201f))
                .clip(RoundedCornerShape(81.dp)),
        )
        LoadButton(
            x(40f), y(337f), x(115f), y(35f),
            text = "NO", fontSize = fs(28f), spacing = fs(3.92f), onClick = onNo,
        )
        LoadButton(
            x(669f), y(337f), x(115f), y(35f),
            text = "YES", fontSize = fs(28f), spacing = fs(3.92f), onClick = onYes,
        )
    }
}

@Composable
private fun CharacterChoice(
    resId: Int, left: Dp, top: Dp, width: Dp, height: Dp,
    onClick: () -> Unit,
) {
    Image(
        painter = painterResource(resId),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .offset(left, top)
            .size(width, height)
            .bounceClickable(onClick)
            .clip(RoundedCornerShape(81.dp)),
    )
}
