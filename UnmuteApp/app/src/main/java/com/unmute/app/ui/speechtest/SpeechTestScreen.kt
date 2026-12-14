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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.unmute.app.data.repository.CaptionWriteRepository
import com.unmute.app.data.repository.TEST_SESSION_ID
import com.unmute.app.speech.SpeechCaptioner
import com.unmute.app.ui.components.UnmuteBackButton
import kotlinx.coroutines.launch

@Composable
fun SpeechTestScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val repository = remember { CaptionWriteRepository() }

    val alreadyAllowed = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    var hasPermission by remember { mutableStateOf(alreadyAllowed) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }

    val available = remember { SpeechRecognizer.isRecognitionAvailable(context) }
    var listening by remember { mutableStateOf(false) }
    var preparing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Siap") }
    var partial by remember { mutableStateOf("") }
    val sentences = remember { mutableStateListOf<String>() }
    var nextSeq by remember { mutableStateOf(1L) }
    var sentCount by remember { mutableStateOf(0) }
    var errorMessage by remember { mutableStateOf("") }

    fun saveSentence(text: String) {
        sentences.add(text)
        partial = ""
        val seq = nextSeq
        nextSeq = nextSeq + 1
        scope.launch {
            try {
                repository.addCaption(TEST_SESSION_ID, seq, text)
                sentCount = sentCount + 1
            } catch (e: Exception) {
                errorMessage = "Caption gagal terkirim: " + e.message
            }
        }
    }

    val captioner = remember {
        SpeechCaptioner(
            context = context,
            onPartial = { text -> partial = text },
            onSentence = { text -> saveSentence(text) },
            onStatus = { text -> status = text },
        )
    }

    fun startListening() {
        preparing = true
        errorMessage = ""
        scope.launch {
            try {
                nextSeq = repository.lastSeq(TEST_SESSION_ID) + 1
                captioner.start()
                listening = true
            } catch (e: Exception) {
                errorMessage = "Gagal terhubung ke Firestore: " + e.message
            }
            preparing = false
        }
    }

    fun stopListening() {
        captioner.stop()
        listening = false
    }

    fun resetSession() {
        preparing = true
        errorMessage = ""
        scope.launch {
            try {
                repository.resetSession(TEST_SESSION_ID)
                sentences.clear()
                partial = ""
                sentCount = 0
                nextSeq = 1
            } catch (e: Exception) {
                errorMessage = "Gagal mereset sesi: " + e.message
            }
            preparing = false
        }
    }

    fun onMainButtonClick() {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else if (listening) {
            stopListening()
        } else {
            startListening()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            captioner.release()
        }
    }

    DisposableEffect(listening) {
        view.keepScreenOn = listening
        onDispose {
            view.keepScreenOn = false
        }
    }

    var statusText = "Status: $status"
    if (!available) {
        statusText = "HP ini tidak punya layanan pengenal suara"
    }

    var buttonText = "Mulai Dengarkan"
    if (!hasPermission) {
        buttonText = "Izinkan Mikrofon"
    } else if (preparing) {
        buttonText = "Menyiapkan..."
    } else if (listening) {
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
            "Terkirim ke sesi \"$TEST_SESSION_ID\": $sentCount kalimat",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (errorMessage.isNotEmpty()) {
            Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { onMainButtonClick() },
            enabled = available && !preparing,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(buttonText)
        }

        OutlinedButton(
            onClick = { resetSession() },
            enabled = !listening && !preparing,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Reset Sesi Tes")
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

        CaptionParagraph(
            sentences = sentences,
            partial = partial,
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
