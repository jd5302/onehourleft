# One Hour Left — 사운드 & 데이터베이스 명세 / Sound & Database Spec

**마감 / Deadline: 이번 주 금요일(11/27) 오후 5시 / This Friday (Nov 27), 5 PM**

> English summary for the Dutch teammate: you own the sounds for **Chapters 3, 4 and 5** (list in section 2-B). Deliver the audio files named exactly as in the table, put them in `app/src/main/res/raw/`, and note the source/licence of every file in `docs/SOUND_CREDITS.md`. Everything else in this document is in Korean, but the tables use English names.

---

## 1. 담당 / Who does what

| 담당 | 할 일 | 마감 |
|---|---|---|
| **박준혁** | 프롤로그, 챕터 1, 챕터 2 **사운드 가져오기** | 금 17:00 |
| **네덜란드 친구 (Dutch teammate)** | 챕터 3, 4, 5 **사운드 가져오기** | Fri 17:00 |
| **로벤 (Ruben)** | ① **데이터베이스(Room) 만들기** ② **배경음악(BGM) 찾기** + 메인 화면 버튼 클릭음 | 금 17:00 |

- 사운드 담당은 "파일을 구해서 규칙대로 넣는 것"까지가 이번 과제입니다. 코드에 연결하는 일은 `SoundManager`가 생긴 뒤 같이 합니다(7번 참고).
- 챕터 5는 아직 게임에 없습니다. 기획이 정해질 때까지는 **챕터 5 사운드는 후보만 찾아 두고** 먼저 챕터 3, 4를 끝내 주세요(5번 질문 참고).

---

## 2. 사운드 명세

### 2-0. 공통 규칙 (모두)

1. **파일 이름**: 영문 소문자, 숫자, 밑줄(`_`)만 씁니다. 공백, 한글, 대문자, 하이픈 금지. (안드로이드 리소스 규칙 — 어기면 앱이 빌드되지 않습니다.) 아래 표의 이름을 **그대로** 씁니다.
2. **형식**: `.ogg` 권장(`.mp3`, `.wav`도 가능). 효과음은 mono 44.1 kHz면 충분합니다.
3. **길이**: 효과음은 길어야 **3초**(걸음 소리는 1초 안쪽의 반복 가능한 짧은 소리). 앰비언스(환경음)는 **끊기지 않고 반복**되는 10~30초.
4. **음량**: 파일끼리 크기 차이가 크지 않게 정리합니다(최대 −3 dB 정도로 정규화). 시작/끝의 무음은 잘라 주세요.
5. **위치**: `app/src/main/res/raw/` (폴더가 없으면 만듭니다).
6. **저작권**: 받은 사이트, 제목, 라이선스를 `docs/SOUND_CREDITS.md`에 한 줄씩 적습니다. 라이선스를 알 수 없는 파일은 쓰지 않습니다.
7. **원본 보관**: 자른 파일만 넣지 말고, 원본은 `Sound_files/` 아래 담당자 이름 폴더에 둡니다.

### 2-A. 박준혁 — 프롤로그, 챕터 1, 챕터 2

| 파일 이름 | 소리 | 언제 나오나 | 길이 | 반복 |
|---|---|---|---|---|
| `pro_dawn` | 새벽 소리 (새, 고요한 방) | 프롤로그 시작, 눈을 뜨기 전부터 | 15~30초 | ✅ 반복 |
| `pro_alarm` | 알람 소리 | 폰의 7:00 알람 화면이 뜰 때 | 2~3초 (짧은 반복) | ✅ 반복 |
| `pro_startle` | 쾅 하고 깜짝 놀라는 소리 | "I'm late!!" 직전, 화면이 번쩍이며 튈 때 | ≤1.5초 | ❌ |
| `ch1_walk` | 걸을 때 나는 소리 (발소리) | 조이스틱으로 움직이는 동안 | 0.4~0.8초 (한 걸음 또는 두 걸음) | ✅ 걸을 때만 |
| `ch1_ps5_start` | 플스 GTA 시작하는 소리 | PS5를 골랐을 때 | 2~3초 | ❌ |
| `ch1_umbrella` | 우산 펼치는 소리 | 우산을 골랐을 때 | ≤1.5초 | ❌ |
| `ch1_bag` | 가방 여는 소리 (지퍼) | 가방을 골랐을 때 | ≤1.5초 | ❌ |
| `ch2_bus_arrive` | 버스 도착하는 소리 (엔진, 브레이크, 에어 쉬익) | 버스가 왼쪽에서 들어와 설 때 | 2.5초 안팎 | ❌ |
| `ch2_push` | 푸앙이를 밀칠 때 나는 소리 ("어?" 하는 느낌, 부딪힘) | 줄에 끼어들 때 | ≤1초 | ❌ |
| `ch2_bus_depart` | 버스 출발하는 소리 | 푸앙이로 가득 찬 버스가 오른쪽으로 갈 때 | ~2초 | ❌ |
| `ch2_puang_walk` | 푸앙이 걸을 때 나는 소리 (가볍고 통통한 발소리) | 푸앙이들이 버스에 탈 때 | 0.4~0.8초 | ✅ 걸을 때만 |

