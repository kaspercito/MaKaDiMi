@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.kaspercito.makadimi.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kaspercito.common.Config
import com.kaspercito.domain.data.entities.SongEntity
import com.kaspercito.domain.manager.DataStoreManager
import com.kaspercito.domain.mediaservice.handler.PlaylistType
import com.kaspercito.domain.mediaservice.handler.QueueData
import com.kaspercito.domain.repository.SongRepository
import com.kaspercito.domain.utils.*
import com.kaspercito.makadimi.ui.icon.Tune
import com.kaspercito.makadimi.ui.icon.LibraryMusic
import com.kaspercito.makadimi.ui.icon.GraphicEq
import com.kaspercito.makadimi.ui.icon.MaKaDiMiIcons
import com.kaspercito.makadimi.extension.formatDuration
import com.kaspercito.makadimi.extension.lengthLabel
import com.kaspercito.makadimi.ui.theme.LocalIsDarkTheme
import com.kaspercito.makadimi.viewModel.SharedViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.catch
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private const val PageSize = 40

@Composable
internal fun HomeListeningCard(openPlayer: () -> Unit) {
    val player: SharedViewModel = koinInject()
    val now by player.nowPlayingState.collectAsStateWithLifecycle()
    val metadata = now?.mediaItem?.metadata ?: return
    val title = metadata.title?.takeIf(String::isNotBlank) ?: return
    val dark = LocalIsDarkTheme.current
    val colors = MaterialTheme.colorScheme
    val accent = colors.primary
    val muted = colors.onSurfaceVariant
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp)
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
        shape = shape,
        color = colors.surface,
        border = BorderStroke(1.dp, if (dark) colors.outline.copy(alpha = 0.32f) else colors.outlineVariant),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = openPlayer).padding(10.dp)) {
            val coverSize = minOf(116.dp, maxWidth * 0.29f)
            val showEqualizer = maxWidth >= 260.dp
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(coverSize).clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                        .background(colors.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(MaKaDiMiIcons.LibraryMusic, null, tint = accent)
                    AsyncImage(metadata.artworkUri, null, modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(Res.string.catalog_now_playing), color = colors.secondary,
                        style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (showEqualizer) Icon(MaKaDiMiIcons.GraphicEq, null, tint = accent, modifier = Modifier.size(25.dp))
                    }
                    metadata.artist?.takeIf { it.isNotBlank() }?.let {
                        Text(it, color = muted, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    HomeListeningProgress(player, accent, muted)
                }
            }
        }
    }
}

