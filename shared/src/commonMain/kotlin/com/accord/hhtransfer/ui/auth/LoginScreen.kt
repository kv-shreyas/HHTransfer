package com.accord.hhtransfer.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.presentation.auth.LoginUiState
import com.accord.hhtransfer.presentation.auth.LoginViewModel
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.brand_accord_mark
import com.accord.hhtransfer.resources.login_app_version
import com.accord.hhtransfer.resources.login_hide_password
import com.accord.hhtransfer.resources.login_password
import com.accord.hhtransfer.resources.login_show_password
import com.accord.hhtransfer.resources.login_sign_in
import com.accord.hhtransfer.resources.login_signing_in
import com.accord.hhtransfer.resources.login_welcome
import com.accord.hhtransfer.ui.components.BrandLogo
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.max
import kotlin.math.roundToInt
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.accord.hhtransfer.resources.inter_bold
import com.accord.hhtransfer.resources.inter_medium
import com.accord.hhtransfer.resources.inter_regular
import com.accord.hhtransfer.resources.inter_semibold
import com.accord.hhtransfer.resources.space_grotesk_bold
import com.accord.hhtransfer.resources.space_grotesk_medium
import com.accord.hhtransfer.resources.space_grotesk_semibold
import org.jetbrains.compose.resources.Font

// The sign-in scene's colours: deep teal ground, mint accent, as in the design's "Sign in" artboard.
private val Ground = Color(0xFF0F2A26)
private val GroundLight = Color(0xFF134239)
private val GroundDeep = Color(0xFF091715)
private val Mint = Color(0xFF5FD3B5)
private val MutedMint = Color(0xFFA9C4BF)
private val NorthRed = Color(0xFFE0483E)

/** The design's drawing space: every background shape is placed in this box, scaled to cover the window. */
private const val VIEW_W = 900f
private const val VIEW_H = 560f

/** Height over width of the Accord mark (brand_accord_mark.png, 711×431). */
private const val MARK_ASPECT = 431f / 711f

/** The compass and the satellite orbits turn about this point of the drawing space. */
private val Hub = Offset(620f, 280f)

/** The design's typefaces: Space Grotesk for headings and the wordmark, Inter for everything else. */
private class LoginFonts(val heading: FontFamily, val body: FontFamily)

@Composable
private fun rememberLoginFonts(): LoginFonts {
    val heading = FontFamily(
        Font(Res.font.space_grotesk_medium, FontWeight.Medium),
        Font(Res.font.space_grotesk_semibold, FontWeight.SemiBold),
        Font(Res.font.space_grotesk_bold, FontWeight.Bold),
    )
    val body = FontFamily(
        Font(Res.font.inter_regular, FontWeight.Normal),
        Font(Res.font.inter_medium, FontWeight.Medium),
        Font(Res.font.inter_semibold, FontWeight.SemiBold),
        Font(Res.font.inter_bold, FontWeight.Bold),
    )
    return remember(heading, body) { LoginFonts(heading, body) }
}

/**
 * Sizes for the current window. The design's sizes are for a 1920×1080 window; they grow and shrink with
 * the window by [k] (between 0.8 and 1.25), so the page keeps its proportions from a laptop to a large
 * monitor. A [compact] (narrow) window centres the form and tightens the margins.
 */
private class LoginSizes(val k: Float, val compact: Boolean) {
    fun dp(design: Float): Dp = (design * k).dp
    fun sp(design: Float): TextUnit = (design * k).sp

    /** The gap between the window's edge and the marks in its corners. */
    val edgeX: Dp get() = if (compact) 24.dp else dp(80f)
    val edgeY: Dp get() = if (compact) 24.dp else dp(64f)

    companion object {
        fun forWindow(width: Dp, height: Dp): LoginSizes {
            val k = minOf(width / 1920.dp, height / 1080.dp).coerceIn(0.8f, 1.25f)
            return LoginSizes(k, compact = width < 960.dp)
        }
    }
}

/**
 * The sign-in page: a dark teal scene (contour lines, a compass with satellites slowly circling it, a
 * route) with the HHTransfer mark at the top left, Accord's logo at the bottom left, and a short form to
 * the right of centre. Sizes follow the window; in a narrow window the form moves to the centre.
 */
