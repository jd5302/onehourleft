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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextAlign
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.onehourleft.data.SaveSlotEntity
import com.example.onehourleft.viewmodel.GameViewModel

// 피그마 시안(824 x 412) 기준 좌표를 화면 크기에 맞춰 환산한다.
private const val DESIGN_W = 824f
private const val DESIGN_H = 412f

internal val LoadGradient = Brush.horizontalGradient(GameGradient)

private val WarningGradient = Brush.horizontalGradient(
    listOf(Color(0xFFFF0004), Color(0xFFB4B4B4))
)

@Composable
fun LoadGameScreen(
    viewModel: GameViewModel? = null,
    onBack: () -> Unit,
    onSelectSlot: (Int) -> Unit = {},
    onLoadSlot: (SaveSlotEntity) -> Unit = {},
    /** true면 슬롯이 비어 있어 열 수 없는 "불러오기" 모드: 슬롯을 누르면 경고창을 띄운다 */
    isLoadMode: Boolean = false,
    startWithWarning: Boolean = false,
) {
    var showWarning by rememberSaveable { mutableStateOf(startWithWarning) }
    val slots = viewModel?.allSlots?.collectAsState()?.value ?: emptyList()

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White).clipToBounds()) {
        val w = maxWidth
        val h = maxHeight
        fun x(v: Float): Dp = w * (v / DESIGN_W)
        fun y(v: Float): Dp = h * (v / DESIGN_H)
        fun fs(v: Float): TextUnit = (w.value * v / DESIGN_W).sp

        // 배경 (opacity 70%)
        Image(
            painter = painterResource(R.drawable.bg_library),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize().alpha(0.7f),
        )
        // 위쪽 절반 어두운 오버레이
        Box(
            Modifier
                .size(x(824f), y(412f))
                .background(Color.Black.copy(alpha = 0.13f))
        )
        // 마스코트
        Image(
            painter = painterResource(R.drawable.mascot_dragon_load),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.offset(x(734f), y(0f)).size(x(90f), y(108f)),
        )

        // 제목
        LoadButton(
            x(206.5f), y(34f), x(411f), y(75f),
            text = "LOAD GAME", fontSize = fs(55f), spacing = fs(7.7f),
            onClick = null,
        )
        // 슬롯 3개 (slotId 1, 2, 3)
        listOf(148f, 221f, 298f).forEachIndexed { index, top ->
            val slotId = index + 1
            val savedSlot = slots.find { it.slotId == slotId }
            val label = if (savedSlot != null) {
                "${savedSlot.playerName} (CH${savedSlot.currentChapter})"
            } else {
                "EMPTY FILE"
            }

            LoadButton(
                x(297f), y(top), x(230f), y(58f),
                text = label, fontSize = fs(if (savedSlot != null) 22f else 30f), spacing = fs(4.2f),
                onClick = {
                    if (isLoadMode) {
                        if (savedSlot != null) {
                            onLoadSlot(savedSlot)
                        } else {
                            showWarning = true
                        }
                    } else {
                        onSelectSlot(slotId)
                    }
                },
            )
        }
        // BACK
        LoadButton(
            x(40f), y(337f), x(115f), y(35f),
            text = "BACK", fontSize = fs(28f), spacing = fs(3.92f),
            onClick = onBack,
        )

        if (showWarning) {
            // 경고창: 뒤쪽 버튼이 눌리지 않도록 터치를 막는다
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {}
            )
            Box(
                Modifier
                    .offset(x(189.5f), y(117f))
                    .size(x(445f), y(255f))
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFE4EEFB))
            )
            Box(
                Modifier.offset(x(117f), y(119f)).size(x(590f), y(183f)),
                contentAlignment = Alignment.TopCenter,
            ) {
                Text(
                    text = "!!WARNING!!\nCan’t open file!!!\nEmpty file!!",
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        brush = WarningGradient,
                        fontSize = fs(35f),
                        fontWeight = FontWeight.Bold,
                        fontFamily = GameFont,
                        letterSpacing = fs(4.9f),
                        textAlign = TextAlign.Center,
                    ),
                )
            }
            LoadButton(
                x(330f), y(296f), x(164f), y(52f),
                text = "CHECK", fontSize = fs(35f), spacing = fs(4.9f),
                onClick = { showWarning = false },
                brush = WarningGradient,
            )
        }
    }
}

@Composable
internal fun LoadButton(
    left: Dp, top: Dp, width: Dp, height: Dp,
    text: String, fontSize: TextUnit, spacing: TextUnit,
    onClick: (() -> Unit)?,
    brush: Brush = LoadGradient,
) {
    var m = Modifier
        .offset(left, top)
        .size(width, height)
    if (onClick != null) m = m.bounceClickable(onClick)
    m = m
        .clip(RoundedCornerShape(14.dp))
        .creamCard(RoundedCornerShape(14.dp))
    Box(m, contentAlignment = Alignment.Center) {
        Text(
            text = text,
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                brush = brush,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                fontFamily = GameFont,
                letterSpacing = spacing,
            ),
        )
    }
}