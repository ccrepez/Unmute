package com.unmute.app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.unmute.app.ui.theme.UnmuteInk

@Composable
fun UnmuteBackButton(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = UnmuteInk,
) {
    IconButton(onClick = onBack, modifier = modifier) {
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = "Kembali",
            tint = tint,
            modifier = Modifier.size(28.dp),
        )
    }
}
