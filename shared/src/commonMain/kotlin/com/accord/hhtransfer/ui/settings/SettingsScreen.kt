package com.accord.hhtransfer.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.auth.ChangePasswordViewModel
import com.accord.hhtransfer.presentation.common.asString
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.port.DisplayFormatter
import com.accord.hhtransfer.presentation.settings.SettingsViewModel
import com.accord.hhtransfer.presentation.smartnav.SmartNavConfirmation
import com.accord.hhtransfer.presentation.smartnav.SmartNavViewModel
import com.accord.hhtransfer.presentation.updates.HHTransferUpdateViewModel
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.common_dismiss
import com.accord.hhtransfer.resources.settings_base_exists_intro
import com.accord.hhtransfer.resources.settings_base_exists_title
import com.accord.hhtransfer.resources.settings_keep_existing
import com.accord.hhtransfer.resources.settings_keep_existing_hint
import com.accord.hhtransfer.resources.settings_staging_folder
import com.accord.hhtransfer.resources.settings_summary_not_signed_in
import com.accord.hhtransfer.resources.settings_summary_signed_in_as
import com.accord.hhtransfer.resources.settings_version
import com.accord.hhtransfer.resources.st_devices
import com.accord.hhtransfer.resources.st_devices_on
import com.accord.hhtransfer.resources.st_signed_in_here
import com.accord.hhtransfer.ui.auth.LocalSignedIn
import com.accord.hhtransfer.ui.components.ErrorBanner
import com.accord.hhtransfer.ui.components.TooltipIconButton
import com.accord.hhtransfer.ui.smartnav.common.BandSummary
import com.accord.hhtransfer.ui.smartnav.common.ConflictDialog
import com.accord.hhtransfer.ui.smartnav.common.HeroColors
import com.accord.hhtransfer.ui.smartnav.common.SegmentOption
import com.accord.hhtransfer.ui.smartnav.common.SegmentTrack
import com.accord.hhtransfer.ui.theme.HHTheme
import com.accord.hhtransfer.ui.theme.brandHeadingFont
import org.jetbrains.compose.resources.stringResource

/** "Signed in as Developer" in the dark band over Settings. */
@Composable
internal fun SettingsSummary() {
    val role = LocalSignedIn.current?.session?.role
    if (role == null) {
        BandSummary(stringResource(Res.string.settings_summary_not_signed_in))
    } else {
        val name = stringResource(role.labelRes)
        BandSummary(stringResource(Res.string.settings_summary_signed_in_as, name), name)
    }
}

/**
 * Settings: on the left who is signed in and the categories (a row of tabs when the window is
 * narrow), on the right the chosen category's cards. The staging actions are SmartNav's own, so
 * choosing a folder here or on the SmartNav screen is the same thing.
 */
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    smartNavViewModel: SmartNavViewModel,
    darkTheme: Boolean,
    onExit: () -> Unit,
    /** Update on the Go for the HHTransfer app on the devices; left out where it isn't wired up. */
    hhTransferUpdate: HHTransferUpdateViewModel? = null,
    formatter: DisplayFormatter? = null,
    /** Changing passwords; left out where sign-in isn't wired up. */
    changePassword: ChangePasswordViewModel? = null,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()
    val smartNav by smartNavViewModel.state.collectAsState()

    // Only the workspace's own question is asked here; an upload's is answered on the SmartNav screen.
    (smartNav.confirmation as? SmartNavConfirmation.ReplaceLocalFiles)?.let { confirmation ->
        ConflictDialog(
            title = stringResource(Res.string.settings_base_exists_title),
            intro = stringResource(Res.string.settings_base_exists_intro),
            sections = mapOf("" to mapOf(stringResource(Res.string.settings_staging_folder) to confirmation.existing)),
            count = confirmation.existing.size,
            skipLabel = stringResource(Res.string.settings_keep_existing),
            skipHint = stringResource(Res.string.settings_keep_existing_hint),
            onChoice = smartNavViewModel::resolveLocalConflict,
        )
    }

    val signedIn = LocalSignedIn.current
    val accountAvailable = changePassword != null && signedIn != null
    val deviceAppAvailable = hhTransferUpdate != null && formatter != null
    val categories = SettingsCategory.entries.filter {
        (it != SettingsCategory.DeviceApp || deviceAppAvailable) && (it != SettingsCategory.Account || accountAvailable)
    }
    var selectedName by rememberSaveable { mutableStateOf(categories.first().name) }
    val selected = categories.firstOrNull { it.name == selectedName } ?: categories.first()
    // The Folders entry warns while the staging folder has no base structure.
    val warnings = setOfNotNull(SettingsCategory.Folders.takeIf { !smartNav.baseStructureReady })

    val content: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(28.dp)) {
            CategoryHeading(selected)
            state.error?.let { ErrorBanner(it.asString(), onDismiss = viewModel::dismissError) }
            when (selected) {
                SettingsCategory.Account -> if (changePassword != null && signedIn != null) AccountSection(changePassword, signedIn.signOut)
                SettingsCategory.Appearance -> AppearanceSection(state.settings, darkTheme, viewModel)
                SettingsCategory.Folders -> FoldersSection(state.workDirectory, smartNav, viewModel, smartNavViewModel)
                SettingsCategory.DeviceApp -> if (hhTransferUpdate != null && formatter != null) HHTransferUpdateSection(hhTransferUpdate, formatter)
                SettingsCategory.About -> AboutSection(state.app, state.workDirectory, viewModel, onExit)
            }
        }
    }

    BoxWithConstraints(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLow)) {
        // Read here: the scopes nested below can't see BoxWithConstraints' own values.
        val sideList = maxWidth >= SIDE_LIST_MIN_WIDTH
        val compact = maxWidth < COMPACT_MAX_WIDTH
        if (sideList) {
            Row(Modifier.fillMaxSize()) {
                SideList(categories, selected, warnings, state.app.version, smartNav.devices, Modifier.width(SIDE_LIST_WIDTH).fillMaxHeight()) { selectedName = it.name }
                Box(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = 920.dp).fillMaxWidth().padding(start = 56.dp, end = 56.dp, top = 40.dp, bottom = 56.dp)) { content() }
                }
            }
        } else {
            Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier.widthIn(max = 920.dp).fillMaxWidth().padding(horizontal = if (compact) 16.dp else 32.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    SegmentTrack {
                        categories.forEach { category ->
                            SegmentOption(stringResource(category.title), count = null, selected = category == selected, icon = category.icon) { selectedName = category.name }
                        }
                    }
                    content()
                }
            }
        }
    }
}

