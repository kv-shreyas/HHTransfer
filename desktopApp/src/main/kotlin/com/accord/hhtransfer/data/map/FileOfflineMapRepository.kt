package com.accord.hhtransfer.data.map

import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.OfflineMap
import com.accord.hhtransfer.domain.model.OfflineMapFile
import com.accord.hhtransfer.domain.model.OfflineMapKind
import com.accord.hhtransfer.domain.repository.OfflineMapRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FileOfflineMapRepository : OfflineMapRepository {

    override suspend fun open(file: OfflineMapFile): Result<OfflineMap> = withContext(Dispatchers.IO) {
        try {
            Result.success(
                when (file.kind) {
                    OfflineMapKind.Vector -> MapsforgeMap.open(file)
                    OfflineMapKind.Raster -> MbTilesMap.open(file)
                },
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: HostError) {
            Result.failure(error)
        } catch (error: Exception) {
            Result.failure(HostError.Unexpected(error))
        }
    }
}
