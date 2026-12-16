package com.example.onehourleft

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
private const val BAG_SIZE = 52f // 가방 크기(Figma px)
private const val UMBRELLA_SIZE = 80f // 우산 이미지 크기(Figma px, 회전 전)

// 게임 오버 화면의 문구 (Figma 77:290 / 77:284)
private const val MSG_UMBRELLA = "The sun is shining brightly today."
private const val MSG_PS5 = "I got so hooked on GTA that I skipped class.."
private const val MSG_TIMEOUT = "You hesitated until it was too late."

// 우산 영상이 시작되고 이 시간이 지나면 shining 소리를 낸다.
// 영상 재생 위치(currentPosition)는 배속과 상관없이 영상 자체의 시간 기준이다. 원본 영상 13초 지점 (해가 쨍쨍하게 나오기 직전 장면)
private const val SHINING_AT_MS = 13_000

// 챕터 1 장면의 물건들 (배경 bg_room 기준, Figma 프레임 824×412 px)
private val CHAPTER1_ITEMS = listOf(
    // 우산: 문 앞 매트 위에 -60° 기울여 놓는다 (중심 ≈ 150, 350)
    SceneItem(UMBRELLA, R.drawable.item_umbrella,
        150f - UMBRELLA_SIZE / 2f, 350f - UMBRELLA_SIZE / 2f, UMBRELLA_SIZE, UMBRELLA_SIZE,
        rotation = -60f, effect = PickEffect.SHAKE, flash = Color(0xFFFF0004)),
    // 가방: 옷장과 책상 사이 바닥 (중심 ≈ 295, 300)
    SceneItem(BAG, R.drawable.item_bag,
        295f - BAG_SIZE / 2f, 300f - BAG_SIZE / 2f, BAG_SIZE, BAG_SIZE,
        rotation = -4.79f, effect = PickEffect.BOUNCE, flash = Color(0xFF6DF5FF)),
    // PS5: 책상 위(서랍 위쪽)에 놓여 있다. 책상 윗면 y≈228. 고르면 게임 오버(수업 빼먹음)
    SceneItem(PS5, R.drawable.item_ps5, 440f, 188f, 38f, 40f,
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
    /** 영상 장면이 시작되면 true, 끝나면 false (그동안 배경음악을 꺼 둔다) */
    onCutscene: (Boolean) -> Unit = {},
) {
    var picked by remember { mutableStateOf<String?>(null) } // 연출이 끝나 결과를 보여 주는 중이면 값이 있다
    var cutscene by remember { mutableStateOf<String?>(null) } // PS5/우산을 고른 뒤 영상이 나오는 중이면 어느 것인지
    var cutsceneMessage by remember { mutableStateOf("") }     // 영상이 끝나면 보여 줄 게임 오버 문구
    LaunchedEffect(cutscene) { onCutscene(cutscene != null) }
    DisposableEffect(Unit) { onDispose { onCutscene(false) } }
    var reactionMs by remember { mutableLongStateOf(0L) }
    var failures by remember { mutableIntStateOf(0) }          // 지금까지 틀린 횟수
    var gameOverMessage by remember { mutableStateOf<String?>(null) }

    val over = gameOverMessage
    val playing = cutscene
    when {
        // PS5를 고르면 영상(gta 하는 모습)과 함께 gta_sound, 우산을 고르면 영상과 함께 13초 뒤에 shining 소리
        playing != null -> VideoCutscene(
            resId = when (playing) {
                PS5 -> if (isBoy) R.raw.gta6_male else R.raw.gta6_female
                else -> if (isBoy) R.raw.umbrella_male else R.raw.umbrella_female
            },
            speed = 2f,
            onStarted = {
                if (playing == PS5) SfxPlayer.play(R.raw.gta_sound, loop = true) // 영상이 끝날 때까지 반복
                else SfxPlayer.play(R.raw.bgm_baeksu, loop = true) // 우산 영상: "백수의 하루" 배경음 (영상이 끝나면 함께 멈춘다)
            },
            cues = if (playing == UMBRELLA) listOf(SHINING_AT_MS to { SfxPlayer.play(R.raw.shining) }) else emptyList(),
            onFinished = {
                gameOverMessage = cutsceneMessage // 영상이 끝나면 게임 오버
                cutscene = null
            },
        )
        over != null -> GameOverScreen(
            message = over,
            onOkay = { gameOverMessage = null }, // 장면이 새로 만들어져 캐릭터/타이머가 처음 상태로 돌아간다
        )
        picked == BAG -> ChapterClearScreen(
            chapterLabel = "CHAPTER 1 COMPLETE",
            title = "READY TO GO TO THE BUS STOP?",
            onGo = onNextChapter,
        )
        else -> FoundWayScene(
            background = R.drawable.bg_room,
            bannerColor = Color(0x8C2A1C12),     // 방 배경(노을빛 나무 톤)에 어울리는 반투명 짙은 갈색
            bannerTextColor = Color(0xFFFFF1DC), // 따뜻한 크림색 단색 글씨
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
                    else -> { // 우산, PS5 → 영상을 보여 준 뒤 게임 오버
                        failures += 1
                        onResult(ChapterResult(1, success = false, reactionMs = reactionMs, attempts = failures))
                        cutsceneMessage = if (id == UMBRELLA) MSG_UMBRELLA else MSG_PS5
                        cutscene = id
                    }
                }
            },
        )
    }
}
