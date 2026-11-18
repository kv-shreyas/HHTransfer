package com.accord.hhtransfer.client.presentation.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.client.presentation.theme.InkColors

/** What the header's status line says about the link to the host. */
enum class LinkStatus { Offline, Pending, Online, Error }

/**
 * The dark ink band at the top of every screen, drawn under the status bar. It carries the app's
 * mark like the desktop's sidebar does, and a one-line [status] of the link to the host.
 */
@Composable
fun InkHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    navigation: (@Composable () -> Unit)? = null,
    status: Pair<LinkStatus, String>? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(
        modifier.fillMaxWidth().background(InkColors.background).statusBarsPadding()
            .padding(start = if (navigation != null) 4.dp else 16.dp, end = 4.dp, top = 8.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (navigation != null) {
                navigation()
            } else {
                Box(Modifier.size(38.dp).background(InkColors.logo, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = InkColors.textStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkColors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            actions()
        }
        status?.let { (kind, text) ->
            StatusStrip(kind, text, Modifier.padding(start = if (navigation != null) 12.dp else 0.dp, end = 12.dp))
        }
    }
}

/** The link status in a dark inset card: a coloured dot and words, so colour is never the only cue. */
@Composable
private fun StatusStrip(kind: LinkStatus, text: String, modifier: Modifier = Modifier) {
    val dot by animateColorAsState(
        when (kind) {
            LinkStatus.Offline -> InkColors.textMuted
            LinkStatus.Pending -> InkColors.warning
            LinkStatus.Online -> InkColors.online
            LinkStatus.Error -> InkColors.error
        },
        label = "statusDot",
    )
    Row(
        modifier.fillMaxWidth()
            .background(InkColors.card, RoundedCornerShape(10.dp))
            .border(1.dp, InkColors.cardBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).background(dot, CircleShape))
        Text(text, style = MaterialTheme.typography.labelLarge, color = InkColors.text, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** An icon button tinted for the ink header. */
@Composable
fun InkIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    IconButton(onClick) { Icon(icon, contentDescription = contentDescription, tint = InkColors.text) }
}
