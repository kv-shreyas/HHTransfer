package com.accord.hhtransfer.mapgen

import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.MapTool
import com.accord.hhtransfer.domain.model.ToolStatus
import com.accord.hhtransfer.domain.repository.MapToolsRepository
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Where the jobs find each tool: ready ones only. */
interface ToolPaths {
    /** The program or jar for [tool], or null when it isn't ready. */
    fun pathOf(tool: MapTool): String?

    /** One of GDAL's programs (gdalbuildvrt, gdalwarp, gdal_translate, gdaladdo), beside gdal_translate. */
    fun gdal(program: String): String?

    /** A GraphHopper configuration chosen instead of the built-in one. */
    fun graphHopperConfig(): String?
}

/**
 * The tools, for the Tools tab ([MapToolsRepository]) and for the jobs ([ToolPaths]). Each tool's
 * finding, checking and choosing is its own [ToolCheck]; this only looks them up.
 */
class FileMapToolsRepository internal constructor(
    private val checks: List<ToolCheck>,
    private val choices: ToolChoices,
    private val finder: ProgramFinder,
) : MapToolsRepository, ToolPaths {

    internal constructor(choices: ToolChoices, finder: ProgramFinder) : this(standardChecks(choices, finder), choices, finder)

    constructor() : this(ToolChoices.forThisUser(), ProgramFinder.forThisComputer())

    override suspend fun check(): List<ToolStatus> = withContext(Dispatchers.IO) { checks.map { it.status() } }

    override suspend fun choose(tool: MapTool, path: String): Result<ToolStatus> = withContext(Dispatchers.IO) {
        try {
            val file = File(path)
            if (!file.exists()) throw HostError.Invalid(ValidationProblem.FileGone(file.name))
            val check = checkFor(tool)
            check.choose(file)
            Result.success(check.status())
        } catch (error: CancellationException) {
            throw error
        } catch (error: HostError) {
            Result.failure(error)
        } catch (error: Exception) {
            Result.failure(HostError.Unexpected(error))
        }
    }

    override suspend fun forget(tool: MapTool) = withContext(Dispatchers.IO) { checkFor(tool).forget() }

    override fun pathOf(tool: MapTool): String? = checkFor(tool).status().takeIf { it.isReady }?.path

    override fun gdal(program: String): String? {
        val translate = pathOf(MapTool.Gdal) ?: return null
        return File(File(translate).parentFile, finder.executable(program)).takeIf { it.isFile }?.path
    }

    override fun graphHopperConfig(): String? = choices.graphHopperConfig()

    private fun checkFor(tool: MapTool): ToolCheck = checks.first { it.tool == tool }
}
