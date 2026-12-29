package com.accord.hhtransfer.domain.usecase

import com.accord.hhtransfer.domain.repository.DeviceRestarter
import com.accord.hhtransfer.domain.model.DeviceControl
import com.accord.hhtransfer.domain.model.DeviceControls
import com.accord.hhtransfer.domain.model.HostError
import com.accord.hhtransfer.domain.model.ValidationProblem
import com.accord.hhtransfer.domain.repository.DeviceControlsRepository

/**
 * Opens the HHTransfer app's screen on a connected handheld ([open]: connecting runs the app in the
 * background only), or closes it. The handheld stays connected either way. A device that couldn't is a
 * failure: [ValidationProblem.DeviceAppScreenNotChanged].
 */
class SetDeviceAppScreenUseCase(private val repository: DeviceControlsRepository) {
    suspend operator fun invoke(deviceId: String, open: Boolean): Result<Unit> =
        repository.setAppScreen(deviceId, open).mapCatching { done ->
            if (!done) throw HostError.Invalid(ValidationProblem.DeviceAppScreenNotChanged)
        }
}

/** Restarts a handheld; it disconnects as it does, and connects again once it's back up and its app is open. */
class RestartDeviceUseCase(private val restarter: DeviceRestarter) {
    suspend operator fun invoke(deviceId: String): Result<Unit> = restarter.restart(deviceId)
}

/** Whether kiosk mode and USB debugging are on for a handheld. */
class GetDeviceControlsUseCase(private val repository: DeviceControlsRepository) {
    suspend operator fun invoke(deviceId: String): Result<DeviceControls> = repository.controls(deviceId)
}

/**
 * Turns [DeviceControl] on or off on a handheld, and gives both controls as they are afterwards. A device
 * that answers but didn't change it (no kiosk service, say) is a failure:
 * [ValidationProblem.DeviceControlNotChanged].
 */
class SetDeviceControlUseCase(private val repository: DeviceControlsRepository) {
    suspend operator fun invoke(deviceId: String, control: DeviceControl, enabled: Boolean): Result<DeviceControls> =
        repository.setControl(deviceId, control, enabled).mapCatching { controls ->
            if (controls.isEnabled(control) != enabled) throw HostError.Invalid(ValidationProblem.DeviceControlNotChanged)
            controls
        }
}
