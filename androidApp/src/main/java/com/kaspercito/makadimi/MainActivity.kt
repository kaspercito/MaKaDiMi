package com.kaspercito.makadimi

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.Bundle
import com.kaspercito.domain.data.model.update.UpdateData
import com.kaspercito.makadimi.expect.UpdateInstallResult
import android.os.IBinder
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.net.toUri
import androidx.core.os.ConfigurationCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.eygraber.uri.toKmpUriOrNull
import com.kaspercito.common.FIRST_TIME_MIGRATION
import com.kaspercito.common.LANGUAGE_MANUAL
import com.kaspercito.common.LOCATION_MANUAL
import com.kaspercito.common.OfflineMode
import com.kaspercito.common.OFFLINE_MODE
import com.kaspercito.common.SELECTED_LANGUAGE
import com.kaspercito.common.STATUS_DONE
import com.kaspercito.common.SUPPORTED_LANGUAGE
import com.kaspercito.common.SUPPORTED_LOCATION
import com.kaspercito.domain.data.model.intent.GenericIntent
import com.kaspercito.domain.manager.DataStoreManager
import com.kaspercito.domain.mediaservice.handler.MediaPlayerHandler
import com.kaspercito.domain.mediaservice.handler.ToastType
import com.kaspercito.logger.Logger
import com.kaspercito.media3.di.setServiceActivitySession
import com.kaspercito.makadimi.service.rss.RssFeedNotifyWork
import com.kaspercito.makadimi.service.test.notification.NotifyWork
import com.kaspercito.makadimi.utils.ComposeResUtils
import com.kaspercito.makadimi.utils.VersionManager
import com.kaspercito.makadimi.viewModel.SharedViewModel
import com.kaspercito.makadimi.viewModel.deviceCountryNative
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.koin.android.ext.android.inject
import org.makadimi.crashlytics.pushPlayerError
import pub.devrel.easypermissions.EasyPermissions
import java.util.Locale
import java.util.concurrent.TimeUnit

@Suppress("DEPRECATION")
class MainActivity : AppCompatActivity() {
    private fun syncLauncher(selected: String) {
        val enabled = android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        val disabled = android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        val flags = android.content.pm.PackageManager.DONT_KILL_APP
        for ((alias, state) in listOf(selected to enabled) + listOf("StandardLauncher", "DoomLauncher", "WinterLauncher").filterNot { it == selected }.map { it to disabled }) {
            val component = android.content.ComponentName(this, "${MainActivity::class.java.packageName}.$alias")
            if (packageManager.getComponentEnabledSetting(component) != state) {
                packageManager.setComponentEnabledSetting(component, state, flags)
            }
        }
    }

    val viewModel: SharedViewModel by inject()
    val mediaPlayerHandler by inject<MediaPlayerHandler>()
    val dataStoreManager: DataStoreManager by inject()

    private var bindActive = false
    private val playbackToast: (ToastType) -> Unit = { type ->
        lifecycleScope.launch {
            val message =
                when (type) {
                    is ToastType.ExplicitContent -> ComposeResUtils.getResString(ComposeResUtils.StringType.EXPLICIT_CONTENT_BLOCKED)
                    is ToastType.PlayerError -> ComposeResUtils.getResString(ComposeResUtils.StringType.TIME_OUT_ERROR, type.error)
                    is ToastType.SponsorBlockSkip -> ComposeResUtils.getResString(ComposeResUtils.StringType.SPONSOR_BLOCK_SKIP, type.category)
                }
            viewModel.makeToast(message)
        }
    }
    private val serviceConnection =
        object : ServiceConnection {
            override fun onServiceConnected(
                name: ComponentName?,
                service: IBinder?,
            ) {
                setServiceActivitySession(this@MainActivity, MainActivity::class.java, service)
                Logger.w("MainActivity", "onServiceConnected: ")
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                Logger.w("MainActivity", "onServiceDisconnected: ")
            }
        }

