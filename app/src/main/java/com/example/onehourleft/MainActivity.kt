package com.example.onehourleft

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.onehourleft.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 전체 화면(상태바/내비게이션바 숨김)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        setContent {
          ProvideTextStyle(TextStyle(fontFamily = GameFont)) {
            val gameViewModel: GameViewModel = viewModel()
            var screen by rememberSaveable { mutableStateOf("title") }
            var selectedSlotId by rememberSaveable { mutableIntStateOf(1) }
            var playerName by rememberSaveable { mutableStateOf("") }
            var isBoy by rememberSaveable { mutableStateOf(true) }
            var hairWhite by rememberSaveable { mutableStateOf(false) }
            var resultsText by rememberSaveable { mutableStateOf("") }

            fun addResult(r: ChapterResult, nextChapter: Int) {
                resultsText = encodeResults(decodeResults(resultsText).filter { it.chapter != r.chapter } + r)
                gameViewModel.recordChapterResult(
                    chapter = r.chapter,
                    success = r.success,
                    reactionMs = r.reactionMs,
                    attempts = r.attempts,
                    nextChapter = nextChapter
                )
            }

            when (screen) {
                "title" -> TitleScreen(
                    onNewGame = { screen = "newGame" },
                    onLoadGame = { screen = "loadGame" },
                    onLeave = { finish() },
                )
                "newGame" -> LoadGameScreen(
                    viewModel = gameViewModel,
                    onBack = { screen = "title" },
                    onSelectSlot = { slotId ->
                        selectedSlotId = slotId
                        gameViewModel.selectSlot(slotId)
                        resultsText = ""
                        screen = "name"
                    },
                )
                "name" -> NameScreen(
                    onBack = { screen = "newGame" },
                    onNext = { name ->
                        playerName = name
                        screen = "customize"
                    },
                )
                "customize" -> CustomizePromptScreen(
                    onBack = { screen = "name" },
                    onYes = { screen = "gender" },
                    onNo = {
                        gameViewModel.startNewGame(selectedSlotId, playerName, isBoy)
                        screen = "chapter1"
                    },
                )
                "gender" -> GenderScreen(
                    onBack = { screen = "customize" },
                    onSelect = { boy ->
                        isBoy = boy
                        hairWhite = false
                        screen = "confirm"
                    },
                )
                "hair" -> HairColorScreen(
                    isBoy = isBoy,
                    onBack = { screen = "gender" },
                    onSelect = { white ->
                        hairWhite = white
                        screen = "confirm"
                    },
                )
                "confirm" -> ConfirmCharacterScreen(
                    isBoy = isBoy,
                    isWhiteHair = hairWhite,
                    onNo = { screen = "gender" },
                    onYes = {
                        gameViewModel.startNewGame(
                            slotId = selectedSlotId,
                            playerName = playerName,
                            isBoy = isBoy
                        )
                        screen = "reveal"
                    },
                )
                "reveal" -> CharacterRevealScreen(
                    isBoy = isBoy,
                    isWhiteHair = hairWhite,
                    onFinished = { 
                        screen = "chapter1" 
                    },
                )
                "loadGame" -> LoadGameScreen(
                    viewModel = gameViewModel,
                    onBack = { screen = "title" },
                    isLoadMode = true,
                    startWithWarning = false,
                    onLoadSlot = { slot ->
                        selectedSlotId = slot.slotId
                        playerName = slot.playerName
                        isBoy = slot.isBoy
                        gameViewModel.loadGame(slot.slotId) {
                            screen = when (slot.currentChapter) {
                                1 -> "chapter1"
                                2 -> "chapter2"
                                3 -> "chapter3"
                                4 -> "chapter4"
                                5 -> "chapter5"
                                else -> "report"
                            }
                        }
                    }
                )
                "game" -> FoundWayScreen(
                    isBoy = isBoy,
                    onResult = { addResult(it, nextChapter = 2) },
                    onNextChapter = { screen = "chapter2" },
                )
                "chapter2" -> Chapter2Screen(
                    isBoy = isBoy,
                    onResult = { addResult(it, nextChapter = 3) },
                    onNextChapter = { screen = "chapter3" },
                )
                "chapter3" -> Chapter3Screen(
                    onResult = { addResult(it, nextChapter = 4) },
                    onNextChapter = { screen = "chapter4" },
                )
                "chapter4" -> Chapter4Screen(
                    isBoy = isBoy,
                    onResult = { addResult(it, nextChapter = 5) },
                    onFinished = { screen = "chapter5" }, // 챕터 4를 끝내면 챕터 5로
                )
                "chapter5" -> Chapter5Screen(
                    onResult = { addResult(it, nextChapter = 6) }, // 6 = 모두 끝남 (이어하기 하면 리포트로)
                    onFinished = { screen = "report" }, // 마지막 챕터가 끝나면 눈치 리포트
                )
                "report" -> ReportScreen(
                    playerName = playerName,
                    results = decodeResults(resultsText),
                    onDone = { screen = "title" },
                )
                else -> ChapterOneScreen(
                    playerName = playerName,
                    onSceneEnd = { screen = "game" },
                )
            }
          }
        }
    }
}