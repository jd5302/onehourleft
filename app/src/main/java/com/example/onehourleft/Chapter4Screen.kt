package com.example.onehourleft

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.times

// Figma 프레임(pixel 3a XL api 34) 기준 크기 — 모든 위치/크기는 이 값에 대한 비율로 환산한다
private const val FRAME_W = 824f
private const val FRAME_H = 412f

// 가방 아이콘: 메인 화면 오른쪽 하단 (Figma 메인 화면에는 위치가 없어서 임의로 정함)
private const val BAG_ICON_X = 726f
private const val BAG_ICON_Y = 312f
private const val BAG_ICON_SIZE = 84f

/** 가방에서 꺼낼 수 있는 물건 */
enum class BagItem { POCKET, PLUNGER }

/**
 * 챕터 4 메인 화면(Building 310 로비). 오른쪽 아래 가방을 누르면 가방 속 물건 화면이 열린다.
 * 물건(그릇 / 뚫어뻥)을 누르면 [onUseItem]이 호출되고 가방이 닫힌다.
 */
@Composable
fun Chapter4Screen(
    onUseItem: (BagItem) -> Unit = {}, // TODO: 물건을 썼을 때의 동작(애니메이션, 결과)은 아직 정해지지 않았다
) {
    var bagOpen by remember { mutableStateOf(false) }
    BackHandler(enabled = bagOpen) { bagOpen = false } // 뒤로 가기로 가방 닫기

    if (bagOpen) {
        BagScreen(
            onClose = { bagOpen = false },
            onUse = { bagOpen = false; onUseItem(it) },
        )
    } else {
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
            val u = maxWidth / FRAME_W
            val v = maxHeight / FRAME_H

            Image(
                painter = painterResource(R.drawable.bg_chapter4),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )

            // 제목 배너 (Figma 문구 그대로. "NEED ANIME"는 애니메이션이 들어갈 자리를 표시한 문구로 보인다)
            Box(
                Modifier
                    .offset(x = 184 * u, y = 58 * v)
                    .size(457 * u, 58 * v)
                    .clip(RoundedCornerShape(14 * u))
                    .background(Color.White.copy(alpha = 0.85f)),
                contentAlignment = Alignment.TopCenter,
            ) {
                Text(
                    text = "NEED ANIME",
                    textAlign = TextAlign.Center,
                    modifier = Modifier.offset(y = 4 * v),
                    style = TextStyle(
                        brush = Brush.linearGradient(listOf(Color(0xFF3E9BFD), Color(0xFFC4E0FE))),
                        fontFamily = FontFamily.Serif, // Figma 폰트(Idiqlat Light)가 프로젝트에 없어 대체
                        fontWeight = FontWeight.Light,
                        fontSize = (30 * u.value).sp,
                        letterSpacing = (4.2f * u.value).sp,
                    ),
                )
            }

            // 오른쪽 아래 가방: 누르면 가방 속을 본다
            Image(
                painter = painterResource(R.drawable.item_bag),
                contentDescription = "가방",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .offset(x = BAG_ICON_X * u, y = BAG_ICON_Y * v)
                    .size(BAG_ICON_SIZE * u)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { bagOpen = true },
            )
        }
    }
}