    // Some devices reclaim the process while the user is on the external permission screen.
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (viewModel.transfer.value.result != UpdateInstallResult.NeedsPermission) return
        val release = viewModel.updateResponse.value ?: return
        outState.putBundle("pendingApk", Bundle().apply {
            putLong("savedAt", System.currentTimeMillis())
            putString("tag", release.tagName)
            putString("time", release.releaseTime)
            putString("name", release.assetName)
            putString("url", release.assetUrl)
            putLong("size", release.assetSize ?: 0L)
            putString("digest", release.assetDigest)
        })
    }

    private fun restorePendingApk(state: Bundle) {
        if (System.currentTimeMillis() - state.getLong("savedAt") !in 0L..900_000L) return
        val name = state.getString("name") ?: return
        if (name != java.io.File(name).name || !java.io.File(cacheDir, "updates/$name").isFile) return
        viewModel.restoreInstallPermissionRequest(
            UpdateData(
                tagName = state.getString("tag") ?: return,
                releaseTime = state.getString("time"),
                body = "",
                assetName = name,
                assetUrl = state.getString("url") ?: return,
                assetSize = state.getLong("size"),
                assetDigest = state.getString("digest"),
            ),
        )
    }

    override fun onResume() {
        super.onResume()
        viewModel.updateActivityResumed(true)
    }

    override fun onPause() {
        viewModel.updateActivityResumed(false)
        super.onPause()
    }

    override fun onStart() {
        super.onStart()
        startMusicService()
    }

    override fun onStop() {
        super.onStop()
        if (mediaPlayerHandler.showToast === playbackToast) {
            mediaPlayerHandler.showToast = {}
        }
        if (bindActive) {
            bindActive = false
            try {
                unbindService(serviceConnection)
            } catch (e: IllegalArgumentException) {
                Logger.w("MainActivity", "unbindService: ${e.message}")
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Logger.d("MainActivity", "onNewIntent: $intent")
        viewModel.setIntent(
            GenericIntent(
                action = intent.action,
                data = (intent.data ?: intent.getStringExtra(Intent.EXTRA_TEXT)?.toUri())?.toKmpUriOrNull(),
                type = intent.type,
            ),
        )
    }

    /**
     * Pide UNA sola vez que Android no "duerma" la app con el ahorro de batería. En muchos celulares
     * (Xiaomi, Samsung, Oppo, etc.) esa es la causa de que la música se corte en sesiones largas.
     */
    private fun askIgnoreBatteryOptimizationsOnce() {
        try {
            val prefs = getSharedPreferences("makadimi_prefs", MODE_PRIVATE)
            if (prefs.getBoolean("battery_prompt_done", false)) return
            val pm = getSystemService(POWER_SERVICE) as android.os.PowerManager
            if (pm.isIgnoringBatteryOptimizations(packageName)) return
            prefs.edit().putBoolean("battery_prompt_done", true).apply()
            startActivity(
                Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                    .setData("package:$packageName".toUri()),
            )
        } catch (e: Exception) {
            Logger.w("MainActivity", "No se pudo pedir la exclusión de batería: ${e.message}")
        }
    }

    @ExperimentalFoundationApi
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                kotlinx.coroutines.flow.combine(
                    dataStoreManager.getString(com.kaspercito.domain.extension.SEASON_KEY),
                    dataStoreManager.getString("winter_icon"),
                    kotlinx.coroutines.flow.flow {
                        while (true) {
                            emit(com.kaspercito.domain.extension.now().date)
                            kotlinx.coroutines.delay(60_000L)
                        }
                    }.distinctUntilChanged(),
                ) { mode, winter, date ->
                    when (com.kaspercito.domain.extension.seasonFor(mode, date)) {
                        com.kaspercito.domain.extension.Season.Doom -> "DoomLauncher"
                        com.kaspercito.domain.extension.Season.Christmas -> if (winter == "1") "WinterLauncher" else "StandardLauncher"
                        else -> "StandardLauncher"
                    }
                }.distinctUntilChanged().collect { syncLauncher(it) }
            }
        }
        VersionManager.initialize()
        // Antes de arrancar el servicio, la comprobación de versión o la portada: así ya está decidido el
        // modo offline y el idioma/región del teléfono (sin esperar a un segundo arranque).
        OfflineMode.enabled = getString(OFFLINE_MODE) == DataStoreManager.TRUE
        applyLanguageAndRegion()
        savedInstanceState?.getBundle("pendingApk")?.let(::restorePendingApk)
        viewModel.checkForUpdate(automatic = true)
        askIgnoreBatteryOptimizationsOnce()
        viewModel.activityRecreateDone()
        Logger.d("MainActivity", "onCreate: ")
        val data = (intent?.data ?: intent?.getStringExtra(Intent.EXTRA_TEXT)?.toUri())?.toKmpUriOrNull()
        if (data != null) {
            viewModel.setIntent(
                GenericIntent(
                    action = intent.action,
                    data = data,
                    type = intent.type,
                ),
            )
        }

        enableEdgeToEdge(
            navigationBarStyle =
                SystemBarStyle.dark(
                    scrim = Color.Transparent.toArgb(),
                ),
            statusBarStyle =
                SystemBarStyle.dark(
                    scrim = Color.Transparent.toArgb(),
                ),
        )
        viewModel.checkIsRestoring()
        val request =
            PeriodicWorkRequestBuilder<NotifyWork>(
                12L,
                TimeUnit.HOURS,
            ).addTag("Worker Test")
                .setConstraints(
                    Constraints
                        .Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                ).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "Artist Worker",
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
        // MaKaDiMi: las notificaciones del blog del autor original están desactivadas.
        WorkManager.getInstance(this).cancelUniqueWork("Blog RSS Worker")

        if (!EasyPermissions.hasPermissions(this, Manifest.permission.POST_NOTIFICATIONS)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val doNotAsk = getString("notification_permission_do_not_ask")
                if (doNotAsk != "true") {
                    val wasAsked = getString("notification_permission_asked")
                    if (wasAsked != "true") {
                        // First time: request system permission
                        EasyPermissions.requestPermissions(
                            this,
                            runBlocking { ComposeResUtils.getResString(ComposeResUtils.StringType.NOTIFICATION_REQUEST) },
                            1,
                            Manifest.permission.POST_NOTIFICATIONS,
                        )
                        putString("notification_permission_asked", "true")
                    } else {
                        // Already asked before: show custom dialog with "Don't show again"
                        viewModel.showNotificationPermissionDialog()
                    }
                }
            }
        }

        if (!BuildConfig.DEBUG) viewModel.checkOfficialBuild(packageName, signingCertSha256())
        setContent {
            App(viewModel)
        }
    }

    override fun onRestart() {
        super.onRestart()
        viewModel.checkForUpdate(automatic = true)
        viewModel.activityRecreate()
    }

    private fun startMusicService() {
        viewModel.isServiceRunning = com.kaspercito.media3.di
            .startService(this@MainActivity, serviceConnection)
        bindActive = true
        mediaPlayerHandler.pushPlayerError = { it ->
            pushPlayerError(it)
        }
        mediaPlayerHandler.showToast = playbackToast
    }

    /**
     * Language and region: follow the phone unless the user picked one by hand in Settings.
     *
     * The phone's locale is read from [Resources.getSystem], not [Locale.getDefault]: once the app has
     * called setApplicationLocales, Locale.getDefault() returns the app's own locale and would just echo
     * the old choice back.
     */
    private fun applyLanguageAndRegion() {
        val systemLocale: Locale =
            ConfigurationCompat.getLocales(Resources.getSystem().configuration)[0]
                ?: Locale.getDefault()
        Logger.d("Locale Key", "system locale: ${systemLocale.toLanguageTag()}")

        if (getString(LANGUAGE_MANUAL) == STATUS_DONE) {
            // The user chose a language: keep it, and make sure the app locale matches what is stored.
            val stored = getString(SELECTED_LANGUAGE)
            if (!stored.isNullOrEmpty() &&
                AppCompatDelegate.getApplicationLocales().toLanguageTags() != stored
            ) {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(stored))
            }
        } else {
            val code =
                SUPPORTED_LANGUAGE.fromSystem(
                    language = systemLocale.language,
                    script = systemLocale.script,
                    country = systemLocale.country,
                )
            if (getString(SELECTED_LANGUAGE) != code) {
                putString(SELECTED_LANGUAGE, code)
            }
            // Empty list = no per-app override, so Android's own resource lookup follows the phone.
            if (!AppCompatDelegate.getApplicationLocales().isEmpty()) {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
            }
        }

        if (getString(LOCATION_MANUAL) != STATUS_DONE) {
            val region = SUPPORTED_LOCATION.fromCountry(deviceCountryNative(), systemLocale.country)
            if (getString("location") != region) {
                putString("location", region)
            }
        }
        if (getString(FIRST_TIME_MIGRATION) != STATUS_DONE) {
            putString(FIRST_TIME_MIGRATION, STATUS_DONE)
        }
    }

    private fun putString(
        key: String,
        value: String,
    ) {
        viewModel.putString(key, value)
    }

    private fun getString(key: String): String? = viewModel.getString(key)

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        viewModel.activityRecreate()
    }
}