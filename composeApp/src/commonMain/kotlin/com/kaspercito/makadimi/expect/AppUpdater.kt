package com.kaspercito.makadimi.expect

import com.kaspercito.domain.data.model.update.UpdateData

enum class UpdateInstallResult { Ready, InstallerOpened, NeedsPermission, InvalidPackage, Failed }

expect fun canInstallUpdateInApp(): Boolean
expect fun canDownloadUpdateAutomatically(): Boolean
expect fun hasInstallPermission(): Boolean

/** Prepare a verified package. Opening the system installer always requires a user action. */
expect suspend fun downloadAndInstallUpdate(
    release: UpdateData,
    install: Boolean,
    canOpen: () -> Boolean,
    onProgress: (Float) -> Unit,
): UpdateInstallResult
