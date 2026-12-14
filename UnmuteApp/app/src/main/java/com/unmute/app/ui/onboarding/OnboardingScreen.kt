package com.unmute.app.ui.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unmute.app.R
import kotlinx.coroutines.launch

private val OnboardingGradientTop = Color(0xFFE7E0FF)
private val OnboardingGradientMid = Color(0xFFF2EEFF)
private val OnboardingGradientBottom = Color(0xFFFAF9FF)
private val OnboardingInk = Color(0xFF241C3D)
private val OnboardingMuted = Color(0xFF5E557D)
private val OnboardingPurple = Color(0xFF7860E8)
private val OnboardingPurpleShadow = Color(0x4D7860E8)
private val OnboardingDotInactive = Color(0xFFC9BFF0)

private data class OnboardingPage(
    @param:DrawableRes val illustrationRes: Int,
    val illustrationDescription: String,
    val title: String,
    val description: String,
)

private val onboardingPages = listOf(
    OnboardingPage(
        illustrationRes = R.drawable.ill_onboarding_live_captions,
        illustrationDescription = "Ilustrasi teks caption langsung di layar ponsel",
        title = "Baca setiap kuliah,\nsecara langsung",
        description = "Ucapan dosen langsung tampil di layar saat berbicara, dalam teks besar yang nyaman dan ukurannya bisa diatur.",
    ),
    OnboardingPage(
        illustrationRes = R.drawable.ill_onboarding_ask_text,
        illustrationDescription = "Ilustrasi mengirim pertanyaan lewat teks kepada dosen",
        title = "Bertanya tanpa\nangkat tangan",
        description = "Ketik pertanyaanmu kapan saja. Dosen akan melihat dan menjawabnya secara lisan, lalu jawabannya langsung muncul di teks caption.",
    ),
    OnboardingPage(
        illustrationRes = R.drawable.ill_onboarding_ai_notes,
        illustrationDescription = "Ilustrasi catatan kuliah dan ringkasan AI setelah kelas",
        title = "Catatan siap setelah kelas",
        description = "Dapatkan ringkasan AI, istilah penting, dan transkrip lengkap yang bisa dicari untuk setiap kuliah. Selalu cocokkan dengan transkripnya.",
    ),
)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })
    val scope = rememberCoroutineScope()
    val currentPage = pagerState.currentPage
    val isFirstPage = currentPage == 0
    val isLastPage = currentPage == onboardingPages.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to OnboardingGradientTop,
                    0.24f to OnboardingGradientMid,
                    0.51f to OnboardingGradientBottom,
                    1.0f to OnboardingGradientBottom,
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 20.dp, bottom = 32.dp),
    ) {
        OnboardingTopBar(
            isFirstPage = isFirstPage,
            showSkip = !isLastPage,
            onBack = {
                scope.launch {
                    pagerState.animateScrollToPage((currentPage - 1).coerceAtLeast(0))
                }
            },
            onSkip = onFinished,
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { pageIndex ->
            OnboardingPageContent(
                page = onboardingPages[pageIndex],
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
            )
        }

        StepIndicator(
            pageCount = onboardingPages.size,
            currentPage = currentPage,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 22.dp),
        )

        Button(
            onClick = {
                if (isLastPage) {
                    onFinished()
                } else {
                    scope.launch {
                        pagerState.animateScrollToPage(currentPage + 1)
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(52.dp)
                .shadow(
                    elevation = 8.dp,
                    shape = RoundedCornerShape(16.dp),
                    ambientColor = OnboardingPurpleShadow,
                    spotColor = OnboardingPurpleShadow,
                ),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = OnboardingPurple,
                contentColor = Color.White,
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp,
            ),
        ) {
            Text(
                text = if (isLastPage) "Mulai" else "Lanjut",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 19.sp,
            )
        }
    }
}

@Composable
private fun OnboardingTopBar(
    isFirstPage: Boolean,
    showSkip: Boolean,
    onBack: () -> Unit,
    onSkip: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (isFirstPage) {
            Image(
                painter = painterResource(id = R.drawable.ic_unmute_logo),
                contentDescription = "Logo Unmute",
                modifier = Modifier.size(36.dp),
            )
        } else {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Kembali",
                    tint = OnboardingInk,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        if (showSkip) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onSkip)
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Lewati",
                    color = OnboardingInk,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 19.sp,
                )
            }
        } else {
            Spacer(modifier = Modifier.width(48.dp))
        }
    }
}

@Composable
private fun OnboardingPageContent(
    page: OnboardingPage,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = page.illustrationRes),
                contentDescription = page.illustrationDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .aspectRatio(320f / 260f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = page.title,
                color = OnboardingInk,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 34.sp,
                letterSpacing = (-0.6).sp,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = page.description,
                color = OnboardingMuted,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                lineHeight = 24.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun StepIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.semantics {
            contentDescription = "Langkah ${currentPage + 1} dari $pageCount"
        },
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { index ->
            val isActive = index == currentPage
            val dotWidth by animateDpAsState(
                targetValue = if (isActive) 28.dp else 8.dp,
                animationSpec = tween(durationMillis = 220),
                label = "onboardingDotWidth",
            )
            Box(
                modifier = Modifier
                    .width(dotWidth)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isActive) OnboardingPurple else OnboardingDotInactive),
            )
        }
    }
}
