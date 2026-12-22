package com.unmute.app.ui.speechtest

import android.Manifest
import android.content.pm.PackageManager
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unmute.app.data.repository.TEST_SESSION_ID
import com.unmute.app.ui.components.UnmuteBackButton
import com.unmute.app.viewmodel.SpeechTestViewModel

@Composable
fun SpeechTestScreen(onBack: () -> Unit, viewModel: SpeechTestViewModel = viewModel()) {
    val context = LocalContext.current
    val view = LocalView.current
    val state = viewModel.uiState

    val alreadyAllowed = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    var hasPermission by remember { mutableStateOf(alreadyAllowed) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }

    val available = remember { SpeechRecognizer.isRecognitionAvailable(context) }

    fun onMainButtonClick() {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else if (state.listening) {
            viewModel.stopListening()
        } else {
            viewModel.startListening()
        }
    }

    DisposableEffect(state.listening) {
        view.keepScreenOn = state.listening
        onDispose {
            view.keepScreenOn = false
        }
    }

    var statusText = "Status: ${state.status}"
    if (!available) {
        statusText = "HP ini tidak punya layanan pengenal suara"
    }

    var buttonText = "Mulai Dengarkan"
    if (!hasPermission) {
        buttonText = "Izinkan Mikrofon"
    } else if (state.preparing) {
        buttonText = "Menyiapkan..."
    } else if (state.listening) {
        buttonText = "Berhenti"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            UnmuteBackButton(onBack = onBack)
            Text("Tes Pengenal Suara", style = MaterialTheme.typography.headlineSmall)
        }
        Text(statusText, style = MaterialTheme.typography.bodyMedium)
        Text(
            "Terkirim ke sesi \"$TEST_SESSION_ID\": ${state.sentCount} kalimat",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.errorMessage.isNotEmpty()) {
            Text(state.errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { onMainButtonClick() },
            enabled = available && !state.preparing,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(buttonText)
        }

        OutlinedButton(
            onClick = { viewModel.resetSession() },
            enabled = !state.listening && !state.preparing,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Reset Sesi Tes")
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

        CaptionParagraph(
            sentences = state.sentences,
            partial = state.partial,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun CaptionParagraph(sentences: List<String>, partial: String, modifier: Modifier) {
    val fadedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
    val finalText = sentences.joinToString(" ")

    val paragraph = buildAnnotatedString {
        append(finalText)
        if (partial.isNotEmpty()) {
            if (finalText.isNotEmpty()) {
                append(" ")
            }
            withStyle(SpanStyle(color = fadedColor)) {
                append(partial)
            }
        }
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(paragraph.text) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Text(
        text = paragraph,
        fontSize = 20.sp,
        lineHeight = 30.sp,
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState),
    )
}