### 2-B. 네덜란드 친구 (Dutch teammate) — Chapters 3, 4, 5

| File name | Sound | When it plays | Length | Loop |
|---|---|---|---|---|
| `ch3_announce` | Bus announcement: "The next stop is Chung-Ang University Back Gate Station." (a similar-sounding announcement is fine; Korean version is also OK) | Right as the chapter starts | 3–5 s | ❌ |
| `ch3_bell` | Stop-bell press ("ding dong") | When the player presses the bell | ≤1.5 s | ❌ |
| `ch4_murmur` | Murmuring crowd — Puangs grumbling "What the...?" | When the player squeezes into the left elevator | 2–4 s | ❌ |
| `ch4_full_beep` | "Elevator is full" warning buzzer (beep-beep) | When the "만원 / FULL" sign lights up (repeats while the sign blinks) | 0.5–1 s | ✅ |
| `ch4_hall_ambience` | Noisy, bustling Building 310 lobby | The whole chapter, quietly in the background | 15–30 s | ✅ |
| `ch5_*` | **TBD** — Chapter 5 does not exist yet; only collect candidates | — | — | — |

### 2-C. 로벤 — BGM과 클릭음

| 파일 이름 | 소리 | 언제 | 길이 | 반복 |
|---|---|---|---|---|
| `bgm_main` | 앱 전체 배경음악 **풀버전** (현재 `Sound_files/`의 `bg_music_1`이 짧게 잘려 있음 — 원곡 전체를 찾아 주세요) | 타이틀부터 챕터 1~4 | 1~3분 | ✅ 부드럽게 반복 |
| `sfx_click` | 메인 화면 버튼 클릭 소리 | 타이틀, 슬롯, 이름 입력 등 모든 버튼 | ≤0.3초 | ❌ |
| `sfx_success` / `sfx_fail` | 성공음, 실패음 | 챕터 클리어 / GAME OVER (`Sound_files/`에 이미 있음 — 이름만 맞춰서 `res/raw`로 복사) | ≤2초 | ❌ |

> BGM이 챕터 효과음을 묻지 않도록, 앱에서 BGM은 **작은 음량**(약 35%)으로 깔고 효과음이 위에서 나옵니다. 곡이 너무 시끄럽거나 멜로디가 강하면 효과음이 안 들립니다. 조용한 곡을 우선 찾아 주세요.

---

## 3. 데이터베이스 명세 (로벤)

### 3-1. 무엇을 만드나
기기 안에 저장되는 **Room(SQLite) DB**입니다. 서버/계정은 필요 없습니다. 지금은 앱을 끄면 아래가 모두 사라집니다.

- 챕터 결과: `MainActivity.kt`의 `resultsText`(문자열)로 임시 보관 중
- 이름·캐릭터: `playerName`, `isBoy` (`// TODO: 저장` 상태)
- 불러오기: `LoadGameScreen.kt`가 항상 "저장 파일 없음"을 보여 줌

### 3-2. 준비
`gradle/libs.versions.toml`과 `app/build.gradle.kts`에 **Room**(runtime, ktx, compiler)과 **KSP** 플러그인을 추가합니다. (현재 프로젝트에는 없습니다.) 버전은 프로젝트의 Kotlin 버전과 맞는 것을 쓰세요.

### 3-3. 테이블

**`save_slot`** — 불러오기 화면의 슬롯 한 칸

| 칸 | 타입 | 설명 |
|---|---|---|
| `slotId` (PK) | Int | 1, 2, 3 … (슬롯 개수는 `LoadGameScreen`에 그려진 개수에 맞춤) |
| `playerName` | String | 이름 |
| `isBoy` | Boolean | 성별 (머리색은 검은색 고정) |
| `currentChapter` | Int | 다음에 시작할 챕터 (1~4) |
| `updatedAt` | Long | 마지막 저장 시각 (밀리초) |

**`chapter_result`** — 챕터 하나를 끝낼 때마다 한 행

| 칸 | 타입 | 설명 |
|---|---|---|
| `id` (PK, 자동증가) | Long | |
| `slotId` | Int | `save_slot`과 연결 (FK, 슬롯 삭제 시 같이 삭제) |
| `chapter` | Int | 1~4 |
| `success` | Boolean | |
| `reactionMs` | Long | `GameRecord.kt`의 `ChapterResult.reactionMs` 그대로 |
| `attempts` | Int | 몇 번째 시도에 끝냈는지 |
| `playedAt` | Long | |

> `GameRecord.kt`의 `ChapterResult(chapter, success, reactionMs, hidden, attempts)`와 같은 모양입니다. `hidden`은 지금 쓰지 않으니 칸을 만들지 않아도 됩니다.

**(선택) `attempt_log`** — 틀릴 때마다 한 행. 리포트에 "챕터 1에서 우산을 두 번 골랐다"처럼 자세히 보여줄 때만 필요합니다. 마감 안에 못 하면 생략해도 됩니다.

### 3-4. 만들 것

