package com.kaspercito.makadimi.expect

import com.kaspercito.domain.data.model.update.UpdateData

actual fun canInstallUpdateInApp(): Boolean = false
actual fun canDownloadUpdateAutomatically(): Boolean = false
actual fun hasInstallPermission(): Boolean = false

actual suspend fun downloadAndInstallUpdate(
    release: UpdateData,
    install: Boolean,
    canOpen: () -> Boolean,
    onProgress: (Float) -> Unit,
): UpdateInstallResult = UpdateInstallResult.Failed
