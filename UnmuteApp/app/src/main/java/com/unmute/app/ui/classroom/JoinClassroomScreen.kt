package com.unmute.app.ui.classroom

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unmute.app.ui.theme.LiveRed
import com.unmute.app.ui.theme.UnmuteGreen
import com.unmute.app.ui.theme.UnmuteGreenSoft
import com.unmute.app.ui.theme.UnmuteInk
import com.unmute.app.ui.theme.UnmuteLavenderBottom
import com.unmute.app.ui.theme.UnmuteLavenderTop
import com.unmute.app.ui.theme.UnmuteMuted
import com.unmute.app.ui.theme.UnmutePurple
import com.unmute.app.ui.theme.UnmutePurpleDark
import com.unmute.app.ui.theme.UnmutePurpleSoft
import com.unmute.app.viewmodel.JoinClassroomViewModel

@Composable
fun JoinClassroomScreen(
    onBack: () -> Unit,
    viewModel: JoinClassroomViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(UnmuteLavenderTop, UnmuteLavenderBottom, Color(0xFFFAF9FF))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Kembali",
                    tint = UnmuteInk,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                "Gabung kelas",
                color = UnmuteInk,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        if (state.joined == null) {
            // Figma S2: Join Class
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Text(
                    "Masukkan kode kelas",
                    color = UnmuteInk,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Minta kode enam huruf dari dosenmu. Kodenya ada di halaman kelas.",
                    color = UnmuteMuted,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                )

                Spacer(Modifier.height(24.dp))

                Text("Kode kelas", color = UnmuteInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))

                val codeShape = RoundedCornerShape(18.dp)
                val borderColor = if (state.error != null) LiveRed else UnmutePurple
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(76.dp)
                        .clip(codeShape)
                        .background(Color.White)
                        .border(2.dp, borderColor, codeShape)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicTextField(
                        value = state.joinCode,
                        onValueChange = viewModel::onJoinCodeChange,
                        enabled = !state.isLoading,
                        singleLine = true,
                        cursorBrush = SolidColor(UnmutePurple),
                        textStyle = TextStyle(
                            color = UnmutePurpleDark,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 8.sp,
                            textAlign = TextAlign.Center,
                        ),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Done,
                        ),
                        decorationBox = { innerTextField ->
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                if (state.joinCode.isEmpty()) {
                                    Text(
                                        "ABCDEF",
                                        color = UnmuteMuted.copy(alpha = 0.35f),
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 8.sp,
                                    )
                                }
                                innerTextField()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.height(6.dp))
                Text("6 huruf, tidak peka huruf besar/kecil", color = UnmuteMuted, fontSize = 12.sp)

                state.error?.let { message ->
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = LiveRed,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(message, color = LiveRed, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }

                Spacer(Modifier.height(22.dp))

                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(UnmutePurpleSoft)
                        .border(1.dp, Color(0xFFCFC2FF), RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        Icons.Outlined.Info,
                        contentDescription = null,
                        tint = UnmutePurpleDark,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(20.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Setelah bergabung, caption live dan catatan kuliah untuk kelas ini akan muncul di berandamu.",
                        color = UnmuteInk,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                }
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Button(
                    onClick = viewModel::join,
                    enabled = !state.isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UnmutePurple,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    if (state.isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp),
                        )
                    } else {
                        Text("Gabung Kelas", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // Figma S5: Enrolled Success State
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(UnmuteGreenSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = UnmuteGreen,
                        modifier = Modifier.size(38.dp),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "Berhasil bergabung",
                    color = UnmuteInk,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Kode ${state.joinCode} terdaftar. Caption live dan catatan kuliah kelas ini sekarang muncul di berandamu.",
                    color = UnmuteMuted,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(28.dp))
                Button(
                    onClick = onBack,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UnmutePurple,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Text("Selesai", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
