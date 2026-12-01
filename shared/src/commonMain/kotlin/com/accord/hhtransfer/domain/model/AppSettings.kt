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
    // Premium matte accents.
    Indigo("Indigo"),
    Sage("Sage"),
    Bronze("Bronze"),
    Wine("Wine"),
    Copper("Copper"),
    Graphite("Graphite"),
}

/**
 * The choices on the Settings screen, kept between runs.
 *
 * [workspacePath] is the SmartNav staging folder: the mirror of SmartNav's folders that Clone sends
 * to the phones. [workDirectory] holds this computer's own data: the waypoints and routes database,
 * fetched track logs, and what Device management saves to This Computer. Each is null until chosen.
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val accent: AccentColor = AccentColor.Graphite,
    val workspacePath: String? = null,
    val workDirectory: String? = null,
)
