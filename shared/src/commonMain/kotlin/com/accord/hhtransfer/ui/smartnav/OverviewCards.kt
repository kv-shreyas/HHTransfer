package com.accord.hhtransfer.ui.smartnav

import com.accord.hhtransfer.ui.theme.cardBorder
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.presentation.smartnav.TaskState
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.runtime.remember
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_failed_count
import com.accord.hhtransfer.resources.common_x_of_y
import org.jetbrains.compose.resources.stringResource

/** A dashboard card is at least this wide and tall; a row holds at most [DASH_MAX_COLUMNS]. */
private val DASH_CARD_MIN_WIDTH = 240.dp
private val DASH_CARD_MIN_HEIGHT = 168.dp
private const val DASH_MAX_COLUMNS = 4

/** What one dashboard card shows: its tile, a status on the right, a name, and what is staged. */
internal class DashCardData(
    val icon: ImageVector,
    val tone: Tone,
    val title: String,
    val summary: String,
    val status: @Composable () -> Unit = {},
    val onClick: () -> Unit,
)

/**
 * The cards in a FlowRow. The column count follows the width (one to four), cards in a row share its
 * height, and a last row that isn't full keeps the card width instead of stretching.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CardGrid(cards: List<DashCardData>) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = (maxWidth / DASH_CARD_MIN_WIDTH).toInt().coerceIn(1, minOf(DASH_MAX_COLUMNS, cards.size))
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            maxItemsInEachRow = columns,
        ) {
            cards.forEach { card -> DashCard(card, Modifier.weight(1f).fillMaxRowHeight()) }
            repeat((columns - cards.size % columns) % columns) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/**
 * One card: a strip in its colour along the top, its tile and
 * status, the name, and what is staged with an arrow. The whole card opens the page; it lifts on
 * hover or keyboard focus.
 */
@Composable
internal fun DashCard(card: DashCardData, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val elevation by animateDpAsState(if (hovered || focused) 6.dp else 1.dp, label = "dashElevation")
    val borderColor by animateColorAsState(
        when {
            focused -> MaterialTheme.colorScheme.primary
            hovered -> MaterialTheme.colorScheme.outline
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "dashBorder",
    )
    Surface(
        onClick = card.onClick,
        interactionSource = interaction,
        // Square on top, where the colour strip runs edge to edge; rounded at the bottom.
        shape = MaterialTheme.shapes.medium.copy(topStart = CornerSize(0.dp), topEnd = CornerSize(0.dp)),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(if (focused) 1.5.dp else cardBorder().width, borderColor),
        shadowElevation = elevation,
        modifier = modifier.heightIn(min = DASH_CARD_MIN_HEIGHT),
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(8.dp).background(card.tone.content))
            Column(Modifier.padding(20.dp).weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Tile(card.icon, card.tone, size = 48.dp)
                    Spacer(Modifier.weight(1f))
                    card.status()
                }
                Spacer(Modifier.weight(1f))
                Text(
                    card.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 18.dp),
                )
                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        card.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = if (hovered || focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * A titled block of a page: an optional [icon] tile in its [tone], the title and a line about it,
 * actions on the right, then the content. Sections that sit side by side pass the same
 * [subtitleLines], so their headings are the same height and their content starts level.
 */
@Composable
internal fun Section(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tone: Tone = HHTheme.colors.neutral,
    subtitleLines: Int = 1,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    Column(modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            icon?.let { Tile(it, tone, size = 40.dp) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
                subtitle?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        minLines = subtitleLines,
                    )
                }
            }
            actions()
        }
        content()
    }
}

@Composable
internal fun TaskPill(status: TaskState, doneLabel: String, idle: Pair<String, Tone>? = null) {
    when (status) {
        is TaskState.Done -> Pill(doneLabel, HHTheme.colors.success, icon = Icons.Outlined.Check)
        is TaskState.Running -> Pill(stringResource(Res.string.common_x_of_y, status.finished, status.total), HHTheme.colors.info, dot = true)
        is TaskState.Failed -> Pill(stringResource(Res.string.common_failed_count, status.failed), HHTheme.colors.danger)
        TaskState.NotRun -> idle?.let { Pill(it.first, it.second) }
    }
}
