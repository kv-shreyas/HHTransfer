package com.accord.hhtransfer.presentation.settings

import com.accord.hhtransfer.domain.model.AppSettings
import com.accord.hhtransfer.presentation.common.UiText

/** What the About section shows. */
data class AppInfo(val name: String, val version: String)

data class SettingsUiState(
    val settings: AppSettings,
    val app: AppInfo,
    /** Where the work directory is when none has been chosen. */
    val defaultWorkDirectory: String = "",
    val error: UiText? = null,
) {
    /** The folder for this computer's own data: the chosen one, or the default. */
    val workDirectory: String get() = settings.workDirectory ?: defaultWorkDirectory
}
