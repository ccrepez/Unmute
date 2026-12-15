package com.unmute.app.ui.caption

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unmute.app.ui.components.UnmuteBackButton
import com.unmute.app.ui.theme.UnmuteBorder
import com.unmute.app.ui.theme.UnmuteInk
import com.unmute.app.ui.theme.UnmuteLavenderBottom
import com.unmute.app.ui.theme.UnmuteLavenderTop
import com.unmute.app.ui.theme.UnmuteMuted
import com.unmute.app.ui.theme.UnmutePurple
import com.unmute.app.ui.theme.UnmutePurpleSoft

/*
 * The screens shown on the caption route instead of live captions:
 * - SessionEndedContent: the lecturer ended the session.
 * - SessionConflictContent: the student already follows another live session.
 * - SessionNotFoundContent: the session does not exist.
 */

private val StatusBackground = Brush.verticalGradient(listOf(UnmuteLavenderTop, UnmuteLavenderBottom, Color.White))

@Composable
fun SessionEndedContent(
    title: String,
    subtitle: String,
    captionCount: Int,
    onOpenNotes: () -> Unit,
    onBack: () -> Unit,
) {
    StatusLayout(
        icon = Icons.AutoMirrored.Outlined.Article,
        heading = "Sesi berakhir. Catatan kuliah sedang disiapkan.",
        headingSize = 24.sp,
        headingLineHeight = 30.sp,
        onBack = onBack,
        details = {
            if (title.isNotBlank()) {
                Text(title, color = UnmuteMuted, fontSize = 14.sp, textAlign = TextAlign.Center)
            }
            val meta = listOfNotNull(
                subtitle.takeIf { it.isNotBlank() },
                if (captionCount > 0) "$captionCount kalimat tercatat" else null,
            ).joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(meta, color = UnmuteMuted, fontSize = 14.sp, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(24.dp))
            PreparingCard()
        },
        actions = {
            PrimaryButton("Buka Catatan Kuliah", onOpenNotes)
        },
    )
}

@Composable
fun SessionConflictContent(
    activeClassroomName: String,
    onContinueActive: () -> Unit,
    onSwitchHere: () -> Unit,
    onBack: () -> Unit,
) {
    val classroom = activeClassroomName.ifBlank { "lain" }
    StatusLayout(
        icon = Icons.Outlined.SwapHoriz,
        heading = "Kamu sedang mengikuti sesi live lain",
        headingSize = 22.sp,
        headingLineHeight = 28.sp,
        onBack = onBack,
        details = {
            Text(
                "Kamu masih tercatat di sesi live kelas $classroom. " +
                    "Mahasiswa hanya bisa mengikuti satu sesi live dalam satu waktu.",
                color = UnmuteMuted,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                textAlign = TextAlign.Center,
            )
        },
        actions = {
            PrimaryButton("Lanjutkan sesi $classroom", onContinueActive)
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onSwitchHere,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    "Keluar dan ikuti sesi ini",
                    color = UnmutePurple,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
    )
}

@Composable
fun SessionNotFoundContent(onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(StatusBackground)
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

/** Shared frame: back arrow, a round icon and heading in the middle, buttons at the bottom. */
@Composable
private fun StatusLayout(
    icon: ImageVector,
    heading: String,
    headingSize: TextUnit,
    headingLineHeight: TextUnit,
    onBack: () -> Unit,
    details: @Composable ColumnScope.() -> Unit,
    actions: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(StatusBackground)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            UnmuteBackButton(onBack = onBack)
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(UnmutePurpleSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = UnmutePurple, modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.height(22.dp))
            Text(
                heading,
                color = UnmuteInk,
                fontSize = headingSize,
                lineHeight = headingLineHeight,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            details()
            Spacer(Modifier.weight(1f))
            actions()
        }
    }
}

@Composable
private fun PrimaryButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = UnmutePurple),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PreparingCard() {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(1.dp, UnmuteBorder, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                color = UnmutePurple,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                "Menyiapkan ringkasan dan transkrip",
                color = UnmuteInk,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        LinearProgressIndicator(
            color = UnmutePurple,
            trackColor = UnmutePurpleSoft,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
        )
        Text(
            "Biasanya butuh satu sampai dua menit. Kamu boleh keluar dari layar ini.",
            color = UnmuteMuted,
            fontSize = 12.sp,
        )
    }
}
