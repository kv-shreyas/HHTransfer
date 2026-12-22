package com.accord.hhtransfer.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.AccentColor
import com.accord.hhtransfer.domain.model.AppSettings
import com.accord.hhtransfer.domain.model.ThemeMode
import com.accord.hhtransfer.domain.repository.SettingsRepository
import com.accord.hhtransfer.presentation.port.LocalFolderOpener
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.common.asUiText
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.settings_couldnt_open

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

/**
 * The Settings screen: appearance, the two folders, and app details.
 *
 * The staging folder belongs to SmartNav's Clone; this only remembers the one last chosen, read from
 * [workspacePath], so the next run opens it again. The work directory is chosen here, and every
 * screen that keeps this computer's own data reads it from [SettingsUiState.workDirectory].
 */
class SettingsViewModel(
    private val repository: SettingsRepository,
    private val folderOpener: LocalFolderOpener,
    app: AppInfo,
    workspacePath: Flow<String>,
    private val pathPicker: LocalPathPicker? = null,
    defaultWorkDirectory: String = "",
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState(repository.load(), app, defaultWorkDirectory))
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            workspacePath.distinctUntilChanged().collect { path ->
                if (path != _state.value.settings.workspacePath) change { it.copy(workspacePath = path) }
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) = change { it.copy(themeMode = mode) }

    fun setAccent(accent: AccentColor) = change { it.copy(accent = accent) }

    /** Picks another work directory. What was in the old one stays there. */
    fun chooseWorkDirectory() {
        val picker = pathPicker ?: return
        viewModelScope.launch {
            val picked = picker.pickDirectory() ?: return@launch
            change { it.copy(workDirectory = picked.path) }
        }
    }

    fun openFolder(path: String) {
        viewModelScope.launch {
            folderOpener.open(path).onFailure { error ->
                _state.update { it.copy(error = error.toUiText(uiText(Res.string.settings_couldnt_open, path))) }
            }
        }
    }

    fun dismissError() = _state.update { it.copy(error = null) }

    private fun change(transform: (AppSettings) -> AppSettings) {
        val next = transform(_state.value.settings)
        if (next == _state.value.settings) return
        _state.update { it.copy(settings = next) }
        repository.save(next)
    }
}
