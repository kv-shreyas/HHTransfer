package com.accord.hhtransfer.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.space_grotesk_bold
import com.accord.hhtransfer.resources.space_grotesk_medium
import com.accord.hhtransfer.resources.space_grotesk_semibold
import org.jetbrains.compose.resources.Font

/**
 * The design's display face, Space Grotesk, for page headlines and big numbers (the Overview's hero and
 * tiles). Body text keeps the theme's font.
 */
@Composable
fun brandHeadingFont(): FontFamily = FontFamily(
    Font(Res.font.space_grotesk_medium, FontWeight.Medium),
    Font(Res.font.space_grotesk_semibold, FontWeight.SemiBold),
    Font(Res.font.space_grotesk_bold, FontWeight.Bold),
)
