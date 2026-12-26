package com.unmute.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.unmute.app.data.repository.CurrentUserStore
import com.unmute.app.model.ClassroomSummary
import com.unmute.app.model.UserProfile
import com.unmute.app.ui.auth.AccountViewModel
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
import com.unmute.app.viewmodel.ClassroomFilter
import com.unmute.app.viewmodel.ClassroomSort
import com.unmute.app.viewmodel.HomeUiState
import com.unmute.app.viewmodel.HomeViewModel
import java.time.LocalTime

@Composable
fun HomeScreen(
    onLogin: () -> Unit,
    onCreateClassroom: () -> Unit,
    onJoinClassroom: () -> Unit,
    onOpenClassroom: (String) -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: HomeViewModel = viewModel(),
    accountViewModel: AccountViewModel = viewModel(),
) {
    val profile by CurrentUserStore.profile.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        accountViewModel.restore()
    }

    LaunchedEffect(profile?.id) {
        if (profile != null) {
            viewModel.load()
        } else {
            viewModel.clear()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (profile != null) {
            viewModel.load()
        }
    }

    val currentUser = profile
    if (currentUser == null) {
        WelcomeContent(onLogin = onLogin)
    } else {
        LoggedInHomeContent(
            user = currentUser,
            state = state,
            onRefresh = viewModel::load,
            onLogout = accountViewModel::logout,
            onSearchChange = viewModel::onSearchChange,
            onFilterChange = viewModel::onFilterChange,
            onSortChange = viewModel::onSortChange,
            onResetFilters = viewModel::resetFilters,
            onCreateClassroom = onCreateClassroom,
            onJoinClassroom = onJoinClassroom,
            onOpenClassroom = onOpenClassroom,
            onOpenProfile = onOpenProfile,
        )
    }
}

@Composable
private fun WelcomeContent(
    onLogin: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(UnmuteLavenderTop, UnmuteLavenderBottom, Color(0xFFFAF9FF))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(UnmutePurple),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                "Unmute",
                color = UnmuteInk,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
            )
        }

        Spacer(Modifier.weight(1f))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                WelcomeFeaturePill(
                    icon = Icons.Filled.GraphicEq,
                    bg = UnmutePurpleSoft,
                    fg = UnmutePurpleDark,
                )
                WelcomeFeaturePill(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    bg = UnmuteGreenSoft,
                    fg = UnmuteGreen,
                )
                WelcomeFeaturePill(
                    icon = Icons.Filled.AutoAwesome,
                    bg = Color(0xFFFDECE0),
                    fg = Color(0xFFB5581B),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Setiap kata,\ndalam jangkauan",
                color = UnmuteInk,
                fontSize = 32.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                letterSpacing = (-0.6).sp,
            )
            Text(
                "Ikuti setiap kuliah dengan caption live, bertanya lewat teks, dan baca catatan AI yang rapi setelah kelas.",
                color = UnmuteMuted,
                fontSize = 15.sp,
                lineHeight = 23.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }

        Spacer(Modifier.weight(1f))

        Button(
            onClick = onLogin,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = UnmutePurple,
                contentColor = Color.White,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
        ) {
            Text("Masuk / Daftar", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun WelcomeFeaturePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bg: Color,
    fg: Color,
) {
    Box(
        Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(30.dp))
    }
}

