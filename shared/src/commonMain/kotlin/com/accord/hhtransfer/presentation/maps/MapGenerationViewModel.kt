package com.accord.hhtransfer.presentation.maps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.accord.hhtransfer.domain.model.FileExtensions
import com.accord.hhtransfer.domain.model.GenerationEvent
import com.accord.hhtransfer.domain.model.GenerationStep
import com.accord.hhtransfer.domain.model.MapTool
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.SmartNavLayout
import com.accord.hhtransfer.domain.model.StepState
import com.accord.hhtransfer.domain.repository.LocalWorkspaceRepository
import com.accord.hhtransfer.domain.repository.MapGenerator
import com.accord.hhtransfer.domain.repository.MapToolsRepository
import com.accord.hhtransfer.presentation.common.UiText
import com.accord.hhtransfer.presentation.common.labelRes
import com.accord.hhtransfer.presentation.common.toUiText
import com.accord.hhtransfer.presentation.common.uiText
import com.accord.hhtransfer.presentation.port.LocalFolderOpener
import com.accord.hhtransfer.presentation.port.LocalPath
import com.accord.hhtransfer.presentation.port.LocalPathPicker
import com.accord.hhtransfer.resources.Res
import com.accord.hhtransfer.resources.gen_already_running
import com.accord.hhtransfer.resources.gen_choose_staging
import com.accord.hhtransfer.resources.gen_failed_fallback
import com.accord.hhtransfer.resources.gen_pick_images
import com.accord.hhtransfer.resources.gen_pick_osm
import com.accord.hhtransfer.resources.gen_pick_tag_mapping
import com.accord.hhtransfer.resources.gen_pick_theme
import com.accord.hhtransfer.resources.gen_stage_failed
import com.accord.hhtransfer.resources.gen_stopped
import com.accord.hhtransfer.resources.gen_tool_not_set
import kotlin.time.TimeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

/**
 * Map generation: builds vector maps from OpenStreetMap data (merging several files: vector + vector)
 * and raster maps from images (joining several: raster + raster), with the tools on the Tools tab, and
 * stages what it makes for the handhelds. One job at a time; it keeps running while other pages open.
 */
