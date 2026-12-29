package com.accord.hhtransfer.ui.smartnav.navigation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.WaypointCategory
import com.accord.hhtransfer.domain.model.WaypointDifference
import com.accord.hhtransfer.domain.model.WaypointMatch
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.wp_diff_altitude
import com.accord.hhtransfer.resources.wp_diff_note
import com.accord.hhtransfer.resources.wp_diff_position
import com.accord.hhtransfer.resources.wp_diff_symbol
import com.accord.hhtransfer.resources.wp_differs
import com.accord.hhtransfer.resources.wp_missing
import com.accord.hhtransfer.resources.wp_same
import com.accord.hhtransfer.ui.components.describedAs
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * How a waypoint stands on one device, as a 10 dp dot: filled when the same there, half filled when it
 * differs, hollow and grey when the device doesn't have it.
 */
@Composable
internal fun SyncDot(match: WaypointMatch, description: String, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val paper = MaterialTheme.colorScheme.surfaceContainerLowest
    val missing = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    Canvas(modifier.size(10.dp).describedAs(description)) {
        val stroke = 2.dp.toPx()
        val ring = size.minDimension / 2 - stroke / 2
        when (match) {
            WaypointMatch.Same -> drawCircle(primary)
            WaypointMatch.Differs -> {
                drawCircle(paper)
                // The left half, from six o'clock round to twelve.
                drawArc(primary, startAngle = 90f, sweepAngle = 180f, useCenter = true)
                drawCircle(primary, radius = ring, style = Stroke(stroke))
            }
            WaypointMatch.Missing -> {
                drawCircle(paper)
                drawCircle(missing, radius = ring, style = Stroke(stroke))
            }
        }
    }
}

@Composable
internal fun matchLabel(match: WaypointMatch): String = stringResource(
    when (match) {
        WaypointMatch.Same -> Res.string.wp_same
        WaypointMatch.Differs -> Res.string.wp_differs
        WaypointMatch.Missing -> Res.string.wp_missing
    },
)

/** What differs, as a short list: "position, symbol". */
@Composable
internal fun differencesText(differences: Set<WaypointDifference>): String = WaypointDifference.entries.filter { it in differences }.map {
    stringResource(
        when (it) {
            WaypointDifference.Position -> Res.string.wp_diff_position
            WaypointDifference.Altitude -> Res.string.wp_diff_altitude
            WaypointDifference.Symbol -> Res.string.wp_diff_symbol
            WaypointDifference.Note -> Res.string.wp_diff_note
        },
    )
}.joinToString(", ")

/** The design's 20 dp tick box, with a dash when only some are ticked ([partly]). */
@Composable
internal fun TickBox(checked: Boolean, modifier: Modifier = Modifier, partly: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val on = checked || partly
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier.size(20.dp)
            .background(if (on) colors.primary else colors.surfaceContainerLowest, shape)
            .border(1.5.dp, if (on) colors.primary else colors.outline, shape),
        contentAlignment = Alignment.Center,
    ) {
        when {
            checked -> Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(13.dp))
            partly -> Icon(Icons.Outlined.Remove, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(13.dp))
        }
    }
}

/** A filter above the list: "Sort: Name A–Z" in an outlined chip that opens the choices. */
@Composable
internal fun <T> FilterChipMenu(label: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(10.dp)
    Box {
        Row(
            Modifier.height(34.dp)
                .clip(shape)
                .background(colors.surfaceContainerLowest)
                .border(1.dp, colors.surfaceContainerHighest, shape)
                .clickable(role = Role.DropdownList) { open = true }
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Icon(Icons.Outlined.ExpandMore, contentDescription = null, modifier = Modifier.size(14.dp))
        }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = { Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    trailingIcon = if (value == selected) ({ Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp)) }) else null,
                    onClick = { open = false; onSelect(value) },
                )
            }
        }
    }
}

/** The waypoint's SmartNav symbol on a neutral tile, white on a selected row. */
@Composable
internal fun WaypointSymbol(subCategory: String?, category: WaypointCategory, selected: Boolean = false, size: Int = 32) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.size(size.dp).background(if (selected) colors.surfaceContainerLowest else colors.surfaceContainer, RoundedCornerShape((size * 0.31).dp)),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(symbolIconOrCategory(subCategory, category)), contentDescription = subCategory ?: stringResource(category.labelRes), modifier = Modifier.size((size * 0.66).dp))
    }
}

/** One symbol to choose: a 44 dp tile, ringed in the accent when chosen. */
@Composable
internal fun SymbolButton(name: String, category: WaypointCategory, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier.size(44.dp)
            .clip(shape)
            .background(if (selected) colors.primaryContainer else colors.surfaceContainerLowest)
            .border(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.surfaceContainerHighest, shape)
            .selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(symbolIconOrCategory(name, category)), contentDescription = name, modifier = Modifier.size(28.dp))
    }
}

/** The waypoint's SmartNav symbol on a light tint of its category colour. */
@Composable
internal fun SymbolTile(subCategory: String?, category: WaypointCategory, size: Int = 32) {
    Box(Modifier.size(size.dp).background(category.color.copy(alpha = 0.10f), RoundedCornerShape((size * 0.28).dp)), contentAlignment = Alignment.Center) {
        Image(painterResource(symbolIconOrCategory(subCategory, category)), contentDescription = subCategory ?: stringResource(category.labelRes), modifier = Modifier.size((size * 0.7).dp))
    }
}
