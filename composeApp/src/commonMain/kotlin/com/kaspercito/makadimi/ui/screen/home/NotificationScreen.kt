package com.kaspercito.makadimi.ui.screen.home

import com.kaspercito.makadimi.ui.theme.LeafShapeSmall
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Badge
import com.kaspercito.makadimi.ui.component.MusicTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.kaspercito.domain.data.entities.NotificationEntity
import com.kaspercito.makadimi.extension.barBlurStyle
import com.kaspercito.makadimi.extension.formatTimeAgo
import com.kaspercito.makadimi.ui.component.AmbientThemeGlow
import com.kaspercito.makadimi.ui.component.CenterLoadingBox
import com.kaspercito.makadimi.ui.component.EndOfPage
import com.kaspercito.makadimi.ui.component.RippleIconButton
import com.kaspercito.makadimi.ui.component.rememberHolderPainter
import com.kaspercito.makadimi.ui.icon.ArrowBackIosNew
import com.kaspercito.makadimi.ui.icon.RssFeed
import com.kaspercito.makadimi.ui.icon.MaKaDiMiIcons
import com.kaspercito.makadimi.ui.navigation.destination.list.AlbumDestination
import com.kaspercito.makadimi.ui.navigation.destination.list.ArtistDestination
import com.kaspercito.makadimi.ui.theme.typo
import com.kaspercito.makadimi.viewModel.NotificationViewModel
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import makadimi.composeapp.generated.resources.Res
import makadimi.composeapp.generated.resources.album
import makadimi.composeapp.generated.resources.new_release
import makadimi.composeapp.generated.resources.no_notification
import makadimi.composeapp.generated.resources.notification
import makadimi.composeapp.generated.resources.singles
import makadimi.composeapp.generated.resources.notification_all_releases
import makadimi.composeapp.generated.resources.notification_unread
import makadimi.composeapp.generated.resources.notification_mark_all_read
import makadimi.composeapp.generated.resources.notification_no_unread

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    navController: NavController,
    viewModel: NotificationViewModel = koinViewModel(),
) {
    val listNotification by viewModel.listNotification.collectAsStateWithLifecycle()
    val readThrough by viewModel.readThrough.collectAsStateWithLifecycle()
    var unreadOnly by rememberSaveable { mutableStateOf(false) }
    val unreadCount = remember(listNotification, readThrough) {
        listNotification.orEmpty().count { it.id > readThrough }
    }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val hazeState = rememberHazeState()
    var topAppBarHeight by remember { mutableStateOf(0.dp) }
    // Home's rule: transparent only while pixel-0 is on screen; the frost itself stays light.
    val isAtTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 }
    }

    // Home-family ambient ground — scrolls away with the list (see SettingScreen's note on the
    // draw-phase translation). Tinted with the app's primary, as Settings is.
    AmbientThemeGlow(
        tint = MaterialTheme.colorScheme.primary,
        modifier =
            Modifier.graphicsLayer {
                translationY =
                    if (listState.firstVisibleItemIndex == 0) {
                        -listState.firstVisibleItemScrollOffset.toFloat()
                    } else {
                        -size.height
                    }
            },
    )
    Box(Modifier.fillMaxSize().hazeSource(hazeState)) {
        Crossfade(targetState = listNotification) {
            if (it == null) {
                Box(
                    Modifier.fillMaxSize(),
                ) {
                    CenterLoadingBox(modifier = Modifier.align(Alignment.Center))
                }
            } else if (it.isNotEmpty()) {
                // contentPadding, not Modifier.padding: the bar floats now, and the list has to
                // slide UNDER it for the frost to have anything to frost.
                LazyColumn(
                    state = listState,
                    contentPadding =
                        PaddingValues(
                            start = 15.dp,
                            end = 15.dp,
                            top = topAppBarHeight + 15.dp,
                            bottom = 15.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item(key = "notification_filters") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            com.kaspercito.makadimi.ui.component.Chip(
                                isSelected = !unreadOnly, text = stringResource(Res.string.notification_all_releases),
                            ) { unreadOnly = false }
                            com.kaspercito.makadimi.ui.component.Chip(
                                isSelected = unreadOnly, text = stringResource(Res.string.notification_unread, unreadCount),
                            ) { unreadOnly = true }
                        }
                    }
                    val visible = if (unreadOnly) it.filter { entry -> entry.id > readThrough } else it
                    items(visible, key = { it.id }) { notification ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (notification.id > readThrough) {
                                Badge { Text(stringResource(Res.string.new_release)) }
                            }
                            NotificationItem(notification = notification, navController = navController)
                        }
                    }
                    if (visible.isEmpty()) {
                        item(key = "no_unread_releases") {
                            Text(stringResource(Res.string.notification_no_unread), Modifier.padding(vertical = 16.dp))
                        }
                    }
                    item {
                        EndOfPage()
                    }
                }
            } else {
                Box(
                    Modifier.fillMaxSize(),
                ) {
                    Text(
                        text = stringResource(Res.string.no_notification),
                        style = typo().titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
    }
    // The bar FLOATS over the list, Home style. It used to sit in-flow above the list, so once the
    // glow scrolled away the transparent bar stood over nothing but the black window — which is
    // exactly what "not transparent at all" looks like. Floating gives the list something to slide
    // under and the frost something to frost.
    val barTint = MaterialTheme.colorScheme.background
    AnimatedContent(
        targetState = isAtTop,
        transitionSpec = {
            fadeIn(tween(300)).togetherWith(fadeOut(tween(300)))
        },
    ) { atTop ->
        Column(
            Modifier
                .then(
                    if (atTop) {
                        Modifier
                    } else {
                        // AlbumScreen's bar recipe, thinned to 0.3 — see SettingScreen.
                        Modifier.hazeBlur(HazeInput.Sources(hazeState), barBlurStyle(barTint, 0.3f))
                    },
                ).onGloballyPositioned { coordinates ->
                    topAppBarHeight = with(density) { coordinates.size.height.toDp() }
                },
        ) {
            MusicTopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.notification),
                        style = typo().headlineMedium,
                    )
                },
                navigationIcon = {
                    RippleIconButton(
                        imageVector = MaKaDiMiIcons.ArrowBackIosNew,
                        tint = MaterialTheme.colorScheme.onSurface,
                    ) {
                        navController.navigateUp()
                    }
                },
                actions = {
                    if (unreadCount > 0) {
                        TextButton(onClick = viewModel::markAllRead) {
                            Text(stringResource(Res.string.notification_mark_all_read))
                        }
                    }
                },
                // Transparent, or the default surface container paints an opaque strip over the
                // very top of AmbientThemeGlow — the one part of it that actually carries colour.
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                    ),
            )
        }
    }
}

