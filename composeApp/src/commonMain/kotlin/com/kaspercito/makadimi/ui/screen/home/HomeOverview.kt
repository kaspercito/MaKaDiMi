package com.kaspercito.makadimi.ui.screen.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.graphicsLayer
import com.kaspercito.makadimi.ui.theme.rememberSeasonalEntrance
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import com.kaspercito.makadimi.ui.theme.LocalSeasonDate
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.drawWithCache
import com.kaspercito.makadimi.ui.screen.home.wrapped.WrappedSeasonCard
import com.kaspercito.makadimi.ui.theme.LocalDoomsday
import com.kaspercito.makadimi.ui.theme.LocalChristmas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.kaspercito.makadimi.ui.component.profileDisplayName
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
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject

@Composable
internal fun HomeTopAppBar(navController: NavController, accountName: String?, accountAvatar: String?) {
    val doomsday = LocalDoomsday.current
    val dark = LocalIsDarkTheme.current
    val colors = MaterialTheme.colorScheme
    val accent = colors.primary
    val secondAccent = colors.secondary
    val text = if (dark) Color.White else colors.onBackground
    val stroke = if (dark) colors.outline.copy(alpha = 0.72f) else colors.outline
    val festive = LocalChristmas.current
    val logoEntrance = rememberSeasonalEntrance(doomsday, festive)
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
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(painterResource(Res.drawable.makadimi_desktop_icon), null, modifier = Modifier.size(38.dp).graphicsLayer {
                    val entry = logoEntrance.value
                    rotationZ = -12f * (1f - entry)
                    scaleX = 0.82f + 0.18f * entry
                    scaleY = scaleX
                })
                Column(Modifier.weight(1f)) {
                    Text(greeting, color = text, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val name = accountName?.takeIf { it.isNotBlank() }?.let(::profileDisplayName)
                    Text(
                        listOfNotNull(name, "Doomsday".takeIf { doomsday }).joinToString(" · ").ifEmpty { "MaKaDiMi" },
                        color = if (doomsday) accent else colors.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            LocalProfileButton(navController, accountName = accountName) { open ->
                Box(
                    Modifier.size(48.dp).clip(CircleShape).clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(Res.string.local_profile),
                        onClick = open,
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).background(colors.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (accountName.isNullOrBlank()) {
                            Icon(MaKaDiMiIcons.Groups, null, tint = accent, modifier = Modifier.size(18.dp))
                        } else {
                            Text(accountName.trim().take(1).uppercase(), color = accent,
                                style = MaterialTheme.typography.labelLarge)
                        }
                        if (!accountAvatar.isNullOrBlank()) {
                            AsyncImage(accountAvatar, null, modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                        }
                    }
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val compact = maxWidth / LocalDensity.current.fontScale < 402.dp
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
            actions()
        }
        if (festive && com.kaspercito.makadimi.ui.theme.LocalDecorations.current != "off") {
            val day = LocalSeasonDate.current
            val openMix = remember { mutableStateOf(false) }
            val badge = when {
                day.month != kotlinx.datetime.Month.DECEMBER -> stringResource(Res.string.daily_pick)
                day.day < 24 -> stringResource(Res.string.season_count, 25 - day.day)
                day.day == 24 -> stringResource(Res.string.season_eve)
                day.day == 25 -> stringResource(Res.string.season_merry)
                else -> stringResource(Res.string.daily_pick)
            }
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClickLabel = stringResource(Res.string.daily_pick)) { openMix.value = true }
                .background(Color(0xFF101831)), contentAlignment = Alignment.CenterStart) {
                HolidayLights(colors.primary)
                Text(badge + "  ›", color = Color.White, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp).clip(CircleShape)
                        .background(Color(0xEC111E35)).padding(horizontal = 12.dp, vertical = 6.dp))
            }
            if (openMix.value) ListeningStudio({ openMix.value = false }, 3)
        } else if (doomsday) {
            Canvas(Modifier.fillMaxWidth().height(10.dp)) {
                val step = 12.dp.toPx()
                var x = 0f
                while (x < size.width) {
                    drawLine(accent.copy(alpha = 0.6f), androidx.compose.ui.geometry.Offset(x, size.height), androidx.compose.ui.geometry.Offset(x + step / 2, 0f), 2.dp.toPx())
                    x += step
                }
            }
        } else {
            HorizontalDivider(color = stroke.copy(alpha = 0.58f))
        }
        WrappedSeasonCard(navController)
    }
}

