package com.unmute.app.ui.classroom

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unmute.app.data.repository.CurrentUserStore
import com.unmute.app.model.ClassroomDetail
import com.unmute.app.model.ClassroomSessionItem
import com.unmute.app.ui.theme.LiveRed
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
import com.unmute.app.viewmodel.ClassroomDetailViewModel
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ClassroomDetailScreen(
    classroomId: String,
    onBack: () -> Unit,
    onStartSession: (classroomId: String, classroomName: String) -> Unit,
    onJoinLiveSession: (sessionId: String) -> Unit,
    onOpenNotes: (sessionId: String) -> Unit,
    viewModel: ClassroomDetailViewModel = viewModel(key = "classroom-$classroomId") {
        ClassroomDetailViewModel(classroomId)
    },
) {
    val profile by CurrentUserStore.profile.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var copied by remember(state.detail?.joinCode) { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editCourseCode by remember { mutableStateOf("") }

    LaunchedEffect(state.isDeleted) {
        if (state.isDeleted) {
            onBack()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.load()
    }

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
                "Detail kelas",
                color = UnmuteInk,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )

            val currentDetail = state.detail
            if (profile?.isLecturer == true && currentDetail != null) {
                IconButton(
                    onClick = {
                        editName = currentDetail.name
                        editCourseCode = currentDetail.courseCode
                        viewModel.clearActionError()
                        showEditDialog = true
                    },
                    enabled = !state.isSubmitting,
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit kelas", tint = UnmuteInk)
                }
                IconButton(
                    onClick = {
                        viewModel.clearActionError()
                        showDeleteDialog = true
                    },
                    enabled = !state.isSubmitting,
                ) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = "Hapus kelas",
                        tint = if (currentDetail.isLive) UnmuteMuted.copy(alpha = 0.45f) else LiveRed,
                    )
                }
            }

            IconButton(onClick = viewModel::load, enabled = !state.isLoading) {
                Icon(Icons.Filled.Refresh, contentDescription = "Muat ulang", tint = UnmuteInk)
            }
        }

        Box(Modifier.fillMaxSize()) {
            when {
                state.isLoading && state.detail == null -> {
                    CircularProgressIndicator(
                        color = UnmutePurple,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                state.error != null && state.detail == null -> {
                    Column(
                        Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(UnmutePurpleSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = UnmutePurple)
                        }
                        Text(
                            state.error!!,
                            color = UnmuteMuted,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = viewModel::load,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = UnmutePurple),
                        ) { Text("Coba Lagi") }
                    }
                }

                state.detail != null -> {
                    val detail = state.detail!!
                    val isLecturer = profile?.isLecturer == true

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        item {
                            ClassroomInfoCard(
                                detail = detail,
                                copied = copied,
                                onCopyCode = {
                                    copyJoinCode(context, detail.joinCode)
                                    copied = true
                                },
                            )
                        }

                        item {
                            if (isLecturer) {
                                LecturerSessionActionCard(
                                    detail = detail,
                                    onStartSession = { onStartSession(detail.id, detail.name) },
                                )
                            } else if (detail.liveSessionId != null) {
                                StudentLiveSessionCard(
                                    onJoinLiveSession = { onJoinLiveSession(detail.liveSessionId) },
                                )
                            } else {
                                StudentNoSessionCard()
                            }
                        }

                        item {
                            Text(
                                "Riwayat sesi",
                                color = UnmuteInk,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }

                        if (detail.sessions.isEmpty()) {
                            item {
                                val emptyShape = RoundedCornerShape(18.dp)
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(emptyShape)
                                        .background(Color.White)
                                        .border(1.dp, UnmuteBorder, emptyShape)
                                        .padding(18.dp),
                                ) {
                                    Text(
                                        "Belum ada riwayat sesi yang selesai.",
                                        color = UnmuteMuted,
                                        fontSize = 14.sp,
                                    )
                                }
                            }
                        } else {
                            items(detail.sessions, key = { it.id }) { session ->
                                SessionHistoryCard(
                                    session = session,
                                    onClick = { onOpenNotes(session.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val detailForDialog = state.detail
    if (showEditDialog && detailForDialog != null) {
        AlertDialog(
            onDismissRequest = { if (!state.isSubmitting) showEditDialog = false },
            title = { Text("Edit kelas", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it; viewModel.clearActionError() },
                        label = { Text("Nama kelas") },
                        singleLine = true,
                        enabled = !state.isSubmitting,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = editCourseCode,
                        onValueChange = { editCourseCode = it; viewModel.clearActionError() },
                        label = { Text("Kode mata kuliah") },
                        singleLine = true,
                        enabled = !state.isSubmitting,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    state.actionError?.let { err ->
                        Text(err, color = LiveRed, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateClassroom(editName, editCourseCode) {
                            showEditDialog = false
                        }
                    },
                    enabled = !state.isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = UnmutePurple),
                ) {
                    Text(if (state.isSubmitting) "Menyimpan..." else "Simpan")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditDialog = false },
                    enabled = !state.isSubmitting,
                ) {
                    Text("Batal")
                }
            },
        )
    }

    if (showDeleteDialog && detailForDialog != null) {
        AlertDialog(
            onDismissRequest = { if (!state.isSubmitting) showDeleteDialog = false },
            title = {
                Text(
                    if (detailForDialog.isLive) "Kelas sedang LIVE" else "Hapus kelas?",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (detailForDialog.isLive) {
                            "Kelas \"${detailForDialog.name}\" sedang berlangsung LIVE dan tidak boleh dihapus. Akhiri sesi terlebih dahulu."
                        } else {
                            "Yakin ingin menghapus kelas \"${detailForDialog.name}\"? Semua riwayat sesi dan catatan di kelas ini akan ikut terhapus permanen."
                        },
                    )
                    state.actionError?.let { err ->
                        Text(err, color = LiveRed, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                if (!detailForDialog.isLive) {
                    Button(
                        onClick = viewModel::deleteClassroom,
                        enabled = !state.isSubmitting,
                        colors = ButtonDefaults.buttonColors(containerColor = LiveRed),
                    ) {
                        Text(if (state.isSubmitting) "Menghapus..." else "Hapus")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    enabled = !state.isSubmitting,
                ) {
                    Text(if (detailForDialog.isLive) "Mengerti" else "Batal")
                }
            },
        )
    }
}

@Composable
private fun ClassroomInfoCard(
    detail: ClassroomDetail,
    copied: Boolean,
    onCopyCode: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Surface(
        shape = shape,
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, UnmuteBorder, shape),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    detail.name,
                    color = UnmuteInk,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (detail.courseCode.isNotBlank()) {
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(UnmutePurpleSoft)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            detail.courseCode,
                            color = UnmutePurpleDark,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Person,
                        contentDescription = null,
                        tint = UnmuteMuted,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(detail.lecturerName, color = UnmuteMuted, fontSize = 13.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Group,
                        contentDescription = null,
                        tint = UnmuteMuted,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("${detail.memberCount} mahasiswa", color = UnmuteMuted, fontSize = 13.sp)
                }
            }

            // Inner soft lavender join code pill box matching Figma L4/S3
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(UnmutePurpleMist)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "KODE GABUNG",
                        color = UnmuteMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        detail.joinCode,
                        color = UnmutePurpleDark,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 4.sp,
                    )
                }
                IconButton(onClick = onCopyCode) {
                    Icon(
                        if (copied) Icons.Filled.Check else Icons.Outlined.ContentCopy,
                        contentDescription = if (copied) "Kode tersalin" else "Salin kode",
                        tint = if (copied) UnmuteGreen else UnmutePurpleDark,
                    )
                }
            }
        }
    }
}

@Composable
private fun LecturerSessionActionCard(
    detail: ClassroomDetail,
    onStartSession: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    val bgColor = if (detail.isLive) UnmutePurpleMist else Color.White
    val borderColor = if (detail.isLive) Color(0xFFCFC2FF) else UnmuteBorder

    Surface(
        shape = shape,
        color = bgColor,
        shadowElevation = if (detail.isLive) 0.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, shape),
    ) {
        Column(
            Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (detail.isLive) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LiveBadgePill()
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "SESI SEDANG BERLANGSUNG",
                        color = UnmuteMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                    )
                }
            } else {
                Text(
                    "Mulai sesi live",
                    color = UnmuteInk,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    "Suaramu akan diubah jadi caption live untuk mahasiswa di kelas ini.",
                    color = UnmuteMuted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            }

            Button(
                onClick = onStartSession,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = UnmutePurple,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Icon(Icons.Outlined.Mic, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (detail.isLive) "Lanjutkan Sesi Live" else "Mulai Sesi",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun StudentLiveSessionCard(
    onJoinLiveSession: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(UnmutePurpleMist)
            .border(1.dp, Color(0xFFCFC2FF), shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LiveBadgePill()
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "SESI SEDANG BERLANGSUNG",
                color = UnmuteMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
            )
            Text(
                "Dosen sedang mengajar sekarang",
                color = UnmuteInk,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        Button(
            onClick = onJoinLiveSession,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = UnmutePurple,
                contentColor = Color.White,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
            Text("Masuk Sesi Live", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StudentNoSessionCard() {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(1.dp, UnmuteBorder, shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("Belum ada sesi live", color = UnmuteInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(
            "Saat dosen memulai sesi, tombol Masuk Sesi Live akan muncul di sini.",
            color = UnmuteMuted,
            fontSize = 13.sp,
            lineHeight = 19.sp,
        )
    }
}

@Composable
private fun LiveBadgePill() {
    Row(
        Modifier
            .clip(CircleShape)
            .background(LiveRed)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Sensors, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            "LIVE",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp,
        )
    }
}

@Composable
private fun SessionHistoryCard(
    session: ClassroomSessionItem,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.White,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, UnmuteBorder, shape),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    session.title,
                    color = UnmuteInk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    formatSessionMeta(session.startedAt, session.endedAt),
                    color = UnmuteMuted,
                    fontSize = 13.sp,
                )
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(UnmuteGreenSoft)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = UnmuteGreen,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Lihat catatan",
                        color = UnmuteGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = UnmuteMuted,
            )
        }
    }
}

private val sessionDateFormatter =
    DateTimeFormatter.ofPattern("EEE, d MMM yyyy · HH:mm", Locale.forLanguageTag("id-ID"))

private fun formatSessionMeta(startedAt: String, endedAt: String?): String =
    runCatching {
        val start = Instant.parse(startedAt)
        val dateText = start.atZone(ZoneId.systemDefault()).format(sessionDateFormatter)
        val durationMin = endedAt?.let {
            runCatching { Duration.between(start, Instant.parse(it)).toMinutes().coerceAtLeast(1) }.getOrNull()
        }
        if (durationMin != null) "$dateText · $durationMin mnt" else dateText
    }.getOrDefault(startedAt)

private fun copyJoinCode(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("Kode Kelas Unmute", text))
}