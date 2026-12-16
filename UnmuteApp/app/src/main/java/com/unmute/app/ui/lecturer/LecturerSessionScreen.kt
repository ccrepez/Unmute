package com.unmute.app.ui.lecturer

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unmute.app.ui.caption.SessionEndedContent
import com.unmute.app.ui.components.UnmuteBackButton
import com.unmute.app.ui.questions.QuestionInbox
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
import com.unmute.app.ui.theme.UnmutePurpleSoft
import com.unmute.app.viewmodel.LecturerSessionUiState
import com.unmute.app.viewmodel.LecturerSessionViewModel
import com.unmute.app.viewmodel.QuestionInboxViewModel

@Composable
fun LecturerSessionScreen(
    classroomId: String,
    classroomName: String,
    onBack: () -> Unit,
    onOpenNotes: (sessionId: String) -> Unit,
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

    if (state.ended) {
        SessionEndedContent(
            title = state.sessionTitle,
            subtitle = classroomName,
            captionCount = state.sentCount,
            onOpenNotes = { onOpenNotes(state.sessionId) },
            onBack = onBack,
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(UnmuteLavenderTop, UnmuteLavenderBottom, Color.White)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        if (state.starting) {
            StartingContent()
        } else if (state.sessionId.isEmpty()) {
            StartErrorContent(
                errorMessage = state.errorMessage,
                onRetry = { viewModel.startSession() },
                onBack = onBack,
            )
        } else {
            LiveContent(
                state = state,
                classroomName = classroomName,
                hasPermission = hasPermission,
                onMicButtonClick = { onMicButtonClick() },
                onEndSession = { viewModel.endSession() },
                onFinishAnswer = { onFinish -> viewModel.finishAnswerAfterSentence(onFinish) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun StartingContent() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(color = UnmutePurple)
        Spacer(modifier = Modifier.height(12.dp))
        Text("Menyiapkan sesi...", color = UnmuteMuted, fontSize = 15.sp)
    }
}

@Composable
fun StartErrorContent(errorMessage: String, onRetry: () -> Unit, onBack: () -> Unit) {
    UnmuteBackButton(onBack = onBack)
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Sesi gagal dimulai", color = UnmuteInk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(errorMessage, color = UnmuteMuted, fontSize = 14.sp, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = UnmutePurple),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text("Coba Lagi", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun LiveContent(
    state: LecturerSessionUiState,
    classroomName: String,
    hasPermission: Boolean,
    onMicButtonClick: () -> Unit,
    onEndSession: () -> Unit,
    onFinishAnswer: (() -> Unit) -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val questionViewModel: QuestionInboxViewModel = viewModel(key = "questions-${state.sessionId}") {
        QuestionInboxViewModel(state.sessionId)
    }
    val questionState by questionViewModel.uiState.collectAsStateWithLifecycle()
    val answering = questionState.answering
    val available = remember { SpeechRecognizer.isRecognitionAvailable(context) }
    var showEndDialog by remember { mutableStateOf(false) }

    if (showEndDialog) {
        EndSessionDialog(
            onConfirm = {
                showEndDialog = false
                if (answering != null) {
                    questionViewModel.finishAnswering(answering.id)
                }
                onEndSession()
            },
            onDismiss = { showEndDialog = false },
        )
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            classroomName,
            color = UnmuteInk,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        QuestionInbox(sessionId = state.sessionId, viewModel = questionViewModel)
        Spacer(modifier = Modifier.width(8.dp))
        LiveBadge()
    }
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        state.sessionTitle,
        color = UnmuteInk,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
    )
    Spacer(modifier = Modifier.height(14.dp))

    MicChip(
        listening = state.listening,
        hasPermission = hasPermission,
        enabled = available && !state.ending,
        onClick = onMicButtonClick,
    )

    if (!available) {
        Spacer(modifier = Modifier.height(8.dp))
        Text("HP ini tidak punya layanan pengenal suara", color = LiveRed, fontSize = 13.sp)
    } else if (state.errorMessage.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(state.errorMessage, color = LiveRed, fontSize = 13.sp)
    } else if (state.listening && state.status != "Mendengarkan...") {
        Spacer(modifier = Modifier.height(8.dp))
        Text(state.status, color = UnmuteMuted, fontSize = 13.sp)
    }

    if (answering != null) {
        Spacer(modifier = Modifier.height(14.dp))
        AnsweringBanner(
            questionText = answering.text,
            saving = state.savingAnswer,
            onFinish = { onFinishAnswer { questionViewModel.finishAnswering(answering.id) } },
        )
    }

    Spacer(modifier = Modifier.height(14.dp))

    CaptionCard(
        sentences = state.sentences,
        partial = state.partial,
        modifier = modifier,
    )

    Spacer(modifier = Modifier.height(14.dp))

    var endButtonText = "Akhiri Sesi"
    if (state.ending) {
        endButtonText = "Mengakhiri sesi..."
    }
    Button(
        onClick = { showEndDialog = true },
        enabled = !state.ending,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = LiveRed),
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(endButtonText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun AnsweringBanner(questionText: String, saving: Boolean, onFinish: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(UnmutePurpleSoft)
            .border(1.dp, UnmutePurple, shape)
            .padding(14.dp),
    ) {
        Text(
            "SEDANG MENJAWAB",
            color = UnmutePurple,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(questionText, color = UnmuteInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(4.dp))
        Text("Ucapanmu sekarang disimpan sebagai jawaban pertanyaan ini.", color = UnmuteMuted, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(10.dp))
        var buttonText = "Selesai menjawab"
        if (saving) {
            buttonText = "Menyimpan jawaban..."
        }
        Button(
            onClick = onFinish,
            enabled = !saving,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = UnmutePurple),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(buttonText, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun LiveBadge() {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(LiveRed)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("LIVE", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
    }
}

@Composable
fun MicChip(listening: Boolean, hasPermission: Boolean, enabled: Boolean, onClick: () -> Unit) {
    var text = "Mulai Rekam"
    var icon = Icons.Filled.Mic
    var background = UnmutePurpleSoft
    var color = UnmutePurple
    if (!hasPermission) {
        text = "Izinkan Mikrofon"
    } else if (listening) {
        text = "Mendengarkan"
        background = UnmuteGreenSoft
        color = UnmuteGreen
    } else {
        icon = Icons.Filled.MicOff
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = background,
        contentColor = color,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (listening) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun CaptionCard(sentences: List<String>, partial: String, modifier: Modifier) {
    val shape = RoundedCornerShape(22.dp)
    val finalText = sentences.joinToString(" ")

    val paragraph = buildAnnotatedString {
        append(finalText)
        if (partial.isNotEmpty()) {
            if (finalText.isNotEmpty()) {
                append(" ")
            }
            withStyle(SpanStyle(color = UnmutePurple.copy(alpha = 0.55f))) {
                append(partial)
            }
        }
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(paragraph.text) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(1.dp, UnmuteBorder, shape)
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Text(
            "CAPTION LIVE · DARI SUARAMU",
            color = UnmuteMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
        )
        Spacer(modifier = Modifier.height(10.dp))
        if (paragraph.text.isEmpty()) {
            Text(
                "Mulai bicara, caption akan muncul di sini.",
                color = UnmuteMuted,
                fontSize = 16.sp,
            )
        } else {
            Text(
                text = paragraph,
                color = UnmuteInk,
                fontSize = 21.sp,
                lineHeight = 32.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
            )
        }
    }
}

@Composable
fun EndSessionDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White)
                .padding(22.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(UnmuteAmberSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = UnmuteAmber)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text("Akhiri sesi ini?", color = UnmuteInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Caption akan berhenti untuk semua mahasiswa dan catatan kuliah akan disiapkan. Sesi ini tidak bisa dimulai lagi.",
                color = UnmuteMuted,
                fontSize = 14.sp,
                lineHeight = 21.sp,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LiveRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text("Akhiri Sesi", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, UnmutePurple),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text("Lanjut Mengajar", color = UnmutePurple, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
