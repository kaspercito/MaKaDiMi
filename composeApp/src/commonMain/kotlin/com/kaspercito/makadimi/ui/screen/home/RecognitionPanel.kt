package com.kaspercito.makadimi.ui.screen.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.*
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource

internal data class ScanAudio(val bytes: ByteArray, val peaks: List<Float>, val tempo: Int)
internal data class SongMatch(val title: String, val artist: String, val album: String, val url: String?)
internal expect suspend fun identifyAudio(sample: ByteArray, token: String): SongMatch?
internal expect suspend fun captureAudio(): ScanAudio
@Composable internal expect fun MicrophoneAccess(onStart: () -> Unit, denied: () -> Unit)

@Composable
internal fun RecognitionPanel() {
    val scope = rememberCoroutineScope()
    var token by remember { mutableStateOf("") }
    var sample by remember { mutableStateOf<ScanAudio?>(null) }
    var result by remember { mutableStateOf<SongMatch?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val micError = stringResource(Res.string.identify_mic)
    val apiError = stringResource(Res.string.identify_error)
    val missing = stringResource(Res.string.identify_none)
    val uri = LocalUriHandler.current
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    LaunchedEffect(lifecycle) {
        if (lifecycle < Lifecycle.State.STARTED) {
            job?.cancel()
            sample?.bytes?.fill(0)
            sample = null
            token = ""
        }
    }
    DisposableEffect(Unit) { onDispose { sample?.bytes?.fill(0) } }
    Text(stringResource(Res.string.identify_explain))
    if (job != null) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
        TextButton({ job?.cancel() }) { Text(stringResource(Res.string.identify_cancel)) }
    } else if (sample == null) {
        MicrophoneAccess(onStart = {
            error = null
            job = scope.launch {
                try { sample = withTimeout(15_000) { captureAudio() } }
                catch (_: TimeoutCancellationException) { error = micError }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { error = micError }
                finally { job = null }
            }
        }, denied = { error = micError })
    }
    sample?.let { audio ->
        val tint = MaterialTheme.colorScheme.primary
        Canvas(Modifier.fillMaxWidth().height(72.dp)) {
            val step = size.width / audio.peaks.size
            audio.peaks.forEachIndexed { i, v ->
                val x = (i + .5f) * step
                val y = size.height * .46f * v
                drawLine(tint, Offset(x, center.y-y), Offset(x, center.y+y), step * .6f, StrokeCap.Round)
            }
        }
        if (audio.tempo > 0) Text("≈ ${audio.tempo} BPM")
        if (result == null && job == null) {
            Text(stringResource(Res.string.identify_consent))
            OutlinedTextField(token, { token = it.take(256) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                visualTransformation = PasswordVisualTransformation(), label = { Text("AudD · API token") })
            TextButton({ uri.openUri("https://dashboard.audd.io/") }) { Text(stringResource(Res.string.identify_token)) }
            Button(onClick = {
                error = null
                job = scope.launch {
                    try {
                        result = identifyAudio(audio.bytes, token.trim())
                        if (result == null) error = missing
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { error = apiError }
                    finally { job = null }
                }
            }, enabled = token.isNotBlank()) { Text(stringResource(Res.string.identify_send)) }
        }
        result?.let { match ->
            Text(match.title, style = MaterialTheme.typography.headlineMedium)
            Text(listOf(match.artist, match.album).filter(String::isNotBlank).joinToString(" · "))
            match.url?.let { link -> TextButton({ uri.openUri(link) }) { Text(stringResource(Res.string.identify_open)) } }
        }
        if (job == null) OutlinedButton({
            audio.bytes.fill(0)
            sample = null
            result = null
            error = null
        }) { Text(stringResource(Res.string.identify_clear)) }
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}
