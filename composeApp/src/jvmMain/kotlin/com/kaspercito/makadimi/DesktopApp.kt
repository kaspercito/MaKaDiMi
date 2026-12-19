package com.kaspercito.makadimi

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.*
import androidx.navigation.compose.rememberNavController
import com.kaspercito.makadimi.ui.component.WindowsMusicBar
import com.kaspercito.makadimi.ui.screen.other.LocalToolbarQuery
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import coil3.ImageLoader
import coil3.memory.MemoryCache
import coil3.compose.LocalPlatformContext
import coil3.compose.setSingletonImageLoaderFactory
import coil3.disk.DiskCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.crossfade
import com.kaspercito.common.OfflineMode
import com.kaspercito.common.AppIdentity
import com.kaspercito.data.di.loader.loadAllModules
import com.kaspercito.domain.manager.DataStoreManager
import com.kaspercito.domain.mediaservice.handler.MediaPlayerHandler
import com.kaspercito.domain.mediaservice.handler.ToastType
import com.kaspercito.domain.notification.DesktopNotificationManager
import com.kaspercito.data.io.getHomeFolderPath
import com.kaspercito.logger.Logger
import com.kaspercito.makadimi.di.viewModelModule
import com.kaspercito.makadimi.extension.DesktopWindowChrome
import com.kaspercito.makadimi.ui.component.CustomTitleBar
import com.kaspercito.makadimi.ui.mini_player.MiniPlayerManager
import com.kaspercito.makadimi.ui.mini_player.MiniPlayerWindow
import com.kaspercito.makadimi.ui.theme.isDarkTheme
import com.kaspercito.makadimi.utils.ComposeResUtils
import com.kaspercito.makadimi.utils.NetworkFirstInterceptor
import com.kaspercito.makadimi.utils.VersionManager
import com.kaspercito.makadimi.viewModel.SharedViewModel
import com.kaspercito.makadimi.viewModel.changeLanguageNative
import dev.nucleusframework.composenativetray.tray.api.Tray
import dev.nucleusframework.core.runtime.SingleInstanceManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import multiplatform.network.cmptoast.ToastHost
import multiplatform.network.cmptoast.showToast
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okio.FileSystem
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.core.context.loadKoinModules
import org.koin.core.context.startKoin
import org.koin.java.KoinJavaComponent.inject
import org.koin.mp.KoinPlatform.getKoin
import org.makadimi.lastfm.configLastfm
import makadimi.composeapp.generated.resources.Res
import makadimi.composeapp.generated.resources.app_name
import makadimi.composeapp.generated.resources.makadimi_desktop_icon
import makadimi.composeapp.generated.resources.close_miniplayer
import makadimi.composeapp.generated.resources.explicit_content_blocked
import makadimi.composeapp.generated.resources.open_app
import makadimi.composeapp.generated.resources.open_miniplayer
import makadimi.composeapp.generated.resources.quit_app
import makadimi.composeapp.generated.resources.time_out_check_internet_connection_or_change_piped_instance_in_settings
import java.awt.Canvas
import java.awt.Container
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import javax.swing.Timer

/**
 * Any `scheme://…` command-line argument. RFC 3986 §3.1 allows ALPHA followed by
 * ALPHA / DIGIT / "+" / "-" / ".".
 */
private val DEEP_LINK_ARG = Regex("^[A-Za-z][A-Za-z0-9+.\\-]*://.+")