@Composable
fun LoginScreen(viewModel: LoginViewModel, appVersion: String) {
    val state by viewModel.state.collectAsState()
    val fonts = rememberLoginFonts()
    BoxWithConstraints(Modifier.fillMaxSize().background(Ground).clipToBounds()) {
        val width = maxWidth
        val height = maxHeight
        val sizes = LoginSizes.forWindow(width, height)

        SceneBackground(Modifier.fillMaxSize())
        // The circuit "A" as a watermark: huge and faint, running off the lower left, as in the design:
        // 84% of the window's width, its left edge 20% of the width past the window, its bottom 21% of
        // the height below it. It is placed by its own layout, so the window's bounds neither shrink nor
        // move it; the layout takes the whole window, and the window's clipping cuts off what runs past
        // the edges.
        Image(
            painterResource(Res.drawable.brand_accord_mark),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            // Faded here rather than with Modifier.alpha, whose layer would be the layout's size.
            alpha = 0.1f,
            modifier = Modifier
                .fillMaxSize()
                .layout { measurable, constraints ->
                    val boxW = constraints.maxWidth
                    val boxH = constraints.maxHeight
                    val markW = boxW * 0.84f
                    val markH = markW * MARK_ASPECT
                    val placeable = measurable.measure(Constraints.fixed(markW.roundToInt(), markH.roundToInt()))
                    layout(boxW, boxH) {
                        placeable.place(x = (-boxW * 0.20f).roundToInt(), y = (boxH * 1.21f - markH).roundToInt())
                    }
                },
        )
        SceneForeground(fonts, Modifier.fillMaxSize())

        AppWordmark(fonts, sizes, Modifier.align(Alignment.TopStart).padding(start = sizes.edgeX, top = sizes.edgeY))
        // The logo needs room under the form; in a short window it steps aside.
        val logoWidth = if (sizes.compact) 200.dp else sizes.dp(320f)
        if (height >= (if (sizes.compact) 720.dp else 600.dp)) {
            BrandLogo(
                modifier = Modifier.align(Alignment.BottomStart).padding(start = sizes.edgeX, bottom = sizes.edgeY),
                maxWidth = logoWidth,
                onDark = true,
            )
        }
        Text(
            stringResource(Res.string.login_app_version, appVersion),
            fontFamily = fonts.body,
            fontSize = 12.sp,
            color = MutedMint,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = sizes.edgeX / 2, bottom = sizes.edgeY / 2),
        )

        // The form sits at about 69% across, as in the design; in a narrow window it is centred. In a very
        // short window it scrolls rather than being cut off.
        val formWidth = minOf(sizes.dp(400f), width - 48.dp)
        val formLeft = if (sizes.compact) (width - formWidth) / 2 else width * 0.6889f - formWidth / 2
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(
                Modifier.fillMaxWidth().heightIn(min = height).padding(vertical = 24.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                EnterGently(Modifier.offset(x = formLeft).width(formWidth)) {
                    SignInForm(
                        state = state,
                        fonts = fonts,
                        sizes = sizes,
                        onPassword = viewModel::setPassword,
                        onTogglePassword = viewModel::togglePasswordVisible,
                        onSubmit = viewModel::signIn,
                    )
                }
            }
        }
    }
}

/** Fades its content in and lifts it a little, once, when the page first shows. */
@Composable
private fun EnterGently(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = visible,
        modifier = modifier,
        enter = fadeIn(tween(420)) + slideInVertically(tween(420)) { it / 14 },
    ) { content() }
}

// ---------------------------------------------------------------------------------------------
// The scene
// ---------------------------------------------------------------------------------------------

/** Scales the design's 900×560 drawing space to cover this area, centred, as SVG's "slice" does. */
private inline fun DrawScope.inDesignSpace(block: DrawScope.() -> Unit) {
    val s = max(size.width / VIEW_W, size.height / VIEW_H)
    withTransform({
        translate((size.width - VIEW_W * s) / 2f, (size.height - VIEW_H * s) / 2f)
        scale(s, s, pivot = Offset.Zero)
    }) { block() }
}

