package com.accord.hhtransfer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Tertiary is used as the success colour, since Material 3 has no success role of its own.
private val LightColors = lightColorScheme(
    primary = Color(0xFF2B5BB5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE6FB),
    onPrimaryContainer = Color(0xFF0F2F6B),
    secondary = Color(0xFF55607A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE3E7F1),
    onSecondaryContainer = Color(0xFF1F2A40),
    tertiary = Color(0xFF1B6E4B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD5F0E2),
    onTertiaryContainer = Color(0xFF0B3F29),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFBE4E2),
    onErrorContainer = Color(0xFF6E130E),
    background = Color(0xFFFBFBFD),
    onBackground = Color(0xFF191C22),
    surface = Color(0xFFFBFBFD),
    onSurface = Color(0xFF191C22),
    surfaceVariant = Color(0xFFE6E8EE),
    onSurfaceVariant = Color(0xFF545A66),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F5F8),
    surfaceContainer = Color(0xFFEEF0F4),
    surfaceContainerHigh = Color(0xFFE8EAEF),
    surfaceContainerHighest = Color(0xFFE2E4EA),
    outline = Color(0xFF8A909C),
    outlineVariant = Color(0xFFDFE1E7),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFAAC5FB),
    onPrimary = Color(0xFF0B2A62),
    primaryContainer = Color(0xFF233F75),
    onPrimaryContainer = Color(0xFFDCE6FB),
    secondary = Color(0xFFBCC5DA),
    onSecondary = Color(0xFF262F44),
    secondaryContainer = Color(0xFF333B50),
    onSecondaryContainer = Color(0xFFDCE1EE),
    tertiary = Color(0xFF86D8AE),
    onTertiary = Color(0xFF00391F),
    tertiaryContainer = Color(0xFF12452F),
    onTertiaryContainer = Color(0xFFC6EFD9),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF5F120C),
    errorContainer = Color(0xFF5C1B16),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF12141A),
    onBackground = Color(0xFFE3E4EA),
    surface = Color(0xFF12141A),
    onSurface = Color(0xFFE3E4EA),
    surfaceVariant = Color(0xFF2E323B),
    onSurfaceVariant = Color(0xFFB6BAC5),
    surfaceContainerLowest = Color(0xFF0D0F14),
    surfaceContainerLow = Color(0xFF191C23),
    surfaceContainer = Color(0xFF1E2128),
    surfaceContainerHigh = Color(0xFF282B33),
    surfaceContainerHighest = Color(0xFF33363E),
    outline = Color(0xFF80858F),
    outlineVariant = Color(0xFF30343C),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

private val AppTypography = Typography(
    headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
)

/** Monospace style for hex values and other machine-readable text. */
val CodeTextStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 20.sp)

@Composable
fun HHTransferTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        shapes = AppShapes,
        typography = AppTypography,
        content = content,
    )
}
