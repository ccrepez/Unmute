package com.unmute.app.ui.lecturer

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unmute.app.ui.speechtest.CaptionParagraph

@Composable
fun LecturerSessionScreen(
    classroomId: String,
    classroomName: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val application = context.applicationContext as Application
    val viewModel: LecturerSessionViewModel = viewModel(key = "lecturer-$classroomId") {
        LecturerSessionViewModel(application, classroomId, classroomName)
    }
    val state = viewModel.uiState

    val alreadyAllowed = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    var hasPermission by remember { mutableStateOf(alreadyAllowed) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        if (granted) {
            viewModel.startListening()
        }
    }

    DisposableEffect(state.listening) {
        view.keepScreenOn = state.listening
        onDispose {
            view.keepScreenOn = false
        }
    }

    fun onMicButtonClick() {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else if (state.listening) {
            viewModel.pauseListening()
        } else {
            viewModel.startListening()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        TextButton(onClick = onBack, enabled = !state.ending) {
            Text("Kembali")
        }
        Text(classroomName, style = MaterialTheme.typography.headlineSmall)

        if (state.starting) {
            StartingContent()
        } else if (state.sessionId.isEmpty()) {
            StartErrorContent(
                errorMessage = state.errorMessage,
                onRetry = { viewModel.startSession() },
            )
        } else if (state.ended) {
            EndedContent(
                sentCount = state.sentCount,
                onBack = onBack,
            )
        } else {
            LiveContent(
                state = state,
                hasPermission = hasPermission,
                onMicButtonClick = { onMicButtonClick() },
                onEndSession = { viewModel.endSession() },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun StartingContent() {
    Spacer(modifier = Modifier.height(24.dp))
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator()
        Text("Menyiapkan sesi...", modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
fun StartErrorContent(errorMessage: String, onRetry: () -> Unit) {
    Spacer(modifier = Modifier.height(12.dp))
    Text(errorMessage, color = MaterialTheme.colorScheme.error)
    Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
        Text("Coba Lagi")
    }
}

@Composable
fun EndedContent(sentCount: Int, onBack: () -> Unit) {
    Spacer(modifier = Modifier.height(12.dp))
    Text("Sesi sudah diakhiri", style = MaterialTheme.typography.titleMedium)
    Text("$sentCount kalimat terkirim ke mahasiswa.", style = MaterialTheme.typography.bodyMedium)
    Spacer(modifier = Modifier.height(12.dp))
    Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
        Text("Kembali ke Kelas")
    }
}

@Composable
fun LiveContent(
    state: LecturerSessionUiState,
    hasPermission: Boolean,
    onMicButtonClick: () -> Unit,
    onEndSession: () -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val available = remember { SpeechRecognizer.isRecognitionAvailable(context) }
    var showEndDialog by remember { mutableStateOf(false) }

    var statusText = "Status: ${state.status}"
    if (!available) {
        statusText = "HP ini tidak punya layanan pengenal suara"
    }

    var micButtonText = "Mulai Rekam"
    if (!hasPermission) {
        micButtonText = "Izinkan Mikrofon"
    } else if (state.listening) {
        micButtonText = "Jeda Rekam"
    } else if (state.sentences.isNotEmpty()) {
        micButtonText = "Lanjutkan Rekam"
    }

    var endButtonText = "Akhiri Sesi"
    if (state.ending) {
        endButtonText = "Mengakhiri sesi..."
    }

    if (showEndDialog) {
        AlertDialog(
            onDismissRequest = { showEndDialog = false },
            title = { Text("Akhiri sesi?") },
            text = { Text("Mahasiswa tidak akan menerima caption lagi setelah sesi diakhiri.") },
            confirmButton = {
                TextButton(onClick = {
                    showEndDialog = false
                    onEndSession()
                }) {
                    Text("Akhiri")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndDialog = false }) {
                    Text("Batal")
                }
            },
        )
    }

    Column(modifier = modifier) {
        Text(state.sessionTitle, style = MaterialTheme.typography.bodyMedium)
        Text(statusText, style = MaterialTheme.typography.bodyMedium)
        Text(
            "Terkirim: ${state.sentCount} kalimat",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.errorMessage.isNotEmpty()) {
            Text(state.errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onMicButtonClick,
            enabled = available && !state.ending,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(micButtonText)
        }
        OutlinedButton(
            onClick = { showEndDialog = true },
            enabled = !state.ending,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(endButtonText)
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

        CaptionParagraph(
            sentences = state.sentences,
            partial = state.partial,
            modifier = Modifier.weight(1f),
        )
    }
}
