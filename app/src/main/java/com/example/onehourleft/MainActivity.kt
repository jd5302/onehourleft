package com.example.onehourleft

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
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
            var screen by rememberSaveable { mutableStateOf("title") }
            var playerName by rememberSaveable { mutableStateOf("") }
            var isBoy by rememberSaveable { mutableStateOf(true) }
            var hairWhite by rememberSaveable { mutableStateOf(false) }

            when (screen) {
                "title" -> TitleScreen(
                    onNewGame = { screen = "newGame" },
                    onLoadGame = { screen = "loadGame" },
                    onLeave = { finish() },
                )
                "newGame" -> LoadGameScreen(
                    onBack = { screen = "title" },
                    onSelectSlot = { screen = "name" },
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
                        screen = "hair"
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
                    onNo = { screen = "hair" },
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
                    onNextChapter = { screen = "chapter2" },
                    onHiddenWay = { screen = "chapter4" }, // 요요(숨겨진 길)는 챕터 4로 바로 이동
                )
                "chapter2" -> Chapter2Screen(
                    onNextChapter = { screen = "chapter3" }, // 가방(히든 웨이), cat bus(클리어) 모두 챕터 3으로
                )
                "chapter3" -> Chapter3Screen(
                    onNextChapter = { screen = "chapter4" }, // 파이프(클리어) → 챕터 4
                )
                "chapter4" -> Chapter4Screen()
                else -> ChapterOneScreen(
                    playerName = playerName,
                    onSceneEnd = { screen = "game" },
                )
            }
        }
    }
}
