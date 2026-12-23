package com.accord.hhtransfer.ui.smartnav.updates

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import com.accord.hhtransfer.domain.model.LocalFile
import com.accord.hhtransfer.domain.model.UsbDevice
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.updates.PhoneUpdate
import com.accord.hhtransfer.presentation.updates.UpdateKind
import com.accord.hhtransfer.ui.theme.Tone

internal enum class StepState { Done, Active, Failed, Pending }

/** Everything one "on the Go" update needs to show its card. */
internal class OnTheGoSpec(
    val kind: UpdateKind,
    val icon: ImageVector,
    val tone: Tone,
    val title: String,
    val tabLabel: String,
    val description: String,
    val file: LocalFile?,
    val fromComputer: Boolean,
    val pickError: UiText?,
    val fileIcon: ImageVector,
    val missing: String,
    val phoneDetail: @Composable (UsbDevice) -> String,
    val progressOf: (String) -> PhoneUpdate,
    val workingLabel: String,
    val installStep: String,
    val installHint: String,
    val onCheck: (() -> Unit)?,
    val primaryLabel: String,
    val onChooseFile: () -> Unit,
    val onUseStaged: () -> Unit,
    val onPrimary: () -> Unit,
    /** The choose button's label; "Choose file…" when not set. */
    val chooseLabel: String? = null,
    /** Settings shown between the file and the phones. */
    val options: (@Composable () -> Unit)? = null,
)

/** What a tab says about its update, worst news first. */
internal enum class KindStatus { Running, Failed, Done, Ready, Missing }
