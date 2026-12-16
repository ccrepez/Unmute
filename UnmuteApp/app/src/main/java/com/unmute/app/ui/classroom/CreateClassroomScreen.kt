package com.unmute.app.ui.classroom

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unmute.app.ui.theme.LiveRed
import com.unmute.app.ui.theme.UnmuteBorder
import com.unmute.app.ui.theme.UnmuteGreen
import com.unmute.app.ui.theme.UnmuteGreenSoft
import com.unmute.app.ui.theme.UnmuteInk
import com.unmute.app.ui.theme.UnmuteLavenderBottom
import com.unmute.app.ui.theme.UnmuteLavenderTop
import com.unmute.app.ui.theme.UnmuteMuted
import com.unmute.app.ui.theme.UnmutePurple
import com.unmute.app.ui.theme.UnmutePurpleDark
import com.unmute.app.ui.theme.UnmutePurpleSoft
import com.unmute.app.viewmodel.CreateClassroomViewModel

@Composable
fun CreateClassroomScreen(
    onBack: () -> Unit,
    viewModel: CreateClassroomViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var copied by remember(state.created?.joinCode) { mutableStateOf(false) }

    val created = state.created

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(UnmuteLavenderTop, UnmuteLavenderBottom, Color(0xFFFAF9FF))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        if (created == null) {
            // Figma L2: Create Class Form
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
                    "Buat kelas",
                    color = UnmuteInk,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Text(
                    "Atur kelasmu sekali. Mahasiswa bergabung dengan kode enam huruf.",
                    color = UnmuteMuted,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                )

                Spacer(Modifier.height(22.dp))

                Text("Nama kelas", color = UnmuteInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = state.name,
                    onValueChange = viewModel::onNameChange,
                    placeholder = { Text("contoh: Pemrograman Bergerak A", color = UnmuteMuted.copy(alpha = 0.65f)) },
                    leadingIcon = { Icon(Icons.Outlined.Book, contentDescription = null, tint = UnmutePurpleDark) },
                    singleLine = true,
                    enabled = !state.isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        disabledContainerColor = Color.White.copy(alpha = 0.7f),
                        focusedBorderColor = UnmutePurple,
                        unfocusedBorderColor = UnmuteBorder,
                        focusedTextColor = UnmuteInk,
                        unfocusedTextColor = UnmuteInk,
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(18.dp))

                Text("Kode mata kuliah", color = UnmuteInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = state.courseCode,
                    onValueChange = viewModel::onCourseCodeChange,
                    placeholder = { Text("contoh: IF401", color = UnmuteMuted.copy(alpha = 0.65f)) },
                    leadingIcon = { Icon(Icons.Filled.Tag, contentDescription = null, tint = UnmuteMuted) },
                    singleLine = true,
                    enabled = !state.isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        disabledContainerColor = Color.White.copy(alpha = 0.7f),
                        focusedBorderColor = UnmutePurple,
                        unfocusedBorderColor = UnmuteBorder,
                        focusedTextColor = UnmuteInk,
                        unfocusedTextColor = UnmuteInk,
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Text("Contoh: IF401", color = UnmuteMuted, fontSize = 12.sp)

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
                        "Setelah kelas dibuat, kamu akan mendapat kode gabung untuk dibagikan ke mahasiswamu.",
                        color = UnmuteInk,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                }

                state.error?.let { message ->
                    Spacer(Modifier.height(14.dp))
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
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Button(
                    onClick = viewModel::create,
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
                        Text("Buat Kelas", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            // Figma L3: Class Created + Join Code
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.Close, contentDescription = "Tutup", tint = UnmuteInk)
                }
            }

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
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

                Spacer(Modifier.height(14.dp))

                Text(
                    "Kelas berhasil dibuat",
                    color = UnmuteInk,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "${state.name.trim()} · ${state.courseCode.trim()}\nBagikan kode ini ke mahasiswamu.",
                    color = UnmuteMuted,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(24.dp))

                val cardShape = RoundedCornerShape(22.dp)
                Surface(
                    shape = cardShape,
                    color = Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, UnmuteBorder, cardShape),
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            "KODE GABUNG",
                            color = UnmuteMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        )
                        Text(
                            created.joinCode,
                            color = UnmutePurpleDark,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 8.sp,
                        )
                        Text(
                            "Enam huruf. Tidak peka huruf besar/kecil.",
                            color = UnmuteMuted,
                            fontSize = 13.sp,
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                Button(
                    onClick = {
                        copyToClipboard(context, created.joinCode)
                        copied = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UnmutePurpleSoft,
                        contentColor = UnmutePurpleDark,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Icon(
                        if (copied) Icons.Filled.Check else Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (copied) "Kode Tersalin" else "Salin Kode",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = onBack,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = UnmutePurple,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text("Kembali ke Beranda", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(8.dp))

                TextButton(onClick = viewModel::resetForNew) {
                    Text(
                        "Buat Kelas Lagi",
                        color = UnmutePurpleDark,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("Kode Kelas Unmute", text))
}
