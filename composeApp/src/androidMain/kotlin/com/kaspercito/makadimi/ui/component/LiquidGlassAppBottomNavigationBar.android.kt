package com.kaspercito.makadimi.ui.component
import com.kaspercito.domain.manager.MusicOption
import org.koin.compose.koinInject
import androidx.compose.animation.animateColorAsState

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import com.kaspercito.domain.data.player.GenericMediaItem
import com.kaspercito.makadimi.expect.ui.PlatformBackdrop
import com.kaspercito.makadimi.ui.screen.MiniPlayer
import com.kaspercito.makadimi.viewModel.SharedViewModel
import org.jetbrains.compose.resources.stringResource
import kotlin.reflect.KClass

@Composable
actual fun LiquidGlassAppBottomNavigationBar(
    startDestination: Any,
    navController: NavController,
    backdrop: PlatformBackdrop,
    viewModel: SharedViewModel,
    isScrolledToTop: Boolean,
    showAnalyticsTab: Boolean,
    showMixForYouTab: Boolean,
    onOpenNowPlaying: () -> Unit,
    liquidGlass: Boolean,
    reloadDestinationIfNeeded: (KClass<*>) -> Unit,
) {
    val nowPlaying by viewModel.nowPlayingState.collectAsStateWithLifecycle()
    val entry by navController.currentBackStackEntryAsState()
    val colors = MaterialTheme.colorScheme
    val settings = koinInject<com.kaspercito.domain.manager.DataStoreManager>()
    val haptics by remember(settings) { settings.musicOption(MusicOption.HAPTIC) }.collectAsStateWithLifecycle("1")
    val feedback = androidx.compose.ui.platform.LocalHapticFeedback.current
    val background = colors.background
    val accent = colors.primary
    val muted = colors.onSurfaceVariant
    val doomsday = com.kaspercito.makadimi.ui.theme.LocalDoomsday.current
    val tabs = remember {
        listOf(BottomNavScreen.Home, BottomNavScreen.MixForYou, BottomNavScreen.Library, BottomNavScreen.Search)
    }
    Column(
        Modifier.fillMaxWidth().background(background)
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .navigationBarsPadding().imePadding(),
    ) {
        if (nowPlaying?.mediaItem?.let { it != GenericMediaItem.EMPTY } == true) {
            MiniPlayer(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp).height(58.dp),
                backdrop = backdrop,
                navController = navController,
                onClick = onOpenNowPlaying,
                onClose = {
                    viewModel.stopPlayer()
                    viewModel.isServiceRunning = false
                },
            )
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)

                .clip(RoundedCornerShape(24.dp))
                .background(androidx.compose.ui.graphics.Brush.horizontalGradient(
                    listOf(colors.surfaceContainerHigh, colors.surfaceContainer, colors.surfaceContainerHigh),
                ))
                .selectableGroup().padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            tabs.forEach { screen ->
                val selected = entry?.destination?.hierarchy?.any {
                    it.hasRoute(screen.destination::class)
                } == true
                val shape = RoundedCornerShape(18.dp)
                val fill by animateColorAsState(if (selected) accent.copy(alpha = .10f) else Color.Transparent, label = "dock")
                Surface(
                    modifier = Modifier.weight(if (screen == BottomNavScreen.Library) 1.18f else 1f).clip(shape).selectable(
                        selected = selected,
                        role = Role.Tab,
                        onClick = {
                            if (haptics == "1" && !selected) feedback.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            if (screen == BottomNavScreen.Home && entry?.destination?.hasRoute(screen.destination::class) != true) {
                                navController.navigate(screen.destination) {
                                    popUpTo(navController.graph.startDestinationId)
                                    launchSingleTop = true
                                }
                            } else if (selected) {
                                reloadDestinationIfNeeded(screen.destination::class)
                            } else {
                                navController.navigate(screen.destination) {
                                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                    ),
                    shape = shape,
                    color = fill,
                    contentColor = if (selected) accent else muted,
                ) {
                    Column(
                        Modifier.heightIn(min = 53.dp).padding(horizontal = 2.dp, vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                    ) {
                        Box(
                            modifier = Modifier.size(width = 44.dp, height = 28.dp)
                                .background(
                                    if (selected) accent else Color.Transparent,
                                    RoundedCornerShape(topStart = 15.dp, bottomEnd = 15.dp,
                                        topEnd = if (doomsday) 3.dp else 8.dp, bottomStart = 8.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            CompositionLocalProvider(LocalContentColor provides if (selected) colors.onPrimary else muted) {
                                screen.icon()
                            }
                        }
                        androidx.compose.foundation.text.BasicText(
                            stringResource(screen.title),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (selected) accent else muted,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            ),
                            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(9.sp, 13.sp),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
