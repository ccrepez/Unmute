package com.unmute.app.ui.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unmute.app.data.model.NoteQuestion
import com.unmute.app.ui.theme.UnmuteAmber
import com.unmute.app.ui.theme.UnmuteAmberSoft
import com.unmute.app.ui.theme.UnmuteBorder
import com.unmute.app.ui.theme.UnmuteGreen
import com.unmute.app.ui.theme.UnmuteGreenSoft
import com.unmute.app.ui.theme.UnmuteInk
import com.unmute.app.ui.theme.UnmuteLavenderBottom
import com.unmute.app.ui.theme.UnmuteLavenderTop
import com.unmute.app.ui.theme.UnmuteMuted
import com.unmute.app.ui.theme.UnmutePurple
import com.unmute.app.ui.theme.UnmutePurpleSoft

@Composable
fun LectureNotesScreen(
    sessionId: String,
    onBack: () -> Unit,
    viewModel: LectureNotesViewModel = viewModel(key = "notes-$sessionId") { LectureNotesViewModel(sessionId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(UnmuteLavenderTop, UnmuteLavenderBottom, UnmuteLavenderBottom)))
            .statusBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = UnmuteInk)
            }
            Text("Catatan Kuliah", color = UnmuteInk, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }

        Box(Modifier.fillMaxSize()) {
            when {
                state.isLoading -> CircularProgressIndicator(
                    color = UnmutePurple,
                    modifier = Modifier.align(Alignment.Center),
                )

                state.error != null -> NotesError(
                    message = state.error!!,
                    onRetry = viewModel::load,
                    modifier = Modifier.align(Alignment.Center),
                )

                state.notes != null -> {
                    val notes = state.notes!!
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    notes.title.ifBlank { "Catatan Kuliah" },
                                    color = UnmuteInk,
                                    fontSize = 24.sp,
                                    lineHeight = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = UnmutePurple,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Dibuat otomatis, cek kembali dengan transkrip.",
                                        color = UnmuteMuted,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }

                        item {
                            NotesCard {
                                SectionTitle("Transkrip", "${notes.captionCount} kalimat")
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    notes.transcript.ifBlank { "Belum ada transkrip untuk sesi ini." },
                                    color = UnmuteInk,
                                    fontSize = 15.sp,
                                    lineHeight = 23.sp,
                                )
                            }
                        }

                        item {
                            val answered = notes.questions.count { it.isAnswered }
                            SectionTitle(
                                "Pertanyaan",
                                if (notes.questions.isEmpty()) null
                                else "$answered dijawab · ${notes.questions.size - answered} belum",
                            )
                        }

                        if (notes.questions.isEmpty()) {
                            item {
                                NotesCard {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Outlined.ChatBubbleOutline,
                                            contentDescription = null,
                                            tint = UnmuteMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text("Tidak ada pertanyaan di sesi ini.", color = UnmuteMuted, fontSize = 14.sp)
                                    }
                                }
                            }
                        }

                        items(notes.questions) { question -> QuestionCard(question) }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(1.dp, UnmuteBorder, shape)
            .padding(16.dp),
    ) { content() }
}

@Composable
private fun SectionTitle(title: String, trailing: String?) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = UnmuteInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        if (trailing != null) Text(trailing, color = UnmuteMuted, fontSize = 12.sp)
    }
}

@Composable
private fun QuestionCard(question: NoteQuestion) {
    NotesCard {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                question.text,
                color = UnmuteInk,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            StatusChip(question.isAnswered)
        }
    }
}

@Composable
private fun StatusChip(isAnswered: Boolean) {
    val container = if (isAnswered) UnmuteGreenSoft else UnmuteAmberSoft
    val content = if (isAnswered) UnmuteGreen else UnmuteAmber
    Row(
        Modifier
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (isAnswered) Icons.Filled.Check else Icons.Outlined.Schedule,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(12.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            if (isAnswered) "Dijawab" else "Belum dijawab",
            color = content,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun NotesError(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(UnmutePurpleSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = UnmutePurple)
        }
        Spacer(Modifier.height(14.dp))
        Text("Catatan belum bisa dimuat", color = UnmuteInk, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(message, color = UnmuteMuted, fontSize = 13.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = UnmutePurple),
        ) { Text("Coba lagi") }
    }
}
