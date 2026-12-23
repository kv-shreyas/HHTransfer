package com.accord.hhtransfer.ui.transfer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.transfer_filter_active
import com.accord.hhtransfer.resources.transfer_filter_all
import com.accord.hhtransfer.resources.transfer_filter_finished
import org.jetbrains.compose.resources.StringResource

/** Which transfers the screen lists. */
internal enum class TransferFilter(val label: StringResource) {
    All(Res.string.transfer_filter_all),
    Active(Res.string.transfer_filter_active),
    Finished(Res.string.transfer_filter_finished),
}
