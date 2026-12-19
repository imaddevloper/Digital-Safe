package com.vaultx.app.feature.startup

import com.vaultx.app.data.local.SetupStatus
import com.vaultx.app.data.local.VaultFiles
import java.io.IOException

interface VaultSetupRepository {
    /** Lightweight, non-secret check. Blocking; call off the main thread. */
    @Throws(IOException::class)
    fun readStatus(): SetupStatus
}

class FileVaultSetupRepository(private val files: VaultFiles) : VaultSetupRepository {
    override fun readStatus(): SetupStatus = files.status()
}
