package com.kaspercito.makadimi.expect.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable

@Composable
actual fun filePickerResult(onResultUri: (String?) -> Unit): FilePickerLauncher {
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            onResultUri(uri?.toString())
        }
    return object : FilePickerLauncher {
        override fun launch() {
            // Any type: a converted playlist .json arrives with whatever MIME its source assigned it.
            launcher.launch(arrayOf("*/*"))
        }
    }
}

@Composable
actual fun fileSaverResult(
    fileName: String,
    mimeType: String,
    onResultUri: (String?) -> Unit,
): FilePickerLauncher {
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(mimeType)) { uri ->
            if (uri != null) {
                onResultUri(uri.toString())
            }
        }
    return object : FilePickerLauncher {
        override fun launch() {
            launcher.launch(fileName)
        }
    }
}

@Composable
internal actual fun reportSaver(onResult: (Boolean) -> Unit): FilePickerLauncher {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun save(write: (ByteArray) -> Unit) {
        scope.launch {
            try {
                val bytes = checkNotNull(com.kaspercito.makadimi.ui.screen.other.logReport())
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { write(bytes) }
                onResult(true)
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { onResult(false) }
        }
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    return fileSaverResult("MaKaDiMi-" + System.currentTimeMillis() + ".txt", "text/plain") { uri ->
        if (uri != null) save { bytes ->
            checkNotNull(context.contentResolver.openOutputStream(android.net.Uri.parse(uri), "wt")).use { it.write(bytes) }
        }
    }
}
