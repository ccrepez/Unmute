package com.unmute.app.ui.caption

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unmute.app.data.repository.ActiveLiveSessionStore
import com.unmute.app.data.repository.CaptionPreferences
import com.unmute.app.ui.components.UnmuteBackButton
import com.unmute.app.ui.theme.ContrastYellow
import com.unmute.app.ui.theme.LiveRed
import com.unmute.app.ui.theme.UnmuteBorder
import com.unmute.app.ui.theme.UnmuteFaded
import com.unmute.app.ui.theme.UnmuteInk
import com.unmute.app.ui.theme.UnmuteLavenderBottom
import com.unmute.app.ui.theme.UnmuteLavenderTop
import com.unmute.app.ui.theme.UnmuteMuted
import com.unmute.app.ui.theme.UnmutePurple
import com.unmute.app.ui.theme.UnmutePurpleSoft
import com.unmute.app.ui.theme.UnmuteToast
import com.unmute.app.viewmodel.CaptionLiveUiState
import com.unmute.app.viewmodel.CaptionLiveViewModel
import com.unmute.app.viewmodel.CaptionParagraphText
import com.unmute.app.viewmodel.QuestionMessage
import com.unmute.app.viewmodel.SessionPhase
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Kumpulan warna layar caption, untuk mode biasa dan kontras tinggi. */
private data class CaptionPalette(
    val background: Brush,
    val card: Color,
    val cardBorder: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val liveText: Color,
    val isHighContrast: Boolean,
)

private val LightPalette = CaptionPalette(
    background = Brush.verticalGradient(listOf(UnmuteLavenderTop, UnmuteLavenderBottom, Color.White)),
    card = Color.White,
    cardBorder = UnmuteBorder,
    text = UnmuteInk,
    muted = UnmuteMuted,
    accent = UnmutePurple,
    liveText = UnmutePurple.copy(alpha = 0.55f),
    isHighContrast = false,
)

private val ContrastPalette = CaptionPalette(
    background = SolidColor(Color.Black),
    card = Color.Black,
    cardBorder = Color.White,
    text = Color.White,
    muted = Color(0xFFD6D6D6),
    accent = ContrastYellow,
    liveText = ContrastYellow,
    isHighContrast = true,
)

/** Layar utama caption. Memilih tampilan sesuai keadaan sesi. */
@Composable
fun CaptionLiveScreen(
    sessionId: String,
    onBack: () -> Unit,
    onOpenNotes: () -> Unit = {},
    onOpenSession: (String) -> Unit = {},
    viewModel: CaptionLiveViewModel = run {
        val context = LocalContext.current
        viewModel(key = sessionId) {
            CaptionLiveViewModel(
                sessionId,
                preferences = CaptionPreferences(context),
                activeSessionStore = ActiveLiveSessionStore(context),
            )
        }
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (state.phase) {
        SessionPhase.ENDED -> SessionEndedContent(
            title = state.title,
            onOpenNotes = onOpenNotes,
            onBack = onBack,
        )

        SessionPhase.NOT_FOUND -> SessionNotFoundContent(onBack = onBack)

        SessionPhase.BLOCKED -> {
            val active = state.blockedBy
            SessionConflictContent(
                activeClassroomName = active?.classroomName.orEmpty(),
                onContinueActive = { active?.let { onOpenSession(it.sessionId) } },
                onSwitchHere = viewModel::switchToThisSession,
                onBack = onBack,
            )
        }

        else -> LiveContent(state, viewModel, onBack)
    }

    if (state.showMyQuestions && state.phase != SessionPhase.BLOCKED) {
        MyQuestionsSheet(
            questions = state.myQuestions,
            thread = state.openThread,
            onOpenThread = viewModel::openThread,
            onBackToList = viewModel::backToMyQuestions,
            onDismiss = viewModel::closeMyQuestions,
        )
    }
}

/** Isi layar saat sesi live: header, pengatur, caption, dan kolom pertanyaan. */
@Composable
private fun LiveContent(state: CaptionLiveUiState, viewModel: CaptionLiveViewModel, onBack: () -> Unit) {
    val palette = if (state.highContrast) ContrastPalette else LightPalette
    LightStatusBarIcons(enabled = !state.highContrast)

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        CaptionHeader(state, palette, onBack)
        CaptionControls(state, palette, viewModel)

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            CaptionCard(state, palette)

            QuestionToast(
                message = state.questionMessage,
                onShown = viewModel::onQuestionMessageShown,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp),
            )
        }

        if (state.myQuestions.isNotEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp),
            ) {
                MyQuestionsPill(
                    questions = state.myQuestions,
                    highContrast = state.highContrast,
                    onClick = viewModel::openMyQuestions,
                )
            }
        }

        QuestionInputBar(state, palette, viewModel)
    }
}

