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
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unmute.app.data.repository.CaptionPreferences
import com.unmute.app.data.repository.SharedPrefsActiveLiveSessionStore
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class CaptionPalette(
    val background: Brush,
    val card: Color,
    val cardBorder: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val chipBorder: Color,
    val liveText: Color,
)

private val LightPalette = CaptionPalette(
    background = Brush.verticalGradient(listOf(UnmuteLavenderTop, UnmuteLavenderBottom, Color.White)),
    card = Color.White,
    cardBorder = UnmuteBorder,
    text = UnmuteInk,
    muted = UnmuteMuted,
    accent = UnmutePurple,
    chipBorder = UnmuteBorder,
    liveText = UnmutePurple.copy(alpha = 0.55f),
)

private val ContrastPalette = CaptionPalette(
    background = SolidColor(Color.Black),
    card = Color.Black,
    cardBorder = Color.White,
    text = Color.White,
    muted = Color(0xFFD6D6D6),
    accent = ContrastYellow,
    chipBorder = Color.White,
    liveText = ContrastYellow,
)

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
                activeSessionStore = SharedPrefsActiveLiveSessionStore(context),
            )
        }
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (state.phase) {
        SessionPhase.ENDED -> SessionEndedContent(
            title = state.title,
            subtitle = state.subtitle,
            captionCount = state.captions.size,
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

        else -> LiveContent(
            state = state,
            onBack = onBack,
            onDecreaseFont = viewModel::decreaseFont,
            onIncreaseFont = viewModel::increaseFont,
            onToggleContrast = viewModel::toggleHighContrast,
            onDraftChange = viewModel::onQuestionChange,
            onSend = viewModel::submitQuestion,
            onMessageShown = viewModel::onQuestionMessageShown,
            onOpenMyQuestions = viewModel::openMyQuestions,
        )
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

@Composable
private fun LiveContent(
    state: CaptionLiveUiState,
    onBack: () -> Unit,
    onDecreaseFont: () -> Unit,
    onIncreaseFont: () -> Unit,
    onToggleContrast: () -> Unit,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onMessageShown: () -> Unit,
    onOpenMyQuestions: () -> Unit,
) {
    val palette = if (state.highContrast) ContrastPalette else LightPalette
    LightStatusBarIcons(enabled = !state.highContrast)

    LaunchedEffect(state.questionMessage) {
        if (state.questionMessage != null) {
            delay(TOAST_DURATION_MS)
            onMessageShown()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        CaptionHeader(
            title = state.title,
            subtitle = state.subtitle,
            isLoading = state.phase == SessionPhase.LOADING,
            palette = palette,
            highContrast = state.highContrast,
            onBack = onBack,
        )

        CaptionControls(
            fontSizeSp = state.fontSizeSp,
            canDecrease = state.canDecreaseFont,
            canIncrease = state.canIncreaseFont,
            highContrast = state.highContrast,
            palette = palette,
            onDecrease = onDecreaseFont,
            onIncrease = onIncreaseFont,
            onToggleContrast = onToggleContrast,
        )

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            CaptionCard(state = state, palette = palette)

            androidx.compose.animation.AnimatedVisibility(
                visible = state.questionMessage != null,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp),
            ) {
                state.questionMessage?.let { QuestionToast(it) }
            }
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
                    onClick = onOpenMyQuestions,
                )
            }
        }

        QuestionInputBar(
            draft = state.questionDraft,
            canSend = state.canSendQuestion,
            isSending = state.isSendingQuestion,
            enabled = state.phase == SessionPhase.LIVE,
            palette = palette,
            highContrast = state.highContrast,
            onDraftChange = onDraftChange,
            onSend = onSend,
        )
    }
}

