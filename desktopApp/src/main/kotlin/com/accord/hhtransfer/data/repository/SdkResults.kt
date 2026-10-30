package com.accord.hhtransfer.data.repository

import com.accord.hhtransfer.domain.model.HostError
import com.example.secureqt.sdk.channel.SecureChannel
import kotlinx.coroutines.CancellationException

/** Like runCatching, but keeps coroutine cancellation working and maps failures to [HostError]. */
internal inline fun <T> sdkResult(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (error: CancellationException) {
        throw error
    } catch (error: SecureChannel.TransferCancelledException) {
        Result.failure(HostError.TransferCancelled())
    } catch (error: HostError) {
        Result.failure(error)
    } catch (error: Exception) {
        Result.failure(HostError.Unexpected(error))
    }

internal fun Boolean.orFail(operation: String) {
    if (!this) throw HostError.OperationFailed(operation)
}
