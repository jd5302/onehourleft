package com.example.onehourleft

import kotlin.math.roundToInt

/** 챕터 제한시간(ms). 화면이 이 시간 동안 점점 하얘지고, 완전히 하얘지면 시간 초과. */
const val TIME_LIMIT_MS = 15_000L

/** 챕터 하나의 결과. [reactionMs]는 장면이 시작된 뒤 아이템을 고르기까지 걸린 시간(실패면 제한시간). */
data class ChapterResult(
    val chapter: Int,
    val success: Boolean,
    val reactionMs: Long,
    val hidden: Boolean = false,
    /** 이 챕터를 몇 번째 시도에 끝냈는지(틀려서 게임 오버가 나올 때마다 +1). */
    val attempts: Int = 1,
)

// rememberSaveable로 들고 다니기 쉽게 문자열로 바꾼다. (Room DB 저장은 다음 단계)
fun encodeResults(list: List<ChapterResult>): String =
    list.joinToString(";") {
        "${it.chapter},${if (it.success) 1 else 0},${it.reactionMs},${if (it.hidden) 1 else 0},${it.attempts}"
    }

fun decodeResults(s: String): List<ChapterResult> =
    if (s.isBlank()) emptyList()
    else s.split(";").mapNotNull { row ->
        val p = row.split(",")
        if (p.size < 4) return@mapNotNull null
        val ch = p[0].toIntOrNull() ?: return@mapNotNull null
        val ms = p[2].toLongOrNull() ?: return@mapNotNull null
        ChapterResult(ch, p[1] == "1", ms, p[3] == "1", p.getOrNull(4)?.toIntOrNull() ?: 1)
    }

/** 제한시간이 끝나기 이만큼(ms) 전부터 화면이 서서히 하얘진다. */
const val WHITE_FADE_MS = 2_000L

/** 경과 시간에 따른 흰색 오버레이 투명도 (0 = 그대로, 1 = 완전히 하얘짐). 끝나기 [WHITE_FADE_MS] 전까지는 0. */
fun whiteAlpha(elapsedMs: Long, limitMs: Long = TIME_LIMIT_MS): Float =
    ((elapsedMs - (limitMs - WHITE_FADE_MS)).toFloat() / WHITE_FADE_MS).coerceIn(0f, 1f)

/** 챕터마다 제한시간이 다르다 (눈치 점수의 "빨리" 기준). 챕터 5는 복도를 걸어가야 해서 더 길다. */
fun chapterLimitMs(chapter: Int): Long = when (chapter) {
    2 -> 10_000L   // 버스 줄서기는 10초
    3 -> 10_000L   // 하차벨도 게임 안 제한시간이 10초
    5 -> 20_000L   // 복도를 걸어가야 한다
    7 -> 4_000L    // 졸기 시작한 푸앙이를 깨우기까지 걸린 평균 시간
    else -> TIME_LIMIT_MS
}

/**
 * 챕터에서 성공이 "가능해지는" 가장 이른 시각(ms). 속도 보너스는 이 시각부터 제한시간까지를 기준으로 매긴다.
 * (이보다 빨리 성공할 수 없는 챕터가 손해 보지 않도록)
 */
fun chapterStartMs(chapter: Int): Long = when (chapter) {
    4 -> 7_800L    // 짝수층 엘리베이터가 비어서 탈 수 있게 되는 시각 (Chapter4Screen의 RIGHT_ENTER_MS)
    6 -> 7_000L    // 푸앙이가 오른쪽으로 고개를 기울여 필기가 드러나는 시각
    else -> 0L
}

/** 두 사각형이 겹치는지 */
fun rectsOverlap(
    ax: Float, ay: Float, aw: Float, ah: Float,
    bx: Float, by: Float, bw: Float, bh: Float,
): Boolean = ax < bx + bw && bx < ax + aw && ay < by + bh && by < ay + ah

/**
 * 눈치 점수 0~100: 성공하면 70점 + 빨리 고를수록 최대 30점, 실패는 0점. 틀린 횟수 1번당 -10점. 챕터 평균.
 * 속도는 성공이 가능해진 시각([chapterStartMs])부터 제한시간([chapterLimitMs])까지 중 얼마나 빨리 했는지로 잰다.
 */
fun nunchiScore(results: List<ChapterResult>): Int {
    if (results.isEmpty()) return 0
    val avg = results.map {
        if (!it.success) 0f
        else {
            val start = chapterStartMs(it.chapter)
            val span = (chapterLimitMs(it.chapter) - start).coerceAtLeast(1L)
            val speed = (1f - (it.reactionMs - start).toFloat() / span).coerceIn(0f, 1f)
            (70f + 30f * speed - 10f * (it.attempts - 1)).coerceAtLeast(0f)
        }
    }.average()
    return avg.roundToInt()
}

/** 등급. 에필로그도 같은 기준(90 / 70 / 40)으로 나뉜다 (MainActivity의 "epilogue") */
fun nunchiGrade(score: Int): String = when {
    score >= 90 -> "Mood Maker"      // 분위기 메이커
    score >= 70 -> "Room Reader"     // 분위기 잘 읽는 사람
    score >= 40 -> "Average"         // 눈치 보통
    else -> "Clueless"               // 눈치 없음
}