@Composable
private fun HomeListeningProgress(player: SharedViewModel, accent: Color, muted: Color) {
    val timeline by player.timeline.collectAsStateWithLifecycle()
    if (timeline.isLive) {
        Text(timeline.lengthLabel(), color = accent, style = MaterialTheme.typography.labelMedium)
        return
    }
    if (timeline.total <= 0L) return
    val fraction = (timeline.current.toDouble() / timeline.total).coerceIn(0.0, 1.0).toFloat()
    Spacer(Modifier.height(2.dp))
    Canvas(Modifier.fillMaxWidth().height(12.dp)) {
        val inset = minOf(4.dp.toPx(), size.width / 2)
        val start = Offset(inset, center.y)
        val end = Offset(size.width - inset, center.y)
        val head = Offset(start.x + (end.x - start.x) * fraction, center.y)
        drawLine(muted.copy(alpha = 0.28f), start, end, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        if (fraction > 0f) drawLine(accent, start, head, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(accent, radius = inset, center = head)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(formatDuration(timeline.current.coerceIn(0L, timeline.total)), color = muted, style = MaterialTheme.typography.labelMedium)
        Text(timeline.lengthLabel(), color = muted, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun CatalogButton(
    initialText: String = "",
    modifier: Modifier = Modifier,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var scope by rememberSaveable { mutableStateOf(CatalogScope.All) }
    var order by rememberSaveable { mutableStateOf(CatalogOrder.Recent) }
    IconButton(onClick = {
        if (initialText.isNotBlank()) query = initialText.take(160)
        open = true
    }, modifier = modifier) {
        Icon(MaKaDiMiIcons.LibraryMusic, stringResource(Res.string.catalog_title), tint = tint)
    }
    if (!open) return

    val store: DataStoreManager = koinInject()
    val ratings by store.songRatings.collectAsStateWithLifecycle(emptyMap())
    var ratingSong by remember { mutableStateOf<SongEntity?>(null) }
    val repository: SongRepository = koinInject()
    val player: SharedViewModel = koinInject()
    val title = stringResource(Res.string.catalog_title)
    var debounced by remember { mutableStateOf(query) }
    var limit by remember { mutableIntStateOf(PageSize) }
    var failed by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    LaunchedEffect(query) {
        delay(220)
        debounced = query
    }
    val filter = CatalogFilter(debounced, scope, order)
    val writer = rememberCoroutineScope()
    val viewKey = "studio_views_v1"
    val encoded by remember(store) { store.getString(viewKey) }.collectAsStateWithLifecycle(null)
    val views = remember(encoded) {
        encoded.orEmpty().lines().mapNotNull { line ->
            val p = line.split('|', limit = 3)
            if (p.size != 3) null else runCatching {
                CatalogFilter(p[2], CatalogScope.valueOf(p[0]), CatalogOrder.valueOf(p[1]))
            }.getOrNull()
        }.take(8)
    }
    val result = remember(filter, limit, retry) {
        repository.observeCatalog(filter, limit + 1).catch {
            failed = true
            emit(emptyList())
        }
    }
    val songs by result.collectAsStateWithLifecycle(initialValue = null)

    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MusicSearch(query, stringResource(Res.string.catalog_hint), Modifier.fillMaxWidth()) {
                    query = it.take(160)
                    limit = PageSize
                    failed = false
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MusicMenu(stringResource(Res.string.refine_filter), CatalogScope.entries.map { stringResource(it.labelResource()) },
                        scope.ordinal, {
                            scope = CatalogScope.entries[it]
                            limit = PageSize
                            failed = false
                        }, icon = MaKaDiMiIcons.Tune, compact = true)
                    MusicMenu(stringResource(Res.string.refine_order), CatalogOrder.entries.map { stringResource(it.labelResource()) },
                        order.ordinal, {
                            order = CatalogOrder.entries[it]
                            limit = PageSize
                            failed = false
                        }, compact = true)
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val selected = filter in views
                    TextButton(enabled = query == debounced && (selected || views.size < 8), onClick = {
                        val updated = if (selected) views - filter else listOf(filter) + views
                        writer.launch {
                            try {
                                store.putString(viewKey, updated.joinToString("\n") {
                                    it.scope.name + "|" + it.order.name + "|" + it.text.replace('\n', ' ').replace('\r', ' ')
                                })
                            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                            catch (_: Exception) { failed = true }
                        }
                    }) { Text(stringResource(if (selected) Res.string.studio_remove_view else Res.string.studio_save_view)) }
                    views.forEach { view ->
                        FilterChip(shape = androidx.compose.foundation.shape.CircleShape, selected = view == filter, onClick = {
                            query = view.text
                            scope = view.scope
                            order = view.order
                            limit = PageSize
                            failed = false
                        }, label = {
                            Text(listOf(view.text, stringResource(view.scope.labelResource()), stringResource(view.order.labelResource()))
                                .filter { it.isNotBlank() }.joinToString(" · "),
                                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 210.dp))
                        })
                    }
                }
                val rows = songs
                when {
                    failed -> TextButton(onClick = { failed = false; retry++ }) {
                        Text(stringResource(Res.string.catalog_retry))
                    }
                    rows == null || query != debounced -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    rows.isEmpty() -> Text(stringResource(Res.string.catalog_empty))
                    else -> LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        items(rows.take(limit), key = SongEntity::videoId) { song ->
                            ListItem(
                                trailingContent = {
                                    SongRatingButton(ratings[song.videoId]) { ratingSong = song }
                                },
                                headlineContent = { Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                supportingContent = song.artistName?.takeIf { it.isNotEmpty() }?.let { artists ->
                                    { Text(artists.joinToString(), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                },
                                modifier = Modifier.clickable {
                                    val track = song.toTrack()
                                    player.setQueueData(QueueData.Data(
                                        listTracks = arrayListOf(track),
                                        firstPlayedTrack = track,
                                        playlistId = "RDAMVM${track.videoId}",
                                        playlistName = title,
                                        playlistType = PlaylistType.RADIO,
                                        continuation = null,
                                    ))
                                    player.loadMediaItem(track, Config.SONG_CLICK)
                                    open = false
                                },
                            )
                        }
                        if (rows.size > limit) item {
                            TextButton(onClick = { limit += PageSize }) { Text(stringResource(Res.string.catalog_more)) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { open = false }) { Text(stringResource(Res.string.catalog_close)) }
        },
        dismissButton = {
            TextButton(onClick = {
                query = ""
                scope = CatalogScope.All
                order = CatalogOrder.Recent
                limit = PageSize
                failed = false
                retry++
            }) { Text(stringResource(Res.string.catalog_clear)) }
        },
    )
    ratingSong?.let { song ->
        SongRatingEditor(song, ratings[song.videoId]) { ratingSong = null }
    }

}

private fun CatalogScope.labelResource() = when (this) {
    CatalogScope.All -> Res.string.catalog_all
    CatalogScope.Favorites -> Res.string.catalog_favorites
    CatalogScope.Downloads -> Res.string.catalog_downloads
    CatalogScope.Unplayed -> Res.string.catalog_unplayed
    CatalogScope.OfflineNew -> Res.string.studio_fresh
    CatalogScope.OfflineLikes -> Res.string.studio_download_likes
    CatalogScope.OfflineReturn -> Res.string.shelf_revisit
    CatalogScope.OfflineSkipped -> Res.string.shelf_skip
    CatalogScope.OfflineTwins -> Res.string.shelf_dupes
    CatalogScope.OfflineMissingArt -> Res.string.shelf_covers
    CatalogScope.OfflineShort -> Res.string.shelf_short
    CatalogScope.Clean -> Res.string.studio_clean
    CatalogScope.ShortTracks -> Res.string.studio_short_music
    CatalogScope.LongTracks -> Res.string.studio_long_music
}

private fun CatalogOrder.labelResource() = when (this) {
    CatalogOrder.Recent -> Res.string.catalog_recent
    CatalogOrder.TitleAscending -> Res.string.catalog_az
    CatalogOrder.TitleDescending -> Res.string.catalog_za
    CatalogOrder.ListeningTime -> Res.string.studio_most
    CatalogOrder.Oldest -> Res.string.studio_old
    CatalogOrder.DurationAsc -> Res.string.studio_asc
    CatalogOrder.DurationDesc -> Res.string.studio_desc
    CatalogOrder.LeastPlayed -> Res.string.studio_least
}
