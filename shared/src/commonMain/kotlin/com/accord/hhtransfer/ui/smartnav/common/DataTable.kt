package com.accord.hhtransfer.ui.smartnav.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.ui.smartnav.navigation.TickBox

/** The tick column's width, header and rows alike. */
private val TICK_WIDTH = 36.dp

/**
 * One column of a [DataTable]: its heading, and either a share of the spare width ([weight]) or a fixed
 * [width]. [end] puts its cells against the right edge, as for actions.
 */
internal data class TableColumn(val title: String, val weight: Float = 1f, val width: Dp? = null, val end: Boolean = false)

/** A cell's room in its row, as its [column] says. */
internal fun RowScope.cell(column: TableColumn): Modifier =
    if (column.width != null) Modifier.width(column.width) else Modifier.weight(column.weight)

/**
 * A white, rounded, bordered table: [header] on a pale band, then [body] (header and rows from
 * [TableHeader] and [TableRow]). The frame clips its rows, so the corners stay round.
 */
@Composable
internal fun DataTable(modifier: Modifier = Modifier, header: @Composable () -> Unit, body: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Column(modifier.clip(shape).background(colors.surfaceContainerLowest).border(1.dp, colors.outlineVariant, shape)) {
        Box(Modifier.fillMaxWidth().background(colors.surfaceContainerLow)) { header() }
        body()
    }
}

/**
 * The headings, small and upper case. With [allTicked] it starts with a box that ticks every row
 * (or clears them, once all are); [partlyTicked] draws it half-filled.
 */
@Composable
internal fun TableHeader(columns: List<TableColumn>, allTicked: Boolean? = null, partlyTicked: Boolean = false, onTickAll: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp).heightIn(min = 38.dp), verticalAlignment = Alignment.CenterVertically) {
        if (allTicked != null) {
            Box(Modifier.width(TICK_WIDTH).toggleable(allTicked, role = Role.Checkbox) { onTickAll() }) { TickBox(allTicked, partly = partlyTicked && !allTicked) }
        }
        columns.forEach { column ->
            Box(cell(column).padding(horizontal = 6.dp), contentAlignment = if (column.end) Alignment.CenterEnd else Alignment.CenterStart) {
                Text(
                    column.title.uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * A row under a hairline: an optional tick box, then one [cells] slot per column, each given its
 * column's room. Clicking the row does [onClick] (open, edit); the tick box only ticks.
 */
@Composable
internal fun TableRow(
    columns: List<TableColumn>,
    ticked: Boolean? = null,
    onTick: () -> Unit = {},
    onClick: (() -> Unit)? = null,
    /** Keeps the tick column's room on a row with no tick of its own (a sub-row), so the cells line up. */
    reserveTick: Boolean = false,
    cells: @Composable RowScope.(index: Int, column: TableColumn) -> Unit,
) {
    val line = MaterialTheme.colorScheme.outlineVariant
    Row(
        Modifier.fillMaxWidth()
            .drawBehind { drawLine(line, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx()) }
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp)
            .heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ticked != null) {
            Box(Modifier.width(TICK_WIDTH).toggleable(ticked, role = Role.Checkbox) { onTick() }) { TickBox(ticked) }
        } else if (reserveTick) {
            Box(Modifier.width(TICK_WIDTH))
        }
        columns.forEachIndexed { index, column ->
            Row(
                cell(column).padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalArrangement = if (column.end) Arrangement.spacedBy(6.dp, Alignment.End) else Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) { cells(index, column) }
        }
    }
}

/** Plain cell text: secondary by default, [strong] for the row's name. */
@Composable
internal fun CellText(text: String, strong: Boolean = false, modifier: Modifier = Modifier) {
    Text(
        text,
        fontSize = 13.sp,
        fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal,
        color = if (strong) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
