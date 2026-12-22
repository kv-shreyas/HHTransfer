package com.accord.hhtransfer.mapgen

import com.accord.hhtransfer.domain.model.MapStep
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.RasterMapRequest
import com.accord.hhtransfer.domain.model.SmartNavRasterJson
import java.io.File

/**
 * A raster map from images with GDAL: join them, set the detail of the deepest level, make the tiles,
 * add the lower levels, and write SmartNav's .json beside it.
 */
internal class RasterPipeline(private val tools: ToolPaths, private val machine: Machine) {

    /**
     * The steps for [request], each estimated from what it reads: the sources, then (once made) the
     * resampled image and the tiles.
     */
    private fun planned(request: RasterMapRequest, sourceBytes: Long, tileInput: Long, mbtilesBytes: Long?): List<PlannedStep> = listOfNotNull(
        PlannedStep(MapStep.Join, Timing("join", sourceBytes)).takeIf { request.sources.size > 1 },
        request.maxZoom?.let { PlannedStep(MapStep.Resample(it), Timing("resample", sourceBytes)) },
        PlannedStep(MapStep.Tiles, Timing("tiles", tileInput)),
        // Until the tiles are made, their size is guessed from the images'.
        PlannedStep(MapStep.LowerLevels, Timing("lower", mbtilesBytes ?: (tileInput / 3))),
        PlannedStep(MapStep.WriteJson, null),
    )


    private fun sourceBytes(request: RasterMapRequest) = request.sources.sumOf { File(it).length() }

    fun estimate(request: RasterMapRequest, timings: StepTimings): Long {
        val bytes = sourceBytes(request)
        return planned(request, bytes, bytes, null).sumOf { step -> step.timing?.let { timings.seconds(it.key, it.bytes) } ?: 1 }
    }

    suspend fun build(job: RunningJob, request: RasterMapRequest): List<File> = with(job) {
        request.problem()?.let { throw HostError.Invalid(it) }
        tools.require(request.requiredTools)
        request.sources.firstOrNull { !File(it).isFile }?.let { throw HostError.Invalid(ValidationProblem.FileGone(File(it).name)) }
        val name = request.name.trim()
        val maxZoom = request.maxZoom
        val sourceBytes = sourceBytes(request)
        log.info("Images: ${request.sources.joinToString { "${File(it).name} (${File(it).length() / (1 shl 20)} MB)" }}")
        log.info("Options: zoom ${request.minZoom} to ${maxZoom ?: "the images' own"}, ${request.format.gdalName}${if (request.format.gdalName == "JPEG") " quality ${request.quality}" else ""}")
        plan(planned(request, sourceBytes, sourceBytes, null))

        var input = request.sources.first()
        if (request.sources.size > 1) {
            val joined = File(scratch, "joined.vrt").path
            step(MapStep.Join, RasterCommands.join(gdal("gdalbuildvrt"), request.sources, joined), gdalEnvironment(), progress = ::gdalPercent)
            input = joined
        }
        if (maxZoom != null) {
            val resampled = File(scratch, "resampled.tif")
            step(MapStep.Resample(maxZoom), RasterCommands.resample(gdal("gdalwarp"), input, resampled.path, maxZoom), gdalEnvironment(), progress = ::gdalPercent)
            input = resampled.path
            reestimate(planned(request, sourceBytes, resampled.length(), null))
        }
        val mbtiles = File(out, "$name.mbtiles")
        step(MapStep.Tiles, RasterCommands.tile(gdal("gdal_translate"), input, mbtiles.path, request), gdalEnvironment(), progress = ::gdalPercent)
        reestimate(planned(request, sourceBytes, File(input).length(), mbtiles.length()))

        val made = MbTilesFacts.read(mbtiles) ?: throw HostError.Invalid(ValidationProblem.GdalNoTiles)
        log.info("Tiles made: levels up to ${made.maxZoom}, ${mbtiles.length() / (1 shl 20)} MB.")
        val minZoom = request.minZoom.coerceAtMost(made.maxZoom)
        val factors = overviewFactors(minZoom, made.maxZoom)
        if (factors.isEmpty()) quickStep(MapStep.LowerLevels) {}
        else step(MapStep.LowerLevels, RasterCommands.lowerLevels(gdal("gdaladdo"), mbtiles.path, factors), gdalEnvironment(), progress = ::gdalPercent)

        val json = File(out, "$name.json")
        quickStep(MapStep.WriteJson) {
            MbTilesFacts.setMinZoom(mbtiles, minZoom)
            json.writeText(SmartNavRasterJson.of(made.bounds, minZoom, made.maxZoom))
        }
        listOf(mbtiles, json)
    }

    /**
     * GDAL compresses and decompresses on every core, and keeps more of the images in memory (half of
     * what a tool may have, up to 4 GB) rather than reading them again.
     */
    private fun gdalEnvironment(): Map<String, String> = mapOf(
        "GDAL_NUM_THREADS" to "ALL_CPUS",
        "GDAL_CACHEMAX" to (machine.memoryMb() / 2).coerceIn(256, 4_096).toString(),
    )

    private fun gdal(program: String): String =
        tools.gdal(program) ?: throw HostError.Invalid(ValidationProblem.GdalProgramMissing(program))
}
