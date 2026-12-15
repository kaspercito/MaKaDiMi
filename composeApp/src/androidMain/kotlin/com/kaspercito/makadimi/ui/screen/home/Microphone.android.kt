package com.kaspercito.makadimi.ui.screen.home

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import kotlinx.coroutines.*
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import android.Manifest
import android.content.pm.PackageManager
import android.media.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun MicrophoneAccess(onStart: () -> Unit, denied: () -> Unit) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) onStart() else denied()
    }
    Button({
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) onStart()
        else launcher.launch(Manifest.permission.RECORD_AUDIO)
    }) { Text(stringResource(Res.string.identify_record)) }
}

internal object PulseTempo {
    private external fun measure(samples: ByteArray): Int
    fun estimate(bytes: ByteArray) = runCatching {
        System.loadLibrary("makadimi_pulse")
        measure(bytes)
    }.getOrDefault(0)
}

@android.annotation.SuppressLint("MissingPermission")
internal actual suspend fun captureAudio(): ScanAudio = withContext(Dispatchers.IO) {
    val mono = AudioFormat.CHANNEL_IN_MONO
    val format = AudioFormat.ENCODING_PCM_16BIT
    val min = AudioRecord.getMinBufferSize(16000, mono, format)
    require(min > 0)
    val recorder = AudioRecord(MediaRecorder.AudioSource.MIC, 16000, mono, format, maxOf(min, 8192))
    val bytes = ByteArray(256000)
    try {
        recorder.startRecording()
        var offset = 0
        while (offset < bytes.size) {
            ensureActive()
            val n = recorder.read(bytes, offset, minOf(3200, bytes.size-offset), AudioRecord.READ_NON_BLOCKING)
            check(n >= 0)
            if (n == 0) delay(20) else offset += n
        }
    } finally { recorder.release() }
    waveform(bytes, PulseTempo.estimate(bytes))
}
