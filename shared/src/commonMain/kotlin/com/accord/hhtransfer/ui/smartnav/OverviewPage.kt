package com.accord.hhtransfer.ui.smartnav

import com.accord.hhtransfer.ui.theme.cardBorder
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.accord.hhtransfer.presentation.navigation.NavigationUiState
import com.accord.hhtransfer.presentation.tracks.TracksUiState
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.smartnav.SmartNavTask
import com.accord.hhtransfer.presentation.smartnav.SmartNavUiState
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.Tone
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Brush
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.overview_connected
import com.accord.hhtransfer.resources.overview_device_diagnostics
import com.accord.hhtransfer.resources.overview_hero_title
import com.accord.hhtransfer.resources.overview_navigation_data
import com.accord.hhtransfer.resources.overview_set_up_phones
import com.accord.hhtransfer.resources.overview_targeted
import org.jetbrains.compose.resources.stringResource

/**
 * The SmartNav landing page and the one hub every page opens from: a hero with the headline, the
 * staging folder and three numbers at a glance; then the pages grouped by what you are doing (Set up
 * phones, Navigation data, Device & diagnostics); then progress banners and recent activity. Cards
 * carry a name, a status and one line of what is staged; detail lives on each page.
 */
@Composable
internal fun OverviewPage(
    state: SmartNavUiState,
    formatter: DisplayFormatter,
    open: (SmartNavPage) -> Unit,
    onOpenTransfers: () -> Unit,
    navigation: NavigationUiState,
    tracks: TracksUiState,
    onOpenSettings: () -> Unit,
) {
    Hero(state, onOpenSettings)

    CardGroup(stringResource(Res.string.overview_set_up_phones), cards = setupCards(state, formatter, open))

    PairedGroups(
        left = { CardGroup(stringResource(Res.string.overview_navigation_data), cards = navigationCards(navigation, tracks, open)) },
        right = { CardGroup(stringResource(Res.string.overview_device_diagnostics), cards = deviceCards(state, formatter, open)) },
    )

    // While any job's uploads run, a banner for it just above Recent activity; each opens Transfers.
    SmartNavTask.entries.forEach { TaskBanner(state, it, onOpenTransfers) }

    if (state.recentActivity.isNotEmpty()) RecentActivity(state.recentActivity, formatter, onOpenTransfers) else NoActivity()
}

// ---- Hero

/**
 * The top of the landing page: a soft accent wash, the headline and the staging folder on the left,
 * and the phones connected, targeted and the staged folders on the right (under it when narrow).
 */
@Composable
private fun Hero(state: SmartNavUiState, onOpenSettings: () -> Unit) {
    val wash = MaterialTheme.colorScheme.primaryContainer
    val devices = state.devices.size
    val targets = state.targets.size
    Card(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        BoxWithConstraints(
            Modifier.fillMaxWidth()
                .background(Brush.linearGradient(listOf(wash, wash.copy(alpha = 0.25f), MaterialTheme.colorScheme.surfaceContainerLowest)))
                .padding(horizontal = 28.dp, vertical = 26.dp),
        ) {
            val wide = maxWidth >= HERO_SIDE_BY_SIDE_WIDTH
            val headline = @Composable {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Eyebrow(SMARTNAV_BRAND)
                    Text(
                        stringResource(Res.string.overview_hero_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() },
                    )
                    StagingInfo(state, onOpenSettings)
                }
            }
            val stats = @Composable {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HeroStat(Icons.Outlined.PhoneAndroid, "$devices", stringResource(Res.string.overview_connected), HHTheme.colors.info)
                    HeroStat(
                        Icons.Outlined.Check, "$targets", stringResource(Res.string.overview_targeted),
                        if (devices > 0 && targets == 0) HHTheme.colors.warning else HHTheme.colors.success,
                    )
//                    HeroStat(Icons.Outlined.Folder, "${state.cloneableFolders.size}", "Staged folders", HHTheme.colors.transferTile)
                }
            }
            if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { headline() }
                    stats()
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    headline()
                    stats()
                }
            }
        }
    }
}

/** One number in the hero: a tinted icon, the value large, and a one-word label. */
@Composable
private fun HeroStat(icon: ImageVector, value: String, label: String, tone: Tone) {
    Column(
        Modifier.width(HERO_STAT_WIDTH)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f), MaterialTheme.shapes.medium)
            .border(cardBorder(), MaterialTheme.shapes.medium)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(28.dp).background(tone.container, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tone.content, modifier = Modifier.size(16.dp))
        }
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ---- Dashboard cards: a group heading and a responsive grid of cards

private val SIDE_BY_SIDE_MIN_WIDTH = 820.dp

internal val DASH_CARD_MIN_WIDTH = 240.dp

internal val DASH_CARD_MIN_HEIGHT = 168.dp

private val HERO_SIDE_BY_SIDE_WIDTH = 860.dp

internal val PAIRED_GROUPS_MIN_WIDTH = 1000.dp

private val HERO_STAT_WIDTH = 132.dp

internal const val DASH_MAX_COLUMNS = 4

internal val TABLE_GAP = 16.dp

internal val ACTIVITY_STATUS_COLUMN = 100.dp

internal val ACTIVITY_TIME_COLUMN = 80.dp

// ---- Cards
