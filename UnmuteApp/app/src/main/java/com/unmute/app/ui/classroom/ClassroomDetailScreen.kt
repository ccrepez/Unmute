package com.unmute.app.ui.classroom

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unmute.app.data.model.ClassroomDetail
import com.unmute.app.data.model.ClassroomSessionItem
import com.unmute.app.data.repository.CurrentUserStore
import com.unmute.app.ui.theme.LiveRed
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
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

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.load()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                title = { Text(state.detail?.name ?: "Detail Kelas", maxLines = 1) },
                actions = {
                    IconButton(onClick = viewModel::load, enabled = !state.isLoading) {
                        Icon(Icons.Default.Refresh, contentDescription = "Muat ulang")
                    }
                },
            )
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                state.isLoading && state.detail == null -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }

                state.error != null && state.detail == null -> {
                    Column(
                        Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.error)
                        Button(onClick = viewModel::load) { Text("Coba Lagi") }
                    }
                }

                state.detail != null -> {
                    val detail = state.detail!!
                    val isLecturer = profile?.isLecturer == true

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                                Button(
                                    onClick = { onStartSession(detail.id, detail.name) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(if (detail.isLive) "Lanjutkan Sesi Live" else "Mulai Sesi")
                                }
                            } else if (detail.liveSessionId != null) {
                                Button(
                                    onClick = { onJoinLiveSession(detail.liveSessionId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = LiveRed),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Masuk Sesi Live")
                                }
                            } else {
                                Text(
                                    "Belum ada sesi live saat ini.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        item {
                            Text("Riwayat Sesi", style = MaterialTheme.typography.titleMedium)
                        }

                        if (detail.sessions.isEmpty()) {
                            item {
                                Text(
                                    "Belum ada riwayat sesi yang selesai.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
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
}

@Composable
private fun ClassroomInfoCard(
    detail: ClassroomDetail,
    copied: Boolean,
    onCopyCode: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (detail.courseCode.isNotBlank()) {
                    Text(
                        detail.courseCode,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (detail.isLive) {
                    Text(
                        "LIVE",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .background(LiveRed, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text(detail.name, style = MaterialTheme.typography.headlineSmall)
            Text("Dosen: ${detail.lecturerName}", style = MaterialTheme.typography.bodyMedium)
            Text("${detail.memberCount} mahasiswa", style = MaterialTheme.typography.bodyMedium)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Kode Gabung: ",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    detail.joinCode,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                    ),
                )
                Spacer(Modifier.width(12.dp))
                OutlinedButton(onClick = onCopyCode) {
                    Text(if (copied) "Tersalin" else "Salin")
                }
            }
        }
    }
}

@Composable
private fun SessionHistoryCard(
    session: ClassroomSessionItem,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(session.title, style = MaterialTheme.typography.titleMedium)
            Text(
                formatSessionDate(session.startedAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val sessionDateFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))

private fun formatSessionDate(isoDate: String): String =
    runCatching {
        Instant.parse(isoDate).atZone(ZoneId.systemDefault()).format(sessionDateFormatter)
    }.getOrDefault(isoDate)

private fun copyJoinCode(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("Kode Kelas Unmute", text))
}