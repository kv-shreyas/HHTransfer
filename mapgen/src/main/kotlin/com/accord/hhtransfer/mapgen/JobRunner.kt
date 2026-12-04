package com.accord.hhtransfer.mapgen

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.model.GeneratedMap
import com.accord.hhtransfer.domain.model.GenerationEvent
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.MapTool
import com.accord.hhtransfer.domain.model.OfflineMapKind
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn

/**
 * Runs jobs. Each works in a folder of its own (`map-generation/.<name>.work`); what it makes is
 * moved to `map-generation/<name>` only when every step has worked, replacing an earlier map of that
 * name. A failed or stopped job leaves nothing but its log in `map-generation/logs`.
 */
internal class JobRunner(private val runner: CommandRunner, private val machine: Machine, private val logger: AppLogger) {

    fun run(name: String, workDirectory: String, kind: OfflineMapKind, body: suspend RunningJob.() -> List<File>): Flow<GenerationEvent> = channelFlow {
        if (workDirectory.isBlank()) throw HostError.InvalidInput("Choose a work directory in Settings first.")
        val root = File(workDirectory, ROOT)
        val scratch = File(root, ".${name.trim()}.work")
        val built = File(scratch, "out")
        val output = File(root, name.trim())
        clearLeftovers(root)
        val log = JobLog.start(File(root, "logs"), name.trim(), logger)
        send(GenerationEvent.LogFile(log.file.path))
        log.info("Job started: ${kind.name.lowercase()} map \"${name.trim()}\" in ${root.path}")
        log.info("Memory: ${machine.totalMemoryMb()} MB in all, ${machine.availableMemoryMb() ?: "unknown"} MB free; tools get ${machine.memoryMb()} MB. Threads: ${machine.threads()}.")
        val started = System.nanoTime()
        try {
            scratch.deleteRecursively()
            if (!built.mkdirs()) throw HostError.InvalidInput("${scratch.path} couldn't be created.")
            val made = RunningJob(this, runner, scratch, built, log, StepTimings.at(workDirectory)).body()
            // Only now, with every step done, does it replace an earlier map of the same name.
            output.deleteRecursively()
            Files.move(built.toPath(), output.toPath(), StandardCopyOption.ATOMIC_MOVE)
            val files = made.map { File(output, it.name) }
            log.info("Job finished in ${seconds(started)} s: ${files.joinToString { "${it.name} (${sizeOf(it) / 1024} kB)" }}")
            send(GenerationEvent.Finished(GeneratedMap(name.trim(), kind, output.path, files.map { it.path })))
        } catch (stopped: CancellationException) {
            log.info("Job stopped after ${seconds(started)} s; nothing was kept.")
            throw stopped
        } catch (error: Throwable) {
            log.error("Job failed after ${seconds(started)} s: ${error.message}", error.takeUnless { it is HostError.InvalidInput })
            throw error
        } finally {
            scratch.deleteRecursively()
            log.close()
        }
    }.buffer(Channel.UNLIMITED).flowOn(Dispatchers.IO)

    /** A job the app didn't get to finish (it was closed, or crashed) left its folder; nothing in it is any use. */
    private fun clearLeftovers(root: File) {
        root.listFiles { file -> file.isDirectory && file.name.startsWith(".") && file.name.endsWith(".work") }.orEmpty().forEach { leftover ->
            logger.w(TAG, "Removing ${leftover.name}, left by a job that didn't finish.")
            leftover.deleteRecursively()
        }
    }

    private fun seconds(startedNanos: Long) = (System.nanoTime() - startedNanos) / 1_000_000_000

    private fun sizeOf(file: File): Long = if (file.isDirectory) file.walkTopDown().filter { it.isFile }.sumOf { it.length() } else file.length()

    private companion object {
        const val ROOT = "map-generation"
        const val TAG = "MapGeneration"
    }
}

/**
 * A job while it runs: [scratch] for what it works on, [out] for what it makes, its steps and their
 * estimates, and its [log].
 */
