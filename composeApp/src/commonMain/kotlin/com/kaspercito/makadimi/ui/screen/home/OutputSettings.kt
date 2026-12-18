package com.kaspercito.makadimi.ui.screen.home

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaspercito.domain.data.player.OutputCurve
import com.kaspercito.domain.data.player.curveKey
import com.kaspercito.domain.manager.DataStoreManager
import com.kaspercito.domain.mediaservice.handler.MediaPlayerHandler
import kotlinx.coroutines.*
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun OutputSettings(bands: List<Float>, preamp: Float, editor: @Composable () -> Unit) {
    val player = koinInject<MediaPlayerHandler>().player
    val settings = koinInject<DataStoreManager>()
    val outputs by player.audioOutputs.collectAsStateWithLifecycle()
    val device = outputs.firstOrNull { it.isActive && it.name.isNotBlank() }
    if (device == null) {
        editor()
        return
    }
    val id = device.curveKey()
    key(id) {
        val encoded by remember(id) { settings.getString(id) }.collectAsStateWithLifecycle(null)
        val saved = remember(encoded) { OutputCurve.parse(encoded) }
        var failed by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("MaKa Sound · " + device.name, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(if (saved == null) Res.string.sound_help else Res.string.sound_saved),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (saved != null) Text(saved.bands.joinToString(" · ") { it.toString() } + " dB",
                style = MaterialTheme.typography.labelSmall)
            OutlinedButton({
                scope.launch {
                    try {
                        val data = if (saved == null) OutputCurve(bands, preamp).encode() else ""
                        settings.putString(id, data)
                        failed = false
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { failed = true }
                }
            }, enabled = saved != null || OutputCurve.parse(OutputCurve(bands, preamp).encode()) != null) {
                Text(stringResource(if (saved == null) Res.string.sound_save else Res.string.sound_remove))
            }
            if (failed) Text(stringResource(Res.string.studio_write_error), color = MaterialTheme.colorScheme.error)
        }
        if (saved == null) editor()
    }
}
