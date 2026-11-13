package com.accord.hhtransfer.domain.model

/** Whether the app follows the system's light or dark mode, or always uses one. */
enum class ThemeMode(val label: String) {
    System("System"),
    Light("Light"),
    Dark("Dark"),
}

/** The app's accent colour: buttons, links, selection and focus. */
enum class AccentColor(val label: String) {
    Cobalt("Cobalt"),
    Teal("Teal"),
    Violet("Violet"),
    Magenta("Magenta"),
    Orange("Orange"),
    Slate("Slate"),
}

/** The choices on the Settings screen, kept between runs. [workspacePath] is null until one is chosen. */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val accent: AccentColor = AccentColor.Cobalt,
    val workspacePath: String? = null,
)
