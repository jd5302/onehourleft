package com.example.onehourleft

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/**
 * 게임 UI 폰트: Jua (SIL Open Font License, res/font/jua.ttf).
 * 둥글고 통통해서 마스코트/둥근 버튼과 잘 어울리고, 한글도 들어 있다.
 * 굵기가 한 가지뿐이라, 같은 파일을 여러 굵기로 등록해 둔다. 이렇게 하면 FontWeight.Bold 등을 지정해도
 * 글자를 억지로 두껍게 덧칠(가짜 볼드)하지 않아 번지지 않는다.
 */
val GameFont = FontFamily(
    Font(R.font.jua, FontWeight.Light),
    Font(R.font.jua, FontWeight.Normal),
    Font(R.font.jua, FontWeight.Bold),
    Font(R.font.jua, FontWeight.Black),
)