/** Bagian atas: tombol kembali, judul sesi, dan nama kelas. */
@Composable
private fun CaptionHeader(state: CaptionLiveUiState, palette: CaptionPalette, onBack: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UnmuteBackButton(onBack = onBack, tint = palette.text)
        Column(Modifier.weight(1f)) {
            if (state.subtitle.isNotBlank()) {
                Text(
                    state.subtitle,
                    color = palette.muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                state.title.ifBlank { if (state.phase == SessionPhase.LOADING) "Memuat sesi…" else "Sesi Live" },
                color = palette.text,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 22.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        LiveBadge(highContrast = palette.isHighContrast)
    }
}

/** Label kecil LIVE. */
@Composable
private fun LiveBadge(highContrast: Boolean) {
    val container = if (highContrast) Color.White else LiveRed
    val content = if (highContrast) Color.Black else Color.White
    Row(
        Modifier
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (highContrast) LiveRed else Color.White),
        )
        Spacer(Modifier.width(5.dp))
        Text("LIVE", color = content, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
    }
}

/** Tombol ukuran huruf dan kontras tinggi. */
@Composable
private fun CaptionControls(state: CaptionLiveUiState, palette: CaptionPalette, viewModel: CaptionLiveViewModel) {
    val highContrast = palette.isHighContrast
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FontButton("A−", "Perkecil huruf", state.canDecreaseFont, palette, viewModel::decreaseFont)
        Spacer(Modifier.width(6.dp))
        FontButton("A+", "Perbesar huruf", state.canIncreaseFont, palette, viewModel::increaseFont)
        Spacer(Modifier.width(10.dp))
        Text("${state.fontSizeSp} sp", color = palette.muted, fontSize = 12.sp)
        Spacer(Modifier.weight(1f))
        Surface(
            onClick = viewModel::toggleHighContrast,
            shape = CircleShape,
            color = if (highContrast) Color.White else Color.Transparent,
            contentColor = if (highContrast) Color.Black else palette.text,
        ) {
            Row(
                Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Contrast, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (highContrast) "Kontras tinggi: Aktif" else "Kontras tinggi",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/** Satu tombol untuk memperkecil atau memperbesar huruf. */
@Composable
private fun FontButton(
    label: String,
    description: String,
    enabled: Boolean,
    palette: CaptionPalette,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        border = if (palette.isHighContrast) BorderStroke(1.dp, palette.cardBorder) else null,
        modifier = Modifier
            .size(48.dp)
            .semantics { contentDescription = description },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                color = if (enabled) palette.text else palette.muted.copy(alpha = 0.5f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** Kotak tempat caption ditampilkan. */
@Composable
private fun CaptionCard(state: CaptionLiveUiState, palette: CaptionPalette) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier
            .fillMaxSize()
            .padding(bottom = 10.dp)
            .clip(shape)
            .background(palette.card)
            .border(if (palette.isHighContrast) 2.dp else 1.dp, palette.cardBorder, shape),
    ) {
        when {
            state.phase == SessionPhase.LOADING -> CircularProgressIndicator(
                color = palette.accent,
                modifier = Modifier.align(Alignment.Center),
            )

            state.error != null && state.paragraph.isEmpty -> EmptyCaption(
                icon = Icons.Default.ErrorOutline,
                title = "Caption gagal dimuat",
                body = state.error,
                palette = palette,
            )

            state.paragraph.isEmpty -> EmptyCaption(
                icon = Icons.Default.GraphicEq,
                title = "Menunggu dosen mulai berbicara…",
                body = "Caption akan muncul di sini begitu dosen mulai bicara.",
                palette = palette,
            )

            else -> CaptionParagraph(state.paragraph, state.fontSizeSp, palette)
        }
    }
}

/** Tampilan saat belum ada caption. */
@Composable
private fun EmptyCaption(icon: ImageVector, title: String, body: String, palette: CaptionPalette) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(palette.accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = palette.accent)
        }
        Spacer(Modifier.height(14.dp))
        Text(title, color = palette.text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(body, color = palette.muted, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

/** Menampilkan caption sebagai satu paragraf yang menggulir otomatis. */
@Composable
private fun CaptionParagraph(paragraph: CaptionParagraphText, fontSizeSp: Int, palette: CaptionPalette) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val text = remember(paragraph, palette) {
        buildAnnotatedString {
            append(paragraph.finalText)
            withStyle(SpanStyle(color = palette.liveText)) { append(paragraph.liveText) }
        }
    }
    val isFollowing by remember { derivedStateOf { scrollState.value <= FOLLOW_THRESHOLD_PX } }

    LaunchedEffect(paragraph, fontSizeSp) {
        if (isFollowing) scrollState.animateScrollTo(0)
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState, reverseScrolling = true)
                .padding(start = 18.dp, top = 28.dp, end = 18.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Text(
                text,
                color = palette.text,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.45).sp,
                fontWeight = FontWeight.Medium,
            )
        }

        Box(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(Brush.verticalGradient(listOf(palette.card, palette.card.copy(alpha = 0f)))),
        )

        AnimatedVisibility(
            visible = !isFollowing,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
        ) {
            Surface(
                onClick = { scope.launch { scrollState.animateScrollTo(0) } },
                shape = CircleShape,
                color = if (palette.isHighContrast) ContrastYellow else Color.White,
                contentColor = if (palette.isHighContrast) Color.Black else UnmuteInk,
                shadowElevation = 6.dp,
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Kembali ke live", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** Pesan singkat berhasil atau gagal mengirim pertanyaan. */
@Composable
private fun QuestionToast(message: QuestionMessage?, onShown: () -> Unit, modifier: Modifier) {
    LaunchedEffect(message) {
        if (message != null) {
            delay(TOAST_DURATION_MS)
            onShown()
        }
    }

    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier,
    ) {
        if (message != null) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (message.isError) LiveRed else UnmuteToast)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (message.isError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(message.text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

/** Kolom ketik dan tombol kirim pertanyaan. */
@Composable
private fun QuestionInputBar(state: CaptionLiveUiState, palette: CaptionPalette, viewModel: CaptionLiveViewModel) {
    val draft = state.questionDraft
    val canSend = state.canSendQuestion
    val highContrast = palette.isHighContrast
    val isTyping = draft.isNotEmpty() && !highContrast
    val sendColor by animateColorAsState(
        when {
            highContrast -> if (canSend) ContrastYellow else Color(0xFF2B2B2B)
            canSend -> UnmutePurple
            else -> UnmutePurpleSoft
        },
        label = "sendColor",
    )
    val sendContent = when {
        highContrast -> if (canSend) Color.Black else Color.White
        canSend -> Color.White
        else -> UnmutePurple.copy(alpha = 0.7f)
    }

    Row(
        Modifier
            .fillMaxWidth()
            .background(palette.card)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = draft,
            onValueChange = viewModel::onQuestionChange,
            enabled = state.phase == SessionPhase.LIVE,
            maxLines = 3,
            textStyle = TextStyle(color = palette.text, fontSize = 14.sp),
            cursorBrush = SolidColor(palette.accent),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Send,
            ),
            keyboardActions = KeyboardActions(onSend = { if (canSend) viewModel.submitQuestion() }),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 44.dp)
                .semantics { contentDescription = "Kolom pertanyaan" },
            decorationBox = { inner ->
                Box(
                    Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .border(
                            width = if (isTyping) 1.5.dp else 1.dp,
                            color = if (isTyping) UnmutePurple else palette.cardBorder,
                            shape = RoundedCornerShape(22.dp),
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (draft.isEmpty()) {
                        Text(
                            "Tanya dosen tanpa bersuara…",
                            color = if (highContrast) Color(0xFFBDBDBD) else UnmuteFaded,
                            fontSize = 14.sp,
                            maxLines = 1,
                        )
                    }
                    inner()
                }
            },
        )
        Spacer(Modifier.width(10.dp))
        Button(
            onClick = viewModel::submitQuestion,
            enabled = canSend,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            border = if (highContrast && !canSend) BorderStroke(1.dp, Color.White) else null,
            colors = ButtonDefaults.buttonColors(
                containerColor = sendColor,
                contentColor = sendContent,
                disabledContainerColor = sendColor,
                disabledContentColor = sendContent,
            ),
            modifier = Modifier.height(44.dp),
        ) {
            if (state.isSendingQuestion) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = sendContent)
            } else {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text("Kirim", fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Mengatur warna ikon status bar agar tetap terbaca. */
@Composable
private fun LightStatusBarIcons(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(enabled) {
        val window = (view.context as? android.app.Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = enabled
        onDispose { controller?.isAppearanceLightStatusBars = true }
    }
}

private const val FOLLOW_THRESHOLD_PX = 48
private const val TOAST_DURATION_MS = 2500L
