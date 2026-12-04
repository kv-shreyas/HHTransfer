package com.accord.hhtransfer.mapgen

import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.MapTool
import com.accord.hhtransfer.domain.model.VectorMapRequest
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * A vector map from OpenStreetMap data: merge the sources, cut out the area, leave out what the map
 * doesn't show, then write the map, the search data and the routing data (side by side when there is
 * memory for it), and put the theme beside them.
 */
internal class VectorPipeline(private val tools: ToolPaths, private val machine: Machine) {

    /** What a request will do, worked out before it starts. */
    private inner class Shape(val request: VectorMapRequest) {
        val osmium = tools.pathOf(MapTool.Osmium)
        /** The keys the map can show, when they can be told and osmium can filter by them. */
        val mapKeys: Set<String>? = if (request.leaveOutUnused && osmium != null) TagMappingKeys.of(request.tagMapping, tools.pathOf(MapTool.MapWriter)) else null
        val roadsOnly = request.leaveOutUnused && osmium != null && request.withRouting
        val heavy = 1 + (if (request.withSearch) 1 else 0) + (if (request.withRouting) 1 else 0)
        /** Side by side only when each still gets enough memory to work. */
        val sideBySide = heavy > 1 && machine.memoryMb() / heavy >= MIN_SHARED_HEAP_MB
        val heapEach = if (sideBySide) machine.memoryMb() / heavy else machine.memoryMb()

        /**
         * The steps, each estimated from what it reads: [input] after merging and cutting, and what the
         * filters made once they have run (until then, guessed: most of the data for the map, a
         * quarter for the roads).
         */
        fun steps(sourceBytes: Long, input: Long, mapInput: Long? = null, roadsInput: Long? = null): List<PlannedStep> = buildList {
            if (request.sources.size > 1) add(PlannedStep(MERGE, Timing("merge", sourceBytes)))
            if (request.area != null) add(PlannedStep(CUT, Timing("cut", sourceBytes)))
            if (mapKeys != null) add(PlannedStep(LEAVE_OUT, Timing("filter", input)))
            if (roadsOnly) add(PlannedStep(ROADS, Timing("filter", input)))
            val forMap = if (mapKeys != null) mapInput ?: (input * 6 / 10) else input
            add(PlannedStep(WRITE_MAP, Timing(if (request.onDisk) "map-hd" else "map-ram", forMap)))
            if (request.withSearch) add(PlannedStep(WRITE_SEARCH, Timing("search", input)))
            if (request.withRouting) add(PlannedStep(BUILD_ROUTING, Timing("routing", if (roadsOnly) roadsInput ?: (input / 4) else input)))
            if (request.theme != null) add(PlannedStep(ADD_THEME, null))
        }

        fun together(steps: List<PlannedStep>): List<Int> =
            if (!sideBySide) emptyList() else steps.indices.filter { steps[it].title in setOf(WRITE_MAP, WRITE_SEARCH, BUILD_ROUTING) }
    }

    private fun sourceBytes(request: VectorMapRequest) = request.sources.sumOf { File(it).length() }

    /** About how many seconds [request] takes, from its sources' size and this computer's speed. */
    fun estimate(request: VectorMapRequest, timings: StepTimings): Long {
        val shape = Shape(request)
        val bytes = sourceBytes(request)
        val steps = shape.steps(bytes, bytes)
        return timings.total(steps, shape.together(steps))
    }