@Composable
private fun LoggedInHomeContent(
    user: UserProfile,
    state: HomeUiState,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterChange: (ClassroomFilter) -> Unit,
    onSortChange: (ClassroomSort) -> Unit,
    onResetFilters: () -> Unit,
    onCreateClassroom: () -> Unit,
    onJoinClassroom: () -> Unit,
    onOpenClassroom: (String) -> Unit,
    onOpenProfile: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(UnmuteLavenderTop, UnmuteLavenderBottom, Color(0xFFFAF9FF))))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Greeting Header matching Figma L1 / S1
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val avatarBg = if (user.isLecturer) Color(0xFFE0ECFF) else UnmuteGreenSoft
            val avatarFg = if (user.isLecturer) Color(0xFF2B62C6) else UnmuteGreen
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(avatarBg)
                    .clickable(onClick = onOpenProfile),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    initialsOf(user.name),
                    color = avatarFg,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(greetingText(), color = UnmuteMuted, fontSize = 13.sp)
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(UnmutePurpleSoft)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            if (user.isLecturer) "Dosen" else "Mahasiswa",
                            color = UnmutePurpleDark,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    user.name,
                    color = UnmuteInk,
                    fontSize = 19.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onLogout) {
                Icon(
                    Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Keluar",
                    tint = UnmuteMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Section Header: "Kelasmu" + count + refresh
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Kelasmu",
                color = UnmuteInk,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f),
            )
            if (state.classrooms.isNotEmpty()) {
                Text(
                    "${state.visibleClassrooms.size} kelas",
                    color = UnmuteMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            IconButton(onClick = onRefresh, enabled = !state.isLoading) {
                Icon(
                    Icons.Filled.Refresh,
                    contentDescription = "Muat ulang",
                    tint = UnmuteMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (state.classrooms.isNotEmpty()) {
            ClassroomSearchFilterBar(
                state = state,
                onSearchChange = onSearchChange,
                onFilterChange = onFilterChange,
                onSortChange = onSortChange,
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.isLoading && state.classrooms.isEmpty() -> {
                    Column(
                        Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(color = UnmutePurple)
                        Text("Memuat daftar kelas...", color = UnmuteMuted, fontSize = 14.sp)
                    }
                }

                state.error != null && state.classrooms.isEmpty() -> {
                    Column(
                        Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(UnmutePurpleSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = UnmutePurple)
                        }
                        Text(
                            state.error,
                            color = UnmuteMuted,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = onRefresh,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = UnmutePurple),
                        ) { Text("Coba Lagi") }
                    }
                }

                state.classrooms.isEmpty() -> {
                    Column(
                        Modifier
                            .align(Alignment.Center)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(UnmutePurpleSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.Book,
                                contentDescription = null,
                                tint = UnmutePurple,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Text(
                            "Belum ada kelas",
                            color = UnmuteInk,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            if (user.isLecturer) {
                                "Tekan Buat Kelas di bawah untuk mulai membuat kelas dan bagikan kode gabung."
                            } else {
                                "Tekan Gabung Kelas di bawah lalu masukkan kode 6 huruf dari dosenmu."
                            },
                            color = UnmuteMuted,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                state.visibleClassrooms.isEmpty() -> {
                    Column(
                        Modifier
                            .align(Alignment.Center)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            "Tidak ada kelas yang cocok",
                            color = UnmuteInk,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            if (state.filter == ClassroomFilter.LIVE_ONLY && state.liveCount == 0) {
                                "Saat ini belum ada kelas yang sedang LIVE."
                            } else {
                                "Coba ubah kata kunci pencarian atau pilih filter Semua."
                            },
                            color = UnmuteMuted,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                        )
                        if (state.hasActiveFilter) {
                            Button(
                                onClick = onResetFilters,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = UnmutePurple),
                            ) {
                                Text("Tampilkan Semua")
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        itemsIndexed(state.visibleClassrooms, key = { _, item -> item.id }) { index, classroom ->
                            if (classroom.isLive) {
                                LiveClassroomCard(
                                    classroom = classroom,
                                    isLecturer = user.isLecturer,
                                    onClick = { onOpenClassroom(classroom.id) },
                                )
                            } else {
                                RegularClassroomCard(
                                    classroom = classroom,
                                    colorIndex = index,
                                    onClick = { onOpenClassroom(classroom.id) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom CTA button matching Figma L1 (+ Create Class) / S1 (+ Join Class)
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Button(
                onClick = if (user.isLecturer) onCreateClassroom else onJoinClassroom,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = UnmutePurple,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (user.isLecturer) "Buat Kelas" else "Gabung Kelas",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun ClassroomSearchFilterBar(
    state: HomeUiState,
    onSearchChange: (String) -> Unit,
    onFilterChange: (ClassroomFilter) -> Unit,
    onSortChange: (ClassroomSort) -> Unit,
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
                Text(
                    "Cari nama kelas atau kode matkul",
                    color = UnmuteMuted.copy(alpha = 0.7f),
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Outlined.Search,
                    contentDescription = null,
                    tint = UnmuteMuted,
                    modifier = Modifier.size(20.dp),
                )
            },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Hapus pencarian",
                            tint = UnmuteMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = UnmutePurple,
                unfocusedBorderColor = UnmuteBorder,
                focusedTextColor = UnmuteInk,
                unfocusedTextColor = UnmuteInk,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChipPill(
                label = "Semua · ${state.classrooms.size}",
                selected = state.filter == ClassroomFilter.ALL,
                selectedColor = UnmutePurple,
                onClick = { onFilterChange(ClassroomFilter.ALL) },
            )
            FilterChipPill(
                label = "LIVE · ${state.liveCount}",
                selected = state.filter == ClassroomFilter.LIVE_ONLY,
                selectedColor = LiveRed,
                onClick = { onFilterChange(ClassroomFilter.LIVE_ONLY) },
            )

            Spacer(Modifier.weight(1f))

            Box {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, UnmuteBorder, CircleShape)
                        .clickable { sortMenuExpanded = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Sort,
                        contentDescription = "Urutkan",
                        tint = UnmutePurpleDark,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (state.sort == ClassroomSort.NEWEST) "Terbaru" else "A–Z",
                        color = UnmuteInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Terbaru",
                                fontWeight = if (state.sort == ClassroomSort.NEWEST) FontWeight.Bold else FontWeight.Normal,
                                color = if (state.sort == ClassroomSort.NEWEST) UnmutePurpleDark else UnmuteInk,
                            )
                        },
                        onClick = {
                            onSortChange(ClassroomSort.NEWEST)
                            sortMenuExpanded = false
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                "A–Z",
                                fontWeight = if (state.sort == ClassroomSort.A_TO_Z) FontWeight.Bold else FontWeight.Normal,
                                color = if (state.sort == ClassroomSort.A_TO_Z) UnmutePurpleDark else UnmuteInk,
                            )
                        },
                        onClick = {
                            onSortChange(ClassroomSort.A_TO_Z)
                            sortMenuExpanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) selectedColor else Color.White)
            .border(
                width = 1.dp,
                color = if (selected) selectedColor else UnmuteBorder,
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else UnmuteInk,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun LiveClassroomCard(
    classroom: ClassroomSummary,
    isLecturer: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(UnmutePurpleMist)
            .border(1.dp, Color(0xFFCFC2FF), shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(UnmutePurple),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Book, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    classroom.name,
                    color = UnmuteInk,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${classroom.courseCode} · ${classroom.lecturerName}",
                    color = UnmuteMuted,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            LivePillBadge()
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "Sesi sedang berlangsung",
                color = UnmuteInk,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                if (isLecturer) "Ketuk untuk kembali ke layar sesi live." else "Caption live tersedia sekarang.",
                color = UnmuteMuted,
                fontSize = 13.sp,
            )
        }

        Button(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = UnmutePurple,
                contentColor = Color.White,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
        ) {
            Text(
                if (isLecturer) "Kembali ke Sesi" else "Masuk Sesi Live",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun RegularClassroomCard(
    classroom: ClassroomSummary,
    colorIndex: Int,
    onClick: () -> Unit,
) {
    val (tileBg, tileFg) = classTileColors[colorIndex % classTileColors.size]
    val shape = RoundedCornerShape(20.dp)
    Surface(
        onClick = onClick,
        shape = shape,
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, UnmuteBorder, shape),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tileBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Book, contentDescription = null, tint = tileFg, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    classroom.name,
                    color = UnmuteInk,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${classroom.courseCode} · ${classroom.lecturerName}",
                    color = UnmuteMuted,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = UnmuteMuted,
            )
        }
    }
}

@Composable
private fun LivePillBadge() {
    Row(
        Modifier
            .clip(CircleShape)
            .background(LiveRed)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.Sensors,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            "LIVE",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp,
        )
    }
}

private val classTileColors = listOf(
    Color(0xFFE0ECFF) to Color(0xFF2B62C6),
    UnmuteGreenSoft to UnmuteGreen,
    Color(0xFFFDECE0) to Color(0xFFB5581B),
    UnmutePurpleSoft to UnmutePurpleDark,
)

private fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

private fun greetingText(): String {
    val hour = LocalTime.now().hour
    return when (hour) {
        in 4..10 -> "Selamat pagi,"
        in 11..14 -> "Selamat siang,"
        in 15..17 -> "Selamat sore,"
        else -> "Selamat malam,"
    }
}