@Composable
fun NotificationItem(
    notification: NotificationEntity,
    navController: NavController,
) {
    if (notification.type == NotificationEntity.TYPE_BLOG) {
        BlogNotificationItem(notification)
        return
    }
    Box(
        modifier =
            Modifier
                .padding(5.dp)
                .fillMaxWidth(),
    ) {
        Column {
            Row(
                Modifier.clickable {
                    navController.navigate(
                        ArtistDestination(
                            channelId = notification.channelId,
                        ),
                    )
                },
            ) {
                val thumb = notification.thumbnail
                AsyncImage(
                    model =
                        ImageRequest
                            .Builder(LocalPlatformContext.current)
                            .data(thumb)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .diskCacheKey(thumb)
                            .crossfade(true)
                            .build(),
                    placeholder = rememberHolderPainter(),
                    error = rememberHolderPainter(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .align(Alignment.CenterVertically)
                            .size(50.dp)
                            .clip(
                                CircleShape,
                            ),
                )
                Spacer(modifier = Modifier.padding(5.dp))
                Column {
                    Text(text = stringResource(Res.string.new_release), style = typo().titleSmall)
                    Spacer(modifier = Modifier.padding(3.dp))
                    Text(text = notification.name, style = typo().headlineMedium)
                }
            }
            LazyRow(
                Modifier.padding(top = 15.dp),
            ) {
                items(notification.single) { single ->
                    ItemAlbumNotification(
                        isAlbum = false,
                        browseId = single["browseId"] ?: "",
                        title = single["title"] ?: "",
                        thumbnail = single["thumbnails"],
                        navController,
                    )
                }
                items(notification.album) { album ->
                    ItemAlbumNotification(
                        isAlbum = true,
                        browseId = album["browseId"] ?: "",
                        title = album["title"] ?: "",
                        thumbnail = album["thumbnails"],
                        navController = navController,
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
        Text(
            text = notification.time.formatTimeAgo(),
            style = typo().titleSmall,
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 15.dp),
        )
    }
}

@Composable
fun BlogNotificationItem(notification: NotificationEntity) {
    val uriHandler = LocalUriHandler.current
    val link = notification.link
    Box(
        modifier =
            Modifier
                .padding(5.dp)
                .fillMaxWidth(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(enabled = !link.isNullOrEmpty()) {
                    link?.let { uriHandler.openUri(it) }
                },
        ) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.Top)
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MaKaDiMiIcons.RssFeed,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(Modifier.padding(end = 56.dp)) {
                Text(text = "New blog post", style = typo().titleSmall)
                Spacer(modifier = Modifier.height(3.dp))
                Text(text = notification.name, style = typo().titleMedium)
                notification.description?.takeIf { it.isNotBlank() }?.let { desc ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = desc,
                        style = typo().bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Text(
            text = notification.time.formatTimeAgo(),
            style = typo().titleSmall,
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 15.dp),
        )
    }
}

@Composable
fun ItemAlbumNotification(
    isAlbum: Boolean,
    browseId: String,
    title: String,
    thumbnail: String?,
    navController: NavController,
) {
    Box(
        modifier =
            Modifier
                .clickable {
                    navController.navigate(
                        AlbumDestination(
                            browseId = browseId,
                        ),
                    )
                },
    ) {
        Column(
            Modifier.padding(5.dp),
        ) {
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(thumbnail)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .diskCacheKey(thumbnail)
                        .crossfade(true)
                        .build(),
                placeholder = rememberHolderPainter(),
                error = rememberHolderPainter(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(150.dp)
                        .clip(
                            LeafShapeSmall,
                        ),
            )
            Text(
                text = title,
                style = typo().titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier =
                    Modifier
                        .width(150.dp)
                        .wrapContentHeight(align = Alignment.CenterVertically)
                        .padding(top = 10.dp)
                        .basicMarquee(
                            iterations = Int.MAX_VALUE,
                            animationMode = MarqueeAnimationMode.Immediately,
                        ).focusable(),
            )
            Text(
                text = if (isAlbum) stringResource(Res.string.album) else stringResource(Res.string.singles),
                style = typo().bodySmall,
                maxLines = 1,
                modifier =
                    Modifier
                        .width(150.dp)
                        .wrapContentHeight(align = Alignment.CenterVertically)
                        .padding(top = 10.dp)
                        .basicMarquee(
                            iterations = Int.MAX_VALUE,
                            animationMode = MarqueeAnimationMode.Immediately,
                        ).focusable(),
            )
        }
    }
}
