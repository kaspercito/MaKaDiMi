package com.kaspercito.makadimi.ui.theme

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import android.os.Build
import android.os.BatteryManager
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
    var warm by remember(power) { mutableStateOf(false) }
    var low by remember(app) { mutableStateOf(false) }
    if (Build.VERSION.SDK_INT >= 29 && power != null) {
        DisposableEffect(power) {
            val listener = PowerManager.OnThermalStatusChangedListener {
                warm = it >= PowerManager.THERMAL_STATUS_MODERATE
            }
            power.addThermalStatusListener(listener)
            onDispose { power.removeThermalStatusListener(listener) }
        }
    }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    DisposableEffect(app, power) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                saving = power?.isPowerSaveMode == true
                if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                    low = level >= 0 && scale > 0 && level * 100 <= scale * 20
                }
            }
        }
        app.registerReceiver(receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED).apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
        })
        onDispose { app.unregisterReceiver(receiver) }
    }
    return saving || low || warm || remember(lifecycle) { !ValueAnimator.areAnimatorsEnabled() }
}
