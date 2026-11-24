package com.example.onehourleft

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
    onDone: () -> Unit,
) {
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
        Text("")
        Text("화면을 누르면 처음으로", color = Color(0xFF8FB0DD), fontSize = 12.sp)
    }
}