internal class RunningJob(
    private val producer: ProducerScope<GenerationEvent>,
    private val runner: CommandRunner,
    val scratch: File,
    val out: File,
    val log: JobLog,
    val timings: StepTimings,
) {
    private var steps: List<PlannedStep> = emptyList()

    /** Announces the steps; those at [together] (by place) will run side by side. */
    suspend fun plan(planned: List<PlannedStep>, together: List<Int> = emptyList()) {
        steps = planned
        val estimates = estimates(planned)
        log.info("Plan: ${planned.mapIndexed { i, step -> "${step.title} (~${estimates[i] ?: "?"} s)" }.joinToString(", ")}")
        if (together.isNotEmpty()) log.info("Side by side: ${together.joinToString { planned[it].title }}")
        log.info("Estimated in all: ~${timings.total(planned, together)} s")
        producer.send(GenerationEvent.Planned(planned.map { it.title }, estimates, together))
    }

    /** The same steps, estimated again now that one has made what the next work on. */
    suspend fun reestimate(planned: List<PlannedStep>) {
        steps = planned
        producer.send(GenerationEvent.Reestimated(estimates(planned)))
    }

    private fun estimates(planned: List<PlannedStep>): List<Long?> = planned.map { timings.secondsFor(it) }

    /** Runs [command]; a tool that ends with an error stops the job, saying which step it was and why. */
    suspend fun step(title: String, command: List<String>, environment: Map<String, String> = emptyMap(), progress: (String) -> Int? = ::percentIn) {
        val index = steps.indexOfFirst { it.title == title }
        val program = File(command.first()).name
        log.info("Step ${index + 1}/${steps.size}: $title")
        log.line("$ ${command.joinToString(" ")}")
        environment.forEach { (key, value) -> log.line("  $key=$value") }
        producer.send(GenerationEvent.StepStarted(index, command.joinToString(" ")))
        val started = System.nanoTime()
        // Output comes from the tool's reading thread, so it is passed on without waiting.
        val lines = LineSplitter { line ->
            log.line("  | $line")
            producer.trySend(GenerationEvent.Log(line))
        }
        val exit = runner.run(command, scratch, environment) { output ->
            lines.add(output)
            progress(output)?.let { producer.trySend(GenerationEvent.StepProgress(index, it)) }
        }
        lines.flush()
        val seconds = (System.nanoTime() - started) / 1_000_000_000
        if (exit != 0) {
            log.error("$title: $program exited with code $exit after $seconds s.")
            throw HostError.InvalidInput(failureMessage(title, program, exit))
        }
        log.info("$title done in $seconds s.")
        steps.getOrNull(index)?.timing?.let { timings.record(it.key, it.bytes, seconds) }
        producer.send(GenerationEvent.StepFinished(index))
    }

    /** A step the app does itself. */
    suspend fun quickStep(title: String, action: () -> Unit) {
        val index = steps.indexOfFirst { it.title == title }
        log.info("Step ${index + 1}/${steps.size}: $title")
        producer.send(GenerationEvent.StepStarted(index, ""))
        action()
        producer.send(GenerationEvent.StepFinished(index))
    }
}

/**
 * Why a step failed, from its tool's exit code. 137 is the tool being killed outright, which on a
 * desktop is almost always the system running out of memory.
 */
internal fun failureMessage(title: String, program: String, exit: Int): String = when (exit) {
    137, 9 -> "\"$title\" failed: the system stopped $program, most likely because the computer ran out of memory. " +
        "Close other programs (an IDE, a browser), choose On disk, or limit the area, then try again."
    143, 15 -> "\"$title\" failed: $program was told to stop (code $exit)."
    else -> "\"$title\" failed: $program stopped with code $exit. The last lines it printed are in the log."
}

/** Stops a job before it starts when a tool it needs isn't ready, naming each. */
internal fun ToolPaths.require(needed: Set<MapTool>) {
    val missing = needed.filter { pathOf(it) == null }
    if (missing.isNotEmpty()) throw HostError.InvalidInput("Missing: ${missing.joinToString { it.title }}. Set them up on the Tools tab.")
}