@Composable
private fun CaptionHeader(
    title: String,
    subtitle: String,
    isLoading: Boolean,
    palette: CaptionPalette,
    highContrast: Boolean,
    onBack: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UnmuteBackButton(onBack = onBack, tint = palette.text)
        Column(Modifier.weight(1f)) {
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    color = palette.muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                title.ifBlank { if (isLoading) "Memuat sesi…" else "Sesi Live" },
                color = palette.text,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 22.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        LiveBadge(highContrast = highContrast)
    }
}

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

@Composable
private fun CaptionControls(
    fontSizeSp: Int,
    canDecrease: Boolean,
    canIncrease: Boolean,
    highContrast: Boolean,
    palette: CaptionPalette,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onToggleContrast: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FontButton("A−", "Perkecil huruf", canDecrease, highContrast, palette, onDecrease)
        Spacer(Modifier.width(6.dp))
        FontButton("A+", "Perbesar huruf", canIncrease, highContrast, palette, onIncrease)
        Spacer(Modifier.width(10.dp))
        Text("$fontSizeSp sp", color = palette.muted, fontSize = 12.sp)
        Spacer(Modifier.weight(1f))
        Surface(
            onClick = onToggleContrast,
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

@Composable
private fun FontButton(
    label: String,
    description: String,
    enabled: Boolean,
    highContrast: Boolean,
    palette: CaptionPalette,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        border = if (highContrast) BorderStroke(1.dp, palette.chipBorder) else null,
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

@Composable
private fun CaptionCard(state: CaptionLiveUiState, palette: CaptionPalette) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier
            .fillMaxSize()
            .padding(bottom = 10.dp)
            .clip(shape)
            .background(palette.card)
            .border(if (state.highContrast) 2.dp else 1.dp, palette.cardBorder, shape),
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

@Composable
private fun CaptionParagraph(paragraph: CaptionParagraphText, fontSizeSp: Int, palette: CaptionPalette) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val liveColor = palette.liveText
    val text = remember(paragraph, liveColor) {
        buildAnnotatedString {
            append(paragraph.finalText)
            withStyle(SpanStyle(color = liveColor)) { append(paragraph.liveText) }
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
                .padding(horizontal = 18.dp)
                .padding(top = 28.dp, bottom = 22.dp),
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
                color = if (palette == ContrastPalette) ContrastYellow else Color.White,
                contentColor = if (palette == ContrastPalette) Color.Black else UnmuteInk,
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

@Composable
private fun QuestionToast(message: QuestionMessage) {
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

@Composable
private fun QuestionInputBar(
    draft: String,
    canSend: Boolean,
    isSending: Boolean,
    enabled: Boolean,
    palette: CaptionPalette,
    highContrast: Boolean,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
) {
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
            .background(if (highContrast) Color.Black else Color.White)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = draft,
            onValueChange = onDraftChange,
            enabled = enabled,
            maxLines = 3,
            textStyle = TextStyle(color = palette.text, fontSize = 14.sp),
            cursorBrush = SolidColor(palette.accent),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Send,
            ),
            keyboardActions = KeyboardActions(onSend = { if (canSend) onSend() }),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 44.dp)
                .semantics { contentDescription = "Kolom pertanyaan" },
            decorationBox = { inner ->
                Box(
                    Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .border(
                            width = if (draft.isNotEmpty() && !highContrast) 1.5.dp else 1.dp,
                            color = when {
                                highContrast -> Color.White
                                draft.isNotEmpty() -> UnmutePurple
                                else -> UnmuteBorder
                            },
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
            onClick = onSend,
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
            if (isSending) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = sendContent)
            } else {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text("Kirim", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SessionNotFoundContent(onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(LightPalette.background)
            .statusBarsPadding(),
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            UnmuteBackButton(onBack = onBack)
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(UnmutePurpleSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.SearchOff, contentDescription = null, tint = UnmutePurple)
            }
            Spacer(Modifier.height(16.dp))
            Text("Sesi tidak ditemukan", color = UnmuteInk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Sesi ini mungkin sudah dihapus atau belum dimulai dosen.",
                color = UnmuteMuted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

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
