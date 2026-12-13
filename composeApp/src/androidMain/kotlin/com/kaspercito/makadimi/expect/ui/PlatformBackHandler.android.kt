package com.kaspercito.makadimi.expect.ui

import androidx.activity.compose.PredictiveBackHandler
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.Composable

@Composable
internal actual fun PlatformBackHandler(
    enabled: Boolean,
    onProgress: (Float) -> Unit,
    onBack: () -> Unit,
) {
    PredictiveBackHandler(enabled = enabled) { events ->
        try {
            events.collect { onProgress(it.progress) }
            onBack()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } finally {
            onProgress(0f)
        }
    }
}