    suspend fun build(job: RunningJob, request: VectorMapRequest): List<File> = with(job) {
        request.problem()?.let { throw HostError.InvalidInput(it) }
        tools.require(request.requiredTools)
        request.sources.firstOrNull { !File(it).isFile }?.let { throw HostError.InvalidInput("${File(it).name} isn't there any more.") }
        val osmosis = tools.pathOf(MapTool.Osmosis)!!
        val name = request.name.trim()
        val shape = Shape(request)
        val sourceBytes = sourceBytes(request)
        log.info("Sources: ${request.sources.joinToString { "${File(it).name} (${File(it).length() / (1 shl 20)} MB)" }}")
        log.info("Options: area ${request.area ?: "whole"}, ${if (request.onDisk) "on disk" else "in memory"}, search ${request.withSearch}, routing ${request.withRouting}, theme ${request.theme ?: "none"}")
        when {
            !request.leaveOutUnused -> log.info("Writing from all the data, as asked.")
            shape.osmium == null -> log.info("osmium isn't set up, so all the data is written; set it up on the Tools tab to make this faster.")
            shape.mapKeys == null -> log.info("The tag mapping couldn't be read, so the map is written from all the data.")
            else -> log.info("The map keeps objects with any of ${shape.mapKeys.size} keys: ${shape.mapKeys.sorted().joinToString(" ")}")
        }
        log.info(
            if (shape.sideBySide) "Map, search and routing run side by side with ${shape.heapEach} MB each."
            else if (shape.heavy > 1) "Too little memory free to share, so map, search and routing run in turn with ${shape.heapEach} MB."
            else "The map-writer gets ${shape.heapEach} MB.",
        )
        var steps = shape.steps(sourceBytes, sourceBytes)
        plan(steps, shape.together(steps))

        var input = request.sources.first()
        if (request.sources.size > 1) {
            val merged = File(scratch, "merged.osm.pbf").path
            step(MERGE, VectorCommands.merge(shape.osmium!!, request.sources, merged))
            input = merged
        }
        request.area?.let { area ->
            val cut = File(scratch, "area.osm.pbf")
            step(CUT, VectorCommands.cut(shape.osmium!!, input, area, cut.path))
            input = cut.path
            // What's left after the cut decides how long the rest takes.
            log.info("The area is ${cut.length() / (1 shl 20)} MB of data.")
            steps = shape.steps(sourceBytes, cut.length())
            reestimate(steps)
        }
        val inputBytes = File(input).length()

        var mapInput = input
        shape.mapKeys?.let { keys ->
            val kept = File(scratch, "for-map.osm.pbf")
            step(LEAVE_OUT, VectorCommands.filter(shape.osmium!!, input, keys.sorted().map { "nwr/$it" }, kept.path))
            mapInput = kept.path
            log.info("For the map: ${kept.length() / (1 shl 20)} MB of ${inputBytes / (1 shl 20)} MB.")
        }
        var routingInput = input
        if (shape.roadsOnly) {
            val roads = File(scratch, "roads.osm.pbf")
            step(ROADS, VectorCommands.filter(shape.osmium!!, input, VectorCommands.ROADS, roads.path))
            routingInput = roads.path
            log.info("For routing: ${roads.length() / (1 shl 20)} MB of ${inputBytes / (1 shl 20)} MB.")
        }
        if (shape.mapKeys != null || shape.roadsOnly) {
            reestimate(shape.steps(sourceBytes, inputBytes, File(mapInput).length(), File(routingInput).length()))
        }

        val map = File(out, "$name.map")
        val search = File(out, "$name.sqlite").takeIf { request.withSearch }
        val graph = File(out, "$name-gh").takeIf { request.withRouting }
        val writeMap: suspend () -> Unit = {
            step(WRITE_MAP, VectorCommands.writeMap(osmosis, mapInput, map.path, request, machine.threads()), osmosisEnvironment(shape.heapEach), progress = { null })
        }
        // Search keeps every place, so it reads all the data, not just what the map shows.
        val writeSearch: suspend () -> Unit = {
            step(WRITE_SEARCH, VectorCommands.writeSearch(osmosis, input, search!!.path), osmosisEnvironment(shape.heapEach), progress = { null })
        }
        val buildRouting: suspend () -> Unit = {
            val config = tools.graphHopperConfig() ?: File(scratch, "graphhopper.yml").apply { writeText(GraphHopperConfig.DEFAULT) }.path
            step(
                BUILD_ROUTING,
                VectorCommands.routing(tools.pathOf(MapTool.Java)!!, tools.pathOf(MapTool.GraphHopper)!!, config, routingInput, graph!!.path, shape.heapEach),
                progress = { null },
            )
        }
        val work = listOfNotNull(writeMap, writeSearch.takeIf { search != null }, buildRouting.takeIf { graph != null })
        if (shape.sideBySide) {
            // One failing stops the others (their tools are ended), and the job fails with its reason.
            coroutineScope { work.forEach { launch { it() } } }
        } else {
            work.forEach { it() }
        }

        val made = listOfNotNull(map, search, graph).toMutableList()
        request.theme?.let { theme -> made += addTheme(File(theme), name) }
        made
    }

    /**
     * Puts the theme beside the map as `<name>.xml`, with the folders of icons it names
     * (`src="file:ele-res/…"`), as SmartNav finds it.
     */
    private suspend fun RunningJob.addTheme(theme: File, name: String): List<File> {
        val copied = mutableListOf<File>()
        quickStep(ADD_THEME) {
            if (!theme.isFile) throw HostError.InvalidInput("${theme.name} isn't there any more.")
            val xml = File(out, "$name.xml")
            Files.copy(theme.toPath(), xml.toPath(), StandardCopyOption.REPLACE_EXISTING)
            copied += xml
            val folders = Regex("src=\"file:([^/\"]+)/").findAll(theme.readText()).map { it.groupValues[1] }.distinct()
            folders.map { File(theme.parentFile, it) }.filter { it.isDirectory }.forEach { folder ->
                val target = File(out, folder.name)
                folder.copyRecursively(target, overwrite = true)
                copied += target
            }
        }
        return copied
    }

    /**
     * Osmosis runs Java: with [heapMb] of memory, the garbage collector made for long batch jobs, the
     * right Java, and its temporary files in the job's folder. Osmosis 0.49's launcher reads these from
     * OSMOSIS_OPTS and JAVA_HOME; older launchers from JAVACMD_OPTIONS and JAVACMD. Both are set.
     */
    private fun RunningJob.osmosisEnvironment(heapMb: Long): Map<String, String> = buildMap {
        val options = "-Xmx${heapMb}m -XX:+UseParallelGC -Djava.io.tmpdir=${scratch.absolutePath}"
        put("OSMOSIS_OPTS", options)
        put("JAVACMD_OPTIONS", options)
        tools.pathOf(MapTool.Java)?.let { java ->
            put("JAVACMD", java)
            javaHomeOf(java)?.let { put("JAVA_HOME", it) }
        }
    }

    private companion object {
        /** Below this, a map-writer or GraphHopper for a region struggles; better to run in turn. */
        const val MIN_SHARED_HEAP_MB = 2_048L
        const val MERGE = "Merge the OpenStreetMap files"
        const val CUT = "Cut out the area"
        const val LEAVE_OUT = "Leave out what the map doesn't show"
        const val ROADS = "Keep the roads for routing"
        const val WRITE_MAP = "Write the map"
        const val WRITE_SEARCH = "Write the search data"
        const val BUILD_ROUTING = "Build the routing data"
        const val ADD_THEME = "Add the theme"
    }
}

/**
 * The Java installation [java] belongs to: the folder above its bin folder, following links (such as
 * /usr/bin/java), or null when it isn't in a bin folder.
 */
internal fun javaHomeOf(java: String): String? {
    val real = runCatching { File(java).canonicalFile }.getOrNull() ?: return null
    val bin = real.parentFile ?: return null
    return if (bin.name == "bin") bin.parentFile?.path else null
}
