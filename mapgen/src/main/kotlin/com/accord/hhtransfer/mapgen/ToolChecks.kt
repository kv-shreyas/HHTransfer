package com.accord.hhtransfer.mapgen

import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.MapTool
import com.accord.hhtransfer.domain.model.ToolStatus
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * How one tool is found, checked and chosen. Each tool has its own, so a new tool is a new check
 * rather than another branch in every function.
 */
internal interface ToolCheck {
    val tool: MapTool

    fun status(): ToolStatus

    /** Uses [file] for the tool. By default it is remembered as the tool's place. */
    fun choose(file: File)

    fun forget()
}

/** A check whose choosing is just remembering where the tool is. */
internal abstract class RememberedTool(final override val tool: MapTool, protected val choices: ToolChoices) : ToolCheck {
    override fun choose(file: File) = choices.choose(tool, file)

    override fun forget() = choices.forget(tool)
}

internal class JavaCheck(choices: ToolChoices, private val finder: ProgramFinder) : RememberedTool(MapTool.Java, choices) {
    override fun status(): ToolStatus {
        val java = choices.path(tool) ?: finder.find("java")
            // The Java the app itself runs on will do.
            ?: ProcessHandle.current().info().command().map { File(it) }.orElse(null)
            ?: return ToolStatus(tool, problem = "Not found.")
        val output = finder.output(listOf(java.path, "-version")) ?: return ToolStatus(tool, java.path, problem = "It didn't start.")
        val version = Regex("version \"([^\"]+)\"").find(output)?.groupValues?.get(1)
        val major = version?.removePrefix("1.")?.substringBefore('.')?.substringBefore('-')?.toIntOrNull()
        return ToolStatus(tool, java.path, version, problem = if (major != null && major < 17) "Java $version is too old; Osmosis needs 17 or later." else null)
    }
}

/**
 * Where Osmosis is: its program (bin/osmosis, or bin\\osmosis.bat on Windows), and the folder of its own
 * jars, which is lib in Osmosis 0.49 and later and lib/default before.
 */
internal class OsmosisLocation(private val choices: ToolChoices, private val finder: ProgramFinder) {
    val windows: Boolean get() = finder.windows

    fun program(): File? = choices.path(MapTool.Osmosis) ?: finder.find("osmosis")

    fun jars(): File? {
        val home = program()?.absoluteFile?.parentFile?.parentFile ?: return null
        return listOf(File(home, "lib"), File(home, "lib/default")).firstOrNull { folder ->
            folder.listFiles().orEmpty().any { it.name.startsWith("osmosis-core-") && it.extension == "jar" }
        }
    }
}

internal class OsmosisCheck(choices: ToolChoices, private val osmosis: OsmosisLocation) : RememberedTool(MapTool.Osmosis, choices) {
    override fun status(): ToolStatus {
        val program = osmosis.program() ?: return ToolStatus(tool, problem = "Not found.")
        if (!program.isFile) return ToolStatus(tool, program.path, problem = "${program.name} isn't there any more.")
        // Osmosis comes with a launcher for each: osmosis.bat is for Windows, osmosis for Linux and macOS.
        if (!osmosis.windows && program.extension.equals("bat", ignoreCase = true)) {
            return ToolStatus(tool, program.path, problem = "That's the Windows launcher. On Linux, choose bin/osmosis, the file beside it without an extension.")
        }
        if (!osmosis.windows && !program.canExecute()) {
            return ToolStatus(tool, program.path, problem = "It isn't allowed to run. In a terminal: chmod +x \"${program.path}\"")
        }
        val jars = osmosis.jars()
            ?: return ToolStatus(tool, program.path, problem = "This doesn't look like an unzipped Osmosis: there's no osmosis-core jar in its lib folder.")
        val version = jars.listFiles().orEmpty().firstNotNullOfOrNull { Regex("osmosis-core-([\\d.]+)\\.jar").matchEntire(it.name)?.groupValues?.get(1) }
        return ToolStatus(tool, program.path, version)
    }
}

/**
 * Where Osmosis loads plug-ins from: a folder in the user's home (or, on Windows, their AppData),
 * not Osmosis's own lib folder, whose jars its launcher lists one by one.
 */
internal object OsmosisPlugins {
    fun folder(windows: Boolean, home: String = System.getProperty("user.home"), appData: String? = System.getenv("APPDATA")): File =
        if (windows) File(appData ?: home, "openstreetmap/osmosis/plugins") else File(home, ".openstreetmap/osmosis/plugins")
}

/**
 * A Mapsforge plug-in ([artifact]), which lives in Osmosis's [plugins] folder. Choosing one copies it
 * there, replacing any other version, since two versions side by side confuse Osmosis.
 */
internal class PluginCheck(override val tool: MapTool, private val artifact: String, private val plugins: File) : ToolCheck {

