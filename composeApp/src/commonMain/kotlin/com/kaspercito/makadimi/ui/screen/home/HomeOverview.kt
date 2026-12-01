package com.kaspercito.makadimi.ui.screen.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.kaspercito.domain.extension.now
import com.kaspercito.domain.repository.LocalPlaylistRepository
import com.kaspercito.makadimi.ui.component.CatalogButton
import com.kaspercito.makadimi.ui.component.ListenTogetherIconButton
import com.kaspercito.makadimi.ui.component.LocalProfileButton
import com.kaspercito.makadimi.ui.icon.DownloadForOffline
import com.kaspercito.makadimi.ui.icon.FavoriteBorder
import com.kaspercito.makadimi.ui.icon.GraphicEq
import com.kaspercito.makadimi.ui.icon.Groups
import com.kaspercito.makadimi.ui.icon.History
import com.kaspercito.makadimi.ui.icon.LibraryMusic
import com.kaspercito.makadimi.ui.icon.MaKaDiMiIcons
import com.kaspercito.makadimi.ui.icon.Notifications
import com.kaspercito.makadimi.ui.icon.Settings
import com.kaspercito.makadimi.ui.navigation.destination.home.ListenTogetherDestination
import com.kaspercito.makadimi.ui.navigation.destination.home.NotificationDestination
import com.kaspercito.makadimi.ui.navigation.destination.home.SettingsDestination
import com.kaspercito.makadimi.ui.navigation.destination.library.LibraryDestination
import com.kaspercito.makadimi.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.kaspercito.makadimi.ui.navigation.destination.list.LocalPlaylistDestination
import com.kaspercito.makadimi.ui.navigation.destination.home.RecentlySongsDestination
import com.kaspercito.makadimi.ui.screen.library.LibraryDynamicPlaylistType
import com.kaspercito.makadimi.ui.theme.LocalIsDarkTheme
import com.kaspercito.makadimi.ui.theme.ReferenceIce
import com.kaspercito.makadimi.ui.theme.ReferenceLilac
import com.kaspercito.makadimi.ui.theme.ReferenceMuted
import com.kaspercito.makadimi.ui.theme.ReferenceNavy
import com.kaspercito.makadimi.ui.theme.ReferencePanel
import com.kaspercito.makadimi.ui.theme.ReferenceStroke
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject

@Composable
internal fun HomeTopAppBar(navController: NavController, accountName: String?, accountAvatar: String?) {
    val dark = LocalIsDarkTheme.current
    val colors = MaterialTheme.colorScheme
    val accent = if (dark) ReferenceIce else colors.primary
    val secondAccent = if (dark) ReferenceLilac else colors.secondary
    val text = if (dark) Color.White else colors.onBackground
    val stroke = if (dark) ReferenceStroke.copy(alpha = 0.72f) else colors.outline
    val hour = remember { now().time.hour }
    val greeting = stringResource(
        when (hour) {
            in 6..12 -> Res.string.good_morning
            in 13..17 -> Res.string.good_afternoon
            in 18..23 -> Res.string.good_evening
            else -> Res.string.good_night
        },
    )
    Column(
        Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.weight(0.43f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Image(painterResource(Res.drawable.app_icon), null, modifier = Modifier.size(28.dp).clip(RoundedCornerShape(7.dp)))
                Text(
                    "MaKaDiMi",
                    style = TextStyle(brush = Brush.horizontalGradient(listOf(accent, secondAccent)), fontSize = 19.sp, fontWeight = FontWeight.Bold),
                )
            }
            LocalProfileButton(navController) { open ->
                Row(
                    Modifier.weight(0.57f).clip(RoundedCornerShape(10.dp)).clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(Res.string.local_profile),
                        onClick = open,
                    ).heightIn(min = 44.dp).padding(horizontal = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (accountName.orEmpty().isNotBlank()) {
                        Text(
                            accountName.orEmpty(),
                            modifier = Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (dark) ReferenceMuted else colors.onSurfaceVariant,
                        )
                    }
                    if (accountAvatar.orEmpty().isNotBlank()) {
                        AsyncImage(accountAvatar, null, modifier = Modifier.size(26.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                    } else {
                        Icon(MaKaDiMiIcons.Groups, stringResource(Res.string.local_profile), tint = accent, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val compact = maxWidth / LocalDensity.current.fontScale < 312.dp
            val actionSize = if (maxWidth < 250.dp) 36.dp else 42.dp
            val actions: @Composable () -> Unit = {
                Surface(shape = CircleShape, color = Color.Transparent, border = BorderStroke(1.dp, stroke)) {
                    Row(Modifier.padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        HomeHeaderAction(MaKaDiMiIcons.Notifications, stringResource(Res.string.notification), text, actionSize) {
                            navController.navigate(NotificationDestination)
                        }
                        HomeHeaderAction(MaKaDiMiIcons.History, stringResource(Res.string.home_history), text, actionSize) {
                            navController.navigate(RecentlySongsDestination)
                        }
                        ListenTogetherIconButton(Modifier.size(actionSize), tint = text) {
                            navController.navigate(ListenTogetherDestination)
                        }
                        CatalogButton(modifier = Modifier.size(actionSize), tint = accent)
                        HomeHeaderAction(MaKaDiMiIcons.Settings, stringResource(Res.string.settings), text, actionSize) {
                            navController.navigate(SettingsDestination)
                        }
                    }
                }
            }
            val title: @Composable (Modifier) -> Unit = { modifier ->
                Text(greeting, modifier, color = text, fontSize = if (compact || maxWidth >= 390.dp) 26.sp else 22.sp,
                    lineHeight = 28.sp, fontWeight = FontWeight.Bold)
            }
            if (compact) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    title(Modifier)
                    actions()
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    title(Modifier.weight(1f))
                    actions()
                }
            }
        }
        HorizontalDivider(color = stroke.copy(alpha = 0.58f))
    }
}

@Composable
private fun HomeHeaderAction(icon: ImageVector, label: String, tint: Color, size: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    IconButton(onClick, modifier = Modifier.size(size)) { Icon(icon, label, tint = tint) }
}

@Composable
internal fun HomeMoodChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val dark = LocalIsDarkTheme.current
    val colors = MaterialTheme.colorScheme
    val background = if (dark) ReferenceIce else colors.primary
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text, Modifier.padding(horizontal = 4.dp), maxLines = 1,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Color.Transparent,
            labelColor = if (dark) Color.White else colors.onSurface,
            selectedContainerColor = background,
            selectedLabelColor = if (dark) ReferenceNavy else colors.onPrimary,
        ),
        border = BorderStroke(1.dp, if (selected) background else if (dark) ReferenceStroke else colors.outline),
    )
}

