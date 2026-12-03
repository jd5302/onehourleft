package com.example.onehourleft

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.example.onehourleft.data.RankingResult
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 엔딩의 눈치 리포트: 챕터별 성공/실패, 평균 반응 시간, 눈치 점수와 등급. 화면을 누르면 [onDone]. */
@Composable
fun ReportScreen(
    playerName: String,
    results: List<ChapterResult>,
    /** "랭킹에 등록"을 눌렀을 때: 기록을 올리고 결과를 콜백으로 돌려받는다. null이면 등록 버튼을 숨긴다. */
    onRegisterRanking: ((onResult: (RankingResult) -> Unit) -> Unit)? = null,
    onDone: () -> Unit,
) {
    // 등록 상태: 0 = 아직, 1 = 처음 등록, 2 = 기록 갱신, 3 = 이전 기록이 더 빨라 그대로 (리포트를 다시 보여줘도 한 번만 누르게)
    var registered by rememberSaveable { mutableStateOf(0) }
    val score = nunchiScore(results)
    val avgSec = results.filter { it.success }.map { it.reactionMs }.average()
        .let { if (it.isNaN()) null else it / 1000.0 }

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0B2A66), GameNavy)))
            .clickable(onClick = onDone)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("눈치 리포트", color = GameCream, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        if (playerName.isNotBlank()) Text(playerName, color = Color(0xFFB9D6F7), fontSize = 16.sp)
        Text("")
        if (results.isEmpty()) {
            Text("기록이 없습니다.", color = Color(0xFFB9D6F7), fontSize = 16.sp)
        } else {
            results.forEach {
                val mark = if (it.success) "성공" else "실패"
                val sec = "%.1f초".format(it.reactionMs / 1000.0)
                val tries = if (it.attempts > 1) "  (${it.attempts}번째 시도)" else ""
                Text("챕터 ${it.chapter}   $mark   $sec$tries", color = GameCream, fontSize = 18.sp)
            }
        }
        Text("")
        Text("평균 반응 시간  ${avgSec?.let { "%.1f초".format(it) } ?: "-"}", color = GameCream, fontSize = 16.sp)
        Text("눈치 점수  ${score}점  ·  ${nunchiGrade(score)}", color = Color(0xFF9FD3FF), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        if (onRegisterRanking != null && results.isNotEmpty()) {
            Text("")
            val total = "%.2f초".format(results.sumOf { it.reactionMs } / 1000.0)
            Text("총 시간  $total", color = GameCream, fontSize = 16.sp)
            Text(
                when (registered) {
                    1 -> "랭킹에 등록했어요! 리더보드에서 확인해 보세요."
                    2 -> "내 최고 기록을 갱신했어요!"
                    3 -> "이전 기록이 더 빨라서 그대로예요."
                    else -> "이 기록을 리더보드(TOP10)에 올릴까요?\n같은 이름은 최고 기록 한 개만 남아요."
                },
                color = Color(0xFFB9D6F7), fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            if (registered == 0) {
                Text(
                    "랭킹에 등록",
                    color = GameNavy, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(GameCream)
                        // 화면 전체의 "누르면 처음으로"가 같이 눌리지 않도록 이 버튼이 터치를 받는다
                        .clickable {
                            registered = -1 // 연속 터치 방지
                            onRegisterRanking { r ->
                                registered = when (r) {
                                    RankingResult.NEW -> 1
                                    RankingResult.IMPROVED -> 2
                                    RankingResult.NOT_BETTER -> 3
                                }
                            }
                        }
                        .padding(horizontal = 22.dp, vertical = 8.dp),
                )
            }
        }
        Text("")
        Text("화면을 누르면 처음으로", color = Color(0xFF8FB0DD), fontSize = 12.sp)
    }
}
