package com.example.onehourleft

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.onehourleft.data.RankingResult

/**
 * 엔딩의 눈치 리포트(영어): 챕터별 성공/실패, 평균 반응 시간, 눈치 점수와 등급.
 * 아래에 버튼 두 개: 왼쪽 "랭킹에 등록", 오른쪽 "처음으로".
 * 등록하지 않고 "처음으로"를 누르면 리더보드에 올릴지 먼저 묻는다 (예 = 등록하고 처음으로, 아니오 = 그냥 처음으로).
 */
@Composable
fun ReportScreen(
    playerName: String,
    results: List<ChapterResult>,
    /** "랭킹에 등록"을 눌렀을 때: 기록을 올리고 결과를 콜백으로 돌려받는다. null이면 등록 버튼을 숨긴다. */
    onRegisterRanking: ((onResult: (RankingResult) -> Unit) -> Unit)? = null,
    onDone: () -> Unit,
) {
    // 등록 상태: 0 = 아직, -1 = 등록 중, 1 = 처음 등록, 2 = 기록 갱신, 3 = 이전 기록이 더 빨라 그대로
    var registered by rememberSaveable { mutableStateOf(0) }
    var askUpload by remember { mutableStateOf(false) } // "리더보드에 올릴까요?" 창
    val canRegister = onRegisterRanking != null && results.isNotEmpty()
    val score = nunchiScore(results)
    val avgSec = results.filter { it.success }.map { it.reactionMs }.average()
        .let { if (it.isNaN()) null else it / 1000.0 }

    fun register(after: () -> Unit = {}) {
        val reg = onRegisterRanking ?: return
        registered = -1 // 연속 터치 방지
        reg { r ->
            registered = when (r) {
                RankingResult.NEW -> 1
                RankingResult.IMPROVED -> 2
                RankingResult.NOT_BETTER -> 3
            }
        }
        after()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0B2A66), GameNavy))),
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 내용 (화면이 낮으면 스크롤)
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("NUNCHI REPORT", color = GameCream, fontSize = 28.sp, fontWeight = FontWeight.Bold, fontFamily = GameFont)
                if (playerName.isNotBlank()) Text(playerName, color = Color(0xFFB9D6F7), fontSize = 15.sp)
                Spacer(Modifier.height(10.dp))
                if (results.isEmpty()) {
                    Text("No records yet.", color = Color(0xFFB9D6F7), fontSize = 16.sp)
                } else {
                    results.forEach {
                        val mark = if (it.success) "CLEAR" else "FAILED"
                        val sec = "%.1fs".format(it.reactionMs / 1000.0)
                        val tries = if (it.attempts > 1) "  (try ${it.attempts})" else ""
                        Text("Chapter ${it.chapter}   $mark   $sec$tries", color = GameCream, fontSize = 16.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Average reaction time  ${avgSec?.let { "%.1fs".format(it) } ?: "-"}", color = GameCream, fontSize = 15.sp)
                if (results.isNotEmpty()) {
                    Text("Total time  ${"%.2fs".format(results.sumOf { it.reactionMs } / 1000.0)}", color = GameCream, fontSize = 15.sp)
                }
                Text(
                    "Nunchi score  $score  ·  ${nunchiGrade(score)}",
                    color = Color(0xFF9FD3FF), fontSize = 21.sp, fontWeight = FontWeight.Bold,
                )
                if (canRegister && registered != 0) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        when (registered) {
                            1 -> "Added to the ranking! Check it on the leaderboard."
                            2 -> "New personal best!"
                            3 -> "Your previous record was faster, so it stays."
                            else -> "Uploading..."
                        },
                        color = Color(0xFFB9D6F7), fontSize = 13.sp, textAlign = TextAlign.Center,
                    )
                }
            }

            // 아래 버튼 두 개: 왼쪽 랭킹에 등록 / 오른쪽 처음으로
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                if (canRegister) {
                    ReportButton(
                        label = if (registered == 0) "REGISTER RANKING" else "REGISTERED",
                        filled = true,
                        enabled = registered == 0,
                        onClick = { register() },
                    )
                }
                ReportButton(
                    label = "BACK TO TITLE",
                    filled = false,
                    enabled = true,
                    onClick = {
                        // 아직 등록하지 않았으면 리더보드에 올릴지 먼저 묻는다
                        if (canRegister && registered == 0) askUpload = true else onDone()
                    },
                )
            }
        }

        if (askUpload) {
            UploadDialog(
                onYes = { askUpload = false; register(after = onDone) }, // 등록은 뒤에서 마저 하고 바로 처음으로
                onNo = { askUpload = false; onDone() },
            )
        }
    }
}

/** 리포트 아래 버튼. [filled]면 크림색 바탕(주 버튼), 아니면 크림색 테두리만. */
@Composable
private fun ReportButton(label: String, filled: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Text(
        label,
        color = if (filled) GameNavy else GameCream,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = GameFont,
        letterSpacing = 1.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .widthIn(min = 190.dp)
            .clip(shape)
            .then(if (filled) Modifier.background(GameCream.copy(alpha = if (enabled) 1f else 0.5f)) else Modifier)
            .border(1.5.dp, GameCream.copy(alpha = if (filled) 0f else 0.8f), shape)
            .clickable(enabled = enabled) { ButtonSound.play(); onClick() }
            .padding(horizontal = 22.dp, vertical = 10.dp),
    )
}

/** "리더보드에 올릴까요?" 확인 창 (YES / NO) */
@Composable
private fun UploadDialog(onYes: () -> Unit, onNo: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xAA000000))
            // 창 바깥을 눌러도 뒤의 버튼이 눌리지 않게 터치를 막는다
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(GameNavy)
                .border(1.5.dp, GameCream.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                .padding(horizontal = 28.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Upload your record\nto the leaderboard?",
                color = GameCream, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = GameFont,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Only your best record is kept for the same name.",
                color = Color(0xFFB9D6F7), fontSize = 12.sp, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                DialogChoice("YES", filled = true, onClick = onYes)
                Spacer(Modifier.width(14.dp))
                DialogChoice("NO", filled = false, onClick = onNo)
            }
        }
    }
}

@Composable
private fun DialogChoice(label: String, filled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Text(
        label,
        color = if (filled) GameNavy else GameCream,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = GameFont,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .widthIn(min = 96.dp)
            .clip(shape)
            .then(if (filled) Modifier.background(GameCream) else Modifier)
            .border(1.5.dp, GameCream.copy(alpha = if (filled) 0f else 0.8f), shape)
            .clickable { ButtonSound.play(); onClick() }
            .padding(horizontal = 18.dp, vertical = 8.dp),
    )
}
