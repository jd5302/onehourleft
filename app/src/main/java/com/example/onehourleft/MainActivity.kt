package com.example.onehourleft

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.ui.text.TextStyle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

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
          // 글꼴을 따로 지정하지 않은 모든 글자(대사, 이름 입력, 리포트 등)도 게임 폰트로 나오게 한다
          ProvideTextStyle(TextStyle(fontFamily = GameFont)) {
            var screen by rememberSaveable { mutableStateOf("title") }
            var playerName by rememberSaveable { mutableStateOf("") }
            var isBoy by rememberSaveable { mutableStateOf(true) }
            var hairWhite by rememberSaveable { mutableStateOf(false) }
            var resultsText by rememberSaveable { mutableStateOf("") } // 챕터별 결과 (GameRecord.kt의 encodeResults)
            fun addResult(r: ChapterResult) {
                resultsText = encodeResults(decodeResults(resultsText).filter { it.chapter != r.chapter } + r)
            }

            when (screen) {
                "title" -> TitleScreen(
                    onNewGame = { screen = "newGame" },
                    onLoadGame = { screen = "loadGame" },
                    onLeave = { finish() },
                )
                "newGame" -> LoadGameScreen(
                    onBack = { screen = "title" },
                    onSelectSlot = {
                        resultsText = "" // 새 게임이므로 이전 기록을 지운다
                        screen = "name"
                    },
                )
                "name" -> NameScreen(
                    onBack = { screen = "newGame" },
                    onNext = { name ->
                        playerName = name // TODO: 저장
                        screen = "customize"
                    },
                )
                "customize" -> CustomizePromptScreen(
                    onBack = { screen = "name" },
                    onYes = { screen = "gender" },
                    onNo = { screen = "chapter1" },
                )
                "gender" -> GenderScreen(
                    onBack = { screen = "customize" },
                    onSelect = { boy ->
                        isBoy = boy
                        hairWhite = false // 검은 머리 캐릭터만 있다 → 머리색 고르기 화면은 건너뛴다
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
                    onYes = { screen = "reveal" }, // TODO: 캐릭터 저장
                )
                "reveal" -> CharacterRevealScreen(
                    isBoy = isBoy,
                    isWhiteHair = hairWhite,
                    onFinished = { screen = "chapter1" },
                )
                "loadGame" -> LoadGameScreen(
                    onBack = { screen = "title" },
                    isLoadMode = true,
                    startWithWarning = true, // 저장 파일이 없으므로 항상 경고창부터
                )
                "game" -> FoundWayScreen(
                    isBoy = isBoy,
                    onResult = { addResult(it) },
                    onNextChapter = { screen = "chapter2" },
                )
                "chapter2" -> Chapter2Screen(
                    isBoy = isBoy,
                    onResult = { addResult(it) },
                    onNextChapter = { screen = "chapter3" }, // 버스를 타면(클리어) 챕터 3으로
                )
                "chapter3" -> Chapter3Screen(
                    onResult = { addResult(it) },
                    onNextChapter = { screen = "chapter4" }, // 하차벨을 눌러 주면(클리어) 챕터 4로
                )
                "chapter4" -> Chapter4Screen(
                    isBoy = isBoy,
                    onResult = { addResult(it) },
                    onFinished = { screen = "chapter5" }, // 챕터 4를 끝내면 챕터 5로
                )
                "chapter5" -> Chapter5Screen(
                    onResult = { addResult(it) },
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
