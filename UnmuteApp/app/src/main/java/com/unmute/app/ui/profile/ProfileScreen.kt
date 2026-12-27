package com.unmute.app.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unmute.app.data.repository.CaptionPreferences
import com.unmute.app.data.repository.CurrentUserStore
import com.unmute.app.model.UserProfile
import com.unmute.app.ui.components.UnmuteBackButton
import com.unmute.app.ui.theme.ContrastYellow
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
import com.unmute.app.ui.theme.UnmutePurpleMist
import com.unmute.app.ui.theme.UnmutePurpleSoft
import com.unmute.app.util.initialsOf
import com.unmute.app.viewmodel.CaptionLiveUiState
import com.unmute.app.viewmodel.ProfileUiState
import com.unmute.app.viewmodel.ProfileViewModel
import kotlin.math.roundToInt

private val LecturerAvatarBg = Color(0xFFDCEAFF)
private val LecturerAvatarFg = Color(0xFF1F4E9E)
private val LanguageIconBg = Color(0xFFE0ECFF)
private val LanguageIconFg = Color(0xFF2B62C6)
private val LockedFieldBg = Color(0xFFF1EFF9)
private val LogoutRed = Color(0xFFC62839)
private val HighContrastBg = Color(0xFF121218)

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onLoggedOut: () -> Unit,
    onOpenMicCheck: () -> Unit = {},
    viewModel: ProfileViewModel = viewModel(),
) {
    val profile by CurrentUserStore.profile.collectAsStateWithLifecycle()
    val state = viewModel.uiState
    val user = profile
    val context = LocalContext.current
    val captionPrefs = remember(context) { CaptionPreferences(context) }

    LaunchedEffect(captionPrefs) {
        viewModel.loadCaptionPreferences(captionPrefs)
    }

    if (state.editing && user != null) {
        BackHandler(enabled = !state.saving) {
            viewModel.closeEdit()
        }
        EditProfileContent(
            user = user,
            saving = state.saving,
            errorMessage = state.errorMessage,
            onBack = { if (!state.saving) viewModel.closeEdit() },
            onSave = { name -> viewModel.saveName(name) },
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(UnmuteLavenderTop, UnmuteLavenderBottom, Color(0xFFFAF9FF)),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UnmuteBackButton(onBack = onBack)
            Text(
                "Profil",
                color = UnmuteInk,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        if (user != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                ProfileHeader(user)
                Spacer(modifier = Modifier.height(22.dp))

                if (user.isLecturer) {
                    LecturerStatsRow(state = state)
                    Spacer(modifier = Modifier.height(14.dp))
                }

                AccountMenuCard(
                    onEditProfile = { viewModel.openEdit() },
                    onChangePassword = { viewModel.openPasswordReset() },
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (user.isLecturer) {
                    TeachingCard(
                        onOpenMicCheck = onOpenMicCheck,
                        onOpenLanguage = { viewModel.openLanguageInfo() },
                    )
                } else {
                    CaptionPreferencesCard(
                        fontSizeSp = state.captionFontSizeSp,
                        highContrast = state.captionHighContrast,
                        onFontSizeChange = { sp -> viewModel.updateCaptionFontSize(captionPrefs, sp) },
                        onHighContrastChange = { enabled ->
                            viewModel.updateCaptionHighContrast(captionPrefs, enabled)
                        },
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedButton(
                    onClick = { viewModel.openLogoutConfirm() },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, LogoutRed),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,
                        contentColor = LogoutRed,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = LogoutRed,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Keluar",
                        color = LogoutRed,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    "Unmute 1.0.0",
                    color = UnmuteMuted.copy(alpha = 0.75f),
                    fontSize = 12.sp,
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (state.confirmingPasswordReset && user != null) {
        PasswordResetDialog(
            email = user.email,
            state = state,
            onSend = { viewModel.sendPasswordReset(user.email) },
            onDismiss = { viewModel.closePasswordReset() },
        )
    }

    if (state.showLanguageInfo) {
        AlertDialog(
            onDismissRequest = { viewModel.closeLanguageInfo() },
            containerColor = Color.White,
            title = { Text("Bahasa caption", color = UnmuteInk, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Pengenal suara Unmute saat ini menggunakan Bahasa Indonesia (id-ID) agar transkrip kuliah lebih akurat.",
                    color = UnmuteMuted,
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.closeLanguageInfo() },
                    colors = ButtonDefaults.buttonColors(containerColor = UnmutePurple),
                ) {
                    Text("Mengerti")
                }
            },
        )
    }

    if (state.confirmingLogout) {
        LogoutConfirmDialog(
            onConfirm = {
                viewModel.logout()
                onLoggedOut()
            },
            onDismiss = { viewModel.closeLogoutConfirm() },
        )
    }
}

@Composable
private fun EditProfileContent(
    user: UserProfile,
    saving: Boolean,
    errorMessage: String,
    onBack: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by remember(user.name) { mutableStateOf(user.name) }
    val avatarBg = if (user.isLecturer) LecturerAvatarBg else UnmuteGreenSoft
    val avatarFg = if (user.isLecturer) LecturerAvatarFg else UnmuteGreen

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(UnmuteLavenderTop, UnmuteLavenderBottom, Color(0xFFFAF9FF)),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UnmuteBackButton(onBack = onBack)
            Text(
                "Edit profil",
                color = UnmuteInk,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .size(88.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(CircleShape)
                    .background(avatarBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    initialsOf(name.ifBlank { user.name }),
                    color = avatarFg,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                "Nama lengkap",
                color = UnmuteInk,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                leadingIcon = {
                    Icon(Icons.Outlined.Person, contentDescription = null, tint = UnmuteMuted)
                },
                singleLine = true,
                enabled = !saving,
                isError = errorMessage.isNotEmpty(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    disabledContainerColor = Color.White.copy(alpha = 0.7f),
                    focusedBorderColor = UnmutePurple,
                    unfocusedBorderColor = UnmutePurple.copy(alpha = 0.7f),
                    errorBorderColor = LiveRed,
                    focusedTextColor = UnmuteInk,
                    unfocusedTextColor = UnmuteInk,
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                if (user.isLecturer) {
                    "Ditampilkan ke mahasiswa di daftar dan detail kelas"
                } else {
                    "Ditampilkan ke dosen saat kamu bertanya"
                },
                color = UnmuteMuted,
                fontSize = 12.sp,
            )

            if (errorMessage.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    errorMessage,
                    color = LiveRed,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                "Email",
                color = UnmuteInk,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LockedFieldBg)
                    .border(1.dp, UnmuteBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.Email,
                    contentDescription = null,
                    tint = UnmuteMuted,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    user.email,
                    color = UnmuteMuted,
                    fontSize = 15.sp,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = UnmuteMuted,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    "Email tidak dapat diubah",
                    color = UnmuteMuted,
                    fontSize = 12.sp,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                "Peran",
                color = UnmuteInk,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(UnmutePurpleSoft)
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                ) {
                    Text(
                        roleText(user),
                        color = UnmutePurpleDark,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    "Peran ditetapkan saat mendaftar",
                    color = UnmuteMuted,
                    fontSize = 12.sp,
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Button(
                onClick = { onSave(name) },
                enabled = !saving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = UnmutePurple,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                if (saving) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp),
                    )
                } else {
                    Text("Simpan Perubahan", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ProfileHeader(user: UserProfile) {
    val avatarBg = if (user.isLecturer) LecturerAvatarBg else UnmuteGreenSoft
    val avatarFg = if (user.isLecturer) LecturerAvatarFg else UnmuteGreen

    Box(
        modifier = Modifier
            .size(88.dp)
            .clip(CircleShape)
            .background(avatarBg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initialsOf(user.name),
            color = avatarFg,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }

    Spacer(modifier = Modifier.height(14.dp))

    Text(
        user.name,
        color = UnmuteInk,
        fontSize = 24.sp,
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(4.dp))

    Text(
        user.email,
        color = UnmuteMuted,
        fontSize = 14.sp,
        textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(10.dp))

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(UnmutePurpleSoft)
            .padding(horizontal = 14.dp, vertical = 5.dp),
    ) {
        Text(
            roleText(user),
            color = UnmutePurpleDark,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun LecturerStatsRow(state: ProfileUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StatCard(
            value = if (state.loadingCount) "..." else state.classCount.toString(),
            label = "Kelas",
            modifier = Modifier.weight(1f),
        )
        StatCard(
            value = if (state.loadingCount) "..." else state.totalStudents.toString(),
            label = "Mahasiswa terdaftar",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = modifier.border(1.dp, UnmuteBorder, shape),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                value,
                color = UnmutePurpleDark,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                label,
                color = UnmuteMuted,
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun AccountMenuCard(
    onEditProfile: () -> Unit,
    onChangePassword: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, UnmuteBorder, shape),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ProfileMenuRow(
                icon = Icons.Outlined.Person,
                title = "Edit profil",
                onClick = onEditProfile,
            )
            HorizontalDivider(
                color = UnmuteBorder,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            ProfileMenuRow(
                icon = Icons.Outlined.Lock,
                title = "Ubah password",
                onClick = onChangePassword,
            )
        }
    }
}

@Composable
private fun TeachingCard(
    onOpenMicCheck: () -> Unit,
    onOpenLanguage: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, UnmuteBorder, shape),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                "Pengajaran",
                color = UnmuteInk,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
            )
            ProfileMenuRow(
                icon = Icons.Outlined.Mic,
                title = "Cek mikrofon",
                subtitle = "Tes mikrofon sebelum memulai sesi",
                iconBg = UnmuteGreenSoft,
                iconTint = UnmuteGreen,
                onClick = onOpenMicCheck,
            )
            HorizontalDivider(
                color = UnmuteBorder,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            ProfileMenuRow(
                icon = Icons.Outlined.Language,
                title = "Bahasa caption",
                subtitle = "Bahasa Indonesia",
                iconBg = LanguageIconBg,
                iconTint = LanguageIconFg,
                onClick = onOpenLanguage,
            )
        }
    }
}

@Composable
private fun CaptionPreferencesCard(
    fontSizeSp: Int,
    highContrast: Boolean,
    onFontSizeChange: (Int) -> Unit,
    onHighContrastChange: (Boolean) -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, UnmuteBorder, shape),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Preferensi caption",
                color = UnmuteInk,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Ukuran teks default", color = UnmuteMuted, fontSize = 14.sp)
                Text(
                    "$fontSizeSp sp",
                    color = UnmutePurpleDark,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("A", color = UnmuteInk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Slider(
                    value = fontSizeSp.toFloat(),
                    onValueChange = { raw ->
                        val snapped = ((raw / CaptionLiveUiState.FONT_STEP_SP).roundToInt() *
                                CaptionLiveUiState.FONT_STEP_SP)
                        onFontSizeChange(snapped)
                    },
                    valueRange = CaptionLiveUiState.MIN_FONT_SP.toFloat()..CaptionLiveUiState.MAX_FONT_SP.toFloat(),
                    steps = ((CaptionLiveUiState.MAX_FONT_SP - CaptionLiveUiState.MIN_FONT_SP) /
                            CaptionLiveUiState.FONT_STEP_SP) - 1,
                    colors = SliderDefaults.colors(
                        thumbColor = UnmutePurple,
                        activeTrackColor = UnmutePurple,
                        inactiveTrackColor = UnmutePurpleSoft,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Text("A", color = UnmuteInk, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (highContrast) HighContrastBg else Color(0xFFF9F8FE))
                    .border(
                        width = 1.dp,
                        color = if (highContrast) ContrastYellow else UnmuteBorder,
                        shape = RoundedCornerShape(14.dp),
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    "Setiap kata, dalam jangkauan",
                    color = if (highContrast) ContrastYellow else UnmuteInk,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp + 8).sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Mulai dalam kontras tinggi",
                        color = UnmuteInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Latar hitam, teks putih dan kuning",
                        color = UnmuteMuted,
                        fontSize = 12.sp,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = highContrast,
                    onCheckedChange = onHighContrastChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = UnmutePurple,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = UnmuteBorder,
                    ),
                )
            }
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    iconBg: Color = UnmutePurpleMist,
    iconTint: Color = UnmutePurpleDark,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = UnmuteInk,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    color = UnmuteMuted,
                    fontSize = 12.sp,
                )
            }
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = UnmuteMuted,
        )
    }
}

@Composable
private fun LogoutConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        val shape = RoundedCornerShape(24.dp)
        Surface(
            shape = shape,
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Keluar dari Unmute?",
                    color = UnmuteInk,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Kamu perlu masuk lagi untuk bergabung ke kelas dan mengikuti caption live.",
                    color = UnmuteMuted,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(22.dp))
                Button(
                    onClick = onConfirm,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LogoutRed,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text("Keluar", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, UnmutePurple),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,
                        contentColor = UnmutePurpleDark,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text("Batal", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PasswordResetDialog(
    email: String,
    state: ProfileUiState,
    onSend: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Ubah password", color = UnmuteInk, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Kami akan mengirim tautan ubah password ke email $email.",
                    color = UnmuteMuted,
                    fontSize = 14.sp,
                )
                state.passwordResetMessage?.let { msg ->
                    Text(msg, color = UnmuteGreen, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                state.passwordResetError?.let { err ->
                    Text(err, color = LiveRed, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        },
        confirmButton = {
            if (state.passwordResetMessage == null) {
                Button(
                    onClick = onSend,
                    enabled = !state.sendingPasswordReset,
                    colors = ButtonDefaults.buttonColors(containerColor = UnmutePurple),
                ) {
                    Text(if (state.sendingPasswordReset) "Mengirim..." else "Kirim Email")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.sendingPasswordReset) {
                Text(
                    if (state.passwordResetMessage != null) "Tutup" else "Batal",
                    color = UnmuteMuted,
                )
            }
        },
    )
}

private fun roleText(user: UserProfile): String =
    if (user.isLecturer) "Dosen" else "Mahasiswa"