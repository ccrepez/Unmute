package com.unmute.app.ui.home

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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unmute.app.data.model.ClassroomSummary
import com.unmute.app.data.repository.CurrentUserStore
import com.unmute.app.ui.auth.AccountStatusCard
import com.unmute.app.ui.theme.LiveRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onLogin: () -> Unit,
    onCreateClassroom: () -> Unit,
    onJoinClassroom: () -> Unit,
    onOpenClassroom: (String) -> Unit,
    viewModel: HomeViewModel = viewModel(),
) {
    val profile by CurrentUserStore.profile.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(profile?.id) {
        if (profile != null) {
            viewModel.load()
        } else {
            viewModel.clear()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (profile != null) {
            viewModel.load()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Unmute") },
                actions = {
                    if (profile != null) {
                        IconButton(onClick = viewModel::load, enabled = !state.isLoading) {
                            Icon(Icons.Default.Refresh, contentDescription = "Muat ulang")
                        }
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                AccountStatusCard(onLogin = onLogin)
            }

            val currentUser = profile
            if (currentUser == null) {
                item {
                    Text(
                        "Masuk atau daftar terlebih dahulu untuk melihat daftar kelasmu.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                item {
                    if (currentUser.isLecturer) {
                        Button(onClick = onCreateClassroom, modifier = Modifier.fillMaxWidth()) {
                            Text("Buat Kelas")
                        }
                    } else {
                        Button(onClick = onJoinClassroom, modifier = Modifier.fillMaxWidth()) {
                            Text("Gabung Kelas")
                        }
                    }
                }

                item {
                    Text(
                        if (currentUser.isLecturer) "Kelas yang Kamu Ajar" else "Kelas yang Kamu Ikuti",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                when {
                    state.isLoading && state.classrooms.isEmpty() -> {
                        item {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    state.error != null -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    state.error!!,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Button(onClick = viewModel::load) { Text("Coba Lagi") }
                            }
                        }
                    }

                    state.classrooms.isEmpty() -> {
                        item {
                            Text(
                                if (currentUser.isLecturer) {
                                    "Belum ada kelas. Tekan Buat Kelas untuk memulai."
                                } else {
                                    "Belum tergabung di kelas mana pun. Tekan Gabung Kelas lalu masukkan kode dari dosen."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    else -> {
                        items(state.classrooms, key = { it.id }) { classroom ->
                            ClassroomCard(
                                classroom = classroom,
                                onClick = { onOpenClassroom(classroom.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassroomCard(
    classroom: ClassroomSummary,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    classroom.courseCode,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.weight(1f))
                if (classroom.isLive) {
                    LiveBadge()
                }
            }
            Text(classroom.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "Dosen: ${classroom.lecturerName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LiveBadge() {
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