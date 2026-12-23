package com.accord.hhtransfer.client.presentation.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import com.accord.hhtransfer.client.presentation.theme.Tone
import com.accord.hhtransfer.client.presentation.ui.components.LinkStatus

/** How far the link to the host has got: cable, then host, then the encrypted session. */
internal enum class LinkStep { NoCable, Cable, Handshake, Secured }

/** Everything the screens show about one connection state, worked out in one place. */
internal data class LinkView(
    val icon: ImageVector,
    val tone: Tone,
    val title: String,
    val detail: String,
    val step: LinkStep,
    val busy: Boolean = false,
    val failed: Boolean = false,
    val header: Pair<LinkStatus, String>,
)
