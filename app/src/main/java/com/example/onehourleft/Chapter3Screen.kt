package com.example.onehourleft

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

private const val PIPE = "pipe"
private const val SHOE = "shoe"
private const val ROPE = "rope"

// 챕터 3 장면(Figma 179:205)의 물건들. 박스 안에서 회전한 이미지는 (박스 - 이미지) / 2 만큼 안쪽에 있다.
// 이미지 파일명은 Figma 레이어 이름이 해시라서, 화면에서 보이는 모양(초록 파이프 / 늘어진 줄 / 모서리의 신발)으로 짝지었다.
private val CHAPTER3_ITEMS = listOf(
    // 파이프: 33×30
    SceneItem(PIPE, R.drawable.item_pipe, 543f, 307f, 33f, 30f,
        effect = PickEffect.BOUNCE, flash = Color(0xFF6DF5FF)),
    // 동앗줄: 63×128, 흐릿하게(70%) 보인다
    SceneItem(ROPE, R.drawable.item_rope, 184f, 116f, 63f, 128f,
        alpha = 0.7f, effect = PickEffect.SHAKE, flash = Color(0xFFFF0004)),
    // 신발: 36.464×32.947 박스 안에 35.221×31.553 이미지를 2.31° 회전, 오른쪽 위 모서리에 70%로 숨어 있다
    SceneItem(SHOE, R.drawable.item_shoe,
        788f + (36.464f - 35.221f) / 2f, -1f + (32.947f - 31.553f) / 2f, 35.221f, 31.553f,
        rotation = 2.31f, alpha = 0.7f, effect = PickEffect.BOB, flash = Color(0xFFFFFF00)),
)

/**
 * 챕터 3: 상도역 3번 출구 앞에서 "Found way to go"
 *  - 파이프: CHAPTER 3 COMPLETE ("LET's GO" → [onNextChapter] = 챕터 4)
 *  - 동앗줄: GAME OVER "It wasn't a rope, but a snake." ("OKAY...." → 다시 고르기)
 *  - 신발: HIDDEN WAY "You set off on an adventure to find the legend" ("OH YEAH!" → [onNextChapter] = 챕터 4)
 */
@Composable
fun Chapter3Screen(
    onNextChapter: () -> Unit = {},
) {
    var picked by remember { mutableStateOf<String?>(null) } // 연출이 끝나 결과를 보여 주는 중이면 값이 있다

    when (picked) {
        PIPE -> ChapterClearScreen(
            chapterLabel = "CHAPTER 3 COMPLETE",
            title = "READY TO GO Building 310",
            onGo = onNextChapter,
        )
        ROPE -> GameOverScreen(
            message = "It wasn't a rope, but a snake.",
            onOkay = { picked = null },
        )
        SHOE -> HiddenWayScreen(
            message = "You set off on an adventure to find the legend",
            onYeah = onNextChapter,
        )
        else -> FoundWayScene(
            background = R.drawable.bg_chapter3,
            bannerColor = Color.White.copy(alpha = 0.85f),
            bannerGradient = listOf(Color(0xFF3E9BFD), Color(0xFFC4E0FE)),
            items = CHAPTER3_ITEMS,
            onPicked = { picked = it },
        )
    }
}