/** 가방 속 화면 (Figma 179:454): 그림을 누르면 그 물건을 쓴다. 왼쪽 가방 그림을 누르면 닫는다. */
@Composable
private fun BagScreen(
    onClose: () -> Unit,
    onUse: (BagItem) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFFB8F4FF))) {
        val u = maxWidth / FRAME_W
        val v = maxHeight / FRAME_H

        // 회색→흰색 그라데이션 판 + 로비 배경(70%)
        Box(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(32 * u))
                .background(Brush.linearGradient(listOf(Color(0xFFBDBDBD), Color.White))),
        )
        Image(
            painter = painterResource(R.drawable.bg_chapter4),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize().alpha(0.7f),
        )

        // 물건 칸 2개: [그림 카드] [이름] / [설명]
        ItemRow(
            u, v, top = 85f,
            imageCardY = 85f, nameY = 85f, descY = 150f,
            name = "POCKET",
            desc = listOf("feeling there's something", "evil inside this pocket"),
            nameSize = 30f,
            onClick = { onUse(BagItem.POCKET) },
            image = {
                Image(
                    painter = painterResource(R.drawable.item_bowl),
                    contentDescription = "POCKET",
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.offset(x = 255 * u, y = 108 * v).size(126 * u, 84 * u),
                )
            },
        )
        ItemRow(
            u, v, top = 251f,
            imageCardY = 251f, nameY = 250f, descY = 316f,
            name = "¿PLUNGER?",
            desc = listOf("it will stick to a bald", "person's head"),
            nameSize = 30f,
            onClick = { onUse(BagItem.PLUNGER) },
            image = {
                Image(
                    painter = painterResource(R.drawable.item_plunger),
                    contentDescription = "PLUNGER",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.offset(x = 267 * u, y = 265 * v).size(102 * u),
                )
            },
        )

        // 왼쪽 가방 그림 (229×229) + 가방 위에 얹힌 70% 로고
        Image(
            painter = painterResource(R.drawable.item_bag),
            contentDescription = "가방 닫기",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .offset(x = 3 * u, y = 8 * v)
                .size(229 * u)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
        )
        Image(
            painter = painterResource(R.drawable.item_bag_logo),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .offset(x = 113 * u, y = 141 * v)
                .size(69 * u, 46 * u)
                .alpha(0.69f),
        )

        // 안내 문구
        PixelText(
            text = "PRESS PICTURE TO USE",
            size = 36f, tracking = 5.04f, u = u, maxWidth = 500f,
            modifier = Modifier.offset(x = 302 * u, y = 8 * v),
            weight = FontWeight.Medium,
        )
    }
}

/** 그림 카드 + 이름 상자 + 설명 상자 한 줄. 카드나 그림, 이름을 누르면 [onClick] */
@Composable
private fun BoxScope.ItemRow(
    u: Dp,
    v: Dp,
    top: Float,
    imageCardY: Float,
    nameY: Float,
    descY: Float,
    name: String,
    desc: List<String>,
    nameSize: Float,
    onClick: () -> Unit,
    image: @Composable () -> Unit,
) {
    val click = Modifier.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick,
    )
    // 그림 카드(129×129)
    PixelBox(Modifier.offset(x = 253 * u, y = imageCardY * v).size(129 * u).then(click), u)
    image()
    // 그림 위를 덮는 터치 영역
    Box(Modifier.offset(x = 253 * u, y = imageCardY * v).size(129 * u).then(click))

    // 이름 상자(271×59)
    PixelBox(Modifier.offset(x = 412 * u, y = nameY * v).size(271 * u, 59 * v).then(click), u) {
        PixelText(name, size = nameSize, tracking = 4.2f, u = u, maxWidth = 240f)
    }
    // 설명 상자(421×64): 글자가 상자를 넘지 않도록 줄이고 왼쪽 정렬
    PixelBox(Modifier.offset(x = 403 * u, y = descY * v).size(421 * u, 64 * v), u, alignment = Alignment.CenterStart) {
        PixelText(
            text = desc.joinToString("\n"),
            size = 24f, tracking = 3.36f, u = u, maxWidth = 385f,
            modifier = Modifier.padding(start = 12 * u),
            textAlign = TextAlign.Start,
            longest = desc.maxOf { it.length },
        )
    }
}

/** 흰 바탕 + 검은 5px 테두리 + 둥근 모서리 상자 */
@Composable
private fun PixelBox(
    modifier: Modifier,
    u: Dp,
    alignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val shape = RoundedCornerShape(14 * u)
    Box(
        modifier.clip(shape).background(Color.White).border(5 * u, Color.Black, shape),
        contentAlignment = alignment,
        content = content,
    )
}

/**
 * 픽셀 느낌의 검은 글자. Figma 폰트(Pixelify Sans)가 없어 Monospace로 대체하며,
 * 대체 폰트가 더 넓어서 글자 수가 많으면 [maxWidth](Figma px)에 맞게 크기를 줄인다.
 */
@Composable
private fun PixelText(
    text: String,
    size: Float,
    tracking: Float,
    u: Dp,
    maxWidth: Float,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Bold,
    textAlign: TextAlign = TextAlign.Center,
    longest: Int = text.length,
) {
    val fit = minOf(1f, maxWidth / (longest * size * (0.62f + tracking / size)))
    Text(
        text = text,
        color = Color.Black,
        softWrap = false,
        textAlign = textAlign,
        modifier = modifier,
        style = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = weight,
            fontSize = (size * fit * u.value).sp,
            letterSpacing = (tracking * fit * u.value).sp,
        ),
    )
}
