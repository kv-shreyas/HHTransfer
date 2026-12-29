package com.accord.hhtransfer.domain.model

/**
 * The passwords a device holds, each as SmartNav reads it from its file ([CredentialRules.savedValue]).
 * Null means the file is missing or empty: SmartNav then has no such password, and accepts none.
 */
data class DeviceCredentials(val files: Map<SmartNavCredential, String?>) {
    fun saved(credential: SmartNavCredential): String? = files[credential]

    /**
     * How the device compares with the passwords last [written] from here: some not set at all
     * (counted, and the most urgent), all the SmartNav defaults, the same as [written], or different
     * in [CredentialsComparison.count] of them.
     */
    fun compareWith(written: Map<SmartNavCredential, String>): CredentialsComparison {
        val all = SmartNavCredential.entries
        val notSet = all.count { saved(it) == null }
        if (notSet > 0) return CredentialsComparison(CredentialsOnDevice.NotSet, notSet)
        if (all.all { saved(it) == it.defaultValue }) return CredentialsComparison(CredentialsOnDevice.Defaults)
        val differing = all.count { saved(it) != (written[it] ?: it.defaultValue) }
        return if (differing == 0) CredentialsComparison(CredentialsOnDevice.UpToDate) else CredentialsComparison(CredentialsOnDevice.Differs, differing)
    }
}
