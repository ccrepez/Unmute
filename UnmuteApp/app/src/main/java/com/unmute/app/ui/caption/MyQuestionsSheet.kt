package com.unmute.app.ui.caption

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unmute.app.data.model.AnswerStatus
import com.unmute.app.data.model.LiveQuestion
import com.unmute.app.ui.components.UnmuteBackButton
import com.unmute.app.ui.theme.UnmuteAmber
import com.unmute.app.ui.theme.UnmuteAmberSoft
import com.unmute.app.ui.theme.UnmuteBorder
import com.unmute.app.ui.theme.UnmuteGreen
import com.unmute.app.ui.theme.UnmuteGreenSoft
import com.unmute.app.ui.theme.UnmuteInk
import com.unmute.app.ui.theme.UnmuteMuted
import com.unmute.app.ui.theme.UnmutePurple
import com.unmute.app.ui.theme.UnmutePurpleMist
import com.unmute.app.ui.theme.UnmutePurpleSoft

/** Entry point above the question box: the student's own questions and how many are answered. */
@Composable
fun MyQuestionsPill(questions: List<LiveQuestion>, highContrast: Boolean, onClick: () -> Unit) {
    val answering = questions.any { it.answerStatus == AnswerStatus.ANSWERING }
    val answered = questions.count { it.answerStatus == AnswerStatus.ANSWERED }
    val background = if (highContrast) Color(0xFF1C1C1C) else Color.White
    val content = if (highContrast) Color.White else UnmuteInk
    Row(
        Modifier
            .clip(CircleShape)
            .background(background)
            .border(1.dp, if (answering) UnmutePurple else UnmuteBorder, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.ChatBubbleOutline, null, tint = UnmutePurple, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            if (answering) "Dosen sedang menjawab" else "Pertanyaanku · $answered/${questions.size} dijawab",
            color = content,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
        if (answering) {
            Spacer(Modifier.width(8.dp))
            PulsingDot()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyQuestionsSheet(
    questions: List<LiveQuestion>,
    thread: QuestionThread?,
    onOpenThread: (String) -> Unit,
    onBackToList: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
        ) {
            if (thread == null) {
                QuestionListContent(questions, onOpenThread)
            } else {
                ThreadContent(thread, onBackToList)
            }
        }
    }
}

@Composable
private fun QuestionListContent(questions: List<LiveQuestion>, onOpenThread: (String) -> Unit) {
    Text("Pertanyaanku", color = UnmuteInk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(4.dp))
    Text(
        "Ketuk pertanyaan untuk melihat jawaban dosen.",
        color = UnmuteMuted,
        fontSize = 12.sp,
    )
    Spacer(Modifier.height(14.dp))
    if (questions.isEmpty()) {
        Text(
            "Kamu belum mengirim pertanyaan di sesi ini.",
            color = UnmuteMuted,
            fontSize = 14.sp,
            modifier = Modifier.padding(vertical = 24.dp),
        )
        return
    }
    LazyColumn(
        modifier = Modifier.heightIn(max = 520.dp),
        contentPadding = PaddingValues(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(questions.reversed(), key = { it.id }) { question ->
            val shape = RoundedCornerShape(16.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(Color.White)
                    .border(
                        if (question.answerStatus == AnswerStatus.ANSWERING) 2.dp else 1.dp,
                        if (question.answerStatus == AnswerStatus.ANSWERING) UnmutePurple else UnmuteBorder,
                        shape,
                    )
                    .clickable { onOpenThread(question.id) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        question.text,
                        color = UnmuteInk,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(8.dp))
                    StatusChip(question.answerStatus)
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = UnmuteMuted,
                )
            }
        }
    }
}

@Composable
private fun ThreadContent(thread: QuestionThread, onBackToList: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        UnmuteBackButton(onBack = onBackToList, modifier = Modifier.padding(end = 4.dp))
        Text("Utas pertanyaan", color = UnmuteInk, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
    Spacer(Modifier.height(12.dp))

    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 220.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Bubble(
            label = "Kamu",
            text = thread.question.text,
            alignEnd = true,
            background = UnmutePurple,
            content = Color.White,
        )

        val question = thread.question
        when {
            thread.answerText.isNotBlank() -> Bubble(
                label = if (question.answerStatus == AnswerStatus.ANSWERING) "Dosen · sedang menjawab" else "Dosen",
                text = thread.answerText,
                alignEnd = false,
                background = UnmutePurpleMist,
                content = UnmuteInk,
                trailingDot = question.answerStatus == AnswerStatus.ANSWERING,
            )

            question.answerStatus == AnswerStatus.ANSWERING -> Bubble(
                label = "Dosen",
                text = "Dosen mulai menjawab, tunggu sebentar…",
                alignEnd = false,
                background = UnmutePurpleMist,
                content = UnmuteMuted,
                italic = true,
                trailingDot = true,
            )

            question.answerStatus == AnswerStatus.ANSWERED -> Bubble(
                label = "Dosen",
                text = "Dosen menandai pertanyaan ini sudah dijawab. Jawabannya ada di caption kuliah.",
                alignEnd = false,
                background = UnmuteGreenSoft,
                content = UnmuteInk,
                italic = true,
            )

            else -> Bubble(
                label = "Dosen",
                text = "Menunggu dosen menjawab.",
                alignEnd = false,
                background = UnmuteAmberSoft,
                content = UnmuteInk,
                italic = true,
            )
        }
    }
}

@Composable
private fun Bubble(
    label: String,
    text: String,
    alignEnd: Boolean,
    background: Color,
    content: Color,
    italic: Boolean = false,
    trailingDot: Boolean = false,
) {
    val shape = if (alignEnd) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
    }
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = UnmuteMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            if (trailingDot) {
                Spacer(Modifier.width(6.dp))
                PulsingDot()
            }
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .widthIn(max = 300.dp)
                .clip(shape)
                .background(background)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                text,
                color = content,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            )
        }
    }
}

@Composable
private fun StatusChip(status: AnswerStatus) {
    val (icon, text, colors) = when (status) {
        AnswerStatus.ANSWERED -> Triple(Icons.Filled.Check, "Dijawab", UnmuteGreenSoft to UnmuteGreen)
        AnswerStatus.ANSWERING -> Triple(Icons.Filled.Mic, "Sedang dijawab", UnmutePurpleSoft to UnmutePurple)
        AnswerStatus.WAITING -> Triple(Icons.Outlined.Schedule, "Menunggu", UnmuteAmberSoft to UnmuteAmber)
    }
    ChipContent(icon, text, colors.first, colors.second)
}

@Composable
private fun ChipContent(icon: ImageVector, text: String, background: Color, content: Color) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = content, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, color = content, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PulsingDot() {
    val transition = rememberInfiniteTransition(label = "answeringDot")
    val alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "answeringDotAlpha",
    )
    Box(
        Modifier
            .size(8.dp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(UnmutePurple),
    )
}
