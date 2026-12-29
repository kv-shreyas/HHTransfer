package com.accord.hhtransfer.domain.model

/** Whether the app follows the system's light or dark mode, or always uses one. */
enum class ThemeMode { System, Light, Dark }

/** The app's accent colour: buttons, links, selection and focus. */
enum class AccentColor {
    // The design's own green, and the default.
    Jade,
    Cobalt,
    Teal,
    Violet,
    Magenta,
    Orange,
    Slate,
    // Premium matte accents.
    Indigo,
    Sage,
    Bronze,
    Wine,
    Copper,
    Graphite,
}

/**
 * The choices on the Settings screen, kept between runs.
 *
 * [workspacePath] is the SmartNav staging folder: the mirror of SmartNav's folders that Clone sends
 * to the devices. [workDirectory] holds this computer's own data: the waypoints and routes database,
 * fetched track logs, and what Device management saves to This Computer. Each is null until chosen.
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val accent: AccentColor = AccentColor.Jade,
    val workspacePath: String? = null,
    val workDirectory: String? = null,
)
