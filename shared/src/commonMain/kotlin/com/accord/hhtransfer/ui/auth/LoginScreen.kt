package com.accord.hhtransfer.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.presentation.auth.LoginUiState
import com.accord.hhtransfer.presentation.auth.LoginViewModel
import com.accord.hhtransfer.ui.components.BrandLogo
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.SidebarColors
import com.accord.hhtransfer.ui.theme.cardBorder
import kotlin.random.Random
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.login_app_version
import com.accord.hhtransfer.resources.login_copyright
import com.accord.hhtransfer.resources.login_feature_maps_body
import com.accord.hhtransfer.resources.login_feature_maps_title
import com.accord.hhtransfer.resources.login_feature_updates_body
import com.accord.hhtransfer.resources.login_feature_updates_title
import com.accord.hhtransfer.resources.login_feature_usb_body
import com.accord.hhtransfer.resources.login_feature_usb_title
import com.accord.hhtransfer.resources.login_headline_emphasis
import com.accord.hhtransfer.resources.login_hide_password
import com.accord.hhtransfer.resources.login_local_accounts
import com.accord.hhtransfer.resources.login_password
import com.accord.hhtransfer.resources.login_password_placeholder
import com.accord.hhtransfer.resources.login_show_password
import com.accord.hhtransfer.resources.login_sign_in
import com.accord.hhtransfer.resources.login_signing_in
import com.accord.hhtransfer.resources.login_subtitle
import com.accord.hhtransfer.resources.login_tagline
import com.accord.hhtransfer.resources.login_welcome
import org.jetbrains.compose.resources.stringResource
import com.accord.hhtransfer.resources.login_headline
import com.accord.hhtransfer.presentation.common.asString

// Accord's teal, taken from the circuit "A" in the logo. The brand panel keeps it whatever accent is chosen.
private val BrandTeal = Color(0xFF22B5B8)
private val BrandTealDeep = Color(0xFF0F7F84)

/**
 * The sign-in page: Accord's brand on the ink to the left, the sign-in card on the app's canvas to the
 * right. In a narrow window the brand panel steps aside and the logo sits above the card.
 */
@Composable
fun LoginScreen(viewModel: LoginViewModel, appVersion: String) {
    val state by viewModel.state.collectAsState()
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth >= 820.dp
            val brandWidth = (maxWidth * 0.44f).coerceIn(360.dp, 580.dp)
            Row(Modifier.fillMaxSize()) {
                if (wide) {
                    BrandPanel(appVersion, Modifier.width(brandWidth).fillMaxHeight())
                }
                Box(Modifier.weight(1f).fillMaxHeight().background(canvasWash()), contentAlignment = Alignment.Center) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        EnterGently {
                            Column(Modifier.widthIn(max = 420.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                if (!wide) {
                                    BrandLogo(maxWidth = 150.dp)
                                    Spacer(Modifier.height(28.dp))
                                }
                                SignInCard(
                                    state = state,
                                    onPassword = viewModel::setPassword,
                                    onTogglePassword = viewModel::togglePasswordVisible,
                                    onSubmit = viewModel::signIn,
                                )
                                Spacer(Modifier.height(20.dp))
                                OfflineNote(if (wide) null else appVersion)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The app canvas's wash: the accent's tint at the bottom fading to a quiet slate at the top, as in the app. */
@Composable
private fun canvasWash(): Brush = Brush.verticalGradient(
    colorStops = arrayOf(
        0f to MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        0.70f to MaterialTheme.colorScheme.background.copy(alpha = 0f),
        1f to MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
    ),
    startY = Float.POSITIVE_INFINITY,
    endY = 0f,
)

/** Fades its content in and lifts it a little, once, when the page first shows. */
@Composable
private fun EnterGently(content: @Composable () -> Unit) {
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = visible,
        enter = fadeIn(tween(420)) + slideInVertically(tween(420)) { it / 14 },
    ) { content() }
}

// ---------------------------------------------------------------------------------------------
// Brand panel
// ---------------------------------------------------------------------------------------------

@Composable
private fun BrandPanel(appVersion: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(SidebarColors.background)
            .drawBehind {
                // The teal glow rising from the lower left, as on the app icon.
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(BrandTeal.copy(alpha = 0.34f), BrandTealDeep.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 1.04f),
                        radius = size.maxDimension * 0.95f,
                    ),
                )
                // A faint cool sheen across the top, so the ink has depth.
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1B2A4A).copy(alpha = 0.55f), Color.Transparent),
                        endY = size.height * 0.45f,
                    ),
                )
            },
    ) {
        CircuitTraces(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 44.dp)) {
            BrandLogo(maxWidth = 132.dp, onDark = true)
            Spacer(Modifier.weight(1f))

            Text(
                "HHTRANSFER",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.4.sp),
                color = BrandTeal,
            )
            Spacer(Modifier.height(14.dp))
            // One sentence for translators; the emphasised words are coloured wherever they fall.
            val emphasis = stringResource(Res.string.login_headline_emphasis)
            val headlineText = stringResource(Res.string.login_headline, emphasis)
            val headline = buildAnnotatedString {
                append(headlineText)
                val start = headlineText.lastIndexOf(emphasis)
                if (start >= 0) addStyle(SpanStyle(color = BrandTeal), start, start + emphasis.length)
            }
            Text(
                headline,
                style = TextStyle(fontSize = 34.sp, lineHeight = 42.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.6).sp),
                color = SidebarColors.textStrong,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                stringResource(Res.string.login_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = SidebarColors.textSubtle,
                modifier = Modifier.widthIn(max = 380.dp),
            )
            Spacer(Modifier.height(32.dp))
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                BrandFeature(Icons.Outlined.Usb, stringResource(Res.string.login_feature_usb_title), stringResource(Res.string.login_feature_usb_body))
                BrandFeature(Icons.Outlined.Map, stringResource(Res.string.login_feature_maps_title), stringResource(Res.string.login_feature_maps_body))
                BrandFeature(Icons.Outlined.SystemUpdateAlt, stringResource(Res.string.login_feature_updates_title), stringResource(Res.string.login_feature_updates_body))
            }

            Spacer(Modifier.weight(1.3f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.login_copyright), style = MaterialTheme.typography.bodySmall, color = SidebarColors.textMuted)
                Box(Modifier.size(3.dp).background(SidebarColors.textMuted, CircleShape))
                Text(stringResource(Res.string.login_app_version, appVersion), style = MaterialTheme.typography.bodySmall, color = SidebarColors.textMuted)
            }
        }
    }
}

