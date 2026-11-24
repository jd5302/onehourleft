package com.example.onehourleft

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * 게임 공통 색. 타이틀 화면(NEW GAME / LOAD GAME)의 색을 기준으로 모든 화면이 같은 팔레트를 쓴다.
 * 색을 바꾸고 싶으면 여기만 고치면 된다.
 */
val GameNavy = Color(0xFF123A8C)   // 글자 시작색 (깊은 네이비)
val GameBlue = Color(0xFF1F63D0)   // 글자 중간색
val GameSky = Color(0xFF2F8FE8)    // 글자 끝색 (하늘색)
val GameCream = Color(0xFFFFFBF2)  // 카드/버튼 바탕 (따뜻한 흰색)
val GameBorder = Color(0x552F8FE8) // 카드 테두리 (연한 하늘색)

/** 글자에 쓰는 네이비 → 하늘색 그라데이션 색 목록 (Brush.linearGradient / horizontalGradient 에 넘긴다) */
val GameGradient = listOf(GameNavy, GameBlue, GameSky)

/** 크림색 바탕 + 연한 하늘색 테두리. clip(shape) 뒤에 이어 붙인다. */
fun Modifier.creamCard(shape: Shape): Modifier =
    this.background(GameCream, shape).border(2.dp, GameBorder, shape)