class MapGenerationViewModel(
    private val generator: MapGenerator,
    private val toolsRepository: MapToolsRepository,
    private val workspace: LocalWorkspaceRepository,
    private val picker: LocalPathPicker,
    private val folders: LocalFolderOpener,
) : ViewModel() {

    private val _state = MutableStateFlow(MapGenerationUiState())
    val state: StateFlow<MapGenerationUiState> = _state.asStateFlow()

    private var running: Job? = null

    // ---- Tools ------------------------------------------------------------------------------------

    fun refreshTools() {
        _state.update { it.copy(isCheckingTools = true) }
        viewModelScope.launch {
            val tools = toolsRepository.check()
            _state.update { it.copy(tools = tools, isCheckingTools = false) }
        }
    }

    /** Lets the person pick where [tool] is; a plug-in is copied into Osmosis. */
    fun chooseTool(tool: MapTool) {
        viewModelScope.launch {
            val extensions = when (tool) {
                MapTool.MapWriter, MapTool.PoiWriter -> setOf("jar")
                MapTool.GraphHopper -> setOf("jar", "yml", "yaml")
                else -> emptySet()
            }
            val picked = (if (extensions.isEmpty()) picker.pickFile() else picker.pickFile(getString(tool.labelRes), extensions)) ?: return@launch
            toolsRepository.choose(tool, picked.path).onFailure { error -> _state.update { it.copy(notice = error.toUiText(uiText(Res.string.gen_tool_not_set, uiText(tool.labelRes)))) } }
            refreshTools()
        }
    }

    fun forgetTool(tool: MapTool) {
        viewModelScope.launch {
            toolsRepository.forget(tool)
            refreshTools()
        }
    }

    // ---- Forms ------------------------------------------------------------------------------------

    fun editVector(change: (VectorForm) -> VectorForm) = _state.update { it.copy(vector = change(it.vector)) }

    fun editRaster(change: (RasterForm) -> RasterForm) = _state.update { it.copy(raster = change(it.raster)) }

    fun addVectorSource() = pick(Res.string.gen_pick_osm, setOf("pbf")) { file ->
        editVector { form ->
            if (form.sources.any { it.path == file.path }) form
            else form.copy(sources = form.sources + file, name = form.name.ifBlank { suggestedName(file.name) })
        }
    }

    fun removeVectorSource(index: Int) = editVector { it.copy(sources = it.sources.filterIndexed { i, _ -> i != index }) }

    fun chooseTagMapping() = pick(Res.string.gen_pick_tag_mapping, setOf(FileExtensions.XML)) { file -> editVector { it.copy(tagMapping = file) } }

    fun chooseTheme() = pick(Res.string.gen_pick_theme, setOf(FileExtensions.XML)) { file -> editVector { it.copy(theme = file) } }

    fun addRasterSource() {
        viewModelScope.launch {
            val files = picker.pickFiles(getString(Res.string.gen_pick_images), RASTER_EXTENSIONS)
            if (files.isEmpty()) return@launch
            editRaster { form ->
                val added = files.distinctBy { it.path }.filter { file -> form.sources.none { it.path == file.path } }
                if (added.isEmpty()) form
                else form.copy(sources = form.sources + added, name = form.name.ifBlank { suggestedName(added.first().name) })
            }
        }
    }

    fun removeRasterSource(index: Int) = editRaster { it.copy(sources = it.sources.filterIndexed { i, _ -> i != index }) }

    /** Moves an image up ([by] < 0) or down; higher is shown where they overlap. */
    fun moveRasterSource(index: Int, by: Int) = editRaster { form ->
        val to = (index + by).coerceIn(0, form.sources.lastIndex)
        if (to == index) form else form.copy(sources = form.sources.toMutableList().apply { add(to, removeAt(index)) })
    }

    private fun pick(title: StringResource, extensions: Set<String>, then: (LocalPath) -> Unit) {
        viewModelScope.launch { picker.pickFile(getString(title), extensions)?.let(then) }
    }

    // ---- Jobs -------------------------------------------------------------------------------------

    fun generateVector(workDirectory: String) {
        val request = _state.value.vector.toRequest().getOrElse { error -> return notify(error.toUiText()) }
        start(OfflineMapKind.Vector, request.name) { generator.generateVector(request, workDirectory) }
    }

    fun generateRaster(workDirectory: String) {
        val request = _state.value.raster.toRequest().getOrElse { error -> return notify(error.toUiText()) }
        start(OfflineMapKind.Raster, request.name) { generator.generateRaster(request, workDirectory) }
    }

    private fun start(kind: OfflineMapKind, name: String, flow: () -> kotlinx.coroutines.flow.Flow<GenerationEvent>) {
        if (_state.value.job?.running == true) return notify(uiText(Res.string.gen_already_running))
        _state.update { it.copy(job = GenerationJob(kind, name), notice = null) }
        running = viewModelScope.launch {
            try {
                flow().collect(::onEvent)
            } catch (cancelled: CancellationException) {
                updateJob { it.copy(running = false, error = uiText(Res.string.gen_stopped), steps = it.steps.endRunning()) }
                throw cancelled
            } catch (error: Exception) {
                updateJob { it.copy(running = false, error = error.toUiText(Res.string.gen_failed_fallback), steps = it.steps.endRunning()) }
            }
        }
    }

    private fun onEvent(event: GenerationEvent) = updateJob { job ->
        when (event) {
            is GenerationEvent.LogFile -> job.copy(logFile = event.path)
            is GenerationEvent.Planned -> job.copy(steps = event.steps.map { GenerationStep(it) }, estimates = event.estimates, together = event.together)
            is GenerationEvent.Reestimated -> job.copy(estimates = event.estimates)
            is GenerationEvent.StepStarted -> job.copy(
                steps = job.steps.change(event.index) { it.copy(state = StepState.Running) },
                stepStartedAt = TimeSource.Monotonic.markNow(),
                log = if (event.command.isEmpty()) job.log else (job.log + "$ ${event.command}").takeLast(GenerationJob.MAX_LOG),
            )
            is GenerationEvent.StepProgress -> job.copy(steps = job.steps.change(event.index) { it.copy(percent = event.percent) })
            is GenerationEvent.StepFinished -> job.copy(steps = job.steps.change(event.index) { it.copy(state = StepState.Done, percent = null) })
            is GenerationEvent.Log -> job.copy(log = (job.log + event.line).takeLast(GenerationJob.MAX_LOG))
            is GenerationEvent.Finished -> job.copy(running = false, result = event.map)
        }
    }

    /** Stops the job; its tools are ended and nothing it made is kept. */
    fun stop() {
        running?.cancel()
    }

    /**
     * Copies what was made into the staging folder ([workspacePath]): a vector map set into
     * maps/vector, a raster map and its .json into maps/raster, so the next Clone sends them.
     * Files of the same name there are replaced.
     */
    fun stage(workspacePath: String, onStaged: () -> Unit) {
        val job = _state.value.job ?: return
        val result = job.result ?: return
        if (workspacePath.isBlank()) return notify(uiText(Res.string.gen_choose_staging))
        val folder = "${workspacePath.trimEnd('/', '\\')}/${SmartNavLayout.MAPS_DIR}/${if (result.kind == OfflineMapKind.Vector) "vector" else "raster"}"
        updateJob { it.copy(isStaging = true) }
        viewModelScope.launch {
            val failed = result.files.firstNotNullOfOrNull { file -> workspace.copyInto(file, folder).exceptionOrNull() }
            updateJob { it.copy(isStaging = false, staged = failed == null) }
            if (failed != null) notify(uiText(Res.string.gen_stage_failed, failed.toUiText())) else onStaged()
        }
    }

    /** Works out about how long the vector form's map would take on this computer. */
    fun estimateVector(workDirectory: String) {
        val request = _state.value.vector.toRequest().getOrNull()
        if (request == null) return _state.update { it.copy(vectorEstimate = null) }
        viewModelScope.launch {
            val seconds = generator.estimateVector(request, workDirectory)
            _state.update { if (it.vector.toRequest().getOrNull() == request) it.copy(vectorEstimate = seconds) else it }
        }
    }

    fun estimateRaster(workDirectory: String) {
        val request = _state.value.raster.toRequest().getOrNull()
        if (request == null) return _state.update { it.copy(rasterEstimate = null) }
        viewModelScope.launch {
            val seconds = generator.estimateRaster(request, workDirectory)
            _state.update { if (it.raster.toRequest().getOrNull() == request) it.copy(rasterEstimate = seconds) else it }
        }
    }

    /** Shows the folder of the job's log, to read it or send it on. */
    fun openLogFolder() {
        val log = _state.value.job?.logFile ?: return
        viewModelScope.launch { folders.open(log.substringBeforeLast('/').substringBeforeLast('\\')).onFailure { notify(it.toUiText()) } }
    }

    fun openFolder() {
        val folder = _state.value.job?.result?.folder ?: return
        viewModelScope.launch { folders.open(folder).onFailure { notify(it.toUiText()) } }
    }

    /** Puts the finished or failed job away. */
    fun dismissJob() {
        if (_state.value.job?.running == true) return
        _state.update { it.copy(job = null) }
    }

    fun dismissNotice() = _state.update { it.copy(notice = null) }

    private fun notify(message: UiText) = _state.update { it.copy(notice = message) }

    private fun updateJob(change: (GenerationJob) -> GenerationJob) = _state.update { state -> state.copy(job = state.job?.let(change)) }

    private fun List<GenerationStep>.change(index: Int, change: (GenerationStep) -> GenerationStep) =
        mapIndexed { i, step -> if (i == index) change(step) else step }

    private fun List<GenerationStep>.endRunning() = map { if (it.state == StepState.Running) it.copy(state = StepState.Failed, percent = null) else it }

    companion object {
        /** Image formats GDAL reads that maps come in. */
        val RASTER_EXTENSIONS = setOf("tif", "tiff", "vrt", "jp2", "img", "png", "jpg", "jpeg", "ecw", "sid")

        /** "india-latest" for india-latest.osm.pbf, "Delhi" for Delhi.tif. */
        fun suggestedName(fileName: String): String =
            fileName.removeSuffix(".osm.pbf").removeSuffix(".pbf").substringBeforeLast('.').ifBlank { fileName }
    }
}
