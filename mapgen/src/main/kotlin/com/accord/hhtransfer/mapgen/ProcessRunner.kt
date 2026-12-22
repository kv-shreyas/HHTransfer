package com.accord.hhtransfer.mapgen

import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.HostError
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Runs one tool to the end. Separate from the jobs so they can be tested without the tools. */
internal fun interface CommandRunner {
    /**
     * Runs [command] in [directory] with [environment] added, passing everything it prints (output and
     * errors together, in pieces as they come) to [onOutput]. Returns its exit code. Cancelling stops it.
     */
    suspend fun run(command: List<String>, directory: File, environment: Map<String, String>, onOutput: (String) -> Unit): Int
}

/** Runs tools as processes of their own, so a long job never blocks the app and can be stopped. */
internal class ProcessCommandRunner : CommandRunner {

    override suspend fun run(command: List<String>, directory: File, environment: Map<String, String>, onOutput: (String) -> Unit): Int {
        val process = try {
            ProcessBuilder(command).directory(directory).redirectErrorStream(true)
                .also { it.environment().putAll(environment) }
                .start()
        } catch (error: IOException) {
            throw HostError.Invalid(ValidationProblem.ToolNotStarted(File(command.first()).name, error.message.orEmpty()))
        }
        return coroutineScope {
            // Reading blocks until the tool prints or ends, so stopping is done by ending the tool:
            // its output then closes and the reading below returns.
            val stopper = launch {
                try {
                    awaitCancellation()
                } finally {
                    stop(process)
                }
            }
            try {
                withContext(Dispatchers.IO) {
                    process.inputStream.reader().use { reader ->
                        val buffer = CharArray(4096)
                        while (true) {
                            val read = reader.read(buffer)
                            if (read < 0) break
                            onOutput(String(buffer, 0, read))
                        }
                    }
                    process.waitFor()
                }
            } finally {
                stopper.cancel()
            }
        }
    }

    /** Ends the tool and anything it started, such as the Java that the osmosis script runs. */
    private fun stop(process: Process) {
        process.descendants().forEach { it.destroyForcibly() }
        process.destroyForcibly()
    }
}
