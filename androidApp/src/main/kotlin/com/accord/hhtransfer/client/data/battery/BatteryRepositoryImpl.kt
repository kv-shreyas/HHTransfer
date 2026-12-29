package com.accord.hhtransfer.client.data.battery

import com.accord.hhtransfer.client.domain.model.battery.BatteryData
import com.accord.hhtransfer.client.domain.repo.BatteryRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * [BatteryRepository] over [BatteryDataHelper]'s callback, as SmartNav_V3's BatteryRepositoryImpl:
 * every reading the ROM's battery service sends becomes [battery]'s value. The one owner of the
 * helper's callback: everything else on the device reads [battery].
 */
@Singleton
class BatteryRepositoryImpl @Inject constructor(
    private val helper: BatteryDataHelper,
) : BatteryRepository {

    private val _battery = MutableStateFlow<BatteryData?>(null)
    override val battery: StateFlow<BatteryData?> = _battery.asStateFlow()

    override fun start() = helper.registerCallback { data -> _battery.value = data }

    override fun isAvailable(): Boolean = helper.isServiceAvailable()
}