1. `Entity` 2개, `Dao`(저장 / 슬롯 목록 / 슬롯별 결과 조회 / 슬롯 삭제 / 새 게임 시 슬롯 초기화), `GameDatabase`.
2. `GameViewModel`: 화면과 DB 사이 연결.
3. 연결 지점:
   - `MainActivity.kt`의 `addResult()` / `decodeResults()` → DB 저장·조회로 교체
   - `LoadGameScreen.kt`: 슬롯 목록을 DB에서 읽어 표시, 슬롯을 누르면 해당 챕터부터 이어서 시작
   - `NameScreen`, 캐릭터 선택 화면: 이름과 성별을 `save_slot`에 저장
   - `ReportScreen.kt`: 결과를 DB에서 읽기

### 3-5. 정해진 규칙 (그대로 구현)
- **저장 시점**: 챕터를 **끝냈을 때**(성공/실패 결과가 나올 때). 챕터 진행 중에는 저장하지 않습니다.
- **실패도 기록**: 실패하면 `attempts`를 1 올려 `success = false`로 저장하고, 성공하면 같은 챕터의 행을 `success = true`로 갱신합니다(챕터당 최신 결과 1행 유지).
- **새 게임**: 슬롯을 누르면 그 슬롯의 이전 기록을 **지우고 새로 시작**합니다. (덮어쓰기 전에 확인 창을 한 번 띄울지는 질문 6번.)
- **이어하기**: `currentChapter`가 가리키는 챕터부터 시작합니다.

### 3-6. 완료 기준 (이것만 되면 통과)
- [ ] 챕터 1을 끝내고 앱을 완전히 종료 → 다시 켜서 "Load Game"에서 슬롯을 선택하면 **챕터 2부터** 시작된다.
- [ ] 이름, 성별이 그대로 복원된다.
- [ ] 챕터를 몇 번 실패했는지가 눈치 리포트에 "N번째 시도"로 나온다 (앱 재시작 후에도).
- [ ] 새 게임을 누르면 해당 슬롯의 이전 기록이 사라진다.
- [ ] Android Studio에서 빌드 오류 없이 실행된다.

---

## 4. 제출 방법 / Hand-in

- 사운드: 파일은 `app/src/main/res/raw/`, 출처는 `docs/SOUND_CREDITS.md`, 원본은 `Sound_files/<이름>/`.
- DB: 코드는 `app/src/main/java/com/example/onehourleft/data/` 아래(`Entity`, `Dao`, `GameDatabase`)와 `GameViewModel.kt`.
- 작업 전에 저장소(git)를 만들고 **각자 브랜치**에서 작업합니다. (`MainActivity.kt`는 여러 명이 건드리면 충돌이 나므로 DB 담당(로벤)만 수정합니다.)
- 금요일 17:00에 한 번 모여서 합칩니다.

---

## 5. 정해야 할 것 (확정되면 이 문서를 고쳐 주세요)

1. **챕터 5**는 새로 만드나요? (지금은 챕터 4 뒤에 눈치 리포트만 나옵니다.) 새로 만든다면 시나리오가 먼저 필요하고, 그동안 네덜란드 친구는 3, 4 사운드에 집중합니다.
2. **BGM**: `Sound_files/bg_music_1`을 풀버전으로 쓰는 게 맞나요? (원곡 이름, 라이선스 확인 필요)
3. **슬롯 개수**: `LoadGameScreen`의 슬롯 수와 같게 하면 되나요?
4. **챕터 3 안내방송**: 한국어("다음 역은 중앙대 후문역")로 할지, 영어로 통일할지.
5. 사운드 연결(코드 작업)은 **누가** 하나요? 제안: 로벤이 `SoundManager`(재생/정지/BGM 반복/음량)를 먼저 만들고, 박준혁과 네덜란드 친구가 자기 챕터에 연결합니다.
6. 새 게임을 눌렀을 때 기존 슬롯이 있으면 "덮어쓸까요?" 확인 창을 띄울까요?

---

## 6. 사운드를 연결할 곳 (코드 위치 참고)

| 소리 | 파일 | 연결할 위치 |
|---|---|---|
| 프롤로그 | `ChapterOneScreen.kt` | 눈 뜨기, 7시 알람 화면, 놀라는 장면 |
| 챕터 1 | `FoundWayScene.kt`, `FoundWayScreen.kt` | 조이스틱으로 움직일 때 / 아이템 선택 순간 |
| 챕터 2 | `Chapter2Screen.kt` | 버스 도착 / 새치기 / 탑승 / 출발 |
| 챕터 3 | `Chapter3Screen.kt` | 시작 / 벨을 누른 순간 |
| 챕터 4 | `Chapter4Screen.kt` | 홀수층에 탄 순간(웅성거림) / "만원" 표시 / 시작부터 배경 소음 |
| 클릭, 성공, 실패 | `TitleScreen.kt`, `LoadGameScreen.kt`, `NameScreen.kt`, `ResultScreens.kt` | 버튼, 결과 화면 |

> 위 파일들의 `private const val` 상수(위치, 타이밍)와 이름은 계속 바뀔 수 있습니다. 연결하기 전에 최신 파일을 확인하세요.
