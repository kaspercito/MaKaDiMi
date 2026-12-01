package com.kaspercito.makadimi.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    val tabs = remember {
        listOf(BottomNavScreen.Home, BottomNavScreen.MixForYou, BottomNavScreen.Library, BottomNavScreen.Search)
    }
    Column(
        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .navigationBarsPadding().imePadding()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (nowPlaying?.mediaItem?.let { it != GenericMediaItem.EMPTY } == true) {
            MiniPlayer(
                modifier = Modifier.fillMaxWidth().height(64.dp),
                backdrop = backdrop,
                navController = navController,
                onClick = onOpenNowPlaying,
                onClose = {
                    viewModel.stopPlayer()
                    viewModel.isServiceRunning = false
                },
            )
        }
        Surface(
            color = colors.surfaceContainer,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, colors.outlineVariant),
        ) {
            Row(
                Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                tabs.forEach { screen ->
                    val selected = entry?.destination?.hierarchy?.any {
                        it.hasRoute(screen.destination::class)
                    } == true
                    val shape = MaterialTheme.shapes.medium
                    Surface(
                        modifier = Modifier.weight(1f).clip(shape).selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = {
                                if (selected) {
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
                        color = if (selected) colors.primaryContainer else colors.surfaceContainer,
                        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    ) {
                        Column(
                            Modifier.heightIn(min = 54.dp).padding(horizontal = 2.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                        ) {
                            screen.icon()
                            Text(
                                stringResource(screen.title),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
