package com.example.onehourleft

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.SolidColor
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

// 새 게임/불러오기/이름/캐릭터/리더보드 화면 글자색: 그라데이션 대신 한 가지 색(단색)
internal val LoadGradient: Brush = SolidColor(GameBlue)

// 경고/삭제 글자색: 빨강 → 회색 그라데이션 대신 빨간 단색
private val WarningGradient: Brush = SolidColor(Color(0xFFE5242A))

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
    // 확인창(YES/NO): 0 = 없음, 아니면 확인을 묻는 슬롯 번호
    var confirmSlot by rememberSaveable { mutableStateOf(0) }
    // true = 불러오기 화면에서 "삭제"를 누른 경우, false = 새 게임에서 기존 파일을 덮어쓰려는 경우
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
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
            text = if (isLoadMode) "LOAD GAME" else "NEW GAME", fontSize = fs(55f), spacing = fs(7.7f),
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
                    } else if (savedSlot != null) {
                        // 새 게임: 이미 진행 중인 파일이면 지우고 새로 시작할지 먼저 묻는다
                        confirmDelete = false
                        confirmSlot = slotId
                    } else {
                        // 비어 있는 파일이면 바로 이름 정하기로
                        onSelectSlot(slotId)
                    }
                },
            )
            // 불러오기 화면: 저장된 파일 옆에 삭제 버튼
            if (isLoadMode && savedSlot != null) {
                LoadButton(
                    x(540f), y(top), x(108f), y(58f),
                    text = "DELETE", fontSize = fs(20f), spacing = fs(2.8f),
                    onClick = {
                        confirmDelete = true
                        confirmSlot = slotId
                    },
                    brush = WarningGradient,
                )
            }
        }
        // BACK
        LoadButton(
            x(40f), y(337f), x(115f), y(35f),
            text = "BACK", fontSize = fs(28f), spacing = fs(3.92f),
            onClick = onBack,
        )

        // 확인창: "이 파일을 삭제하고 새로 시작할까요?" (불러오기에서는 "삭제할까요?") YES / NO
        val confirmTarget = slots.find { it.slotId == confirmSlot }
        if (confirmSlot != 0 && confirmTarget != null) {
            // 뒤쪽 버튼이 눌리지 않도록 터치를 막는다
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
            Column(
                Modifier.offset(x(189.5f), y(136f)).size(x(445f), y(150f)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (confirmDelete) "Delete this file?" else "Delete this file\nand start over?",
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        brush = WarningGradient,
                        fontSize = fs(32f),
                        fontWeight = FontWeight.Bold,
                        fontFamily = GameFont,
                        letterSpacing = fs(3.5f),
                        textAlign = TextAlign.Center,
                    ),
                )
                Text(
                    text = "${confirmTarget.playerName} (CH${confirmTarget.currentChapter})",
                    modifier = Modifier.padding(top = y(14f)),
                    maxLines = 1,
                    style = TextStyle(
                        brush = LoadGradient,
                        fontSize = fs(24f),
                        fontFamily = GameFont,
                        letterSpacing = fs(3f),
                    ),
                )
            }
            LoadButton(
                x(228f), y(296f), x(164f), y(52f),
                text = "YES", fontSize = fs(35f), spacing = fs(4.9f),
                onClick = {
                    val id = confirmSlot
                    confirmSlot = 0
                    viewModel?.deleteSlot(id, removeRanking = true) // 파일 삭제: 불러오기에서 지우든 새 게임으로 덮어쓰든 리더보드 기록도 함께 지운다
                    if (!confirmDelete) onSelectSlot(id) // 새 게임이면 이어서 이름 정하기로
                },
                brush = WarningGradient,
            )
            LoadButton(
                x(432f), y(296f), x(164f), y(52f),
                text = "NO", fontSize = fs(35f), spacing = fs(4.9f),
                onClick = { confirmSlot = 0 },
            )
        }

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