// ---- Side list

/** Who is signed in (with the version and how many devices are on), then a row per category. */
@Composable
private fun SideList(
    categories: List<SettingsCategory>,
    selected: SettingsCategory,
    warnings: Set<SettingsCategory>,
    version: String,
    devices: List<UsbDevice>,
    modifier: Modifier,
    onSelect: (SettingsCategory) -> Unit,
) {
    val line = MaterialTheme.colorScheme.outlineVariant
    Column(
        modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .drawBehind { drawLine(line, Offset(size.width - 0.5f, 0f), Offset(size.width - 0.5f, size.height), 1.dp.toPx()) }
            .verticalScroll(rememberScrollState()),
    ) {
        ProfileCard(version, devices)
        Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            categories.forEach { category -> CategoryItem(category, category == selected, category in warnings) { onSelect(category) } }
        }
    }
}

/** The dark card at the top: the role's initial and name, then the app's version and the devices on. */
@Composable
private fun ProfileCard(version: String, devices: List<UsbDevice>) {
    val role = LocalSignedIn.current?.session?.role
    val name = role?.let { stringResource(it.labelRes) } ?: stringResource(Res.string.settings_summary_not_signed_in)
    val heading = brandHeadingFont()
    Column(
        Modifier.padding(16.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(HeroColors.Ink).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).background(HeroColors.Fill, CircleShape).border(2.dp, HeroColors.Line, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(name.take(1).uppercase(), fontFamily = heading, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(name, fontFamily = heading, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (role != null) Text(stringResource(Res.string.st_signed_in_here), fontSize = 12.sp, color = HeroColors.Muted)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileFact(stringResource(Res.string.settings_version), version, Modifier.weight(1f))
            ProfileFact(stringResource(Res.string.st_devices), stringResource(Res.string.st_devices_on, devices.count { it.isConnected }, devices.size), Modifier.weight(1f))
        }
    }
}

@Composable
private fun ProfileFact(label: String, value: String, modifier: Modifier) {
    Column(modifier.background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 8.dp)) {
        Text(label, fontSize = 12.sp, color = HeroColors.Muted)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** One category: its icon (dark while chosen), name, and a few words on what it holds; a dot when it needs attention. */
@Composable
private fun CategoryItem(category: SettingsCategory, selected: Boolean, warning: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (selected) colors.surfaceContainer else Color.Transparent)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).background(if (selected) HeroColors.Ink else colors.surfaceContainerLow, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(category.icon, contentDescription = null, tint = if (selected) Color.White else colors.onSurface, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(stringResource(category.title), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(category.hint), fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (warning) Box(Modifier.size(8.dp).background(HHTheme.colors.warning.content, CircleShape))
    }
}

/** The chosen category's name, large, and the line under it. */
@Composable
private fun CategoryHeading(category: SettingsCategory) {
    Column(Modifier.padding(bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(category.title), fontFamily = brandHeadingFont(), fontSize = 32.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.6).sp)
        Text(stringResource(category.description), fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

internal val SettingsCategory.icon: ImageVector
    get() = when (this) {
        SettingsCategory.Account -> Icons.Outlined.Key
        SettingsCategory.Appearance -> Icons.Outlined.Palette
        SettingsCategory.Folders -> Icons.Outlined.FolderOpen
        SettingsCategory.DeviceApp -> Icons.Outlined.PhoneAndroid
        SettingsCategory.About -> Icons.Outlined.Info
    }

/** Wide enough for the side list beside a comfortably wide pane. */
private val SIDE_LIST_MIN_WIDTH = 900.dp

private val SIDE_LIST_WIDTH = 320.dp

private val COMPACT_MAX_WIDTH = 600.dp

/** A card narrower than this stacks each setting's control under its description. */
internal val STACKED_ROW_MAX_WIDTH = 520.dp

@Composable
internal fun SuccessBanner(text: String, onDismiss: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(HHTheme.colors.success.container, MaterialTheme.shapes.small).padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = HHTheme.colors.success.content, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
        TooltipIconButton(Icons.Outlined.Close, stringResource(Res.string.common_dismiss), onDismiss, tint = HHTheme.colors.success.content)
    }
}
