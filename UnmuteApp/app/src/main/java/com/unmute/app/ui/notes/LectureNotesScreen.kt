package com.unmute.app.ui.notes

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.unmute.app.data.repository.CurrentUserStore
import com.unmute.app.model.LectureNotesSummary
import com.unmute.app.model.SessionNotes
import com.unmute.app.model.SessionQuestionItem
import com.unmute.app.ui.theme.LiveRed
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
import com.unmute.app.ui.theme.UnmutePurpleMist
import com.unmute.app.ui.theme.UnmutePurpleSoft
import com.unmute.app.util.initialsOf
import com.unmute.app.viewmodel.LectureNotesViewModel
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
            .background(Brush.verticalGradient(listOf(UnmuteLavenderTop, UnmuteLavenderBottom, Color(0xFFFAF9FF))))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Kembali",
                    tint = UnmuteInk,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                "Catatan Kuliah",
                color = UnmuteInk,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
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
                    Column(Modifier.fillMaxSize()) {
                        Text(
                            notes.title.ifBlank { "Catatan Kuliah" },
                            color = UnmuteInk,
                            fontSize = 24.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )

                        Spacer(Modifier.height(14.dp))

                        // Figma N2/N3/N4 Segmented Pill Tab Bar
                        NotesTabBar(
                            selected = selectedTab,
                            questionCount = state.questions.size,
                            onSelect = { selectedTab = it },
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )

                        Spacer(Modifier.height(14.dp))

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
    val trackShape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(trackShape)
            .background(Color(0xFFEEE9FF))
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
            val pillShape = RoundedCornerShape(12.dp)
            Surface(
                shape = pillShape,
                color = if (isSelected) Color.White else Color.Transparent,
                shadowElevation = if (isSelected) 2.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .clip(pillShape)
                    .clickable { onSelect(tab) },
            ) {
                Box(
                    Modifier.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = if (isSelected) UnmutePurpleDark else UnmuteInk,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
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
        // AI Disclaimer matching Figma N2/N5
        item {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = UnmutePurple,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Dibuat otomatis oleh AI, cek kembali dengan transkrip.",
                    color = UnmuteMuted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
            }
        }

        // Figma N5: Lecturer Regenerate Summary button right below disclaimer
        if (isLecturer && !notes.isProcessing) {
            item {
                RegenerateButton(
                    isRegenerating = isRegenerating,
                    onClick = onRegenerate,
                )
            }
        }

        if (regenerateError != null) {
            item {
                Text(
                    regenerateError,
                    color = LiveRed,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        when {
            notes.isProcessing -> {
                item {
                    NotesCard {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(color = UnmutePurple, modifier = Modifier.size(34.dp))
                            Text(
                                "Catatan sedang disiapkan",
                                color = UnmuteInk,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "AI sedang merapikan transkrip dan menyusun ringkasan. Layar ini akan memperbarui otomatis.",
                                color = UnmuteMuted,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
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
                                fontSize = 17.sp,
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
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, UnmutePurple),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Buka Transkrip Lengkap", color = UnmutePurpleDark, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            else -> {
                val summary: LectureNotesSummary = notes.summary

                // Card 1: Overview / Ringkasan
                item {
                    NotesCard {
                        Text("Ringkasan", color = UnmuteInk, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            summary.summary.ifBlank { "Ringkasan belum tersedia." },
                            color = UnmuteInk,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                        )
                    }
                }

                // Card 2: Key Points with purple checkmarks matching Figma N2
                if (summary.keyPoints.isNotEmpty()) {
                    item {
                        NotesCard {
                            Text("Poin penting", color = UnmuteInk, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                summary.keyPoints.forEach { point ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = UnmutePurpleDark,
                                            modifier = Modifier
                                                .padding(top = 3.dp, end = 10.dp)
                                                .size(16.dp),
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

                // Card 3: Terms & Definitions with dividers matching Figma N2
                if (summary.terms.isNotEmpty()) {
                    item {
                        NotesCard {
                            Text("Istilah & artinya", color = UnmuteInk, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                summary.terms.forEachIndexed { index, termItem ->
                                    if (index > 0) {
                                        HorizontalDivider(color = UnmuteBorder)
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            termItem.term,
                                            color = UnmutePurpleDark,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            termItem.definition,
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

                // Card 4: Assignments & Announcements with peach chip matching Figma N2
                item {
                    NotesCard {
                        Text(
                            "Tugas & pengumuman",
                            color = UnmuteInk,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(10.dp))
                        if (summary.tasksAndAnnouncements.isEmpty()) {
                            Text(
                                "Tidak ada tugas atau pengumuman yang disebut dosen.",
                                color = UnmuteMuted,
                                fontSize = 14.sp,
                            )
                        } else {
                            Row(
                                Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFFFDECE0))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Outlined.Description,
                                    contentDescription = null,
                                    tint = Color(0xFFB5581B),
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    "Tugas / Pengumuman",
                                    color = Color(0xFFB5581B),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                summary.tasksAndAnnouncements.forEach { task ->
                                    Text(
                                        "• $task",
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
        }
    }
}

@Composable
private fun RegenerateButton(
    isRegenerating: Boolean,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = !isRegenerating,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, UnmutePurple),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White,
            contentColor = UnmutePurpleDark,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
    ) {
        if (isRegenerating) {
            CircularProgressIndicator(
                color = UnmutePurpleDark,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("Memproses ulang...", fontSize = 15.sp, fontWeight = FontWeight.Bold)
        } else {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Buat Ulang Ringkasan", fontSize = 15.sp, fontWeight = FontWeight.Bold)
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
    var activeMatchIndex by remember(trimmedQuery) { mutableIntStateOf(0) }

    val highlighted = remember(notes.transcript, trimmedQuery, activeMatchIndex) {
        highlightMatches(notes.transcript, trimmedQuery, activeMatchIndex)
    }

    LaunchedEffect(highlighted.matchCount) {
        if (activeMatchIndex >= highlighted.matchCount) {
            activeMatchIndex = 0
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Figma N3 Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Cari kata kunci di transkrip...", fontSize = 14.sp, color = UnmuteMuted) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = UnmutePurpleDark) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian", tint = UnmuteMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = UnmutePurple,
                    unfocusedBorderColor = UnmutePurple.copy(alpha = 0.5f),
                    focusedTextColor = UnmuteInk,
                    unfocusedTextColor = UnmuteInk,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Figma N3 Match Counter + Up/Down Navigation Pills
        if (trimmedQuery.isNotEmpty() && notes.transcript.isNotBlank()) {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (highlighted.matchCount == 0) {
                            "Tidak ditemukan"
                        } else {
                            "${highlighted.matchCount} kecocokan"
                        },
                        color = UnmuteInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    if (highlighted.matchCount > 0) {
                        Text(
                            "${activeMatchIndex + 1} dari ${highlighted.matchCount}",
                            color = UnmuteMuted,
                            fontSize = 13.sp,
                        )
                        Spacer(Modifier.width(10.dp))
                        MatchNavButton(
                            icon = Icons.Filled.ArrowUpward,
                            contentDescription = "Sebelumnya",
                            onClick = {
                                activeMatchIndex =
                                    if (activeMatchIndex <= 0) highlighted.matchCount - 1 else activeMatchIndex - 1
                            },
                        )
                        Spacer(Modifier.width(8.dp))
                        MatchNavButton(
                            icon = Icons.Filled.ArrowDownward,
                            contentDescription = "Berikutnya",
                            onClick = {
                                activeMatchIndex = (activeMatchIndex + 1) % highlighted.matchCount
                            },
                        )
                    }
                }
            }
        }

        item {
            NotesCard {
                when {
                    notes.transcript.isNotBlank() -> {
                        Text(
                            text = highlighted.text,
                            color = UnmuteInk,
                            fontSize = 15.sp,
                            lineHeight = 25.sp,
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
private fun MatchNavButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier
            .size(38.dp)
            .border(1.dp, UnmuteBorder, CircleShape),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = UnmuteInk, modifier = Modifier.size(18.dp))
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
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = UnmutePurple),
                            ) { Text("Coba Lagi") }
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
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${questions.size} pertanyaan",
                            color = UnmuteInk,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "$answered dijawab · ${questions.size - answered} belum",
                            color = UnmuteMuted,
                            fontSize = 13.sp,
                        )
                    }
                }
                itemsIndexed(
                    questions,
                    key = { _, item -> item.id.ifBlank { "${item.studentName}-${item.createdAt}-${item.text}" } },
                ) { index, question ->
                    QuestionCard(question = question, colorIndex = index)
                }
            }
        }
    }
}

@Composable
private fun NotesCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, UnmuteBorder, shape),
    ) {
        Column(Modifier.padding(18.dp)) { content() }
    }
}

@Composable
private fun QuestionCard(
    question: SessionQuestionItem,
    colorIndex: Int,
) {
    val name = question.studentName.ifBlank { "Mahasiswa" }
    val (avatarBg, avatarFg) = avatarPalette[colorIndex % avatarPalette.size]

    NotesCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(avatarBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        initialsOf(name),
                        color = avatarFg,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        name,
                        color = UnmuteInk,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    if (question.createdAt.isNotBlank()) {
                        Text(
                            formatQuestionTime(question.createdAt),
                            color = UnmuteMuted,
                            fontSize = 12.sp,
                        )
                    }
                }
                StatusChip(question.isAnswered)
            }
            Text(
                question.text,
                color = UnmuteInk,
                fontSize = 14.sp,
                lineHeight = 21.sp,
            )
            question.answerText?.takeIf { it.isNotBlank() }?.let { answer ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(UnmutePurpleMist)
                        .padding(12.dp),
                ) {
                    Text(
                        "Jawaban dosen",
                        color = UnmutePurple,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(answer, color = UnmuteInk, fontSize = 14.sp, lineHeight = 21.sp)
                }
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
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (isAnswered) Icons.Filled.Check else Icons.Outlined.Schedule,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            if (isAnswered) "Dijawab" else "Belum dijawab",
            color = content,
            fontSize = 12.sp,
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

private val avatarPalette = listOf(
    Color(0xFFE0ECFF) to Color(0xFF2B62C6),
    Color(0xFFFDECE0) to Color(0xFFB5581B),
    UnmuteGreenSoft to UnmuteGreen,
    UnmutePurpleSoft to UnmutePurpleDark,
)

private fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

private data class HighlightResult(
    val text: AnnotatedString,
    val matchCount: Int,
)

private fun highlightMatches(source: String, query: String, activeIndex: Int): HighlightResult {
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
            val isActive = count == activeIndex
            withStyle(
                SpanStyle(
                    background = if (isActive) UnmutePurple else Color(0xFFFFF0A6),
                    color = if (isActive) Color.White else UnmuteInk,
                    fontWeight = FontWeight.Bold,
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
    DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("id-ID"))

private fun formatQuestionTime(isoDate: String): String =
    runCatching {
        Instant.parse(isoDate).atZone(ZoneId.systemDefault()).format(questionTimeFormatter)
    }.getOrDefault(isoDate)
