package com.unmute.app.ui.profile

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unmute.app.data.repository.CurrentUserStore
import com.unmute.app.model.UserProfile
import com.unmute.app.ui.components.UnmuteBackButton
import com.unmute.app.ui.theme.LiveRed
import com.unmute.app.ui.theme.UnmuteBorder
import com.unmute.app.ui.theme.UnmuteInk
import com.unmute.app.ui.theme.UnmuteLavenderBottom
import com.unmute.app.ui.theme.UnmuteLavenderTop
import com.unmute.app.ui.theme.UnmuteMuted
import com.unmute.app.ui.theme.UnmutePurple
import com.unmute.app.ui.theme.UnmutePurpleDark
import com.unmute.app.ui.theme.UnmutePurpleSoft
import com.unmute.app.util.initialsOf
import com.unmute.app.viewmodel.ProfileUiState
import com.unmute.app.viewmodel.ProfileViewModel

@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: ProfileViewModel = viewModel(),
) {
    val profile by CurrentUserStore.profile.collectAsStateWithLifecycle()
    val state = viewModel.uiState
    val user = profile

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(UnmuteLavenderTop, UnmuteLavenderBottom)))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UnmuteBackButton(onBack = onBack)
            Text("Profil", color = UnmuteInk, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        if (user != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                ProfileHeader(user)
                Spacer(modifier = Modifier.height(24.dp))
                ProfileDetails(user, state)
                Spacer(modifier = Modifier.height(24.dp))
                OutlinedButton(
                    onClick = { viewModel.openEdit() },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, UnmutePurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, tint = UnmutePurple, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Edit Nama", color = UnmutePurple, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        viewModel.logout()
                        onLoggedOut()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LiveRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Keluar", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (state.editing && user != null) {
        EditNameDialog(
            currentName = user.name,
            saving = state.saving,
            errorMessage = state.errorMessage,
            onSave = { name -> viewModel.saveName(name) },
            onDismiss = { viewModel.closeEdit() },
        )
    }
}

@Composable
fun ProfileHeader(user: UserProfile) {
    Box(
        modifier = Modifier
            .size(84.dp)
            .clip(CircleShape)
            .background(Color.White)
            .border(2.dp, UnmutePurpleSoft, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(initialsOf(user.name), color = UnmutePurpleDark, fontSize = 28.sp, fontWeight = FontWeight.Bold)
    }
    Spacer(modifier = Modifier.height(14.dp))
    Text(
        user.name,
        color = UnmuteInk,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(UnmutePurpleSoft)
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Text(roleText(user), color = UnmutePurpleDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ProfileDetails(user: UserProfile, state: ProfileUiState) {
    val shape = RoundedCornerShape(20.dp)
    var countText = "${state.classCount} kelas"
    if (state.loadingCount) {
        countText = "Memuat..."
    }
    var countLabel = "Kelas yang diikuti"
    if (user.isLecturer) {
        countLabel = "Kelas yang diajar"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White)
            .border(1.dp, UnmuteBorder, shape)
            .padding(horizontal = 16.dp),
    ) {
        DetailRow(label = "Email", value = user.email)
        HorizontalDivider(color = UnmuteBorder)
        DetailRow(label = "Peran", value = roleText(user))
        HorizontalDivider(color = UnmuteBorder)
        DetailRow(label = countLabel, value = countText)
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = UnmuteMuted, fontSize = 14.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, color = UnmuteInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
    }
}

@Composable
fun EditNameDialog(
    currentName: String,
    saving: Boolean,
    errorMessage: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(currentName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Edit nama", color = UnmuteInk, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama lengkap") },
                    singleLine = true,
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorMessage.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(errorMessage, color = LiveRed, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name) },
                enabled = !saving,
                colors = ButtonDefaults.buttonColors(containerColor = UnmutePurple),
            ) {
                var buttonText = "Simpan"
                if (saving) {
                    buttonText = "Menyimpan..."
                }
                Text(buttonText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text("Batal", color = UnmuteMuted)
            }
        },
    )
}

private fun roleText(user: UserProfile): String {
    if (user.isLecturer) {
        return "Dosen"
    }
    return "Mahasiswa"
}

private fun initialsOf(name: String): String {
    val words = name.trim().split(" ").filter { it.isNotEmpty() }
    return words.take(2).joinToString("") { it.first().uppercase() }
}
