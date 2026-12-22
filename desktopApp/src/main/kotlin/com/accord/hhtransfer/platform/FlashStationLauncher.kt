package com.accord.hhtransfer.platform

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.presentation.port.ExternalToolLauncher
import com.accord.hhtransfer.presentation.port.ExternalToolProcess
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.accord.hhtransfer.presentation.port.ToolUnavailable

/**
 * Starts the Handheld OS Flash Station, a Linux x86-64 program that ships with HHTransfer.
 *
 * Where it is found, in order:
 * 1. The app's resources folder (`compose.application.resources.dir`): where an installed app has it,
 *    and where `./gradlew :desktopApp:run` puts it (see desktopApp/build.gradle.kts).
 * 2. `tools/` under the working directory or the folder above it, for running from the repository.
 *
 * Its output goes to `flash-station.log` next to HHTransfer's own logs, never to a pipe: a pipe nobody
 * reads fills up and stalls the program.
 */
class FlashStationLauncher(
    private val logDirectory: File,
    private val logger: AppLogger,
) : ExternalToolLauncher {

    override fun unavailableReason(): ToolUnavailable? = when {
        !isLinuxX64() -> ToolUnavailable.UnsupportedSystem
        find() == null -> ToolUnavailable.NotInstalled(EXECUTABLE)
        else -> null
    }

    override fun launch(): Result<ExternalToolProcess> = runCatching {
        val executable = find() ?: error("$EXECUTABLE is missing")
        if (!executable.canExecute() && !executable.setExecutable(true)) {
            error("${executable.path} can't be made executable")
        }
        logDirectory.mkdirs()
        val log = File(logDirectory, "flash-station.log")
        logger.i(TAG, "Starting ${executable.absolutePath}; its output goes to ${log.absolutePath}")
        val process = ProcessBuilder(executable.absolutePath)
            .redirectErrorStream(true)
            .redirectOutput(ProcessBuilder.Redirect.appendTo(log))
            .start()
        StartedTool(process)
    }

    private fun find(): File? {
        val resources = System.getProperty("compose.application.resources.dir")?.let { File(it, EXECUTABLE) }
        val workingDir = File(System.getProperty("user.dir"))
        return listOfNotNull(
            resources,
            File(workingDir, "tools/$EXECUTABLE"),
            workingDir.parentFile?.let { File(it, "tools/$EXECUTABLE") },
        ).firstOrNull { it.isFile }
    }

    private fun isLinuxX64(): Boolean {
        val os = System.getProperty("os.name").orEmpty().lowercase()
        val arch = System.getProperty("os.arch").orEmpty().lowercase()
        return os.contains("linux") && (arch == "amd64" || arch == "x86_64")
    }

    private class StartedTool(private val process: Process) : ExternalToolProcess {
        override val isAlive: Boolean get() = process.isAlive
        override val exitCode: Int? get() = if (process.isAlive) null else process.exitValue()

        /** Asks the window manager through xdotool, then wmctrl; either may be missing. */
        override suspend fun bringToFront(): Boolean = withContext(Dispatchers.IO) {
            val pid = process.pid()
            listOf(
                listOf("bash", "-c", "xdotool windowactivate \"\$(xdotool search --pid $pid | tail -1)\""),
                listOf("wmctrl", "-a", WINDOW_TITLE),
            ).any { command -> runQuietly(command) }
        }

        private fun runQuietly(command: List<String>): Boolean = try {
            val p = ProcessBuilder(command).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start()
            if (p.waitFor(3, TimeUnit.SECONDS)) {
                p.exitValue() == 0
            } else {
                p.destroy()
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        const val EXECUTABLE = "HandheldOSFlashStation-EXE"
        private const val WINDOW_TITLE = "HandheldOSFlashStation"
        private const val TAG = "FlashStation"
    }
}