/** The glow and the contour lines, under the Accord mark. */
@Composable
private fun SceneBackground(modifier: Modifier) {
    Canvas(modifier) {
        drawRect(
            Brush.radialGradient(
                0f to GroundLight,
                0.5f to Ground,
                1f to GroundDeep,
                center = Offset(size.width * 0.7f, size.height * 0.5f),
                radius = size.maxDimension * 0.9f,
            ),
        )
        inDesignSpace {
            val stroke = Stroke(width = 1.2f)
            val lineColor = Color.White.copy(alpha = 0.06f)
            for (i in 0 until 12) {
                val start = Offset(-60f + 6 * i, 90f + 36 * i)
                val c1 = Offset(220f + 10 * i, 20f + 32 * i)
                val c2 = Offset(420f - 8 * i, 270f + 24 * i)
                val mid = Offset(650f + 6 * i, 140f + 30 * i)
                val c4 = Offset(900f, 80f + 34 * i)
                val end = Offset(980f, 190f + 30 * i)
                val reflected = mid * 2f - c2
                val path = Path().apply {
                    moveTo(start.x, start.y)
                    cubicTo(c1.x, c1.y, c2.x, c2.y, mid.x, mid.y)
                    cubicTo(reflected.x, reflected.y, c4.x, c4.y, end.x, end.y)
                }
                drawPath(path, lineColor, style = stroke)
            }
        }
    }
}

/** The satellites' orbits, the compass and the route, over the Accord mark. The orbits turn slowly. */
@Composable
private fun SceneForeground(fonts: LoginFonts, modifier: Modifier) {
    val seconds = rememberInfiniteTransition(label = "orbits").animateFloat(
        initialValue = 0f,
        targetValue = 3_600f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 3_600_000, easing = LinearEasing)),
        label = "orbit time",
    )
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        inDesignSpace {
            drawOrbits(seconds)
            drawCompass(measurer, fonts.heading)
            drawRoute()
        }
    }
}

/** Three tilted orbits, each turning at its own pace about the compass. Reads the time only here, in drawing. */
private fun DrawScope.drawOrbits(seconds: State<Float>) {
    val t = seconds.value
    // Orbit A: every 90 s.
    rotate(t / 90f * 360f, pivot = Hub) {
        rotate(-18f, pivot = Hub) {
            drawOrbit(330f, 118f, Mint.copy(alpha = 0.22f), 1.2f, PathEffect.dashPathEffect(floatArrayOf(3f, 7f)))
            drawCircle(Mint.copy(alpha = 0.15f), radius = 10f, center = Offset(950f, 280f))
            drawSatellite(Offset(950f, 280f), -25f, 1f, Mint)
            drawSatellite(Offset(290f, 280f), 30f, 0.75f, Color.White.copy(alpha = 0.75f))
        }
    }
    // Orbit B: every 130 s, the other way.
    rotate(-t / 130f * 360f, pivot = Hub) {
        rotate(38f, pivot = Hub) {
            drawOrbit(300f, 150f, Color.White.copy(alpha = 0.12f), 1f, null)
            drawCircle(Mint.copy(alpha = 0.15f), radius = 9f, center = Offset(320f, 280f))
            drawSatellite(Offset(320f, 280f), 15f, 0.9f, Mint)
            drawSatellite(Offset(620f, 430f), -40f, 0.75f, Color.White.copy(alpha = 0.75f))
        }
    }
    // Orbit C: every 110 s.
    rotate(t / 110f * 360f, pivot = Hub) {
        rotate(78f, pivot = Hub) {
            drawOrbit(270f, 96f, Mint.copy(alpha = 0.16f), 1f, PathEffect.dashPathEffect(floatArrayOf(1f, 6f)), StrokeCap.Round)
            drawSatellite(Offset(890f, 280f), -60f, 0.85f, Mint)
            drawSatellite(Offset(620f, 184f), 20f, 0.65f, Color.White.copy(alpha = 0.7f))
        }
    }
}

private fun DrawScope.drawOrbit(rx: Float, ry: Float, color: Color, width: Float, dash: PathEffect?, cap: StrokeCap = StrokeCap.Butt) {
    drawOval(
        color,
        topLeft = Offset(Hub.x - rx, Hub.y - ry),
        size = Size(rx * 2, ry * 2),
        style = Stroke(width = width, pathEffect = dash, cap = cap),
    )
}

/** A small satellite: a body between two solar panels. */
private fun DrawScope.drawSatellite(at: Offset, degrees: Float, factor: Float, color: Color) {
    withTransform({
        translate(at.x, at.y)
        rotate(degrees, pivot = Offset.Zero)
        scale(factor, factor, pivot = Offset.Zero)
    }) {
        drawLine(color, Offset(-6f, 0f), Offset(6f, 0f), strokeWidth = 1.4f)
        for (left in listOf(-15f, 6f)) {
            val topLeft = Offset(left, -3.5f)
            val panel = Size(9f, 7f)
            drawRoundRect(color.copy(alpha = color.alpha * 0.22f), topLeft, panel, CornerRadius(1f))
            drawRoundRect(color, topLeft, panel, CornerRadius(1f), style = Stroke(width = 1.3f))
        }
        drawRoundRect(color, Offset(-4f, -4.5f), Size(8f, 9f), CornerRadius(2f))
    }
}

