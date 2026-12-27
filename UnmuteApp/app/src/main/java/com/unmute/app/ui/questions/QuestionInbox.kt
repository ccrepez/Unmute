package com.unmute.app.ui.questions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unmute.app.model.AnswerStatus
import com.unmute.app.model.LiveQuestion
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
import com.unmute.app.util.initialsOf
import com.unmute.app.util.relativeTime
import com.unmute.app.viewmodel.QuestionInboxUiState
import com.unmute.app.viewmodel.QuestionInboxViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

/** Fitur pertanyaan di HP dosen: tombol berangka dan daftar pertanyaan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionInbox(
    sessionId: String,
    modifier: Modifier = Modifier,
    viewModel: QuestionInboxViewModel = viewModel(key = "questions-$sessionId") { QuestionInboxViewModel(sessionId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var open by rememberSaveable { mutableStateOf(false) }

    QuestionBadgeButton(
        count = state.unansweredCount,
        onClick = { open = true },
        modifier = modifier,
    )

    if (open) {
        ModalBottomSheet(
            onDismissRequest = { open = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White,
        ) {
            QuestionList(
                state = state,
                onMarkAnswered = viewModel::markAnswered,
                onAnswer = viewModel::startAnswering,
                onFinishAnswer = viewModel::finishAnswering,
            )
        }
    }
}

/** Tombol dengan jumlah pertanyaan yang belum dijawab. */
@Composable
private fun QuestionBadgeButton(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White,
        border = BorderStroke(1.dp, if (count > 0) UnmutePurple else UnmuteBorder),
        modifier = modifier.semantics {
            contentDescription = if (count > 0) "$count pertanyaan belum dijawab" else "Pertanyaan"
        },
    ) {
        Row(
            Modifier.padding(start = 12.dp, end = if (count > 0) 6.dp else 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Outlined.ChatBubbleOutline,
                contentDescription = null,
                tint = UnmutePurple,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("Pertanyaan", color = UnmutePurple, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            if (count > 0) {
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .sizeIn(minWidth = 22.dp, minHeight = 22.dp)
                        .clip(CircleShape)
                        .background(UnmutePurple)
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (count > 99) "99+" else count.toString(),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

/** Daftar semua pertanyaan mahasiswa. */
@Composable
private fun QuestionList(
    state: QuestionInboxUiState,
    onMarkAnswered: (String) -> Unit,
    onAnswer: (String) -> Unit,
    onFinishAnswer: (String) -> Unit,
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Pertanyaan", color = UnmuteInk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            CountChip(state.unansweredCount)
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                Icons.Outlined.Info,
                contentDescription = null,
                tint = UnmuteMuted,
                modifier = Modifier.padding(top = 1.dp).size(14.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "Tekan Jawab lalu bicara. Ucapanmu dikirim sebagai jawaban ke mahasiswa.",
                color = UnmuteMuted,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier.weight(1f),
            )
        }
        state.error?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = UnmuteAmber, fontSize = 12.sp)
        }
        Spacer(Modifier.height(14.dp))

        if (state.questions.isEmpty()) {
            EmptyQuestions()
        } else {
            LazyColumn(
                modifier = Modifier.heightIn(max = 560.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.unanswered, key = { it.id }) { question ->
                    QuestionCard(
                        question = question,
                        now = now,
                        isMarking = question.id in state.markingIds,
                        onMarkAnswered = { onMarkAnswered(question.id) },
                        onAnswer = { onAnswer(question.id) },
                        onFinishAnswer = { onFinishAnswer(question.id) },
                    )
                }
                if (state.answered.isNotEmpty()) {
                    item {
                        Text(
                            "Sudah dijawab (${state.answered.size})",
                            color = UnmuteMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    items(state.answered, key = { it.id }) { question ->
                        QuestionCard(
                            question = question,
                            now = now,
                            isMarking = false,
                            onMarkAnswered = {},
                            onAnswer = {},
                            onFinishAnswer = {},
                        )
                    }
                }
            }
        }
    }
}

/** Label kecil berisi angka. */
@Composable
private fun CountChip(count: Int) {
    val done = count == 0
    Row(
        Modifier
            .clip(CircleShape)
            .background(if (done) UnmuteGreenSoft else UnmuteAmberSoft)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (done) Icons.Filled.Check else Icons.Outlined.Schedule,
            contentDescription = null,
            tint = if (done) UnmuteGreen else UnmuteAmber,
            modifier = Modifier.size(12.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            if (done) "Semua dijawab" else "$count belum dijawab",
            color = if (done) UnmuteGreen else UnmuteAmber,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Satu kartu pertanyaan beserta tombol Jawab atau Selesai. */
@Composable
private fun QuestionCard(
    question: LiveQuestion,
    now: Long,
    isMarking: Boolean,
    onMarkAnswered: () -> Unit,
    onAnswer: () -> Unit,
    onFinishAnswer: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val status = question.answerStatus
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (status == AnswerStatus.ANSWERED) UnmutePurpleMist else Color.White)
            .border(
                if (status == AnswerStatus.ANSWERING) 2.dp else 1.dp,
                if (status == AnswerStatus.ANSWERING) UnmutePurple else UnmuteBorder,
                shape,
            )
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(question.studentName)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    question.studentName.ifBlank { "Mahasiswa" },
                    color = UnmuteInk,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    timeLabel(question.createdAtMillis, now),
                    color = UnmuteMuted,
                    fontSize = 11.sp,
                )
            }
            if (status != AnswerStatus.WAITING) AnswerStatusPill(status)
        }
        Spacer(Modifier.height(8.dp))
        Text(question.text, color = UnmuteInk, fontSize = 14.sp, lineHeight = 20.sp)

        when (status) {
            AnswerStatus.WAITING -> {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onAnswer,
                        enabled = !isMarking,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = UnmutePurple),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Jawab", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    SoftButton(
                        text = "Sudah dijawab",
                        isLoading = isMarking,
                        onClick = onMarkAnswered,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            AnswerStatus.ANSWERING -> {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Silakan bicara. Ucapanmu sekarang dikirim sebagai jawaban pertanyaan ini.",
                    color = UnmutePurple,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onFinishAnswer,
                    enabled = !isMarking,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = UnmutePurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                ) {
                    if (isMarking) {
                        CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Selesai menjawab", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            AnswerStatus.ANSWERED -> Unit
        }
    }
}

/** Label status: Menunggu, Sedang dijawab, atau Dijawab. Dipakai juga di sisi mahasiswa. */
@Composable
internal fun AnswerStatusPill(status: AnswerStatus) {
    when (status) {
        AnswerStatus.ANSWERED -> Pill(Icons.Filled.Check, "Dijawab", UnmuteGreenSoft, UnmuteGreen)
        AnswerStatus.ANSWERING -> Pill(Icons.Filled.Mic, "Sedang dijawab", UnmutePurpleSoft, UnmutePurple)
        AnswerStatus.WAITING -> Pill(Icons.Outlined.Schedule, "Menunggu", UnmuteAmberSoft, UnmuteAmber)
    }
}

/** Bentuk dasar label status. */
@Composable
private fun Pill(icon: ImageVector, text: String, background: Color, content: Color) {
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

/** Tombol kecil berwarna lembut, bisa menampilkan loading. */
@Composable
private fun SoftButton(text: String, isLoading: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        enabled = !isLoading,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = UnmutePurpleSoft,
            contentColor = UnmutePurple,
            disabledContainerColor = UnmutePurpleSoft,
            disabledContentColor = UnmutePurple,
        ),
        elevation = null,
        modifier = modifier.height(40.dp),
    ) {
        if (isLoading) {
            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = UnmutePurple)
        } else {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(6.dp))
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

private val AvatarColors = listOf(
    Color(0xFFE3E7FD) to Color(0xFF4A5BC9),
    Color(0xFFFCE7DA) to Color(0xFFB4602B),
    Color(0xFFDDF3E6) to Color(0xFF2E8A57),
    Color(0xFFEFE3FB) to Color(0xFF7A45B8),
)

/** Lingkaran berisi inisial nama. */
@Composable
private fun Avatar(name: String) {
    val (bg, fg) = AvatarColors[(name.hashCode() and Int.MAX_VALUE) % AvatarColors.size]
    Box(
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(initialsOf(name.ifBlank { "Mahasiswa" }), color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/** Tampilan saat belum ada pertanyaan. */
@Composable
private fun EmptyQuestions() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(UnmutePurpleSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = UnmutePurple)
        }
        Spacer(Modifier.height(12.dp))
        Text("Belum ada pertanyaan", color = UnmuteInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text("Pertanyaan mahasiswa akan muncul di sini.", color = UnmuteMuted, fontSize = 13.sp)
    }
}

private val clockFormat = SimpleDateFormat("HH:mm", Locale.forLanguageTag("id-ID"))

/** Teks waktu pertanyaan dikirim. */
private fun timeLabel(createdAtMillis: Long?, now: Long): String {
    val relative = relativeTime(createdAtMillis, now)
    return if (createdAtMillis == null) relative else "${clockFormat.format(Date(createdAtMillis))} · $relative"
}
