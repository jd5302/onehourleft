package com.example.onehourleft

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

private const val UMBRELLA = "umbrella"
private const val BAG = "bag"
private const val PS5 = "ps5"
private const val BAG_SIZE = 78f // 가방 크기(Figma px). 예전 47.46에서 키움

// 게임 오버 화면의 문구 (Figma 77:290 / 77:284)
private const val MSG_UMBRELLA = "The sun is shining brightly today."
private const val MSG_PS5 = "I got so hooked on GTA that I skipped class.."
private const val MSG_TIMEOUT = "You hesitated until it was too late."

// 챕터 1 장면의 물건들 (Figma 154:78 등 박스 안에서 회전한 이미지의 위치/크기를 계산해 둠)
private val CHAPTER1_ITEMS = listOf(
    // 우산: 160.158 박스 안에 117.245 이미지를 -60° 회전
    SceneItem(UMBRELLA, R.drawable.item_umbrella,
        65f + (160.158f - 117.245f) / 2f, 251f + (160.158f - 117.245f) / 2f, 117.245f, 117.245f,
        rotation = -60f, effect = PickEffect.SHAKE, flash = Color(0xFFFF0004)),
    // 가방: 원래 크기(47.46)에서 키웠다. 중심은 원래 자리(≈292.6, 282.6)를 그대로 유지한다.
    SceneItem(BAG, R.drawable.item_bag,
        292.6f - BAG_SIZE / 2f, 282.6f - BAG_SIZE / 2f, BAG_SIZE, BAG_SIZE,
        rotation = -4.79f, effect = PickEffect.BOUNCE, flash = Color(0xFF6DF5FF)),
    // PS5: 책상 위(창문 쪽, 모니터 오른쪽)에 놓여 있다. 책상 윗면 y≈203, 중심 x≈478. 고르면 게임 오버(수업 빼먹음)
    SceneItem(PS5, R.drawable.item_ps5, 448f, 140f, 60f, 63f,
        effect = PickEffect.BOB, flash = Color(0xFFFFFF00)),
)

/**
 * 플레이어 캐릭터의 걷는 프레임: 옆모습 4장(boy_ani / girl_ani)과 뒷모습 4장(boy_girl_behind)을
 * 시트에서 배경을 지워 잘라낸 것. 리스트 순서를 바꾸면 걷는 순서가 바뀐다.
 */
fun playerSprite(isBoy: Boolean): PlayerSprite =
    if (isBoy) PlayerSprite(
        walkFrames = listOf(R.drawable.boy_walk_1, R.drawable.boy_walk_2, R.drawable.boy_walk_3, R.drawable.boy_walk_4),
        backFrames = listOf(R.drawable.boy_back_1, R.drawable.boy_back_2, R.drawable.boy_back_3, R.drawable.boy_back_4),
        front = R.drawable.boy_front,
    ) else PlayerSprite(
        walkFrames = listOf(R.drawable.girl_walk_1, R.drawable.girl_walk_2, R.drawable.girl_walk_3, R.drawable.girl_walk_4),
        backFrames = listOf(R.drawable.girl_back_1, R.drawable.girl_back_2, R.drawable.girl_back_3, R.drawable.girl_back_4),
        front = R.drawable.girl_front,
    )

/**
 * 챕터 1: "큰일났다!" 대사 직후의 "Found way to go" 화면.
 * 조이스틱으로 캐릭터를 움직여 물건에 닿으면 고르고, 화면이 완전히 하얘지기 전에 골라야 한다.
 *  - 우산: GAME OVER "The sun is shining brightly today." (Figma 77:290) → "OKAY...." 누르면 처음부터 다시
 *  - PS5: GAME OVER "I got so hooked on GTA that I skipped class.." (Figma 77:284) → "OKAY...." 누르면 다시
 *  - 가방: CHAPTER 1 COMPLETE ("LET's GO" → [onNextChapter] = 챕터 2)
 *  - 시간 초과(아무것도 못 고름): GAME OVER "You hesitated until it was too late." → "OKAY...." 누르면 처음부터 다시
 *  → 가방을 골라야만 [onNextChapter]로 넘어간다.
 * 틀린 선택(게임 오버)마다 시도 횟수가 올라가고, 결과는 [onResult]로 전달되어 엔딩의 눈치 리포트에 쓰인다.
 */
@Composable
fun FoundWayScreen(
    isBoy: Boolean = true,
    onResult: (ChapterResult) -> Unit = {},
    onNextChapter: () -> Unit = {},
) {
    var picked by remember { mutableStateOf<String?>(null) } // 연출이 끝나 결과를 보여 주는 중이면 값이 있다
    var reactionMs by remember { mutableLongStateOf(0L) }
    var failures by remember { mutableIntStateOf(0) }          // 지금까지 틀린 횟수
    var gameOverMessage by remember { mutableStateOf<String?>(null) }

    val over = gameOverMessage
    when {
        over != null -> GameOverScreen(
            message = over,
            onOkay = { gameOverMessage = null }, // 장면이 새로 만들어져 캐릭터/타이머가 처음 상태로 돌아간다
        )
        picked == BAG -> ChapterClearScreen(
            chapterLabel = "CHAPTER 1 COMPLETE",
            title = "READY TO GO TO THE STATION",
            onGo = onNextChapter,
        )
        else -> FoundWayScene(
            background = R.drawable.bg_room_2,
            bannerColor = GameCream,
            bannerGradient = GameGradient,
            items = CHAPTER1_ITEMS,
            player = playerSprite(isBoy),
            onReaction = { reactionMs = it },
            onTimeout = {
                failures += 1
                onResult(ChapterResult(1, success = false, reactionMs = TIME_LIMIT_MS, attempts = failures))
                gameOverMessage = MSG_TIMEOUT
            },
            onPicked = { id ->
                when (id) {
                    BAG -> {
                        onResult(ChapterResult(1, success = true, reactionMs = reactionMs, attempts = failures + 1))
                        picked = id
                    }
                    else -> { // 우산, PS5 → 게임 오버
                        failures += 1
                        onResult(ChapterResult(1, success = false, reactionMs = reactionMs, attempts = failures))
                        gameOverMessage = if (id == UMBRELLA) MSG_UMBRELLA else MSG_PS5
                    }
                }
            },
        )
    }
}
