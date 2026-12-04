package com.accord.hhtransfer.mapgen

import com.accord.hhtransfer.domain.model.MapTool
import java.io.File
import java.util.prefs.Preferences

/** Where the person chose each tool to be, kept between runs in their preferences, like the app's settings. */
internal class ToolChoices(private val preferences: Preferences) {

    fun path(tool: MapTool): File? = preferences.get(tool.name, null)?.let(::File)

    fun choose(tool: MapTool, file: File) = save { put(tool.name, file.absolutePath) }

    fun forget(tool: MapTool) = save { remove(tool.name) }

    /** A GraphHopper configuration chosen instead of the built-in one, if it is still there. */
    fun graphHopperConfig(): String? = preferences.get(GRAPHHOPPER_CONFIG, null)?.takeIf { File(it).isFile }

    fun chooseGraphHopperConfig(file: File) = save { put(GRAPHHOPPER_CONFIG, file.absolutePath) }

    fun forgetGraphHopperConfig() = save { remove(GRAPHHOPPER_CONFIG) }

    private fun save(change: Preferences.() -> Unit) {
        preferences.change()
        preferences.flush()
    }

    companion object {
        private const val GRAPHHOPPER_CONFIG = "GraphHopperConfig"

        fun forThisUser() = ToolChoices(Preferences.userRoot().node("com/accord/hhtransfer/mapgen"))
    }
}
