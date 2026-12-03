package com.example.onehourleft

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.onehourleft.data.RankingEntity
import com.example.onehourleft.viewmodel.GameViewModel

// 피그마 시안(824 x 412) 기준 좌표를 화면 크기에 맞춰 환산한다. (LoadGameScreen과 같은 방식)
private const val DESIGN_W = 824f
private const val DESIGN_H = 412f

private val SilverBorder = Color(0xFFB9BFC8)
private val BronzeBorder = Color(0xFFB87A4B)

/** 반응 시간 합(ms)을 "12.34second" 꼴로. 기록이 없으면 "??.??second". */
private fun formatSeconds(ms: Long?): String =
    if (ms == null) "??.??second" else String.format("%.2fsecond", ms / 1000f)

@Composable
fun LeaderboardScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit,
) {
    LaunchedEffect(Unit) { viewModel.loadRanking() }
    val ranking by viewModel.ranking.collectAsState()
    // 1~10위 자리. 기록이 없는 자리는 null → 이름 "-", 시간 "??.??second"
    val entries: List<RankingEntity?> = List(10) { ranking.getOrNull(it) }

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

        // 시상대: 투명 배경으로 누끼 딴 이미지(비율 1376:768). 아래쪽에 붙인다.
        Image(
            painter = painterResource(R.drawable.rank_podium),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.offset(x(10f), y(150f)).size(x(470f), y(262f)),
        )

        // 2위(왼쪽, 은) / 1위(가운데, 금) / 3위(오른쪽, 동) 캐릭터: 발이 각 단의 윗면에 닿는다.
        // 그 기록을 올린 사람의 성별(isBoy)에 맞는 캐릭터를 쓰고, 기록이 없는 자리는 기본 캐릭터를 보여 준다.
        PodiumCharacter(podiumCharacter(entries[1], rank = 2), x(121f), y(190f), x(71f), y(130f))
        PodiumCharacter(podiumCharacter(entries[0], rank = 1), x(196f), y(142f), x(98f), y(150f))
        PodiumCharacter(podiumCharacter(entries[2], rank = 3), x(290f), y(197f), x(84f), y(130f))

        // 이름표: 2위(은) / 3위(동)는 코드로 그린 카드, 1위는 시상대 사진에서 떼어 낸 왕관+날개 틀 위에 글자
        NamePlate(entries[1], SilverBorder, x(111f), y(156f), x(90f), y(34f), ::fs)
        NamePlate(entries[2], BronzeBorder, x(287f), y(163f), x(90f), y(34f), ::fs)
        Box(Modifier.offset(x(180f), y(72f)).size(x(130f), y(56f))) {
            Image(
                painter = painterResource(R.drawable.rank_frame),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
            // 틀 안쪽(가로 20~80%, 세로 37~92%)에 이름과 시간
            Box(
                Modifier
                    .offset(x(130f) * 0.2f, y(56f) * 0.37f)
                    .size(x(130f) * 0.6f, y(56f) * 0.55f)
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.Center,
            ) { EntryText(entries[0], fs(12f), fs(10f), TextAlign.Center) }
        }

        // 4~10위 목록 (시안: 오른쪽, 폭 260, 줄 높이 42)
        for (rank in 4..10) {
            RankRow(
                rank = rank,
                entry = entries[rank - 1],
                left = x(422f), top = y(68f + (rank - 4) * 47f),
                width = x(260f), height = y(42f),
                ::fs,
            )
        }

        // 제목 (시안: 440 x 50)
        Box(
            Modifier
                .offset(x(192f), y(4f))
                .size(x(440f), y(50f))
                .clip(RoundedCornerShape(14.dp))
                .creamCard(RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "RANKING TOP10",
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    brush = LoadGradient,
                    fontSize = fs(40f),
                    fontWeight = FontWeight.Bold,
                    fontFamily = GameFont,
                    letterSpacing = fs(5.6f),
                ),
            )
        }

        // BACK (시안 위치 그대로: 왼쪽 아래)
        LoadButton(
            x(9f), y(365f), x(115f), y(35f),
            text = "BACK", fontSize = fs(28f), spacing = fs(3.92f),
            onClick = onBack,
        )
    }
}

/**
 * 시상대 캐릭터 그림. 남자면 남자 캐릭터, 여자면 1위는 팔을 든 포즈 / 2·3위는 수줍은 포즈.
 * (그림은 남자 1종, 여자 2종뿐이라 같은 성별이 여러 명이면 같은 그림이 겹쳐 쓰인다.)
 * 기록이 없으면 순위별 기본 그림: 1위 여자(응원) / 2위 남자 / 3위 여자(수줍).
 */
private fun podiumCharacter(entry: RankingEntity?, rank: Int): Int = when {
    entry == null -> when (rank) {
        1 -> R.drawable.rank_girl_cheer
        2 -> R.drawable.rank_boy
        else -> R.drawable.rank_girl_shy
    }
    entry.isBoy -> R.drawable.rank_boy
    rank == 1 -> R.drawable.rank_girl_cheer
    else -> R.drawable.rank_girl_shy
}

@Composable
private fun PodiumCharacter(res: Int, left: Dp, top: Dp, width: Dp, height: Dp) {
    Image(
        painter = painterResource(res),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.offset(left, top).size(width, height),
    )
}

/** 시상대 위 이름표: 이름 + 시간. 테두리 색으로 금/은/동을 구분한다. */
@Composable
private fun NamePlate(
    entry: RankingEntity?,
    border: Color,
    left: Dp, top: Dp, width: Dp, height: Dp,
    fs: (Float) -> TextUnit,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .offset(left, top)
            .size(width, height)
            .clip(shape)
            .background(GameCream, shape)
            .border(2.dp, border, shape)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        EntryText(entry, fs(13f), fs(12f), TextAlign.End)
    }
}

/** 4~10위 한 줄: 왼쪽에 순위, 오른쪽에 이름(위)과 시간(아래). */
@Composable
private fun RankRow(
    rank: Int,
    entry: RankingEntity?,
    left: Dp, top: Dp, width: Dp, height: Dp,
    fs: (Float) -> TextUnit,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .offset(left, top)
            .size(width, height)
            .clip(shape)
            .creamCard(shape)
            .padding(horizontal = 10.dp),
    ) {
        Text(
            text = rank.toString(),
            modifier = Modifier.align(Alignment.CenterStart),
            color = Color.Black,
            style = TextStyle(fontFamily = GameFont, fontSize = fs(20f), letterSpacing = fs(2.8f)),
        )
        Box(Modifier.align(Alignment.CenterEnd)) {
            EntryText(entry, fs(14f), fs(12f), TextAlign.End)
        }
    }
}

@Composable
private fun EntryText(entry: RankingEntity?, nameSize: TextUnit, timeSize: TextUnit, align: TextAlign) {
    androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.End) {
        Text(
            text = entry?.playerName ?: "-",
            maxLines = 1,
            textAlign = align,
            color = Color.Black,
            style = TextStyle(fontFamily = GameFont, fontSize = nameSize, letterSpacing = nameSize * 0.14f),
        )
        Text(
            text = formatSeconds(entry?.totalMs),
            maxLines = 1,
            softWrap = false,
            textAlign = align,
            color = Color.Black,
            style = TextStyle(fontFamily = GameFont, fontSize = timeSize, letterSpacing = timeSize * 0.14f),
        )
    }
}
