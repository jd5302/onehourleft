package com.example.onehourleft

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

private const val UMBRELLA = "umbrella"
private const val BAG = "bag"
private const val YOYO = "yoyo"

// 챕터 1 장면의 물건들 (Figma 154:78 등 박스 안에서 회전한 이미지의 위치/크기를 계산해 둠)
private val CHAPTER1_ITEMS = listOf(
    // 우산: 160.158 박스 안에 117.245 이미지를 -60° 회전
    SceneItem(UMBRELLA, R.drawable.item_umbrella,
        65f + (160.158f - 117.245f) / 2f, 251f + (160.158f - 117.245f) / 2f, 117.245f, 117.245f,
        rotation = -60f, effect = PickEffect.SHAKE, flash = Color(0xFFFF0004)),
    // 가방: 51.255 박스 안에 47.46 이미지를 -4.79° 회전
    SceneItem(BAG, R.drawable.item_bag,
        267f + (51.255f - 47.46f) / 2f, 257f + (51.255f - 47.46f) / 2f, 47.46f, 47.46f,
        rotation = -4.79f, effect = PickEffect.BOUNCE, flash = Color(0xFF6DF5FF)),
    // 요요: 작고 반투명해서 찾기 어렵다
    SceneItem(YOYO, R.drawable.item_yoyo, 648f, 159f, 22f, 22f,
        alpha = 0.7f, effect = PickEffect.BOB, flash = Color(0xFFFFFF00)),
)

/**
 * 챕터 1: "큰일났다!" 대사 직후의 "Found way to go" 화면
 *  - 우산: GAME OVER ("OKAY...." → 다시 고르기)
 *  - 가방: CHAPTER 1 COMPLETE ("LET's GO" → [onNextChapter] = 챕터 2)
 *  - 요요: HIDDEN WAY ("OH YEAH!" → [onHiddenWay] = 챕터 4)
 */
@Composable
fun FoundWayScreen(
    onNextChapter: () -> Unit = {},
    onHiddenWay: () -> Unit = {},
) {
    var picked by remember { mutableStateOf<String?>(null) } // 연출이 끝나 결과를 보여 주는 중이면 값이 있다

    when (picked) {
        UMBRELLA -> GameOverScreen(
            message = "You were not chosen by the umbrella.",
            onOkay = { picked = null },
        )
        BAG -> ChapterClearScreen(
            chapterLabel = "CHAPTER 1 COMPLETE",
            title = "READY TO GO STATION",
            onGo = onNextChapter,
        )
        YOYO -> HiddenWayScreen(
            message = "The yo-yo you found was a magic item",
            onYeah = onHiddenWay,
        )
        else -> FoundWayScene(
            background = R.drawable.bg_found_way,
            bannerColor = Color.White,
            bannerGradient = listOf(Color(0xFF000DFF), Color(0xFF6DF5FF)),
            items = CHAPTER1_ITEMS,
            onPicked = { picked = it },
        )
    }
}