@OptIn(ExperimentalMaterial3Api::class)
fun runDesktopApp(args: Array<String> = emptyArray()) {
    // Install crash dialog handler first — catches all uncaught exceptions
    CrashDialog.install()

    // Force AWT to probe the Desktop API now, BEFORE anything can load libmpv.
    //
    // On Linux the bundled libmpv drags in its own libglib-2.0.so.0 (2.72, built on
    // Ubuntu 22.04) through the $ORIGIN/lib rpath. Once that soname is taken, AWT's
    // XDesktopPeer.init() can no longer dlopen the SYSTEM libgio-2.0.so.0 — on a host
    // with newer glib (2.80 on Ubuntu 24.04) it dies with
    // "libgobject-2.0.so.0: undefined symbol: g_dir_unref" — and the JDK then reports
    // the whole Desktop API as unsupported for the rest of the process. Every external
    // link breaks: openUrl() silently does nothing, and Compose's LocalUriHandler
    // throws UnsupportedOperationException out of the click handler and crashes the app.
    //
    // XDesktopPeer caches the result of that probe on the first call, so calling it here
    // — while only the system glib is mapped — pins it to "supported" and lets the system
    // gio/gobject win the soname race. AWT is already initialized at this point anyway
    // (forceLinuxWmClass() in Main.kt touches the toolkit before we get here), so this
    // costs nothing.
    //
    // This is a workaround, not the cure: the real fix is to stop bundling glib in
    // scripts/mpv-linux/stage.sh, which needs the Linux mpv tarball rebuilt and
    // republished. Keep this call until that lands.
    java.awt.Desktop.isDesktopSupported()

    System.setProperty("compose.swing.render.on.graphics", "true")
    System.setProperty("compose.interop.blending", "true")
    System.setProperty("compose.layers.type", "COMPONENT")

    // Skiko's vsync wait can park the EDT forever after a display change:
    // macOS waits on a CVDisplayLink-signalled NSConditionLock with no timeout
    // (DisplayLinkThrottler.mm), Linux blocks inside the vsync'd glXSwapBuffers
    // when X11 loses its sync source (CMP-9725 / CMP-10019). Both surface as
    // "UI frozen, audio keeps playing" when the window moves to another
    // monitor. With vsync off, skiko paces frames with its refresh-rate frame
    // limiter (skiko.vsync.framelimit.fallback, on by default) instead.
    // Windows renders via DirectX and shows no such freeze — leave it alone.
    if (!System.getProperty("os.name", "").contains("Windows", ignoreCase = true)) {
        System.setProperty("skiko.vsync.enabled", "false")
    }

    // Handle deep link URIs
    // macOS: receives URI via Desktop open URI handler (app already running or launched via scheme)
    // Windows/Linux: receives URI as command-line argument
    val isMacOS = System.getProperty("os.name", "").contains("Mac", ignoreCase = true)
    if (isMacOS && java.awt.Desktop.isDesktopSupported()) {
        val desktop = java.awt.Desktop.getDesktop()
        try {
            desktop.setOpenURIHandler { event ->
                DesktopDeepLinkHandler.onNewUri(event.uri.toString())
            }
        } catch (_: UnsupportedOperationException) {
            // Shouldn't happen on macOS, but handle gracefully
        }
        // Clicking the Dock icon of a running app arrives as a "reopen" Apple
        // Event — macOS never spawns a second instance, so the
        // SingleInstanceManager restore path can't fire for it. Route it
        // through the same restore signal the tray and second instances use.
        if (desktop.isSupported(java.awt.Desktop.Action.APP_EVENT_REOPENED)) {
            desktop.addAppEventListener(
                java.awt.desktop.AppReopenedListener { DesktopRestoreSignal.request() },
            )
        }
    }
    // Handle URI passed as command-line argument (Windows/Linux, or explicit invocation)
    // Note: macOS does NOT pass URI as args — it uses Apple Events via setOpenURIHandler
    //
    // Matched by shape rather than against a fixed list of schemes. The list used to be
    // makadimi:// + http:// + https://, which silently dropped the Last.fm callback
    // (wordbyword://lastfm-auth?token=…): the OS launched us with the token, this filter
    // discarded it, and the app merely came to the foreground while the login sat there
    // waiting forever. Any scheme we register with the OS must survive this line.
    val deepLinkArg = args.firstOrNull()?.takeIf { DEEP_LINK_ARG.matches(it) }
    // Single-instance guard — MUST run before startKoin. The DataStore Koin
    // singleton is `createdAtStart`, so a second Windows instance would touch
    // ~/.simpmusic/settings.preferences_pb and crash with an "Unable to rename
    // ...tmp" IOException (#2044) before it ever reached the old in-Compose check.
    // Bail out here, before Koin/DataStore initialize.
    val isSingleInstance =
        SingleInstanceManager.isSingleInstance(
            onRestoreRequest = { DesktopRestoreSignal.request() },
        )
    if (!isSingleInstance) {
        // Second instance: forward the deep link (if any) to the running instance,
        // then exit. Nothing has touched the DataStore file yet.
        deepLinkArg?.let { DesktopDeepLinkHandler.writePendingUri(it) }
        return
    }
    // Past the guard on purpose: a second instance must not open the same log files.
    Logger.enableFileLogging(getHomeFolderPath(listOf(".simpmusic", "logs")))

    // First instance only: deliver our own deep link (non-macOS passes URI via args).
    if (!isMacOS) {
        deepLinkArg?.let { DesktopDeepLinkHandler.onNewUri(it) }
    }

    // Initialize Koin ONCE before application starts
    startKoin {
        loadAllModules(
            AppIdentity(
                applicationId = "com.kaspercito.makadimi",
                versionName = BuildKonfig.versionName,
                platform = "${System.getProperty("os.name")} ${System.getProperty("os.version")}",
                // Set by desktopApp's JavaExec tasks (run, hotRunJvm); a packaged install never has it.
                isDevBuild = System.getProperty("makadimi.dev") == "true",
            ),
        )
        loadKoinModules(viewModelModule)
    }

    val language =
        runBlocking {
            getKoin()
                .get<DataStoreManager>()
                .language
                .first()
                .substring(0..1)
        }
    changeLanguageNative(language)

    VersionManager.initialize()
    configLastfm(BuildKonfig.lastfmApiKey, BuildKonfig.lastfmSecret)
    val mediaPlayerHandler by inject<MediaPlayerHandler>(MediaPlayerHandler::class.java)
    mediaPlayerHandler.showToast = { type ->
        showToast(
            when (type) {
                ToastType.ExplicitContent -> {
                    runBlocking { getString(Res.string.explicit_content_blocked) }
                }

                is ToastType.PlayerError -> {
                    runBlocking { getString(Res.string.time_out_check_internet_connection_or_change_piped_instance_in_settings, type.error) }
                }

                is ToastType.SponsorBlockSkip -> {
                    runBlocking { ComposeResUtils.getResString(ComposeResUtils.StringType.SPONSOR_BLOCK_SKIP, type.category) }
                }
            },
        )
    }

    // Register makadimi:// protocol handler on Windows (HKCU, no admin needed)
    WindowsProtocolRegistrar.register()

    val desktopNotificationManager = getKoin().get<DesktopNotificationManager>()
    desktopNotificationManager.initialize()

    val sharedViewModel = getKoin().get<SharedViewModel>()
    sharedViewModel.checkForUpdate(automatic = true)

    // Connect deep link handler to SharedViewModel
    DesktopDeepLinkHandler.listener = { intent ->
        sharedViewModel.setIntent(intent)
    }

    application {
        // Main Window
        val windowState =
            rememberWindowState(
                size = DpSize(1500.dp, 860.dp),
            )
        var isVisible by remember { mutableStateOf(true) }
        val showNotificationPermissionDialog by
            desktopNotificationManager.shouldShowPermissionDialog.collectAsState()
        // The single-instance guard now runs before startKoin (top of
        // runDesktopApp). Here we only react to a restore request raised when a
        // second instance launches: bring the window back to the foreground and
        // consume any deep link the second instance forwarded.
        LaunchedEffect(Unit) {
            DesktopRestoreSignal.requests.collect {
                isVisible = true
                windowState.isMinimized = false
                DesktopDeepLinkHandler.consumePendingUri()
            }
        }
        val openAppString = stringResource(Res.string.open_app)
        val quitAppString = stringResource(Res.string.quit_app)
        val openMiniPlayer = stringResource(Res.string.open_miniplayer)
        val closeMiniPlayer = stringResource(Res.string.close_miniplayer)
        val appName = stringResource(Res.string.app_name)
        val nowPlayingData by sharedViewModel.nowPlayingScreenData.collectAsState()
        val nowPlayingTitle = nowPlayingData.nowPlayingTitle
        val nowPlayingArtist = nowPlayingData.artistName
        val hasTrack = nowPlayingTitle.isNotBlank()
        // Tray menus are narrow, so long titles would stretch the popup.
        val trayLabel: (String) -> String = { if (it.length > 40) it.take(39).trimEnd() + "…" else it }
        Tray(
            icon = painterResource(Res.drawable.makadimi_desktop_icon),
            tooltip =
                when {
                    hasTrack && nowPlayingArtist.isNotBlank() -> "$nowPlayingTitle — $nowPlayingArtist"
                    hasTrack -> nowPlayingTitle
                    else -> appName
                },
            primaryAction = {
                DesktopRestoreSignal.request()
            },
        ) {
            // Disabled entries: while the window is hidden the tray is the only place showing what
            // is playing.
            if (hasTrack) {
                Item(trayLabel(nowPlayingTitle), isEnabled = false)
                if (nowPlayingArtist.isNotBlank()) {
                    Item(trayLabel(nowPlayingArtist), isEnabled = false)
                }
                Divider()
            }
            if (!isVisible) {
                Item(openAppString) {
                    DesktopRestoreSignal.request()
                }
            }
            if (MiniPlayerManager.isOpen) {
                Item(closeMiniPlayer) {
                    MiniPlayerManager.isOpen = false
                }
            } else {
                Item(openMiniPlayer) {
                    MiniPlayerManager.isOpen = true
                }
            }
            Divider()
            Item(quitAppString) {
                mediaPlayerHandler.release()
                exitApplication()
            }
        }
        val windowsBar = System.getProperty("os.name", "").startsWith("Windows", true) &&
            !java.lang.Boolean.getBoolean("makadimi.nativeFrame")
        val nativeTitleBar = !isMacOS && !windowsBar
        // Publish whether the custom title bar will be mounted so getScreenSizeInfo() can
        // subtract the 40dp strip it occupies above the content (see DesktopWindowChrome).
        LaunchedEffect(nativeTitleBar) {
            DesktopWindowChrome.customTitleBarVisible = !nativeTitleBar
        }
        Window(
            onCloseRequest = {
                isVisible = false
            },
            title = stringResource(Res.string.app_name),
            icon = painterResource(Res.drawable.makadimi_desktop_icon),
            undecorated = !nativeTitleBar,
            transparent = isMacOS,
            state = windowState,
            visible = isVisible,
        ) {
            if (nativeTitleBar && System.getProperty("os.name", "").startsWith("Windows", ignoreCase = true)) {
                val themeMode by sharedViewModel.getThemeMode().collectAsState(DataStoreManager.THEME_MODE_DARK)
                val darkTitleBar = isDarkTheme(themeMode)
                DisposableEffect(window, darkTitleBar) {
                    val listener = object : WindowAdapter() {
                        override fun windowOpened(event: WindowEvent) {
                            applyWindowsTitleBar(window, darkTitleBar)
                        }
                    }
                    window.addWindowListener(listener)
                    applyWindowsTitleBar(window, darkTitleBar)
                    onDispose { window.removeWindowListener(listener) }
                }
            }
            // Returning from macOS System Settings is the only reliable time to learn whether the
            // user enabled notifications after denying the one-shot system prompt.
            DisposableEffect(window) {
                val listener =
                    object : WindowAdapter() {
                        override fun windowGainedFocus(event: WindowEvent) {
                            desktopNotificationManager.refreshPermission()
                        }
                    }
                window.addWindowFocusListener(listener)
                onDispose {
                    window.removeWindowFocusListener(listener)
                }
            }
            // AWT on GNOME/XWayland (CMP-9528): moving the window to another monitor puts the
            // native window of the Compose canvas back at the top of the frame, under the title
            // bar, instead of at insets.top, so the UI sits one title-bar height too high over a
            // grey strip. Resizing the frame 1px and back in one go does not help: both sizes are
            // applied before Swing lays out, so nothing moves. After a move settles, find a canvas
            // that really sits above the client area (locationOnScreen asks the X server) and
            // change ITS size by 1px and back: every bounds change re-sends its native position,
            // recomputed from its parents. The frame is untouched, so maximized windows are safe.
            if (System.getProperty("os.name", "").contains("Linux", ignoreCase = true)) {
                DisposableEffect(window) {
                    val settle =
                        Timer(300) {
                            if (!window.isShowing) return@Timer
                            val clientTop = window.locationOnScreen.y + window.insets.top
                            val canvas =
                                window.contentPane.findCanvas { it.isShowing && it.locationOnScreen.y < clientTop }
                                    ?: return@Timer
                            canvas.setSize(canvas.width, canvas.height + 1)
                            canvas.setSize(canvas.width, canvas.height - 1)
                        }.apply { isRepeats = false }
                    val listener =
                        object : ComponentAdapter() {
                            override fun componentMoved(event: ComponentEvent) = settle.restart()
                        }
                    window.addComponentListener(listener)
                    onDispose {
                        settle.stop()
                        window.removeComponentListener(listener)
                    }
                }
            }
            // Restore requests (Dock reopen, tray, second instance) also need a
            // z-order raise; visibility/minimized are reset by the
            // application-level collector, but toFront needs the AWT window.
            LaunchedEffect(Unit) {
                DesktopRestoreSignal.requests.collect {
                    if (isMacOS && java.awt.Desktop.isDesktopSupported()) {
                        Logger.d("DesktopApp", "Restore: visible=${window.isVisible} active=${window.isActive} focused=${window.isFocused}")
                        // toFront() alone calls orderFront while the window is still key, which only
                        // reorders it inside its own Space. requestFocus() always calls
                        // makeKeyAndOrderFront, and making a window key is what makes macOS switch to
                        // the Space holding it, the way a Dock click does for other apps.
                        val desktop = java.awt.Desktop.getDesktop()
                        if (desktop.isSupported(java.awt.Desktop.Action.APP_REQUEST_FOREGROUND)) {
                            desktop.requestForeground(true)
                        }
                        window.toFront()
                        window.requestFocus()
                    } else {
                        window.toFront()
                    }
                }
            }
            val navigation = rememberNavController()
            val searchFocus = remember { FocusRequester() }
            val pendingQuery = remember { mutableStateOf("") }
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .onPreviewKeyEvent { event ->
                            if (windowsBar && event.isCtrlPressed && event.key == Key.K && event.type == KeyEventType.KeyDown) {
                                searchFocus.requestFocus()
                                true
                            } else false
                        }
                        .then(
                            if (isMacOS) {
                                Modifier.clip(RoundedCornerShape(12.dp))
                            } else {
                                Modifier
                            },
                        ),
            ) {
                if (windowsBar) {
                    val mode by sharedViewModel.getThemeMode().collectAsState(DataStoreManager.THEME_MODE_DARK)
                    WindowsMusicBar(navigation, window, windowState, isDarkTheme(mode), searchFocus,
                        onQuery = { pendingQuery.value = it }, onClose = { isVisible = false })
                } else if (isMacOS) {
                    // The bar sits outside AppTheme, so the colours are resolved here from the
                    // same stored setting AppTheme uses and handed down. Pure black / pure white
                    // to match the window colour the shell paints behind the panels.
                    val themeMode by sharedViewModel
                        .getThemeMode()
                        .collectAsState(DataStoreManager.THEME_MODE_DARK)
                    val isDark = isDarkTheme(themeMode)
                    CustomTitleBar(
                        title = stringResource(Res.string.app_name),
                        windowState = windowState,
                        window = window,
                        onCloseRequest = {
                            isVisible = false
                        },
                        containerColor = if (isDark) Color.Black else Color.White,
                        titleColor = if (isDark) Color.White else Color.Black,
                    )
                }

                val context = LocalPlatformContext.current
                setSingletonImageLoaderFactory {
                    lateinit var imageLoader: ImageLoader
                    imageLoader =
                        ImageLoader
                            .Builder(context)
                            .components {
                                add(NetworkFirstInterceptor { imageLoader })
                                add(
                                    OkHttpNetworkFetcherFactory(
                                        callFactory = {
                                            // Modo offline: sin red; las imágenes salen de la caché de disco.
                                            OkHttpClient
                                                .Builder()
                                                .addInterceptor(
                                                    Interceptor { chain ->
                                                        if (OfflineMode.enabled) throw java.io.IOException(OfflineMode.BLOCKED_MESSAGE)
                                                        chain.proceed(chain.request())
                                                    },
                                                ).build()
                                        },
                                    ),
                                )
                            }.diskCachePolicy(CachePolicy.ENABLED)
                            .networkCachePolicy(CachePolicy.ENABLED)
                            .memoryCache {
                                MemoryCache
                                    .Builder()
                                    .maxSizePercent(context, 0.15)
                                    .build()
                            }.diskCache(
                                DiskCache
                                    .Builder()
                                    .directory(FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "image_cache")
                                    .maxSizeBytes(512L * 1024 * 1024)
                                    .build(),
                            ).crossfade(true)
                            .build()
                    imageLoader
                }
                androidx.compose.runtime.CompositionLocalProvider(LocalToolbarQuery provides pendingQuery) {
                    App(
                    navController = navigation,
                    showDesktopNotificationPermissionDialog = showNotificationPermissionDialog,
                    onDismissDesktopNotificationPermissionDialog =
                        desktopNotificationManager::dismissPermissionDialog,
                    onOpenDesktopNotificationSettings =
                        desktopNotificationManager::openNotificationSettings,
                    )
                }
                ToastHost()
            }
        }

        // Mini Player Window (separate window)
        if (MiniPlayerManager.isOpen) {
            MiniPlayerWindow(
                sharedViewModel = sharedViewModel,
                onCloseRequest = {
                    MiniPlayerManager.isOpen = false
                },
            )
        }
    }
}

/**
 * Bridges a restore request from the single-instance guard (which runs outside
 * Compose, at the top of [runDesktopApp]) into the running window's composition.
 * The guard calls [request] when a second instance launches; the window collects
 * [requests] to bring itself back to the foreground and pick up any deep link.
 */
private object DesktopRestoreSignal {
    private val _requests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val requests: SharedFlow<Unit> = _requests.asSharedFlow()

    fun request() {
        _requests.tryEmit(Unit)
    }
}

// Skiko draws into a heavyweight java.awt.Canvas nested somewhere under the content pane.
private fun Container.findCanvas(predicate: (Canvas) -> Boolean): Canvas? =
    components.firstNotNullOfOrNull { if (it is Canvas) it.takeIf(predicate) else (it as? Container)?.findCanvas(predicate) }
