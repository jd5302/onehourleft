package com.example.onehourleft

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.onehourleft.viewmodel.AuthState
import com.example.onehourleft.viewmodel.AuthViewModel
import com.example.onehourleft.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    private lateinit var music: BackgroundMusic

    // 배경음악: 앱이 화면에 보이는 동안 재생하고, 가려지면 멈췄다가 다시 이어서 재생한다
    override fun onResume() {
        super.onResume()
        music.start()
        AlarmSound.onAppResume()
        SfxPlayer.onAppResume()
    }

    override fun onPause() {
        music.pause()
        AlarmSound.onAppPause()
        SfxPlayer.onAppPause()
        super.onPause()
    }

    override fun onDestroy() {
        music.release()
        ButtonSound.release()
        AlarmSound.release()
        ShockSound.release()
        SfxPlayer.release()
        Chapter2Sounds.release()
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        music = BackgroundMusic(this)
        ButtonSound.init(this)
        AlarmSound.init(this)
        ShockSound.init(this)
        SfxPlayer.init(this)
        Chapter2Sounds.init(this)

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
            val authViewModel: AuthViewModel = viewModel()
            val authState by authViewModel.authState.collectAsState()
            var screen by rememberSaveable { mutableStateOf("title") }
            var showLogin by rememberSaveable { mutableStateOf(false) }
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

            // 배경음악을 끄는 곳: 프롤로그(챕터 1 도입, 알람이 잘 들리도록), PS5/우산 영상이 나오는 동안(영상의 효과음이 묻히지 않도록),
            // 챕터 3(버스 안내방송이 잘 들리도록), 챕터 4(복도 소리)·챕터 6·7(강의 소리)가 잘 들리도록. 그 밖의 화면에서는 계속 재생하고, 끈 곳에서 나오면 멈춘 자리에서 이어서 튼다.
            var cutscenePlaying by remember { mutableStateOf(false) }
            LaunchedEffect(screen, cutscenePlaying) {
                music.setAllowed(screen != "chapter1" && screen != "chapter3" && screen != "chapter4" && screen != "chapter6" && screen != "chapter7" && screen != "epilogue" && !cutscenePlaying)
            }

            LaunchedEffect(authState) {
                if (authState is AuthState.SignedOut) {
                    screen = "title"
                    showLogin = false
                    resultsText = ""
                    cutscenePlaying = false
                }
            }

            when (val auth = authState) {
                AuthState.Loading -> AuthLoadingScreen()
                AuthState.SignedOut -> if (showLogin) {
                    LoginScreen(
                        viewModel = authViewModel,
                        onLeave = { finish() },
                    )
                } else {
                    StartScreen(onTap = { showLogin = true })
                }
                is AuthState.SignedIn -> when (screen) {
                "title" -> TitleScreen(
                    onNewGame = { screen = "newGame" },
                    onLoadGame = { screen = "loadGame" },
                    onLeave = { finish() },
                    onLeaderboard = { screen = "ranking" },
                    onLogOut = { authViewModel.signOut() },
                    accountEmail = auth.email,
                )
                "ranking" -> LeaderboardScreen(
                    viewModel = gameViewModel,
                    onBack = { screen = "title" },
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
                        screen = "gender" // "캐릭터를 꾸밀래?" 질문 없이 바로 캐릭터 만들기 화면으로
                    },
                )
                "gender" -> GenderScreen(
                    onBack = { screen = "name" },
                    onSelect = { boy ->
                        isBoy = boy
                        hairWhite = false
                        // "Is this YOU?" 확인 없이 바로 시작: 슬롯을 저장하고 캐릭터 소개 장면으로
                        gameViewModel.startNewGame(
                            slotId = selectedSlotId,
                            playerName = playerName,
                            isBoy = isBoy
                        )
                        screen = "reveal"
                    },
                )
                "hair" -> HairColorScreen(
                    isBoy = isBoy,
                    onBack = { screen = "gender" },
                    onSelect = { white ->
                        hairWhite = white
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
                                6 -> "chapter6"
                                7 -> "chapter7"
                                else -> "report"
                            }
                        }
                    }
                )
                "game" -> FoundWayScreen(
                    isBoy = isBoy,
                    onResult = { addResult(it, nextChapter = 2) },
                    onNextChapter = { screen = "chapter2" },
                    onCutscene = { cutscenePlaying = it },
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
                    isBoy = isBoy,
                    onResult = { addResult(it, nextChapter = 6) },
                    onFinished = { screen = "chapter6" }, // 챕터 5(복도)를 끝내면 챕터 6(교수님 필기 촬영)으로
                )
                "chapter6" -> Chapter6Screen(
                    onResult = { addResult(it, nextChapter = 7) },
                    onFinished = { screen = "chapter7" }, // 챕터 6(필기 촬영)을 끝내면 챕터 7(졸고 있는 푸앙이 깨우기)로
                )
                "chapter7" -> Chapter7Screen(
                    onResult = { addResult(it, nextChapter = 8) }, // 8 = 모두 끝남 (이어하기 하면 리포트로)
                    onFinished = { screen = "epilogue" }, // 마지막 챕터가 끝나면 에필로그 → 눈치 리포트
                )
                "epilogue" -> {
                    val score = nunchiScore(decodeResults(resultsText))
                    // 영상(무음)과 길이를 맞춰 따로 만든 소리: 영상이 재생되기 시작하는 순간 같이 튼다
                    // 엔딩은 눈치 등급(nunchiGrade)과 같은 기준으로 나뉜다: 90 / 70 / 40
                    val (video, sound) = when {
                        score >= 90 -> if (isBoy) R.raw.graduate_student_male to R.raw.grad_sound_male
                                       else R.raw.graduate_student_female to R.raw.grad_sound_female // 대학원 권유
                        score >= 70 -> R.raw.no_course to R.raw.course_off_sound   // 휴강
                        score >= 40 -> R.raw.assignment to R.raw.assignment_sound  // 과제
                        else -> R.raw.more_class to R.raw.add_sound                // 추가 수업
                    }
                    // 미리 불러 두어 영상 시작과 동시에 바로 소리가 나게 한다 (장면을 떠나면 VideoCutscene이 정리한다)
                    val voice = androidx.compose.runtime.remember(sound) { SfxPlayer.prepare(sound) }
                    VideoCutscene(
                        resId = video,
                        onStarted = { voice.start() },
                        onFinished = { screen = "report" },
                        skippable = true, // 오른쪽 위 SKIP → 바로 눈치 리포트로
                    )
                }
                "report" -> ReportScreen(
                    playerName = playerName,
                    results = decodeResults(resultsText),
                    onRegisterRanking = { onResult ->
                        val all = decodeResults(resultsText)
                        gameViewModel.submitRanking(playerName, isBoy, all.sumOf { it.reactionMs }, onResult)
                    },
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
}