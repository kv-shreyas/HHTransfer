package com.accord.hhtransfer.mapgen

import com.accord.hhtransfer.domain.model.MapStep
import java.io.File
import java.util.Properties

/**
 * How fast each kind of step goes on this computer, in bytes of input a second, for estimating how
 * long a job takes. It starts from rough figures and learns from every step that works, kept in the
 * work directory's map-generation folder, so estimates get closer to this computer's own speed.
 */
internal class StepTimings private constructor(private val file: File) {
    private val rates = Properties().apply { runCatching { file.inputStream().use(::load) } }

    /** About how long a step of [key] takes for [bytes] of input. */
    fun seconds(key: String, bytes: Long): Long = STARTUP_SECONDS + (bytes / rate(key)).toLong()

    /** A step of [key] took [seconds] for [bytes]: the next estimate moves halfway towards that. */
    @Synchronized
    fun record(key: String, bytes: Long, seconds: Long) {
        if (bytes <= 0 || seconds <= 0) return
        val measured = bytes.toDouble() / seconds
        rates.setProperty(key, ((rate(key) + measured) / 2).toString())
        runCatching {
            file.parentFile.mkdirs()
            file.outputStream().use { rates.store(it, "How fast each map generation step went on this computer, in bytes of input a second") }
        }
    }

    private fun rate(key: String): Double = rates.getProperty(key)?.toDoubleOrNull()?.takeIf { it > 0 } ?: DEFAULT_RATES[key] ?: DEFAULT_RATE

    companion object {
        /** Starting a Java tool, reading its settings: seconds before any work. */
        private const val STARTUP_SECONDS = 5L
        private const val DEFAULT_RATE = 10e6

        /**
         * Rough first figures. Routing comes from SmartNav's India routing data, which took about 65
         * minutes for 1.2 GB with car, motorcycle and foot; the rest from the tools' usual speeds.
         */
        private val DEFAULT_RATES = mapOf(
            "merge" to 150e6, "cut" to 60e6, "filter" to 80e6,
            "map-hd" to 1.0e6, "map-ram" to 2.5e6, "search" to 2e6, "routing" to 0.3e6,
            "join" to 500e6, "resample" to 15e6, "tiles" to 10e6, "lower" to 30e6,
        )

        fun at(workDirectory: String) = StepTimings(File(workDirectory, "map-generation/timings.properties"))
    }
}

/** About how long [step] takes: a step the app does itself takes a second. */
internal fun StepTimings.secondsFor(step: PlannedStep): Long = step.timing?.let { seconds(it.key, it.bytes) } ?: 1

/** How long [steps] take in all: those at [together] run side by side, so they count as the slowest of them. */
internal fun StepTimings.total(steps: List<PlannedStep>, together: List<Int>): Long {
    val each = steps.map { secondsFor(it) }
    return each.filterIndexed { i, _ -> i !in together }.sum() + (together.maxOfOrNull { each[it] } ?: 0)
}

/** What a step's time is estimated from: the kind of step, and how much input it has. */
internal data class Timing(val key: String, val bytes: Long)

/** A step a job will take, and what its time is estimated from (null for one the app does at once). */
internal data class PlannedStep(val title: MapStep, val timing: Timing?)
