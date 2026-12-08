package com.unmute.app.ui.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unmute.app.data.model.LectureNotesSummary
import com.unmute.app.data.model.SessionNotes
import com.unmute.app.data.model.SessionQuestionItem
import com.unmute.app.data.repository.CurrentUserStore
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
import com.unmute.app.ui.theme.UnmutePurpleDark
import com.unmute.app.ui.theme.UnmutePurpleSoft
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class NotesTab(val label: String) {
    SUMMARY("Ringkasan"),
    TRANSCRIPT("Transkrip"),
    QUESTIONS("Pertanyaan"),
}

@Composable
fun LectureNotesScreen(
    sessionId: String,
    onBack: () -> Unit,
    viewModel: LectureNotesViewModel = viewModel(key = "notes-$sessionId") { LectureNotesViewModel(sessionId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val profile by CurrentUserStore.profile.collectAsStateWithLifecycle()
    val isLecturer = profile?.isLecturer == true
    var selectedTab by remember { mutableStateOf(NotesTab.SUMMARY) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(UnmuteLavenderTop, UnmuteLavenderBottom, UnmuteLavenderBottom)))
            .statusBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = UnmuteInk)
            }
            Text(
                "Catatan Kuliah",
                color = UnmuteInk,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = viewModel::load, enabled = !state.isLoading) {
                Icon(Icons.Filled.Refresh, contentDescription = "Muat ulang", tint = UnmuteInk)
            }
        }

        Box(Modifier.fillMaxSize()) {
            when {
                state.isLoading && state.notes == null -> CircularProgressIndicator(
                    color = UnmutePurple,
                    modifier = Modifier.align(Alignment.Center),
                )

                state.error != null && state.notes == null -> NotesError(
                    message = state.error!!,
                    onRetry = viewModel::load,
                    modifier = Modifier.align(Alignment.Center),
                )

                state.notes != null -> {
                    val notes = state.notes!!
                    Column(
                        Modifier
                            .fillMaxSize()
                            .navigationBarsPadding(),
                    ) {
                        Column(
                            Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                notes.title.ifBlank { "Catatan Kuliah" },
                                color = UnmuteInk,
                                fontSize = 22.sp,
                                lineHeight = 28.sp,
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
                                    "Dibuat otomatis oleh AI, cek kembali dengan transkrip",
                                    color = UnmuteMuted,
                                    fontSize = 12.sp,
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        NotesTabBar(
                            selected = selectedTab,
                            questionCount = state.questions.size,
                            onSelect = { selectedTab = it },
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )

                        Spacer(Modifier.height(12.dp))

                        when (selectedTab) {
                            NotesTab.SUMMARY -> SummaryTabContent(
                                notes = notes,
                                isLecturer = isLecturer,
                                isRegenerating = state.isRegenerating,
                                regenerateError = state.regenerateError,
                                onRegenerate = viewModel::regenerate,
                                onOpenTranscript = { selectedTab = NotesTab.TRANSCRIPT },
                            )

                            NotesTab.TRANSCRIPT -> TranscriptTabContent(
                                notes = notes,
                                searchQuery = state.searchQuery,
                                onSearchQueryChange = viewModel::onSearchQueryChange,
                            )

                            NotesTab.QUESTIONS -> QuestionsTabContent(
                                questions = state.questions,
                                isLoading = state.isLoadingQuestions,
                                error = state.questionsError,
                                onRetry = viewModel::loadQuestions,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesTabBar(
    selected: NotesTab,
    questionCount: Int,
    onSelect: (NotesTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(1.dp, UnmuteBorder, shape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        NotesTab.entries.forEach { tab ->
            val isSelected = tab == selected
            val label = if (tab == NotesTab.QUESTIONS && questionCount > 0) {
                "${tab.label} ($questionCount)"
            } else {
                tab.label
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) UnmutePurple else Color.Transparent)
                    .clickable { onSelect(tab) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = if (isSelected) Color.White else UnmuteMuted,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SummaryTabContent(
    notes: SessionNotes,
    isLecturer: Boolean,
    isRegenerating: Boolean,
    regenerateError: String?,
    onRegenerate: () -> Unit,
    onOpenTranscript: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when {
            notes.isProcessing -> {
                item {
                    NotesCard {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(color = UnmutePurple, modifier = Modifier.size(32.dp))
                            Text(
                                "Catatan sedang disiapkan",
                                color = UnmuteInk,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "AI sedang merapikan transkrip dan menyusun ringkasan. Layar ini akan memperbarui otomatis.",
                                color = UnmuteMuted,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            notes.isFailed || notes.summary == null -> {
                item {
                    NotesCard {
                        Column(
                            Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                "Ringkasan AI belum tersedia",
                                color = UnmuteInk,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "Pembuatan ringkasan otomatis gagal, tapi kamu tetap bisa membaca transkrip lengkap di tab Transkrip.",
                                color = UnmuteMuted,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                            )
                            OutlinedButton(
                                onClick = onOpenTranscript,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Buka Transkrip Lengkap")
                            }
                            if (isLecturer) {
                                RegenerateButton(
                                    isRegenerating = isRegenerating,
                                    onClick = onRegenerate,
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                val summary: LectureNotesSummary = notes.summary

                item {
                    NotesCard {
                        SectionTitle("Ringkasan Singkat", null)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            summary.summary.ifBlank { "Ringkasan belum tersedia." },
                            color = UnmuteInk,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                        )
                    }
                }

                if (summary.keyPoints.isNotEmpty()) {
                    item {
                        NotesCard {
                            SectionTitle("Poin-Poin Penting", "${summary.keyPoints.size} poin")
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                summary.keyPoints.forEach { point ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Text(
                                            "•",
                                            color = UnmutePurple,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(end = 8.dp),
                                        )
                                        Text(
                                            point,
                                            color = UnmuteInk,
                                            fontSize = 14.sp,
                                            lineHeight = 21.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (summary.terms.isNotEmpty()) {
                    item {
                        NotesCard {
                            SectionTitle("Istilah & Artinya", "${summary.terms.size} istilah")
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                summary.terms.forEach { item ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            item.term,
                                            color = UnmutePurpleDark,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            item.definition,
                                            color = UnmuteInk,
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    NotesCard {
                        SectionTitle("Tugas & Pengumuman", null)
                        Spacer(Modifier.height(8.dp))
                        if (summary.tasksAndAnnouncements.isEmpty()) {
                            Text(
                                "Tidak ada tugas atau pengumuman yang disebut dosen.",
                                color = UnmuteMuted,
                                fontSize = 13.sp,
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                summary.tasksAndAnnouncements.forEach { task ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Text(
                                            "•",
                                            color = UnmuteAmber,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(end = 8.dp),
                                        )
                                        Text(
                                            task,
                                            color = UnmuteInk,
                                            fontSize = 14.sp,
                                            lineHeight = 20.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (isLecturer) {
                    item {
                        RegenerateButton(
                            isRegenerating = isRegenerating,
                            onClick = onRegenerate,
                        )
                    }
                }
            }
        }

        if (regenerateError != null) {
            item {
                Text(
                    regenerateError,
                    color = Color(0xFFD32F2F),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun RegenerateButton(
    isRegenerating: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = !isRegenerating,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = UnmutePurple),
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (isRegenerating) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("Memproses...")
        } else {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Buat Ulang Ringkasan AI")
        }
    }
}

@Composable
private fun TranscriptTabContent(
    notes: SessionNotes,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
) {
    val trimmedQuery = searchQuery.trim()
    val highlighted = remember(notes.transcript, trimmedQuery) {
        highlightMatches(notes.transcript, trimmedQuery)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Cari kata kunci di transkrip...", fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = UnmuteMuted) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian", tint = UnmuteMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = UnmutePurple,
                    unfocusedBorderColor = UnmuteBorder,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (trimmedQuery.isNotEmpty() && notes.transcript.isNotBlank()) {
            item {
                Text(
                    if (highlighted.matchCount == 0) {
                        "Kata \"$trimmedQuery\" tidak ditemukan di transkrip."
                    } else {
                        "Ditemukan ${highlighted.matchCount} kecocokan untuk \"$trimmedQuery\""
                    },
                    color = UnmuteMuted,
                    fontSize = 12.sp,
                )
            }
        }

        item {
            NotesCard {
                SectionTitle("Transkrip Lengkap", null)
                Spacer(Modifier.height(10.dp))
                when {
                    notes.transcript.isNotBlank() -> {
                        Text(
                            text = highlighted.text,
                            color = UnmuteInk,
                            fontSize = 15.sp,
                            lineHeight = 24.sp,
                        )
                    }

                    notes.isProcessing -> {
                        Text(
                            "Transkrip sedang disiapkan...",
                            color = UnmuteMuted,
                            fontSize = 14.sp,
                        )
                    }

                    else -> {
                        Text(
                            "Belum ada transkrip untuk sesi ini.",
                            color = UnmuteMuted,
                            fontSize = 14.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionsTabContent(
    questions: List<SessionQuestionItem>,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when {
            isLoading && questions.isEmpty() -> {
                item {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = UnmutePurple)
                    }
                }
            }

            error != null && questions.isEmpty() -> {
                item {
                    NotesCard {
                        Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(error, color = UnmuteMuted, fontSize = 13.sp, textAlign = TextAlign.Center)
                            Button(
                                onClick = onRetry,
                                colors = ButtonDefaults.buttonColors(containerColor = UnmutePurple),
                            ) {
                                Text("Coba Lagi")
                            }
                        }
                    }
                }
            }

            questions.isEmpty() -> {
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

            else -> {
                val answered = questions.count { it.isAnswered }
                item {
                    SectionTitle(
                        "Pertanyaan Mahasiswa",
                        "$answered dijawab · ${questions.size - answered} belum",
                    )
                }
                items(questions, key = { it.id.ifBlank { "${it.studentName}-${it.createdAt}-${it.text}" } }) { question ->
                    QuestionCard(question)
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
private fun QuestionCard(question: SessionQuestionItem) {
    NotesCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    question.studentName.ifBlank { "Mahasiswa" },
                    color = UnmuteInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                StatusChip(question.isAnswered)
            }
            Text(
                question.text,
                color = UnmuteInk,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
            if (question.createdAt.isNotBlank()) {
                Text(
                    formatQuestionTime(question.createdAt),
                    color = UnmuteMuted,
                    fontSize = 11.sp,
                )
            }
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

private data class HighlightResult(
    val text: AnnotatedString,
    val matchCount: Int,
)

private fun highlightMatches(source: String, query: String): HighlightResult {
    if (query.isBlank() || source.isBlank()) {
        return HighlightResult(AnnotatedString(source), 0)
    }
    val lowerSource = source.lowercase(Locale.ROOT)
    val lowerQuery = query.lowercase(Locale.ROOT)
    var count = 0
    val annotated = buildAnnotatedString {
        var index = 0
        while (index < source.length) {
            val matchIndex = lowerSource.indexOf(lowerQuery, startIndex = index)
            if (matchIndex < 0) {
                append(source.substring(index))
                break
            }
            if (matchIndex > index) {
                append(source.substring(index, matchIndex))
            }
            withStyle(
                SpanStyle(
                    background = UnmutePurpleSoft,
                    color = UnmutePurpleDark,
                    fontWeight = FontWeight.SemiBold,
                ),
            ) {
                append(source.substring(matchIndex, matchIndex + query.length))
            }
            count++
            index = matchIndex + query.length
        }
    }
    return HighlightResult(annotated, count)
}

private val questionTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))

private fun formatQuestionTime(isoDate: String): String =
    runCatching {
        Instant.parse(isoDate).atZone(ZoneId.systemDefault()).format(questionTimeFormatter)
    }.getOrDefault(isoDate)