@Composable
private fun HolidayLights(mint: Color) {
    val snow = Color(0xFFDFF4FF)
    val amber = Color(0xFFFFD381)
    val bulbs = remember { listOf(amber, Color(0xFF8EE4FF), Color(0xFF83FFCA), Color(0xFFFF9186)) }
    Spacer(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(12.dp)).drawWithCache {
        val w = size.width
        val h = size.height
        val sky = Brush.linearGradient(listOf(Color(0xFF101831), Color(0xFF183B59), Color(0xFF172442)))
        val glow = Brush.radialGradient(listOf(mint.copy(alpha = .38f), Color.Transparent),
            center = Offset(w*.62f, h*1.3f), radius = h*2.1f)
        val ridge = Path().apply {
            moveTo(0f, h*.88f)
            quadraticTo(w*.22f, h*.42f, w*.48f, h*.93f)
            quadraticTo(w*.77f, h*.55f, w, h*.82f)
            lineTo(w,h)
            lineTo(0f,h)
            close()
        }
        val forest = Path().apply {
            val count = (w / 12.dp.toPx()).toInt().coerceIn(10, 90)
            repeat(count) { i ->
                val x = i * w / count
                val height = h * (.22f + ((i * 17) % 11) * .038f)
                repeat(3) { branch ->
                    val half = height * (.18f + .055f * branch)
                    val top = h - height + branch * height * .22f
                    moveTo(x, top)
                    lineTo(x - half, top + height * .54f)
                    lineTo(x + half, top + height * .54f)
                    close()
                }
            }
        }
        val groups = (w / 115.dp.toPx()).toInt().coerceIn(2, 9)
        val width = w / groups
        val cord = Path().apply {
            moveTo(0f, 0f)
            repeat(groups) { n -> quadraticTo((n + .5f) * width, h*.58f, (n + 1) * width, 0f) }
        }
        val wire = Stroke(1.dp.toPx())
        val moon = Offset(w*.79f, h*.54f)
        val stars = List(40) { i -> Offset(w*((i*37)%101)/101f, h*((i*23)%47)/65f) }
        onDrawBehind {
            drawRect(sky)
            drawRect(glow)
            stars.forEach { drawCircle(snow.copy(alpha = .7f), .65.dp.toPx(), it) }
            drawCircle(amber.copy(alpha = .12f), h*.27f, moon)
            drawCircle(amber, h*.16f, moon)
            drawPath(ridge, snow.copy(alpha = .65f))
            drawPath(forest, Color(0xFF08192B))
            drawPath(cord, snow.copy(alpha = .50f), style = wire)
            repeat(groups * 5) { index ->
                val f = (index % 5 + .5f) / 5f
                val center = Offset((index + .5f) * width / 5f, 1.16f * f * (1f-f) * h + 1.dp.toPx())
                val tint = bulbs[index % bulbs.size]
                drawCircle(tint.copy(alpha = .17f), 5.dp.toPx(), center)
                drawCircle(tint, 2.2.dp.toPx(), center)
                drawCircle(Color.White, .8.dp.toPx(), center - Offset(.5.dp.toPx(), .5.dp.toPx()))
            }
        }
    })
}

@Composable
private fun HomeHeaderAction(icon: ImageVector, label: String, tint: Color, size: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    IconButton(onClick, modifier = Modifier.size(size)) { Icon(icon, label, tint = tint) }
}

@Composable
internal fun HomeMoodChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val dark = LocalIsDarkTheme.current
    val colors = MaterialTheme.colorScheme
    val background = colors.primary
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
            selectedLabelColor = colors.onPrimary,
        ),
        border = BorderStroke(1.dp, if (selected) background else colors.outline),
    )
}

@Composable
internal fun HomeQuickAccess(navController: NavController) {
    val doomsday = LocalDoomsday.current
    val dark = LocalIsDarkTheme.current
    val colors = MaterialTheme.colorScheme
    val accent = colors.primary
    val stroke = if (dark) colors.outline.copy(alpha = 0.73f) else colors.outlineVariant
    val items = listOf(
        Triple(MaKaDiMiIcons.FavoriteBorder, stringResource(Res.string.favorite), LibraryDynamicPlaylistType.Favorite),
        Triple(MaKaDiMiIcons.DownloadForOffline, stringResource(Res.string.downloaded), LibraryDynamicPlaylistType.Downloaded),
        Triple(MaKaDiMiIcons.GraphicEq, stringResource(Res.string.most_played), LibraryDynamicPlaylistType.MostPlayed),
        Triple(MaKaDiMiIcons.History, stringResource(Res.string.home_history), null),
    )
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth / LocalDensity.current.fontScale < 235.dp) 1 else 2
        val festive = LocalChristmas.current
        val tileHeight = with(LocalDensity.current) { 40.sp.toDp() } + 18.dp
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    row.forEach { (icon, label, destination) ->
                        Surface(
                            modifier = Modifier.weight(1f).height(tileHeight),
                            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 12.dp, bottomEnd = 22.dp, bottomStart = 12.dp),
                            color = if (doomsday) colors.surfaceContainerHigh else colors.surface,
                            border = BorderStroke(1.dp, accent.copy(alpha = if (dark) .26f else .55f)),
                            onClick = {
                                if (destination == null) navController.navigate(RecentlySongsDestination)
                                else navController.navigate(LibraryDynamicPlaylistDestination(type = destination.toStringParams()))
                            },
                        ) {
                            Row(
                                Modifier.then(Modifier.background(Brush.horizontalGradient(
                                    listOf(accent.copy(alpha = .13f), Color.Transparent, colors.tertiary.copy(alpha = .045f)),
                                ))).padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                if (festive) {
                                    Box(Modifier.size(32.dp).background(accent.copy(alpha = .16f), CircleShape), contentAlignment = Alignment.Center) {
                                        Icon(icon, null, tint = accent, modifier = Modifier.size(19.dp))
                                    }
                                } else if (doomsday) {
                                    Box(Modifier.size(34.dp).background(accent.copy(alpha = 0.14f), RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
                                        Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
                                    }
                                } else {
                                    Icon(icon, null, tint = accent, modifier = Modifier.size(25.dp))
                                }
                                if (!festive) Box(Modifier.width(1.dp).height(25.dp).background(stroke))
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
    val colors = MaterialTheme.colorScheme
    val accent = colors.secondary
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
                                    .background(colors.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(MaKaDiMiIcons.LibraryMusic, null, tint = accent, modifier = Modifier.size(26.dp))
                                if (!playlist.thumbnail.isNullOrBlank()) {
                                    AsyncImage(playlist.thumbnail, null, modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                                }
                            }
                            Text(playlist.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(stringResource(Res.string.spotify_tracks_count, playlist.tracks.orEmpty().size),
                                color = colors.onSurfaceVariant,
                                style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