/** The compass rose about the hub: a dark disc, a ring of fine ticks, heavier ticks every 45°, and N in red. */
private fun DrawScope.drawCompass(measurer: TextMeasurer, font: FontFamily) {
    drawCircle(GroundDeep.copy(alpha = 0.35f), radius = 230f, center = Hub)
    drawCircle(Color.White.copy(alpha = 0.1f), radius = 170f, center = Hub, style = Stroke(width = 1f))
    for (step in 0 until 72) {
        val major = step % 9 == 0
        rotate(step * 5f, pivot = Hub) {
            if (major) {
                drawLine(Color.White.copy(alpha = 0.35f), Offset(Hub.x + 170f, Hub.y), Offset(Hub.x + 182f, Hub.y), strokeWidth = 1.6f)
            } else {
                drawLine(Color.White.copy(alpha = 0.12f), Offset(Hub.x + 170f, Hub.y), Offset(Hub.x + 176f, Hub.y), strokeWidth = 1f)
            }
        }
    }
    val letter = TextStyle(fontFamily = font, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.45f))
    drawCentredText(measurer, "E", Offset(Hub.x + 196f, Hub.y), letter)
    drawCentredText(measurer, "S", Offset(Hub.x, Hub.y + 196f), letter)
    drawCentredText(measurer, "W", Offset(Hub.x - 196f, Hub.y), letter)
    val needle = Path().apply {
        moveTo(Hub.x, Hub.y - 190f)
        lineTo(Hub.x + 9f, Hub.y - 164f)
        lineTo(Hub.x, Hub.y - 169f)
        lineTo(Hub.x - 9f, Hub.y - 164f)
        close()
    }
    drawPath(needle, NorthRed)
    drawCentredText(measurer, "N", Offset(Hub.x, Hub.y - 205f), TextStyle(fontFamily = font, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NorthRed))
}

/**
 * Draws [text] centred on [at], in the design's units: the text is laid out at its size in the design
 * and shrunk back by the density, since the drawing space is already scaled to the window.
 */
private fun DrawScope.drawCentredText(measurer: TextMeasurer, text: String, at: Offset, style: TextStyle) {
    val layout = measurer.measure(text, style)
    val shrink = 1f / density
    withTransform({
        translate(at.x, at.y)
        scale(shrink, shrink, pivot = Offset.Zero)
    }) {
        drawText(layout, topLeft = Offset(-layout.size.width / 2f, -layout.size.height / 2f))
    }
}

/** The dotted route running in from the left to the compass, with two waypoints. */
private fun DrawScope.drawRoute() {
    val c2 = Offset(240f, 200f)
    val mid = Offset(330f, 180f)
    val reflected = mid * 2f - c2
    val route = Path().apply {
        moveTo(60f, 170f)
        cubicTo(160f, 140f, c2.x, c2.y, mid.x, mid.y)
        cubicTo(reflected.x, reflected.y, 420f, 250f, 450f, 280f)
    }
    drawPath(
        route,
        Mint,
        style = Stroke(width = 2.5f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 9f))),
    )
    for (point in listOf(Offset(60f, 170f), mid)) {
        drawCircle(Ground, radius = 5.5f, center = point)
        drawCircle(Mint, radius = 5.5f, center = point, style = Stroke(width = 2.2f))
    }
}

// ---------------------------------------------------------------------------------------------
// HHTransfer mark
// ---------------------------------------------------------------------------------------------

/** The HHTransfer icon beside its name, "HH" in white and "Transfer" in mint, over a short mint bar. */
@Composable
private fun AppWordmark(fonts: LoginFonts, sizes: LoginSizes, modifier: Modifier = Modifier) {
    // In a narrow window the mark is smaller, so it stays clear of the centred form.
    val shrink = if (sizes.compact) 0.7f else 1f
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sizes.dp(18f * shrink))) {
        HHTransferIcon(Modifier.size(sizes.dp(64f * shrink)))
        Column(verticalArrangement = Arrangement.spacedBy(sizes.dp(4f))) {
            Text(
                buildAnnotatedString {
                    append("HH")
                    withStyle(SpanStyle(color = Mint)) { append("Transfer") }
                },
                color = Color.White,
                fontFamily = fonts.heading,
                fontSize = sizes.sp(38f * shrink),
                lineHeight = sizes.sp(38f * shrink),
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.02.em,
            )
            Box(Modifier.size(width = sizes.dp(56f * shrink), height = 3.dp).background(Mint, RoundedCornerShape(2.dp)))
        }
    }
}

