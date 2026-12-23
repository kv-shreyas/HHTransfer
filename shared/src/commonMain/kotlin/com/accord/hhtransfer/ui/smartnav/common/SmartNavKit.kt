package com.accord.hhtransfer.ui.smartnav.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.smartnav_page_overview
import com.accord.hhtransfer.ui.smartnav.SmartNavScreen
import com.accord.hhtransfer.ui.smartnav.navigation.color
import com.accord.hhtransfer.ui.smartnav.navigation.icon
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import com.accord.hhtransfer.ui.theme.cardBorder
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// Building blocks shared by the SmartNav screens, following the canvas's design system.

/** White card with the design's 14 dp radius and hairline border. */
@Composable
internal fun Card(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(20.dp),
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        border = border ?: cardBorder(),
        shadowElevation = 1.dp,
    ) {
        Column(Modifier.padding(padding), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

/** Card title with an optional description under it and actions on the right. */
@Composable
internal fun CardHeader(title: String, description: String? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            description?.let { Muted(it) }
        }
        actions()
    }
}

@Composable
internal fun Muted(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}

/** Small uppercase label above a heading. */
@Composable
internal fun Eyebrow(text: String) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
}

/** Status label. Pairs colour with text, so the meaning never depends on colour alone. */
@Composable
internal fun Pill(text: String, tone: Tone, dot: Boolean = false, icon: ImageVector? = null) {
    Row(
        Modifier.background(tone.container, CircleShape).padding(horizontal = 8.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot) Box(Modifier.size(6.dp).background(tone.content, CircleShape))
        icon?.let { Icon(it, contentDescription = null, tint = tone.content, modifier = Modifier.size(12.dp)) }
        Text(text, style = MaterialTheme.typography.labelMedium, color = tone.content, lineHeight = 18.sp, maxLines = 1)
    }
}

/** Rounded square icon tile in a task's category tint. */
@Composable
internal fun Tile(icon: ImageVector, tone: Tone, size: Dp = 44.dp) {
    Box(
        Modifier.size(size).background(tone.container, RoundedCornerShape(size * 0.27f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tone.content, modifier = Modifier.size(size * 0.5f))
    }
}

/** What a page's back button says: the page one level up. Set by SmartNavScreen; Overview when not set. */
internal val LocalBackLabel = staticCompositionLocalOf<String?> { null }

/** A task screen's title row, with its category tile and a button back to the page above it. */
@Composable
internal fun PageHeading(icon: ImageVector, tone: Tone, title: String, subtitle: String?, onOverview: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Tile(icon, tone, size = 48.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        SecondaryButton(LocalBackLabel.current ?: stringResource(Res.string.smartnav_page_overview), onOverview, icon = Icons.AutoMirrored.Outlined.ArrowBack)
    }
}

/** The screen's one primary action: cobalt, 44 dp tall. */
@Composable
internal fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    busy: Boolean = false,
) {
    Button(
        onClick,
        enabled = enabled && !busy,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.height(44.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
    ) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
internal fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
        contentPadding = PaddingValues(horizontal = 14.dp),
        modifier = modifier.height(40.dp),
    ) {
        icon?.let {
            Icon(it, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun TextAction(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    TextButton(onClick, enabled = enabled, shape = MaterialTheme.shapes.extraSmall, contentPadding = PaddingValues(horizontal = 10.dp)) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Bottom bar of a task card: what the action will do, then the action itself. */
@Composable
internal fun ActionFooter(summary: String, detail: String?, actions: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(summary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            detail?.let { Muted(it) }
        }
        actions()
    }
}

/** Informational callout in the cobalt tint. */
@Composable
internal fun InfoCallout(text: String, tone: Tone = HHTheme.colors.info, icon: ImageVector = Icons.Outlined.Info) {
    Row(
        Modifier.fillMaxWidth().background(tone.container, RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tone.content, modifier = Modifier.size(18.dp).padding(top = 1.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = tone.content)
    }
}

/** A path, shortened so the long SmartNav app folder stays readable. */
@Composable
internal fun PathText(path: String, modifier: Modifier = Modifier) {
    Text(
        displayPath(path),
        style = CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 18.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

internal fun displayPath(path: String): String =
    if (path.startsWith(SmartNavLayout.APP_ROOT)) "…/SmartNavV3" + path.removePrefix(SmartNavLayout.APP_ROOT) else path

/** "1 file", "3 files": [count] with its noun, from a `count_*` plurals resource. */
@Composable
internal fun countOf(noun: PluralStringResource, count: Int): String = pluralStringResource(noun, count, count)

/** SmartNav's product name, shown as-is in every language. */
internal const val SMARTNAV_BRAND = "SmartNav"
