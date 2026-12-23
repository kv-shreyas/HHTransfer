package com.accord.hhtransfer.presentation.maps

import com.accord.hhtransfer.domain.model.GeneratedMap
import com.accord.hhtransfer.domain.model.GenerationStep
import com.accord.hhtransfer.domain.model.GeoBounds
import com.accord.hhtransfer.domain.model.GeoPoint
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.MapCoordinateField
import com.accord.hhtransfer.domain.model.MapTool
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.RasterMapRequest
import com.accord.hhtransfer.domain.model.RasterTileFormat
import com.accord.hhtransfer.domain.model.StepState
import com.accord.hhtransfer.domain.model.ToolStatus
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.VectorMapRequest
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.port.LocalPath
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** The vector map form, as typed: numbers stay text until the map is made, so half-typed ones are fine. */
data class VectorForm(
    val name: String = "",
    val sources: List<LocalPath> = emptyList(),
    val limitArea: Boolean = false,
    val west: String = "",
    val south: String = "",
    val east: String = "",
    val north: String = "",
    val languages: String = "",
    val startLatitude: String = "",
    val startLongitude: String = "",
    val startZoom: String = "",
    val comment: String = "",
    val tagMapping: LocalPath? = null,
    val theme: LocalPath? = null,
    val onDisk: Boolean = true,
    val withSearch: Boolean = false,
    val withRouting: Boolean = false,
    val leaveOutUnused: Boolean = true,
) {
    /** The map to make, or why the form can't make one. */
    fun toRequest(): Result<VectorMapRequest> = runCatching {
        val area = if (!limitArea) null else GeoBounds(
            south = number(south, MapCoordinateField.South), west = number(west, MapCoordinateField.West), north = number(north, MapCoordinateField.North), east = number(east, MapCoordinateField.East),
        )
        val start = if (startLatitude.isBlank() && startLongitude.isBlank()) null else GeoPoint(number(startLatitude, MapCoordinateField.StartLatitude), number(startLongitude, MapCoordinateField.StartLongitude))
        val zoom = startZoom.trim().takeIf { it.isNotEmpty() }?.let { it.toIntOrNull() ?: throw HostError.Invalid(ValidationProblem.MapStartZoomNotWhole) }
        VectorMapRequest(
            name = name.trim(), sources = sources.map { it.path }, area = area, languages = languages.trim(),
            startPoint = start, startZoom = zoom, comment = comment.trim(), tagMapping = tagMapping?.path, theme = theme?.path,
            onDisk = onDisk, withSearch = withSearch, withRouting = withRouting, leaveOutUnused = leaveOutUnused,
        ).also { request -> request.problem()?.let { throw HostError.Invalid(it) } }
    }
}

data class RasterForm(
    val name: String = "",
    /** Top first: where images overlap, the higher one is shown. */
    val sources: List<LocalPath> = emptyList(),
    val minZoom: String = "8",
    /** Blank keeps the images' own detail. */
    val maxZoom: String = "",
    val format: RasterTileFormat = RasterTileFormat.Png,
    val quality: String = "85",
) {
    fun toRequest(): Result<RasterMapRequest> = runCatching {
        val min = minZoom.trim().toIntOrNull() ?: throw HostError.Invalid(ValidationProblem.MapMinZoomNotWhole)
        val max = maxZoom.trim().takeIf { it.isNotEmpty() }?.let { it.toIntOrNull() ?: throw HostError.Invalid(ValidationProblem.MapMaxZoomNotWhole) }
        val jpegQuality = quality.trim().toIntOrNull() ?: throw HostError.Invalid(ValidationProblem.MapQualityNotWhole)
        RasterMapRequest(name.trim(), sources.map { it.path }, min, max, format, jpegQuality)
            .also { request -> request.problem()?.let { throw HostError.Invalid(it) } }
    }
}

private fun number(text: String, field: MapCoordinateField): Double =
    text.trim().replace(',', '.').toDoubleOrNull() ?: throw HostError.Invalid(ValidationProblem.MapDegreesNotNumber(field))

/** One map being made, or made: its steps, what the tools printed, and how it ended. */
data class GenerationJob(
    val kind: OfflineMapKind,
    val name: String,
    val steps: List<GenerationStep> = emptyList(),
    /** About how many seconds each step should take, as last estimated; null where it can't be told. */
    val estimates: List<Long?> = emptyList(),
    /** The steps (by place) that run side by side. */
    val together: List<Int> = emptyList(),
    /** When the job and its running step started, to show how long it has run and how long is left. */
    val startedAt: TimeMark = TimeSource.Monotonic.markNow(),
    val stepStartedAt: TimeMark? = null,
    /** The job's log: every command, what the tools printed, and how it ended. */
    val logFile: String? = null,
    /** The tools' output, the last [MAX_LOG] lines. */
    val log: List<String> = emptyList(),
    val running: Boolean = true,
    val error: UiText? = null,
    val result: GeneratedMap? = null,
    val isStaging: Boolean = false,
    val staged: Boolean = false,
) {
    /**
     * About how many seconds are left: the waiting steps' estimates, plus what's left of the running
     * one (from its progress when the tool reports it, else its estimate less the time it has had).
     * Null when nothing was estimated.
     */
    fun remainingSeconds(): Long? {
        if (estimates.none { it != null }) return null
        val left = steps.indices.map { index ->
            val step = steps[index]
            val estimate = estimates.getOrNull(index) ?: 0
            when (step.state) {
                StepState.Waiting -> estimate
                StepState.Running -> {
                    val elapsed = stepStartedAt?.elapsedNow()?.inWholeSeconds ?: 0
                    val percent = step.percent
                    if (percent != null && percent in 1..99) elapsed * (100 - percent) / percent else (estimate - elapsed).coerceAtLeast(0)
                }
                else -> 0L
            }
        }
        // Steps side by side finish with the slowest of them.
        return left.filterIndexed { i, _ -> i !in together }.sum() + (together.mapNotNull { left.getOrNull(it) }.maxOrNull() ?: 0)
    }

    companion object {
        const val MAX_LOG = 300
    }
}

data class MapGenerationUiState(
    val tools: List<ToolStatus> = emptyList(),
    val isCheckingTools: Boolean = false,
    val vector: VectorForm = VectorForm(),
    val raster: RasterForm = RasterForm(),
    val job: GenerationJob? = null,
    /** About how many seconds the vector and raster forms' maps would take; null until worked out. */
    val vectorEstimate: Long? = null,
    val rasterEstimate: Long? = null,
    /** Something to say after an action: a form that can't be made, a tool that couldn't be set. */
    val notice: UiText? = null,
) {
    fun statusOf(tool: MapTool): ToolStatus? = tools.firstOrNull { it.tool == tool }

    /** Of [needed], the tools not ready yet. */
    fun missing(needed: Set<MapTool>): List<MapTool> = needed.filter { statusOf(it)?.isReady != true }
}
