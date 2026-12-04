package com.accord.hhtransfer.mapgen

import java.io.File
import java.lang.management.ManagementFactory

/** What the computer offers a job: memory for the Java tools, and threads. */
internal interface Machine {
    fun totalMemoryMb(): Long

    /** Memory free for a new program now, or null when it can't be told. */
    fun availableMemoryMb(): Long?

    fun threads(): Int

    /** What a Java tool (Osmosis, GraphHopper) may use: see [heapFor]. */
    fun memoryMb(): Long = heapFor(totalMemoryMb(), availableMemoryMb())
}

/**
 * How much memory a Java tool is given: half of what is free now, and never more than six tenths of
 * all of it, from 1 to 16 GB. Going by free memory leaves room for everything else running (an IDE,
 * a browser); going by all of it once let Osmosis grow until the system ran out and killed it.
 */
internal fun heapFor(totalMb: Long, availableMb: Long?): Long {
    val wanted = if (availableMb == null) totalMb * 4 / 10 else minOf(totalMb * 6 / 10, availableMb / 2)
    return wanted.coerceIn(1_024, 16_384)
}

internal object ThisComputer : Machine {
    private val system get() = ManagementFactory.getOperatingSystemMXBean() as? com.sun.management.OperatingSystemMXBean

    override fun totalMemoryMb(): Long = (system?.totalMemorySize ?: (4L shl 30)) / (1 shl 20)

    /** Linux's own figure for memory a new program can have (MemAvailable), else the free memory Java sees. */
    override fun availableMemoryMb(): Long? {
        val linux = runCatching {
            File("/proc/meminfo").readLines().firstOrNull { it.startsWith("MemAvailable:") }
                ?.split(Regex("\\s+"))?.getOrNull(1)?.toLongOrNull()?.div(1024)
        }.getOrNull()
        return linux ?: system?.freeMemorySize?.div(1 shl 20)
    }

    override fun threads() = Runtime.getRuntime().availableProcessors().coerceIn(1, 8)
}
