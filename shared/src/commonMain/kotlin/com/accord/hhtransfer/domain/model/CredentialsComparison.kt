package com.accord.hhtransfer.domain.model

/** What a device holds compared with this computer (see [DeviceCredentials.compareWith]). */
enum class CredentialsOnDevice { NotSet, Defaults, UpToDate, Differs }

/** [count] is how many passwords are not set, for [CredentialsOnDevice.NotSet], or differ, for [CredentialsOnDevice.Differs]. */
data class CredentialsComparison(val status: CredentialsOnDevice, val count: Int = 0)
