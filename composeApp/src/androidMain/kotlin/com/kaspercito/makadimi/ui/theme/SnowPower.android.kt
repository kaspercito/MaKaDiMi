package com.kaspercito.makadimi.ui.theme

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import android.animation.ValueAnimator
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState

@Composable
internal actual fun batterySaverActive(): Boolean {
    val app = LocalContext.current.applicationContext
    val power = remember(app) { app.getSystemService(PowerManager::class.java) }
    var saving by remember(power) { mutableStateOf(power?.isPowerSaveMode == true) }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    DisposableEffect(app, power) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                saving = power?.isPowerSaveMode == true
            }
        }
        app.registerReceiver(receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        onDispose { app.unregisterReceiver(receiver) }
    }
    return saving || remember(lifecycle) { !ValueAnimator.areAnimatorsEnabled() }
}