/** The app icon: a computer sending to a handheld, on a dark teal tile with faint contours. Drawn in a 92×92 box. */
@Composable
private fun HHTransferIcon(modifier: Modifier = Modifier) {
    Canvas(modifier.semantics { contentDescription = "HHTransfer" }) {
        val s = size.minDimension / 92f
        withTransform({
            scale(s, s, pivot = Offset.Zero)
            translate(-4f, -4f)
        }) {
            val tile = Path().apply {
                addRoundRect(androidx.compose.ui.geometry.RoundRect(4f, 4f, 96f, 96f, CornerRadius(22f)))
            }
            drawPath(tile, Brush.linearGradient(listOf(Color(0xFF17493F), Color(0xFF0B1F1C)), start = Offset(4f, 4f), end = Offset(96f, 96f)))
            clipPath(tile) {
                for (i in 0 until 6) {
                    val rx = 14f + 11f * i
                    val ry = 9f + 8f * i
                    drawOval(Color.White.copy(alpha = 0.06f), Offset(72f - rx, 78f - ry), Size(rx * 2, ry * 2), style = Stroke(width = 1.2f))
                }
                val line = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                // The computer.
                drawRoundRect(Color.White, Offset(20f, 30f), Size(38f, 28f), CornerRadius(4f), style = Stroke(width = 3f))
                drawLine(Color.White, Offset(30f, 66f), Offset(48f, 66f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(39f, 58f), Offset(39f, 66f), strokeWidth = 3f, cap = StrokeCap.Round)
                // The handheld.
                drawRoundRect(Ground, Offset(64f, 36f), Size(18f, 32f), CornerRadius(4f))
                drawRoundRect(Mint, Offset(64f, 36f), Size(18f, 32f), CornerRadius(4f), style = Stroke(width = 3f))
                drawCircle(Mint, radius = 1.8f, center = Offset(73f, 62f))
                // Data on its way: dots, then an arrowhead.
                for (x in listOf(30f, 36f, 42f, 48f)) drawCircle(Mint, radius = 1.5f, center = Offset(x, 44f))
                val arrow = Path().apply {
                    moveTo(44f, 40f)
                    lineTo(49f, 44f)
                    lineTo(44f, 48f)
                }
                drawPath(arrow, Mint, style = line)
            }
            drawRoundRect(Color.White.copy(alpha = 0.14f), Offset(4.5f, 4.5f), Size(91f, 91f), CornerRadius(21.5f), style = Stroke(width = 1f))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The form
// ---------------------------------------------------------------------------------------------

@Composable
private fun SignInForm(
    state: LoginUiState,
    fonts: LoginFonts,
    sizes: LoginSizes,
    onPassword: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onSubmit: () -> Unit,
) {
    val passwordFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { passwordFocus.requestFocus() } }
    // After a wrong attempt the password is cleared; put the cursor back there.
    LaunchedEffect(state.error) { if (state.error != null && !state.isLocked) runCatching { passwordFocus.requestFocus() } }

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(Res.string.login_welcome),
            color = Color.White,
            fontFamily = fonts.heading,
            fontSize = sizes.sp(40f),
            lineHeight = sizes.sp(48f),
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(sizes.dp(22f)))
        PasswordField(state, fonts, sizes, onPassword, onTogglePassword, onSubmit, passwordFocus)
        ErrorBanner(state.error?.asString(), locked = state.isLocked, fonts = fonts, sizes = sizes)
        Spacer(Modifier.height(sizes.dp(22f)))
        Button(
            onClick = onSubmit,
            enabled = state.canSubmit,
            shape = RoundedCornerShape(sizes.dp(14f)),
            colors = ButtonDefaults.buttonColors(
                containerColor = Mint,
                contentColor = Ground,
                disabledContainerColor = Mint.copy(alpha = 0.35f),
                disabledContentColor = Ground.copy(alpha = 0.7f),
            ),
            // Never under 48 dp tall, however small the window, so it stays easy to hit.
            modifier = Modifier.fillMaxWidth().height(maxOf(48.dp, sizes.dp(56f))),
        ) {
            val label = TextStyle(fontFamily = fonts.body, fontSize = sizes.sp(16f), fontWeight = FontWeight.Bold)
            if (state.isSigningIn) {
                CircularProgressIndicator(Modifier.size(sizes.dp(18f)), color = Ground, strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(Res.string.login_signing_in), style = label)
            } else {
                Text(stringResource(Res.string.login_sign_in), style = label)
            }
        }
    }
}

/** The password field: glass on the dark ground, with a mint outline and halo while it has the cursor. */
@Composable
private fun PasswordField(
    state: LoginUiState,
    fonts: LoginFonts,
    sizes: LoginSizes,
    onPassword: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onSubmit: () -> Unit,
    focusRequester: FocusRequester,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val isError = state.error != null && !state.isLocked
    val outline = when {
        isError -> NorthRed
        focused -> Mint
        else -> Color.White.copy(alpha = 0.22f)
    }
    val radius = sizes.dp(14f)
    val shape = RoundedCornerShape(radius)
    val label = stringResource(Res.string.login_password)
    val textSize = sizes.sp(15f)

    BasicTextField(
        value = state.password,
        onValueChange = onPassword,
        enabled = !state.isSigningIn,
        singleLine = true,
        textStyle = TextStyle(color = Color.White, fontFamily = fonts.body, fontSize = textSize),
        cursorBrush = SolidColor(Mint),
        visualTransformation = if (state.passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        interactionSource = interaction,
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .onEnter(onSubmit)
            .semantics { contentDescription = label },
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(maxOf(48.dp, sizes.dp(56f)))
                    // The halo: a soft 5 dp ring just outside the outline while focused, as in the design.
                    .drawBehind {
                        if (focused && !isError) {
                            val ring = 5.dp.toPx()
                            drawRoundRect(
                                outline.copy(alpha = 0.10f),
                                topLeft = Offset(-ring / 2, -ring / 2),
                                size = Size(size.width + ring, size.height + ring),
                                cornerRadius = CornerRadius(radius.toPx() + ring / 2),
                                style = Stroke(width = ring),
                            )
                        }
                    }
                    .background(Color.White.copy(alpha = 0.06f), shape)
                    .border(1.5.dp, outline, shape)
                    .padding(start = sizes.dp(16f), end = 4.dp),
            ) {
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (state.password.isEmpty()) {
                            Text(label, color = MutedMint, fontFamily = fonts.body, fontSize = textSize)
                        }
                        inner()
                    }
                    IconButton(onClick = onTogglePassword) {
                        Icon(
                            if (state.passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (state.passwordVisible) stringResource(Res.string.login_hide_password) else stringResource(Res.string.login_show_password),
                            tint = MutedMint,
                            modifier = Modifier.size(sizes.dp(18f)),
                        )
                    }
                }
            }
        },
    )
}