@Composable
internal fun HomeQuickAccess(navController: NavController) {
    val dark = LocalIsDarkTheme.current
    val colors = MaterialTheme.colorScheme
    val accent = if (dark) ReferenceIce else colors.primary
    val stroke = if (dark) ReferenceStroke.copy(alpha = 0.73f) else colors.outlineVariant
    val items = listOf(
        Triple(MaKaDiMiIcons.FavoriteBorder, stringResource(Res.string.favorite), LibraryDynamicPlaylistType.Favorite),
        Triple(MaKaDiMiIcons.DownloadForOffline, stringResource(Res.string.downloaded), LibraryDynamicPlaylistType.Downloaded),
        Triple(MaKaDiMiIcons.GraphicEq, stringResource(Res.string.most_played), LibraryDynamicPlaylistType.MostPlayed),
        Triple(MaKaDiMiIcons.History, stringResource(Res.string.home_history), null),
    )
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth / LocalDensity.current.fontScale < 235.dp) 1 else 2
        val tileHeight = with(LocalDensity.current) { 36.sp.toDp() } + 18.dp
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    row.forEach { (icon, label, destination) ->
                        Surface(
                            modifier = Modifier.weight(1f).height(tileHeight),
                            shape = RoundedCornerShape(10.dp),
                            color = if (dark) ReferencePanel else colors.surfaceContainer,
                            border = BorderStroke(1.dp, stroke),
                            onClick = {
                                if (destination == null) navController.navigate(RecentlySongsDestination)
                                else navController.navigate(LibraryDynamicPlaylistDestination(type = destination.toStringParams()))
                            },
                        ) {
                            Row(
                                Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                Icon(icon, null, tint = accent, modifier = Modifier.size(25.dp))
                                Box(Modifier.width(1.dp).height(25.dp).background(stroke))
                                Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeLibraryShelf(navController: NavController) {
    val repository: LocalPlaylistRepository = koinInject()
    val playlists by remember(repository) { repository.getAllLocalPlaylists() }.collectAsStateWithLifecycle(emptyList())
    if (playlists.isEmpty()) return
    val dark = LocalIsDarkTheme.current
    val colors = MaterialTheme.colorScheme
    val accent = if (dark) ReferenceLilac else colors.primary
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.your_playlists), modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                stringResource(Res.string.home_library_all),
                color = accent,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button) {
                    navController.navigate(LibraryDestination) { launchSingleTop = true }
                }.padding(horizontal = 4.dp, vertical = 12.dp),
            )
        }
        if (playlists.isNotEmpty()) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val columns = if (maxWidth < 290.dp) 3 else 4
                val tileWidth = minOf(124.dp, (maxWidth - 8.dp * (columns - 1)) / columns)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(playlists, key = { it.id }) { playlist ->
                        Column(
                            Modifier.width(tileWidth).clip(RoundedCornerShape(7.dp)).clickable(role = Role.Button) {
                                navController.navigate(LocalPlaylistDestination(playlist.id))
                            },
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Box(
                                Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(7.dp))
                                    .background(if (dark) ReferencePanel else colors.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(MaKaDiMiIcons.LibraryMusic, null, tint = accent, modifier = Modifier.size(26.dp))
                                if (!playlist.thumbnail.isNullOrBlank()) {
                                    AsyncImage(playlist.thumbnail, null, modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                                }
                            }
                            Text(playlist.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(stringResource(Res.string.spotify_tracks_count, playlist.tracks.orEmpty().size),
                                color = if (dark) ReferenceMuted else colors.onSurfaceVariant,
                                style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
