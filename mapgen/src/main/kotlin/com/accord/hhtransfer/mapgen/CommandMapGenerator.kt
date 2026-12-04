package com.accord.hhtransfer.mapgen

import com.accord.hhtransfer.domain.logging.AppLogger
import com.accord.hhtransfer.domain.logging.NoOpLogger
import com.accord.hhtransfer.domain.model.GenerationEvent
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.model.RasterMapRequest
import com.accord.hhtransfer.domain.model.VectorMapRequest
import com.accord.hhtransfer.domain.repository.MapGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Builds maps with the outside tools: each request runs its pipeline ([VectorPipeline] or
 * [RasterPipeline]) as a job of the [JobRunner], which logs it and keeps unfinished work out of sight.
 */
class CommandMapGenerator internal constructor(
    tools: ToolPaths,
    runner: CommandRunner,
    machine: Machine = ThisComputer,
    logger: AppLogger = NoOpLogger,
) : MapGenerator {

    constructor(tools: FileMapToolsRepository, logger: AppLogger) : this(tools, ProcessCommandRunner(), ThisComputer, logger)

    private val jobs = JobRunner(runner, machine, logger)
    private val vector = VectorPipeline(tools, machine)
    private val raster = RasterPipeline(tools, machine)

    override fun generateVector(request: VectorMapRequest, workDirectory: String): Flow<GenerationEvent> =
        jobs.run(request.name, workDirectory, OfflineMapKind.Vector) { vector.build(this, request) }

    override fun generateRaster(request: RasterMapRequest, workDirectory: String): Flow<GenerationEvent> =
        jobs.run(request.name, workDirectory, OfflineMapKind.Raster) { raster.build(this, request) }

    override suspend fun estimateVector(request: VectorMapRequest, workDirectory: String): Long? = withContext(Dispatchers.IO) {
        if (request.sources.isEmpty() || workDirectory.isBlank()) null else runCatching { vector.estimate(request, StepTimings.at(workDirectory)) }.getOrNull()
    }

    override suspend fun estimateRaster(request: RasterMapRequest, workDirectory: String): Long? = withContext(Dispatchers.IO) {
        if (request.sources.isEmpty() || workDirectory.isBlank()) null else runCatching { raster.estimate(request, StepTimings.at(workDirectory)) }.getOrNull()
    }
}
