package com.accord.hhtransfer.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.brand_accord_icon
import com.accord.hhtransfer.resources.brand_accord_logo
import com.accord.hhtransfer.resources.brand_accord_logo_dark
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.accord.hhtransfer.resources.app_accord

/**
 * Accord's branding: the logo ("ACCORD" and the circuit "A", without the tagline). It comes in two colourings and is drawn
 * straight on the surface, with no plate: the original slate text on light surfaces, and the same
 * logo with near-white text on dark ones (the dark theme, the sidebar's ink). The teal stays as it is.
 */

/** The app icon: the light-text logo on the sidebar's ink with a teal glow, for the window and taskbar. */
@Composable
fun brandIconPainter(): Painter = painterResource(Res.drawable.brand_accord_icon)

/**
 * The Accord logo, no wider than [maxWidth]. [onDark] picks the colouring; by default it follows the
 * current theme's surface.
 */
@Composable
fun BrandLogo(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 240.dp,
    onDark: Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f,
) {
    Image(
        painterResource(if (onDark) Res.drawable.brand_accord_logo_dark else Res.drawable.brand_accord_logo),
        contentDescription = stringResource(Res.string.app_accord),
        modifier = modifier.widthIn(max = maxWidth),
    )
}
