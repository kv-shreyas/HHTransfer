package com.accord.hhtransfer.ui.smartnav.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.vector.ImageVector
import com.accord.hhtransfer.ui.smartnav.navigation.icon
import com.accord.hhtransfer.ui.theme.Tone

/** What one dashboard card shows: its tile, a status on the right, a name, and what is staged. */
internal class DashCardData(
    val icon: ImageVector,
    val tone: Tone,
    val title: String,
    val summary: String,
    val status: @Composable () -> Unit = {},
    val onClick: () -> Unit,
)
