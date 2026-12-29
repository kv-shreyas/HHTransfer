package com.accord.hhtransfer

import com.accord.hhtransfer.domain.model.CredentialsComparison
import com.accord.hhtransfer.domain.model.CredentialsOnDevice
import com.accord.hhtransfer.domain.model.DeviceCredentials
import com.accord.hhtransfer.domain.model.SmartNavCredential
import kotlin.test.Test
import kotlin.test.assertEquals

class DeviceCredentialsTest {
    private val defaults = SmartNavCredential.entries.associateWith { it.defaultValue }

    @Test
    fun `a missing or empty file means that password is not set, which comes first`() {
        val device = DeviceCredentials(defaults + (SmartNavCredential.Kmm to null) + (SmartNavCredential.SecurityId to null))
        assertEquals(CredentialsComparison(CredentialsOnDevice.NotSet, 2), device.compareWith(defaults))
    }

    @Test
    fun `a device with only the defaults says so`() {
        assertEquals(CredentialsComparison(CredentialsOnDevice.Defaults), DeviceCredentials(defaults).compareWith(defaults + (SmartNavCredential.Kmm to "newKmm_1")))
    }

    @Test
    fun `a device with what was last written is up to date, otherwise the differing ones are counted`() {
        val written = defaults + (SmartNavCredential.Kmm to "newKmm_1") + (SmartNavCredential.Password to "654321")
        assertEquals(CredentialsComparison(CredentialsOnDevice.UpToDate), DeviceCredentials(written).compareWith(written))

        val behind = DeviceCredentials(defaults + (SmartNavCredential.Kmm to "oldKmm_1"))
        assertEquals(CredentialsComparison(CredentialsOnDevice.Differs, 2), behind.compareWith(written))
    }
}