    override fun status(): ToolStatus {
        val jars = plugins.listFiles().orEmpty().filter { it.name.startsWith(artifact) && it.extension == "jar" }
        val jar = jars.maxByOrNull { it.name }
            ?: return ToolStatus(tool, problem = "Not in Osmosis's plug-ins folder (${plugins.path}) yet. Choose the jar-with-dependencies file to add it.")
        val version = Regex("$artifact-([\\d.]+)").find(jar.name)?.groupValues?.get(1)
        val problem = when {
            jars.size > 1 -> "Osmosis's plug-ins folder has ${jars.size} versions of it (${jars.joinToString { it.name }}); remove all but one."
            "jar-with-dependencies" !in jar.name -> "This is the plain jar; Osmosis needs the jar-with-dependencies one."
            else -> null
        }
        return ToolStatus(tool, jar.path, version, problem)
    }

    override fun choose(file: File) {
        if (!file.name.startsWith(artifact) || file.extension != "jar") throw HostError.InvalidInput("Choose a $artifact jar file.")
        if (!plugins.isDirectory && !plugins.mkdirs()) throw HostError.InvalidInput("${plugins.path} couldn't be created.")
        plugins.listFiles().orEmpty().filter { it.name.startsWith(artifact) && it.name != file.name }.forEach { it.delete() }
        if (file.absoluteFile.parentFile != plugins.absoluteFile) {
            Files.copy(file.toPath(), File(plugins, file.name).toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    /** The plug-in stays in the plug-ins folder; there is no choice to forget. */
    override fun forget() = Unit
}

/** A program that answers `--version`, found on the path or where chosen. */
internal class ProgramCheck(
    tool: MapTool,
    private val name: String,
    choices: ToolChoices,
    private val finder: ProgramFinder,
    private val versionOf: (String) -> String?,
) : RememberedTool(tool, choices) {
    override fun status(): ToolStatus {
        val program = choices.path(tool) ?: finder.find(name) ?: return ToolStatus(tool, problem = "Not found.")
        val output = finder.output(listOf(program.path, "--version")) ?: return ToolStatus(tool, program.path, problem = "It didn't start.")
        return ToolStatus(tool, program.path, versionOf(output))
    }
}

/** GDAL is gdal_translate with gdalbuildvrt, gdalwarp and gdaladdo beside it. */
internal class GdalCheck(choices: ToolChoices, private val finder: ProgramFinder) : RememberedTool(MapTool.Gdal, choices) {
    override fun status(): ToolStatus {
        val translate = choices.path(tool) ?: finder.find("gdal_translate") ?: return ToolStatus(tool, problem = "Not found.")
        val folder = translate.absoluteFile.parentFile
        val missing = COMPANIONS.filterNot { File(folder, finder.executable(it)).isFile }
        val version = finder.output(listOf(translate.path, "--version"))?.let { Regex("GDAL ([\\d.]+)").find(it)?.groupValues?.get(1) }
        val problem = when {
            missing.isNotEmpty() -> "${missing.joinToString()} must be beside gdal_translate."
            version == null -> "It didn't start."
            else -> null
        }
        return ToolStatus(tool, translate.path, version, problem)
    }

    companion object {
        val COMPANIONS = listOf("gdalbuildvrt", "gdalwarp", "gdaladdo")
    }
}

/** GraphHopper's jar, which is only ever chosen; a chosen .yml becomes its configuration instead. */
internal class GraphHopperCheck(choices: ToolChoices) : RememberedTool(MapTool.GraphHopper, choices) {
    override fun status(): ToolStatus {
        val jar = choices.path(tool) ?: return ToolStatus(tool, problem = "Choose the graphhopper-web jar.")
        if (!jar.isFile) return ToolStatus(tool, jar.path, problem = "${jar.name} isn't there any more.")
        val version = Regex("graphhopper-web-([\\w.-]+)\\.jar").find(jar.name)?.groupValues?.get(1)
        val config = choices.graphHopperConfig()?.let { " · configuration ${File(it).name}" }.orEmpty()
        return ToolStatus(tool, jar.path, (version ?: "unknown version") + config)
    }

    override fun choose(file: File) {
        if (file.extension.lowercase() in setOf("yml", "yaml")) choices.chooseGraphHopperConfig(file) else super.choose(file)
    }

    override fun forget() {
        super.forget()
        choices.forgetGraphHopperConfig()
    }
}

/** Every tool map generation uses, in the order the Tools tab lists them. */
internal fun standardChecks(choices: ToolChoices, finder: ProgramFinder, plugins: File = OsmosisPlugins.folder(finder.windows)): List<ToolCheck> {
    val osmosis = OsmosisLocation(choices, finder)
    return listOf(
        JavaCheck(choices, finder),
        OsmosisCheck(choices, osmosis),
        PluginCheck(MapTool.MapWriter, "mapsforge-map-writer", plugins),
        PluginCheck(MapTool.PoiWriter, "mapsforge-poi-writer", plugins),
        ProgramCheck(MapTool.Osmium, "osmium", choices, finder) { output -> output.lineSequence().firstOrNull { it.isNotBlank() }?.trim() },
        GdalCheck(choices, finder),
        GraphHopperCheck(choices),
    )
}
