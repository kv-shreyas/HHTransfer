package com.accord.hhtransfer.presentation.command

import com.accord.hhtransfer.presentation.common.UiText

data class CommandUiState(
    val isBusy: Boolean = false,
    val message: UiText? = null,
    val responseHex: String? = null,
    val responseText: String? = null,
)
