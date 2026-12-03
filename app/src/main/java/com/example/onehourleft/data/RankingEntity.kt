package com.example.onehourleft.data

/** 리더보드의 한 줄. 이름당 한 개이고, [totalMs]는 챕터별 반응 시간(ms)의 합(작을수록 높은 순위). */
data class RankingEntity(
    val playerName: String,
    val isBoy: Boolean,
    val totalMs: Long,
    val achievedAt: Long = System.currentTimeMillis(),
)

/** 리더보드 등록 결과 */
enum class RankingResult {
    NEW,         // 처음 등록
    IMPROVED,    // 이전 기록보다 빨라서 갱신
    NOT_BETTER,  // 이전 기록이 더 빨라서 그대로
}