@Composable
private fun BrandFeature(icon: ImageVector, title: String, body: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(38.dp)
                .background(BrandTeal.copy(alpha = 0.10f), RoundedCornerShape(11.dp))
                .border(1.dp, BrandTeal.copy(alpha = 0.22f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = BrandTeal, modifier = Modifier.size(19.dp))
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = SidebarColors.textStrong)
            Text(body, style = MaterialTheme.typography.bodySmall, color = SidebarColors.textMuted)
        }
    }
}

/**
 * Circuit traces in the upper right, echoing the circuit "A" of the logo: lines that run in from the
 * edge, turn down at 45°, and end in a ring. Seeded, so they are the same every time.
 */
@Composable
private fun CircuitTraces(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val random = Random(11)
        val unit = 1.dp.toPx()
        val line = Stroke(width = 1.6f * unit)
        // Kept to the upper right, clear of the headline and the logo.
        val traces = 9
        val top = size.height * 0.03f
        val gap = size.height * 0.026f
        for (i in 0 until traces) {
            val y = top + i * gap
            val run = size.width * (0.08f + random.nextFloat() * 0.20f) + i * 4 * unit
            val drop = (14 + random.nextInt(26)) * unit
            val turnX = size.width - run
            val endX = turnX - drop
            val endY = y + drop
            // Nearer the top and the edge reads stronger; the traces fade as they reach into the panel.
            val alpha = 0.28f - i * 0.022f
            val color = BrandTeal.copy(alpha = alpha.coerceAtLeast(0.06f))
            val path = Path().apply {
                moveTo(size.width + 4 * unit, y)
                lineTo(turnX, y)
                lineTo(endX, endY)
            }
            drawPath(path, color, style = line)
            drawCircle(color, radius = 5f * unit, center = Offset(endX, endY), style = line)
            // A solder pad partway along some of the runs.
            if (random.nextFloat() < 0.5f) {
                drawCircle(color, radius = 2.2f * unit, center = Offset(turnX + run * 0.45f, y))
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Sign-in card
// ---------------------------------------------------------------------------------------------

@Composable
private fun SignInCard(
    state: LoginUiState,
    onPassword: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onSubmit: () -> Unit,
) {
    val passwordFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { passwordFocus.requestFocus() } }
    // After a wrong attempt the password is cleared; put the cursor back there.
    LaunchedEffect(state.error) { if (state.error != null && !state.isLocked) runCatching { passwordFocus.requestFocus() } }

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = cardBorder(),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 32.dp, vertical = 32.dp)) {
            Text(stringResource(Res.string.login_welcome), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(Res.string.login_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(28.dp))
            FieldLabel(stringResource(Res.string.login_password))
            OutlinedTextField(
                value = state.password,
                onValueChange = onPassword,
                singleLine = true,
                enabled = !state.isSigningIn,
                isError = state.error != null && !state.isLocked,
                placeholder = { Text(stringResource(Res.string.login_password_placeholder)) },
                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    IconButton(onClick = onTogglePassword) {
                        Icon(
                            if (state.passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (state.passwordVisible) stringResource(Res.string.login_hide_password) else stringResource(Res.string.login_show_password),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                visualTransformation = if (state.passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                shape = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                modifier = Modifier.fillMaxWidth().focusRequester(passwordFocus).onEnter(onSubmit),
            )

            ErrorBanner(state.error?.asString(), locked = state.isLocked)

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onSubmit,
                enabled = state.canSubmit,
                shape = RoundedCornerShape(10.dp),
                contentPadding = ButtonDefaults.ContentPadding,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                if (state.isSigningIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(Res.string.login_signing_in), style = MaterialTheme.typography.titleSmall)
                } else {
                    Text(stringResource(Res.string.login_sign_in), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}



/** A wrong password, or the pause after too many: slides open under the fields. */
@Composable
private fun ErrorBanner(message: String?, locked: Boolean) {
    // Keep the last message while the banner closes, so its text doesn't vanish mid-animation.
    var shown by remember { mutableStateOf(message) }
    if (message != null) shown = message
    val tone = if (locked) HHTheme.colors.warning else HHTheme.colors.danger
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        Row(
            Modifier.padding(top = 16.dp).fillMaxWidth()
                .background(tone.container, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (locked) Icons.Outlined.Timer else Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = tone.content,
                modifier = Modifier.size(18.dp),
            )
            Text(shown.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = tone.content)
        }
    }
}

@Composable
private fun OfflineNote(appVersion: String?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
            Text(
                stringResource(Res.string.login_local_accounts),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // In a narrow window the brand panel, which carries the version, is hidden.
        appVersion?.let {
            Text(stringResource(Res.string.login_app_version, it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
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
