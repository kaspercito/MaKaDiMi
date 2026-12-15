package com.kaspercito.makadimi.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import com.kaspercito.makadimi.ui.icon.KeyboardDoubleArrowLeft
import com.kaspercito.makadimi.ui.icon.KeyboardDoubleArrowRight
import com.kaspercito.makadimi.ui.icon.MaKaDiMiIcons
import com.kaspercito.makadimi.ui.icon.QueueMusic
import com.kaspercito.makadimi.ui.icon.Settings
import com.kaspercito.makadimi.ui.navigation.destination.home.HomeDestination
import com.kaspercito.makadimi.ui.navigation.destination.home.SettingsDestination
import com.kaspercito.makadimi.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.kaspercito.makadimi.ui.navigation.destination.list.LocalPlaylistDestination
import com.kaspercito.makadimi.ui.navigation.destination.list.PlaylistDestination
import com.kaspercito.makadimi.ui.navigation.destination.library.LibraryDestination
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.reflect.KClass

@Composable
internal fun DesktopSidebar(
    navController: NavController,
    canExpand: Boolean,
    showAnalytics: Boolean,
    showMixes: Boolean,
    openPlaylists: () -> Unit,
    reload: (KClass<*>) -> Unit,
) {
    var collapsed by rememberSaveable { mutableStateOf(false) }
    val expanded = canExpand && !collapsed
    val entry by navController.currentBackStackEntryAsState()
    val colors = MaterialTheme.colorScheme
    fun goTo(route: Any) {
        if (navController.currentDestination?.hasRoute(route::class) == true) {
            reload(route::class)
        } else if (route == HomeDestination) {
            // Home is the root. Discard the detail stack instead of restoring it as a tab.
            navController.navigate(HomeDestination) {
                popUpTo(navController.graph.startDestinationId)
                launchSingleTop = true
            }
        } else {
            navController.navigate(route) {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Column(
        Modifier.width(if (expanded) 196.dp else 64.dp)
            .fillMaxHeight()
            .background(colors.surfaceContainerLowest)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (expanded || !canExpand) {
                Image(
                    painterResource(Res.drawable.makadimi_mark),
                    contentDescription = null,
                    modifier = Modifier.padding(8.dp).size(28.dp).clip(MaterialTheme.shapes.extraSmall),
                )
            }
            if (expanded) {
                Text("MaKaDiMi", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            }
            if (canExpand) {
                IconButton(onClick = { collapsed = !collapsed }) {
                    Icon(
                        if (expanded) MaKaDiMiIcons.KeyboardDoubleArrowLeft else MaKaDiMiIcons.KeyboardDoubleArrowRight,
                        stringResource(if (expanded) Res.string.sidebar_collapse else Res.string.sidebar_expand),
                    )
                }
            }
        }
        val destinations = listOfNotNull(
            BottomNavScreen.Spot, BottomNavScreen.Home, BottomNavScreen.Search,
            BottomNavScreen.Analytics.takeIf { showAnalytics },
            BottomNavScreen.MixForYou.takeIf { showMixes },
        )
        destinations.forEach { screen ->
            SidebarItem(stringResource(screen.title), expanded,
                entry?.destination?.hasRoute(screen.destination::class) == true, screen.icon,
            ) { goTo(screen.destination) }
        }
        HorizontalDivider(Modifier.padding(vertical = 6.dp))
        val library = BottomNavScreen.Library
        SidebarItem(stringResource(library.title), expanded,
            entry?.destination?.hasRoute(LibraryDestination::class) == true ||
                entry?.destination?.hasRoute(LibraryDynamicPlaylistDestination::class) == true,
            library.icon,
        ) { goTo(library.destination) }
        SidebarItem(stringResource(Res.string.sidebar_playlists), expanded,
            entry?.destination?.hasRoute(LocalPlaylistDestination::class) == true ||
                entry?.destination?.hasRoute(PlaylistDestination::class) == true,
            { Icon(MaKaDiMiIcons.QueueMusic, null) }, openPlaylists,
        )
        SidebarItem(stringResource(Res.string.settings), expanded,
            entry?.destination?.hasRoute(SettingsDestination::class) == true,
            { Icon(MaKaDiMiIcons.Settings, null) },
        ) { goTo(SettingsDestination) }
    }
}

@Composable
private fun SidebarItem(
    label: String,
    expanded: Boolean,
    selected: Boolean,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
    var focused by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(shape)
            .background(androidx.compose.ui.graphics.Brush.horizontalGradient(
                if (selected) listOf(colors.primaryContainer, colors.primaryContainer.copy(alpha = .70f))
                else listOf(Color.Transparent, Color.Transparent)
            ))
            .border(1.dp, if (focused) colors.secondary else if (selected) colors.outlineVariant else Color.Transparent, shape)
            .onFocusChanged { focused = it.isFocused }
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .then(if (expanded) Modifier.padding(horizontal = 12.dp) else Modifier.semantics {
                contentDescription = label
            }),
        horizontalArrangement = if (expanded) Arrangement.spacedBy(12.dp) else Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides
            if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
        ) {
            icon()
            if (expanded) Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge.copy(color = LocalContentColor.current))
        }
    }
}
