package com.kaspercito.makadimi
import com.kaspercito.domain.manager.MusicOption

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import makadimi.composeapp.generated.resources.makadimi_mark
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import makadimi.composeapp.generated.resources.update_retry_download
import makadimi.composeapp.generated.resources.update_download_failed
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_MEDIUM_LOWER_BOUND
import com.kaspercito.common.LibraryChipType
import com.kaspercito.domain.data.player.GenericMediaItem
import com.kaspercito.domain.manager.DataStoreManager
import com.kaspercito.domain.manager.DataStoreManager.Values.TRUE
import com.kaspercito.logger.Logger
import com.kaspercito.makadimi.expect.Orientation
import com.kaspercito.makadimi.expect.currentOrientation
import com.kaspercito.makadimi.expect.UpdateInstallResult
import com.kaspercito.makadimi.expect.canInstallUpdateInApp
import com.kaspercito.makadimi.expect.downloadAndInstallUpdate
import com.kaspercito.makadimi.expect.openUrl
import com.kaspercito.makadimi.expect.ui.layerBackdrop
import com.kaspercito.makadimi.expect.ui.rememberBackdrop
import com.kaspercito.makadimi.extension.copy
import com.kaspercito.makadimi.ui.component.AppBottomNavigationBar
import com.kaspercito.makadimi.ui.component.DesktopSidebar
import com.kaspercito.makadimi.ui.theme.artworkAmbient
import com.kaspercito.makadimi.ui.component.LiquidGlassAppBottomNavigationBar
import com.kaspercito.makadimi.ui.component.LocalAppDialogOpen
import com.kaspercito.makadimi.ui.component.LocalNowPlayingOpen
import com.kaspercito.makadimi.ui.component.LocalUserStarted
import com.kaspercito.makadimi.ui.icon.ArrowForwardIos
import com.kaspercito.makadimi.ui.icon.MaKaDiMiIcons
import com.kaspercito.makadimi.ui.navigation.destination.home.AnalyticsDestination
import com.kaspercito.makadimi.ui.navigation.destination.home.HomeDestination
import com.kaspercito.makadimi.ui.navigation.destination.home.NotificationDestination
import com.kaspercito.makadimi.ui.navigation.destination.home.WrappedDestination
import com.kaspercito.makadimi.ui.navigation.destination.library.LibraryDestination
import com.kaspercito.makadimi.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.kaspercito.makadimi.ui.navigation.destination.library.MixForYouDestination
import com.kaspercito.makadimi.ui.navigation.destination.list.AlbumDestination
import com.kaspercito.makadimi.ui.navigation.destination.list.ArtistDestination
import com.kaspercito.makadimi.ui.navigation.destination.list.PlaylistDestination
import com.kaspercito.makadimi.ui.navigation.destination.player.FullscreenDestination
import com.kaspercito.makadimi.ui.navigation.destination.search.SearchDestination
import com.kaspercito.makadimi.extension.rememberIsInPipMode
import com.kaspercito.makadimi.ui.theme.MenuSnow
import com.kaspercito.makadimi.ui.theme.LocalSeason
import com.kaspercito.domain.extension.Season
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import com.kaspercito.makadimi.ui.navigation.graph.AppNavigationGraph
import com.kaspercito.makadimi.ui.screen.MiniPlayer
import com.kaspercito.makadimi.ui.screen.other.UnofficialBuildScreen
import com.kaspercito.makadimi.ui.screen.player.NowPlayingScreen
import com.kaspercito.makadimi.ui.screen.player.NowPlayingScreenContent
import com.kaspercito.makadimi.ui.theme.AppTheme
import com.kaspercito.makadimi.ui.theme.appBackground
import com.kaspercito.makadimi.ui.theme.ForceDarkContent
import com.kaspercito.makadimi.ui.theme.parseThemeColorHex
import com.kaspercito.makadimi.ui.theme.typo
import com.kaspercito.makadimi.utils.isAppLinkAvailable
import com.kaspercito.makadimi.utils.libraryTabOf
import com.kaspercito.makadimi.viewModel.SharedViewModel
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import makadimi.composeapp.generated.resources.Res
import makadimi.composeapp.generated.resources.cancel
import makadimi.composeapp.generated.resources.do_not_show_again
import makadimi.composeapp.generated.resources.download
import makadimi.composeapp.generated.resources.good_night
import makadimi.composeapp.generated.resources.notification
import makadimi.composeapp.generated.resources.settings
import makadimi.composeapp.generated.resources.sleep_timer_off
import makadimi.composeapp.generated.resources.this_app_needs_to_access_your_notification
import makadimi.composeapp.generated.resources.this_link_is_not_supported
import makadimi.composeapp.generated.resources.unknown
import makadimi.composeapp.generated.resources.update_allow_install
import makadimi.composeapp.generated.resources.update_available
import makadimi.composeapp.generated.resources.update_downloading
import makadimi.composeapp.generated.resources.update_now
import makadimi.composeapp.generated.resources.update_message
import makadimi.composeapp.generated.resources.yes
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class, ExperimentalFoundationApi::class)
@Composable
fun App(
    viewModel: SharedViewModel = koinInject(),
    showDesktopNotificationPermissionDialog: Boolean = false,
    onDismissDesktopNotificationPermissionDialog: (doNotShowAgain: Boolean) -> Unit = {},
    onOpenDesktopNotificationSettings: (doNotShowAgain: Boolean) -> Unit = {},
) {
    val windowSize = currentWindowAdaptiveInfo().windowSizeClass
    val navController = rememberNavController()
    val isDesktopShell = getPlatform() == Platform.Desktop

    val sleepTimerState by viewModel.sleepTimerState.collectAsStateWithLifecycle()
    val nowPlayingData by viewModel.nowPlayingState.collectAsStateWithLifecycle()
    val updateData by viewModel.updateResponse.collectAsStateWithLifecycle()
    val intent by viewModel.intent.collectAsStateWithLifecycle()
    val showNotificationPermissionDialog by viewModel.showNotificationPermissionDialog.collectAsStateWithLifecycle()

    val liquidGlassSetting by viewModel.getEnableLiquidGlass().collectAsStateWithLifecycle(DataStoreManager.FALSE)
    // Analytics only makes sense with local tracking on, so its tab follows that setting.
    val isLocalTrackingEnabled by viewModel.getLocalTrackingEnabled().collectAsStateWithLifecycle(DataStoreManager.FALSE)
    val showAnalyticsTab = isLocalTrackingEnabled == TRUE
    // Mix for you comes from the signed-in YouTube account, so its tab follows the session — the
    // same condition that used to hide the chip inside Library.
    val isYouTubeLoggedIn by viewModel.getYouTubeLoggedIn().collectAsStateWithLifecycle(DataStoreManager.FALSE)
    val showMixForYouTab = isYouTubeLoggedIn == TRUE

    val themeMode by viewModel.getThemeMode().collectAsStateWithLifecycle(DataStoreManager.THEME_MODE_DARK)
    val themeColorSource by viewModel.getThemeColorSource().collectAsStateWithLifecycle(DataStoreManager.THEME_COLOR_DEFAULT)
    val customThemeColorHex by viewModel.getCustomThemeColor().collectAsStateWithLifecycle(DataStoreManager.DEFAULT_THEME_COLOR_HEX)
    val backgroundStyle by viewModel.getBackgroundStyle().collectAsStateWithLifecycle(DataStoreManager.BACKGROUND_STYLE_GRID)
    val backgroundGlowHex by viewModel.getBackgroundGlowColor().collectAsStateWithLifecycle("")
    val backgroundIntensity by viewModel.getBackgroundIntensity().collectAsStateWithLifecycle(DataStoreManager.DEFAULT_BACKGROUND_INTENSITY)
    val backgroundImageUri by viewModel.getBackgroundImageUri().collectAsStateWithLifecycle("")
    val isOfficialBuild by viewModel.isOfficialBuild.collectAsStateWithLifecycle()
    // MiniPlayer visibility: derived, never stored.
    //
    // This used to be a rememberSaveable Boolean written by a LaunchedEffect. Two things went
    // wrong with that. The effect only runs AFTER the first composition, so the first frame drew
    // whatever the initial value said — and rememberSaveable RESTORES a previously saved value,
    // so flipping that initial value from true to false changed nothing on a process that had
    // already saved true. The bar therefore showed, hid, and showed again on every start.
    //
    // Reading it straight from nowPlayingData removes both failure modes: there is no first-frame
    // guess to be wrong, and no saved copy to disagree with the source.
    val isShowMiniPlayer by remember {
        derivedStateOf {
            val item = nowPlayingData?.mediaItem
            item != null && item != GenericMediaItem.EMPTY
        }
    }

    // Now playing screen
    var isShowNowPlaylistScreen by rememberSaveable {
        mutableStateOf(false)
    }

    // Fullscreen
    var isInFullscreen by rememberSaveable {
        mutableStateOf(false)
    }

    var isNavBarVisible by rememberSaveable {
        mutableStateOf(true)
    }

    val shouldShowUpdateDialog = updateData != null

    // Every dialog this file raises on its own. Home's launch banner waits until none is up; see
    // LocalAppDialogOpen. (The banner waits for a running update check by itself.)
    val appDialogOpen =
        shouldShowUpdateDialog || showNotificationPermissionDialog ||
            showDesktopNotificationPermissionDialog || sleepTimerState.isDone

    // Set by the first press or wheel scroll anywhere in the app this launch, or by opening Now
    // Playing. A launch banner that has not had its turn yet then waits for a later launch.
    var userStarted by remember {
        mutableStateOf(false)
    }
    LaunchedEffect(isShowNowPlaylistScreen) {
        if (isShowNowPlaylistScreen) userStarted = true
    }

    val hazeState =
        rememberHazeState()

    var openPlayback by remember { mutableStateOf(false) }
    LaunchedEffect(openPlayback, isShowMiniPlayer) {
        if (openPlayback) {
            if (isShowMiniPlayer) isShowNowPlaylistScreen = true else kotlinx.coroutines.delay(4000)
            openPlayback = false
        }
    }
    var openDj by remember { mutableStateOf(false) }
    var openDaily by remember { mutableStateOf(false) }
    LaunchedEffect(intent) {
        val intent = intent ?: return@LaunchedEffect
        val data = intent.data
        Logger.d("MainActivity", "onCreate: $data")
        if (data != null) {
            val isAppLink = data.scheme == "makadimi" || data.scheme == "simpmusic"
            if (isAppLink && data.host == "notification") {
                viewModel.setIntent(null)
                navController.navigate(
                    NotificationDestination,
                )
            } else if (data.scheme == "wordbyword" && data.host == "lastfm-auth") {
                // Last.fm sends the user back here after they approve access, carrying the request
                // token: wordbyword://lastfm-auth?token=xxx. The callback is fixed on the API
                // account, which is why the scheme is not "makadimi".
                val token = data.getQueryParameter("token")
                Logger.d("MainActivity", "Last.fm callback, token present: ${!token.isNullOrEmpty()}")
                viewModel.setIntent(null)
                // Deliberately no navigation: the login screen is almost certainly already open —
                // the browser was opened from it — and navigating would stack a second copy on top
                // of it. The token is handed straight to the shared view model, and the screen
                // closes itself when it sees a session key appear.
                token?.let { viewModel.completeLastfmLogin(it) }
            } else if (data.host == "simpmusic.org" || isAppLink) {
                // https://simpmusic.org/app/watch?v=VIDEO_ID
                // https://simpmusic.org/app/playlist?list=PLAYLIST_ID
                // https://simpmusic.org/app/channel/CHANNEL_ID
                // makadimi://watch?v=VIDEO_ID  (host="watch", no path)
                // makadimi://playlist?list=PLAYLIST_ID
                // makadimi://channel/CHANNEL_ID
                val segments = data.pathSegments
                // For simpmusic.org: segments = ["app", "watch"] → appPath = segments[1]
                // For makadimi://: host IS the appPath (e.g. host="watch"), segments = []
                val appPath =
                    if (isAppLink) {
                        data.host
                    } else {
                        segments.getOrNull(1)
                    }
                Logger.d("MainActivity", "simpmusic.org deep link, appPath: $appPath")
                // A path added to the when below must also go into APP_LINK_PATHS in AppLinks.kt.
                // Some screens exist only with local tracking on or while signed in to YouTube; see
                // isAppLinkAvailable. Read before setIntent(null): clearing the intent changes this
                // effect's key, and the next frame cancels the effect wherever it is suspended, which
                // would lose a navigation waiting on these reads.
                val localTrackingOn = viewModel.getLocalTrackingEnabled().first() == TRUE
                val youTubeLoggedIn = viewModel.getYouTubeLoggedIn().first() == TRUE
                viewModel.setIntent(null)
                when (appPath) {
                    "player" -> openPlayback = true
                    "dj" -> openDj = true
                    "daily" -> openDaily = true
                    "together" -> navController.navigate(com.kaspercito.makadimi.ui.navigation.destination.home.ListenTogetherDestination) {
                        launchSingleTop = true
                    }
                    "watch" -> {
                        data.getQueryParameter("v")?.let { videoId ->
                            viewModel.loadSharedMediaItem(videoId)
                        }
                    }

                    "playlist" -> {
                        data.getQueryParameter("list")?.let { playlistId ->
                            if (playlistId.startsWith("OLAK5uy_")) {
                                navController.navigate(AlbumDestination(browseId = playlistId))
                            } else if (playlistId.startsWith("VL")) {
                                navController.navigate(PlaylistDestination(playlistId = playlistId))
                            } else {
                                navController.navigate(PlaylistDestination(playlistId = "VL$playlistId"))
                            }
                        }
                    }

                    "channel", "c" -> {
                        // makadimi://channel/UCxxx → segments = ["UCxxx"]
                        // simpmusic.org/app/channel/UCxxx → segments = ["app", "channel", "UCxxx"]
                        val artistId =
                            if (isAppLink) {
                                segments.firstOrNull()
                            } else {
                                segments.getOrNull(2)
                            }
                        artistId?.let {
                            if (it.startsWith("UC")) {
                                navController.navigate(ArtistDestination(channelId = it))
                            } else {
                                viewModel.makeToast(getString(Res.string.this_link_is_not_supported))
                            }
                        }
                    }

                    "album" -> {
                        data.getQueryParameter("id")?.let { albumId ->
                            navController.navigate(AlbumDestination(browseId = albumId))
                        }
                    }

                    // makadimi://library                     → the Library tab
                    // makadimi://library?type=favorite       → one of its collections
                    // Added for the Playlists widget, whose shortcuts have to reach these
                    // screens from the home screen without the app already running.
                    "library" -> {
                        val type = data.getQueryParameter("type")
                        if (type.isNullOrBlank()) {
                            // makadimi://library?tab=wrapped → the Library tab on one of its chips,
                            // named as LibraryChipType stores them (a launch banner points at Wrapped).
                            val tab = libraryTabOf(data)
                            if (!isAppLinkAvailable(appPath, tab, localTrackingOn, youTubeLoggedIn)) {
                                viewModel.makeToast(getString(Res.string.this_link_is_not_supported))
                            } else {
                                viewModel.requestLibraryTab(tab)
                                navController.navigate(LibraryDestination)
                            }
                        } else {
                            navController.navigate(LibraryDynamicPlaylistDestination(type = type))
                        }
                    }

                    // makadimi://analytics — added for the launch banners.
                    "analytics" -> {
                        if (isAppLinkAvailable(appPath, null, localTrackingOn, youTubeLoggedIn)) {
                            navController.navigate(AnalyticsDestination)
                        } else {
                            viewModel.makeToast(getString(Res.string.this_link_is_not_supported))
                        }
                    }

                    // makadimi://taste — the AI taste card, which sits on Your library. A link of its
                    // own rather than library?tab=your_library, so it can say that the card exists only
                    // while local tracking is on.
                    "taste" -> {
                        if (isAppLinkAvailable(appPath, null, localTrackingOn, youTubeLoggedIn)) {
                            viewModel.requestLibraryTab(LibraryChipType.YOUR_LIBRARY)
                            navController.navigate(LibraryDestination)
                        } else {
                            viewModel.makeToast(getString(Res.string.this_link_is_not_supported))
                        }
                    }

                    else -> {
                        viewModel.makeToast(getString(Res.string.this_link_is_not_supported))
                    }
                }
            } else {
                Logger.d("MainActivity", "onCreate: $data")
                when (val path = data.pathSegments.firstOrNull()) {
                    "playlist" -> {
                        data
                            .getQueryParameter("list")
                            ?.let { playlistId ->
                                viewModel.setIntent(null)
                                if (playlistId.startsWith("OLAK5uy_")) {
                                    navController.navigate(
                                        AlbumDestination(
                                            browseId = playlistId,
                                        ),
                                    )
                                } else if (playlistId.startsWith("VL")) {
                                    navController.navigate(
                                        PlaylistDestination(
                                            playlistId = playlistId,
                                        ),
                                    )
                                } else {
                                    navController.navigate(
                                        PlaylistDestination(
                                            playlistId = "VL$playlistId",
                                        ),
                                    )
                                }
                            }
                    }

                    "channel", "c" -> {
                        data.lastPathSegment?.let { artistId ->
                            if (artistId.startsWith("UC")) {
                                viewModel.setIntent(null)
                                navController.navigate(
                                    ArtistDestination(
                                        channelId = artistId,
                                    ),
                                )
                            } else {
                                viewModel.makeToast(
                                    getString(
                                        Res.string.this_link_is_not_supported,
                                    ),
                                )
                            }
                        }
                    }

                    else -> {
                        when {
                            path == "watch" -> data.getQueryParameter("v")
                            data.host == "youtu.be" -> path
                            else -> null
                        }?.let { videoId ->
                            viewModel.loadSharedMediaItem(videoId)
                        }
                    }
                }
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    LaunchedEffect(navBackStackEntry) {
        Logger.d("MainActivity", "Current destination: ${navBackStackEntry?.destination?.route}")
        if (navBackStackEntry?.destination?.route?.contains("FullscreenDestination") == true) {
            isShowNowPlaylistScreen = false
        }
        // Wrapped counts as fullscreen for the same reason the video player does: it is a
        // full-bleed reel, and the rail and the mini player would sit on top of the card the user
        // is meant to be reading — and on top of every card captured as a share image.
        isInFullscreen = navBackStackEntry?.destination?.hierarchy?.any {
            it.hasRoute(FullscreenDestination::class) || it.hasRoute(WrappedDestination::class)
        } == true
    }
    LaunchedEffect(showAnalyticsTab) {
        // Turning tracking off removes the Analytics tab, so leaving the user standing on it would
        // strand them on a screen no tab points at anymore.
        if (!showAnalyticsTab &&
            navBackStackEntry?.destination?.hierarchy?.any {
                it.hasRoute(AnalyticsDestination::class)
            } == true
        ) {
            navController.navigate(HomeDestination) {
                popUpTo(navController.graph.startDestinationId) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    LaunchedEffect(showMixForYouTab) {
        // Same for signing out of YouTube: the Mix for you tab goes away, so nobody may be left
        // standing on a screen that has no mixes to show and no tab pointing at it.
        if (!showMixForYouTab &&
            navBackStackEntry?.destination?.hierarchy?.any {
                it.hasRoute(MixForYouDestination::class)
            } == true
        ) {
            navController.navigate(HomeDestination) {
                popUpTo(navController.graph.startDestinationId) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    var isScrolledToTop by rememberSaveable {
        mutableStateOf(false)
    }
    val isTablet = windowSize.isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND)
    val desktopSidebarCanExpand = windowSize.isWidthAtLeastBreakpoint(840)
    val musicSettings = koinInject<DataStoreManager>()
    val seasonMode by remember(musicSettings) { musicSettings.getString(com.kaspercito.domain.extension.SEASON_KEY) }.collectAsStateWithLifecycle(null)
    val decorations by remember(musicSettings) {
        musicSettings.getString(com.kaspercito.makadimi.ui.theme.SNOW)
    }.collectAsStateWithLifecycle("off")
    val profile by remember(musicSettings) { musicSettings.musicOption(MusicOption.PROFILE) }.collectAsStateWithLifecycle("1")
    val oled by remember(musicSettings) { musicSettings.musicOption(MusicOption.OLED) }.collectAsStateWithLifecycle("0")
    val reducedEffects = profile == "0" || backgroundStyle == DataStoreManager.BACKGROUND_STYLE_BLACK ||
        com.kaspercito.makadimi.ui.theme.batterySaverActive()
    val useLiquidGlass = !isDesktopShell && !reducedEffects && liquidGlassSetting == TRUE
    val isTabletLandscape = isTablet && currentOrientation() == Orientation.LANDSCAPE

    AppTheme(
        themeMode = themeMode,
        themeColorSource = themeColorSource,
        seasonMode = seasonMode ?: "auto",
        decorations = decorations ?: "deep",
        customThemeColor = parseThemeColorHex(customThemeColorHex),
        liquidGlassEnabled = useLiquidGlass,
        reducedEffects = reducedEffects,
        oled = oled == "1",
    ) {
        com.kaspercito.makadimi.ui.component.SegmentObserver(viewModel)
        if (openDaily && isOfficialBuild) com.kaspercito.makadimi.ui.screen.home.ListeningStudio({ openDaily = false }, 3)
        if (openDj && isOfficialBuild) com.kaspercito.makadimi.ui.component.DjSheet(onDismiss = { openDj = false })
        if (!isOfficialBuild) {
            UnofficialBuildScreen()
            return@AppTheme
        }
        // Backdrop base must match the theme: white page → white glass, dark/AMOLED → black glass.
        // Read inside AppTheme so MaterialTheme reflects the resolved scheme (light background is #FFFFFF).
        val isLightScheme = MaterialTheme.colorScheme.background.luminance() > 0.5f
        val backdrop = rememberBackdrop(if (isLightScheme) Color.White else Color.Black)

        val artworkUri = nowPlayingData?.mediaItem?.metadata?.artworkUri
        val desktopPanel = MaterialTheme.colorScheme.surfaceContainerLowest
        val inPip = rememberIsInPipMode()
        val menu = navBackStackEntry?.destination?.let { screen ->
            screen.hasRoute(HomeDestination::class) || screen.hasRoute(LibraryDestination::class) ||
                screen.hasRoute(SearchDestination::class) || screen.hasRoute(MixForYouDestination::class) ||
                screen.hasRoute(LibraryDynamicPlaylistDestination::class) || screen.hasRoute(ArtistDestination::class) ||
                screen.hasRoute(AlbumDestination::class) || screen.hasRoute(PlaylistDestination::class) ||
                screen.hasRoute(com.kaspercito.makadimi.ui.navigation.destination.list.LocalPlaylistDestination::class)
        } == true
        Scaffold(
            // Watches for userStarted without consuming anything. Dialogs and sheets are windows or
            // layers of their own, so a press inside one (closing the update dialog, say) does not count.
            modifier =
                (
                    if (isDesktopShell) {
                        Modifier
                    } else {
                        Modifier.appBackground(
                            style = if (oled == "1" && !isLightScheme) DataStoreManager.BACKGROUND_STYLE_BLACK else backgroundStyle,
                            glowColor = parseThemeColorHex(backgroundGlowHex),
                            intensity = backgroundIntensity,
                            imageUri = backgroundImageUri,
                            base = MaterialTheme.colorScheme.background,
                        )
                    }
                ).pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (!userStarted) {
                            val type = awaitPointerEvent(PointerEventPass.Initial).type
                            if (type == PointerEventType.Press || type == PointerEventType.Scroll) {
                                userStarted = true
                            }
                        }
                    }
                },
            containerColor =
                if (isDesktopShell) MaterialTheme.colorScheme.background else Color.Transparent,
            bottomBar = {
                Column {
                    if (isDesktopShell && isShowMiniPlayer && !isInFullscreen && isNavBarVisible) {
                        MiniPlayer(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp).height(64.dp),
                            backdrop = backdrop,
                            navController = navController,
                            onClick = { isShowNowPlaylistScreen = true },
                            onClose = {
                                viewModel.stopPlayer()
                                viewModel.isServiceRunning = false
                            },
                        )
                    }
                    if (!isTablet || !isDesktopShell) {
                        AnimatedVisibility(
                            isNavBarVisible,
                            enter = fadeIn() + slideInHorizontally(),
                            exit = fadeOut(),
                        ) {
                            if (isDesktopShell) {
                                AppBottomNavigationBar(
                                    navController = navController,
                                    showAnalyticsTab = showAnalyticsTab,
                                    showMixForYouTab = showMixForYouTab,
                                    reloadDestinationIfNeeded = viewModel::reloadDestination,
                                )
                            } else {
                                LiquidGlassAppBottomNavigationBar(
                                    navController = navController,
                                    backdrop = backdrop,
                                    viewModel = viewModel,
                                    onOpenNowPlaying = { isShowNowPlaylistScreen = true },
                                    isScrolledToTop = isScrolledToTop,
                                    showAnalyticsTab = showAnalyticsTab,
                                    showMixForYouTab = showMixForYouTab,
                                    liquidGlass = useLiquidGlass,
                                    reloadDestinationIfNeeded = viewModel::reloadDestination,
                                )
                            }
                        }
                    }
                }
            },
            content = { innerPadding ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (useLiquidGlass && !isTablet) {
                                Modifier.layerBackdrop(backdrop)
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    Row(
                        Modifier.fillMaxSize(),
                    ) {
                        if (isDesktopShell && isTablet && !isInFullscreen && isNavBarVisible) {
                            DesktopSidebar(
                                navController = navController,
                                canExpand = desktopSidebarCanExpand,
                                showAnalytics = showAnalyticsTab,
                                showMixes = showMixForYouTab,
                                openPlaylists = {
                                    viewModel.requestLibraryTab(LibraryChipType.LOCAL_PLAYLIST)
                                    navController.navigate(LibraryDestination) {
                                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                reload = viewModel::reloadDestination,
                            )
                        }
                        // Desktop only: the content sits in its own rounded panel floating on a
                        // pure black window, Spotify style, while the rail stays flat black
                        // outside it. Phones keep one continuous surface — the inset only reads
                        // as deliberate when there is a window frame around it.
                        Box(
                            Modifier
                                .fillMaxSize()
                                .weight(1f)
                                .then(
                                    if (isDesktopShell) {
                                        Modifier
                                            .padding(8.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(desktopPanel)
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .then(if (oled == "1" && !isLightScheme) Modifier else Modifier.artworkAmbient(
                                        artworkUri, MaterialTheme.colorScheme.primary, !isLightScheme,
                                    ))
                                    .then(
                                        if (useLiquidGlass && isTablet && !isInFullscreen) {
                                            Modifier.layerBackdrop(backdrop)
                                        } else {
                                            Modifier
                                        },
                                    ).hazeSource(hazeState),
                            ) {
                                CompositionLocalProvider(
                                    LocalAppDialogOpen provides appDialogOpen,
                                    LocalNowPlayingOpen provides isShowNowPlaylistScreen,
                                    LocalUserStarted provides userStarted,
                                ) {
                                    AppNavigationGraph(
                                        innerPadding = innerPadding,
                                        navController = navController,
                                        hideNavBar = {
                                            isNavBarVisible = false
                                        },
                                        showNavBar = {
                                            isNavBarVisible = true
                                        },
                                        showNowPlayingSheet = {
                                            isShowNowPlaylistScreen = true
                                        },
                                        onScrolling = {
                                            isScrolledToTop = it
                                        },
                                    )
                                    if (LocalSeason.current != Season.Off && menu && !inPip && !isShowNowPlaylistScreen &&
                                        !isInFullscreen && !appDialogOpen && !openDaily && !openDj && isNavBarVisible
                                    ) {
                                        MenuSnow(
                                            Modifier.fillMaxSize()
                                                .padding(bottom = innerPadding.calculateBottomPadding())
                                                .windowInsetsPadding(WindowInsets.safeDrawing),
                                            profile = profile,
                                        )
                                    }
                                }
                            }
                        }
                        if (isTablet && isTabletLandscape && !isInFullscreen) {
                            AnimatedVisibility(
                                isShowNowPlaylistScreen,
                                enter = expandHorizontally() + fadeIn(),
                                exit = fadeOut() + shrinkHorizontally(),
                            ) {
                                Row(
                                    Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(0.35f),
                                ) {
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        Modifier
                                            .padding(
                                                innerPadding.copy(
                                                    start = 0.dp,
                                                    top = 0.dp,
                                                    bottom = 0.dp,
                                                ),
                                            ).then(
                                                // Matches the inset of the content panel so the two
                                                // read as a pair of floating cards, not one panel
                                                // with a seam down the middle.
                                                if (isDesktopShell) {
                                                    Modifier.padding(top = 8.dp, end = 8.dp, bottom = 8.dp)
                                                } else {
                                                    Modifier
                                                },
                                            ).clip(
                                                RoundedCornerShape(12.dp),
                                            ).then(
                                                if (isDesktopShell) {
                                                    Modifier.background(desktopPanel)
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                    ) {
                                        ForceDarkContent {
                                            NowPlayingScreenContent(
                                                navController = navController,
                                                sharedViewModel = viewModel,
                                                isExpanded = true,
                                                dismissIcon = MaKaDiMiIcons.ArrowForwardIos,
                                            ) {
                                                isShowNowPlaylistScreen = false
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isShowNowPlaylistScreen && !isTabletLandscape) {
                    ForceDarkContent {
                        NowPlayingScreen(
                            navController = navController,
                        ) {
                            isShowNowPlaylistScreen = false
                        }
                    }
                }

                if (sleepTimerState.isDone) {
                    Logger.w("MainActivity", "Sleep Timer Done: $sleepTimerState")
                    AlertDialog(
                        properties =
                            DialogProperties(
                                dismissOnBackPress = false,
                                dismissOnClickOutside = false,
                            ),
                        onDismissRequest = {
                            viewModel.stopSleepTimer()
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                viewModel.stopSleepTimer()
                            }) {
                                Text(
                                    stringResource(Res.string.yes),
                                    style = typo().bodySmall,
                                )
                            }
                        },
                        text = {
                            Text(
                                stringResource(Res.string.sleep_timer_off),
                                style = typo().labelSmall,
                            )
                        },
                        title = {
                            Text(
                                stringResource(Res.string.good_night),
                                style = typo().bodySmall,
                            )
                        },
                    )
                }

                if (shouldShowUpdateDialog) {
                    val response = updateData ?: return@Scaffold
                    // Descarga e instalación dentro de la app (Android). null = sin descarga en curso.
                    var updateProgress by remember { mutableStateOf<Float?>(null) }
                    var showAllowInstallHint by remember { mutableStateOf(false) }
                    var downloadFailed by remember { mutableStateOf(false) }
                    val updateScope = rememberCoroutineScope()
                    val installInApp = response.assetUrl != null && canInstallUpdateInApp()
                    AlertDialog(
                        shape = MaterialTheme.shapes.extraLarge,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        properties =
                            DialogProperties(
                                dismissOnBackPress = false,
                                dismissOnClickOutside = false,
                            ),
                        onDismissRequest = {
                            viewModel.dismissUpdate()
                        },
                        confirmButton = {
                            Button(
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                enabled = updateProgress == null,
                                onClick = {
                                    val apkUrl = response.assetUrl
                                    if (installInApp && apkUrl != null) {
                                        downloadFailed = false
                                        showAllowInstallHint = false
                                        updateProgress = 0f
                                        updateScope.launch {
                                            val result =
                                                downloadAndInstallUpdate(
                                                    url = apkUrl,
                                                    fileName = response.assetName ?: "update.apk",
                                                    onProgress = { updateProgress = it },
                                                )
                                            updateProgress = null
                                            when (result) {
                                                UpdateInstallResult.InstallerOpened -> {
                                                    viewModel.dismissUpdate()
                                                }

                                                UpdateInstallResult.NeedsPermission -> {
                                                    showAllowInstallHint = true
                                                }

                                                UpdateInstallResult.Failed -> {
                                                    downloadFailed = true
                                                }
                                            }
                                        }
                                    } else {
                                        viewModel.dismissUpdate()
                                        openUrl(com.kaspercito.makadimi.utils.BrandLinks.RELEASES_URL)
                                    }
                                },
                            ) {
                                Text(
                                    stringResource(when {
                                        downloadFailed -> Res.string.update_retry_download
                                        installInApp -> Res.string.update_now
                                        else -> Res.string.download
                                    }),
                                    color = if (updateProgress == null) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    style = typo().labelLarge,
                                )
                            }
                        },
                        dismissButton = {
                            TextButton(
                                enabled = updateProgress == null,
                                onClick = {
                                    viewModel.dismissUpdate()
                                },
                            ) {
                                Text(
                                    stringResource(Res.string.cancel),
                                    style = typo().bodySmall,
                                )
                            }
                        },
                        title = {
                            Column {
                                androidx.compose.foundation.Image(
                                    painter = org.jetbrains.compose.resources.painterResource(Res.drawable.makadimi_mark),
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                )
                                Text(
                                    response.tagName,
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.headlineLarge,
                                )
                                Text(stringResource(Res.string.update_available), style = MaterialTheme.typography.titleMedium)
                            }
                        },
                        text = {
                            val formatted =
                                response.releaseTime?.let { input ->
                                    try {
                                        val instant = kotlin.time.Instant.parse(input)
                                        val dateTime = instant.toLocalDateTime(TimeZone.currentSystemDefault())
                                        dateTime.format(
                                            LocalDateTime.Format {
                                                day()
                                                char(' ')
                                                monthName(MonthNames.ENGLISH_ABBREVIATED)
                                                char(' ')
                                                year()
                                                char(' ')
                                                hour()
                                                char(':')
                                                minute()
                                                char(':')
                                                second()
                                            },
                                        )
                                    } catch (e: Exception) {
                                        stringResource(Res.string.unknown)
                                    }
                                } ?: stringResource(Res.string.unknown)

                            val updateMessage =
                                stringResource(Res.string.update_message, response.tagName, formatted, "")
                            Column(
                                Modifier
                                    .heightIn(
                                        max = 400.dp,
                                    ).verticalScroll(
                                        rememberScrollState(),
                                    ),
                            ) {
                                if (downloadFailed) {
                                    Text(stringResource(Res.string.update_download_failed), color = MaterialTheme.colorScheme.error)
                                    TextButton(onClick = { openUrl(com.kaspercito.makadimi.utils.BrandLinks.RELEASES_URL) }) {
                                        Text(stringResource(Res.string.download))
                                    }
                                }
                                updateProgress?.let { progress ->
                                    Text(
                                        text = "${stringResource(Res.string.update_downloading)} ${(progress * 100).toInt()}%",
                                        style = typo().labelMedium,
                                        modifier = Modifier.padding(vertical = 4.dp),
                                    )
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                    )
                                }
                                if (showAllowInstallHint) {
                                    Text(
                                        text = stringResource(Res.string.update_allow_install),
                                        style = typo().labelMedium,
                                        modifier = Modifier.padding(vertical = 4.dp),
                                    )
                                }
                                Text(
                                    text = updateMessage,
                                    style = typo().labelMedium,
                                    modifier =
                                        Modifier.padding(
                                            vertical = 8.dp,
                                        ),
                                )
                            }
                        },
                    )
                }

                if (showNotificationPermissionDialog || showDesktopNotificationPermissionDialog) {
                    var doNotShowAgain by remember { mutableStateOf(false) }
                    val dismissPermissionDialog = {
                        if (showDesktopNotificationPermissionDialog) {
                            onDismissDesktopNotificationPermissionDialog(doNotShowAgain)
                        } else {
                            viewModel.dismissNotificationPermissionDialog(doNotShowAgain)
                        }
                    }
                    AlertDialog(
                        onDismissRequest = {
                            dismissPermissionDialog()
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    if (showDesktopNotificationPermissionDialog) {
                                        onOpenDesktopNotificationSettings(doNotShowAgain)
                                    } else {
                                        viewModel.dismissNotificationPermissionDialog(doNotShowAgain)
                                    }
                                },
                            ) {
                                Text(
                                    stringResource(
                                        if (showDesktopNotificationPermissionDialog) {
                                            Res.string.settings
                                        } else {
                                            Res.string.yes
                                        },
                                    ),
                                    style = typo().bodySmall,
                                )
                            }
                        },
                        dismissButton =
                            if (showDesktopNotificationPermissionDialog) {
                                {
                                    TextButton(onClick = dismissPermissionDialog) {
                                        Text(
                                            stringResource(Res.string.cancel),
                                            style = typo().bodySmall,
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                        title = {
                            Text(
                                stringResource(Res.string.notification),
                                style = typo().labelSmall,
                            )
                        },
                        text = {
                            Column {
                                Text(
                                    stringResource(Res.string.this_app_needs_to_access_your_notification),
                                    style = typo().bodySmall,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier =
                                        Modifier
                                            .clickable { doNotShowAgain = !doNotShowAgain }
                                            .fillMaxWidth(),
                                ) {
                                    Checkbox(
                                        checked = doNotShowAgain,
                                        onCheckedChange = { doNotShowAgain = it },
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        stringResource(Res.string.do_not_show_again),
                                        style = typo().bodySmall,
                                    )
                                }
                            }
                        },
                    )
                }
            },
        )
    }
}
