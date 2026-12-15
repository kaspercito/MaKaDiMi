package com.kaspercito.makadimi.ui.screen.home

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import kotlinx.coroutines.*
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem

@Composable
internal actual fun MicrophoneAccess(onStart: () -> Unit, denied: () -> Unit) {
    Button(onStart) { Text(stringResource(Res.string.identify_record)) }
}

internal actual suspend fun captureAudio(): ScanAudio = withContext(Dispatchers.IO) {
    val format = AudioFormat(16000f, 16, 1, true, false)
    val line = AudioSystem.getTargetDataLine(format)
    val bytes = ByteArray(256000)
    try {
        line.open(format)
        line.start()
        var offset = 0
        while (offset < bytes.size) {
            ensureActive()
            val available = minOf(line.available(), bytes.size - offset)
            if (available < 2) delay(25) else {
                val n = line.read(bytes, offset, available / 2 * 2)
                check(n > 0)
                offset += n
            }
        }
    } finally { line.close() }
    waveform(bytes, 0)
}
