package com.example.onehourleft

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

private const val BRIEFCASE = "briefcase"
private const val CATBUS = "catbus"
private const val BICYCLE = "bicycle"

// 챕터 2 장면(Figma 179:12)의 물건들. 박스 안에서 회전한 이미지는 (박스 - 이미지) / 2 만큼 안쪽에 있다.
private val CHAPTER2_ITEMS = listOf(
    // 가방(서류가방): 73.727×59.813 박스 안에 71.96×57.589 이미지를 -1.79° 회전
    // TODO: 가방 전용 선택 애니메이션은 추후 추가 (지금은 통통 튀는 기본 연출)
    SceneItem(BRIEFCASE, R.drawable.item_briefcase,
        196f + (73.727f - 71.96f) / 2f, 258f + (59.813f - 57.589f) / 2f, 71.96f, 57.589f,
        rotation = -1.79f, effect = PickEffect.BOUNCE, flash = Color(0xFFFFFF00)),
    // cat bus 아이콘: 72.467×67.197 박스 안에 66×60 이미지를 -6.61° 회전
    SceneItem(CATBUS, R.drawable.item_catbus,
        679f + (72.467f - 66f) / 2f, 8f + (67.197f - 60f) / 2f, 66f, 60f,
        rotation = -6.61f, effect = PickEffect.BOB, flash = Color(0xFF6DF5FF)),
    // 자전거
    SceneItem(BICYCLE, R.drawable.item_bicycle, 369f, 189f, 150f, 188f,
        effect = PickEffect.SHAKE, flash = Color(0xFFFF0004)),
)

/**
 * 챕터 2: 버스 정류장에서 "Found way to go"
 *  - 가방: (애니메이션 추후) → HIDDEN WAY ("OH YEAH!" → [onNextChapter] = 챕터 3)
 *  - cat bus: CHAPTER 2 COMPLETE ("LET's GO" → [onNextChapter] = 챕터 3)
 *  - 자전거: GAME OVER ("OKAY...." → 다시 고르기)
 */
@Composable
fun Chapter2Screen(
    onNextChapter: () -> Unit = {},
) {
    var picked by remember { mutableStateOf<String?>(null) } // 연출이 끝나 결과를 보여 주는 중이면 값이 있다

    when (picked) {
        BRIEFCASE -> HiddenWayScreen(
            message = "There was a Spider-Man suit inside the suitcase",
            onYeah = onNextChapter,
        )
        CATBUS -> ChapterClearScreen(
            chapterLabel = "CHAPTER 2 COMPLETE",
            title = "READY TO GO NEXT STATION",
            onGo = onNextChapter,
        )
        BICYCLE -> GameOverScreen(
            message = "Unable to breathe in space",
            onOkay = { picked = null },
        )
        else -> FoundWayScene(
            background = R.drawable.bg_chapter2,
            bannerColor = Color.White.copy(alpha = 0.85f),
            bannerGradient = listOf(Color(0xFFFFAAF4), Color(0xFFC476FF)),
            items = CHAPTER2_ITEMS,
            onPicked = { picked = it },
        )
    }
}
