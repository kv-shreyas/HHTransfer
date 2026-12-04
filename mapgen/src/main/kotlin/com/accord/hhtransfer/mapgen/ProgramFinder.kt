package com.accord.hhtransfer.mapgen

import java.io.File
import java.util.concurrent.TimeUnit

/** Finds programs on this computer and asks them short questions, like `--version`. */
internal class ProgramFinder(private val searchPath: List<File>, val windows: Boolean) {

    /** A program's file name: with .exe on Windows. */
    fun executable(name: String) = if (windows) "$name.exe" else name

    /** [name] on the search path; on Windows also as .exe, .bat and .cmd. */
    fun find(name: String): File? {
        val names = if (windows) listOf("$name.exe", "$name.bat", "$name.cmd", name) else listOf(name)
        return searchPath.firstNotNullOfOrNull { folder -> names.map { File(folder, it) }.firstOrNull { it.isFile && (windows || it.canExecute()) } }
    }

    /** What a short command prints, or null if it doesn't run or doesn't end within a few seconds. */
    fun output(command: List<String>): String? = runCatching {
        val process = ProcessBuilder(command).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        if (process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) output else null.also { process.destroyForcibly() }
    }.getOrNull()

    companion object {
        private const val TIMEOUT_SECONDS = 10L

        fun forThisComputer() = ProgramFinder(defaultSearchPath(), System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true))

        /** The PATH, then where the tools usually go when installed outside it. */
        fun defaultSearchPath(): List<File> {
            val path = System.getenv("PATH").orEmpty().split(File.pathSeparatorChar).filter { it.isNotBlank() }.map(::File)
            val usual = listOf(
                "/usr/bin", "/usr/local/bin", "/opt/homebrew/bin", "/opt/osmosis/bin",
                "C:\\OSGeo4W\\bin", "C:\\OSGeo4W64\\bin", "C:\\Program Files\\GDAL", "C:\\osmosis\\bin",
            ).map(::File)
            return (path + usual).distinct()
        }
    }
}