/** A wrong password, or the pause after too many: slides open under the field. */
@Composable
private fun ErrorBanner(message: String?, locked: Boolean, fonts: LoginFonts, sizes: LoginSizes) {
    // Keep the last message while the banner closes, so its text doesn't vanish mid-animation.
    var shown by remember { mutableStateOf(message) }
    if (message != null) shown = message
    val content = if (locked) Color(0xFFFFD38A) else Color(0xFFFFB4AB)
    val container = if (locked) Color(0xFFF2B33D).copy(alpha = 0.14f) else NorthRed.copy(alpha = 0.16f)
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        Row(
            Modifier.padding(top = sizes.dp(12f)).fillMaxWidth()
                .background(container, RoundedCornerShape(sizes.dp(12f)))
                .padding(horizontal = sizes.dp(14f), vertical = sizes.dp(10f)),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (locked) Icons.Outlined.Timer else Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(sizes.dp(18f)),
            )
            Text(shown.orEmpty(), fontFamily = fonts.body, fontSize = sizes.sp(14f), color = content)
        }
    }
}


/** Runs [action] on Enter (either Enter key), so the form submits from the keyboard on the desktop. */
private fun Modifier.onEnter(action: () -> Unit): Modifier = onPreviewKeyEvent { event ->
    if (event.type == KeyEventType.KeyDown && (event.key == Key.Enter || event.key == Key.NumPadEnter)) {
        action()
        true
    } else {
        false
    }
}
