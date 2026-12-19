package com.kaspercito.makadimi.ui.component

import androidx.compose.runtime.Composable
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal actual fun DjDictation(onText: (String) -> Unit) {
    val context = LocalContext.current
    val prompt = stringResource(Res.string.studio_request)
    val unavailable = stringResource(Res.string.dj_dictation_error)
    fun warn() = Toast.makeText(context, unavailable, Toast.LENGTH_SHORT).show()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val words = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull { it.isNotBlank() }?.trim()
            if (words == null) warn() else onText(words)
        }
    }
    TextButton(onClick = {
        try {
            launcher.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            })
        } catch (_: android.content.ActivityNotFoundException) {
            warn()
        } catch (_: SecurityException) {
            warn()
        }
    }) { Text(stringResource(Res.string.dj_dictate)) }
}
