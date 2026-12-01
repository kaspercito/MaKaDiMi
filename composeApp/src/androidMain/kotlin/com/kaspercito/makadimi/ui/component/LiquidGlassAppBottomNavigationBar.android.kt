package com.kaspercito.makadimi.ui.component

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import com.kaspercito.domain.data.player.GenericMediaItem
import com.kaspercito.makadimi.expect.ui.PlatformBackdrop
import com.kaspercito.makadimi.ui.screen.MiniPlayer
import com.kaspercito.makadimi.ui.theme.LocalIsDarkTheme
import com.kaspercito.makadimi.ui.theme.ReferenceIce
import com.kaspercito.makadimi.ui.theme.ReferenceMuted
import com.kaspercito.makadimi.ui.theme.ReferenceNavy
import com.kaspercito.makadimi.ui.theme.ReferenceStroke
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
    val dark = LocalIsDarkTheme.current
    val background = if (dark) ReferenceNavy else colors.surface
    val accent = if (dark) ReferenceIce else colors.primary
    val accentContent = if (dark) ReferenceNavy else colors.onPrimary
    val muted = if (dark) ReferenceMuted else colors.onSurfaceVariant
    val divider = if (dark) ReferenceStroke.copy(alpha = 0.62f) else colors.outlineVariant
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
        HorizontalDivider(color = divider)
        Row(
            Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            tabs.forEach { screen ->
                val selected = entry?.destination?.hierarchy?.any {
                    it.hasRoute(screen.destination::class)
                } == true
                val shape = RoundedCornerShape(12.dp)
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
                    color = Color.Transparent,
                    contentColor = if (selected) accent else muted,
                ) {
                    Column(
                        Modifier.heightIn(min = 53.dp).padding(horizontal = 2.dp, vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                    ) {
                        Box(
                            modifier = Modifier.size(width = 35.dp, height = 30.dp)
                                .background(
                                    if (selected) accent else Color.Transparent,
                                    RoundedCornerShape(10.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            CompositionLocalProvider(LocalContentColor provides if (selected) accentContent else muted) {
                                screen.icon()
                            }
                        }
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
