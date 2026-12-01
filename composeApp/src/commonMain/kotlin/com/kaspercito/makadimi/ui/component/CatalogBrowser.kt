package com.kaspercito.makadimi.ui.component

import androidx.compose.foundation.clickable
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
import com.kaspercito.makadimi.ui.icon.LibraryMusic
import com.kaspercito.makadimi.ui.icon.MaKaDiMiIcons
import com.kaspercito.makadimi.ui.theme.glassPanel
import com.kaspercito.makadimi.viewModel.SharedViewModel
import kotlinx.coroutines.delay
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
    val shape = MaterialTheme.shapes.large
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            .clip(shape).glassPanel(shape).clickable(onClick = openPlayer).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(Res.string.catalog_now_playing), style = MaterialTheme.typography.labelLarge)
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            metadata.artist?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        AsyncImage(
            model = metadata.artworkUri,
            contentDescription = null,
            modifier = Modifier.size(88.dp).clip(MaterialTheme.shapes.medium),
        )
    }
}

@Composable
internal fun CatalogButton(initialText: String = "") {
    var open by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var scope by rememberSaveable { mutableStateOf(CatalogScope.All) }
    var order by rememberSaveable { mutableStateOf(CatalogOrder.Recent) }
    IconButton(onClick = {
        if (initialText.isNotBlank()) query = initialText.take(160)
        open = true
    }) {
        Icon(MaKaDiMiIcons.LibraryMusic, stringResource(Res.string.catalog_title))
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
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(160); limit = PageSize; failed = false },
                    label = { Text(stringResource(Res.string.catalog_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CatalogScope.entries.forEach { option ->
                        val label = when (option) {
                            CatalogScope.All -> Res.string.catalog_all
                            CatalogScope.Favorites -> Res.string.catalog_favorites
                            CatalogScope.Downloads -> Res.string.catalog_downloads
                            CatalogScope.Unplayed -> Res.string.catalog_unplayed
                        }
                        FilterChip(scope == option, {
                            scope = option
                            limit = PageSize
                            failed = false
                        }, { Text(stringResource(label)) })
                    }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CatalogOrder.entries.forEach { option ->
                        val label = when (option) {
                            CatalogOrder.Recent -> Res.string.catalog_recent
                            CatalogOrder.TitleAscending -> Res.string.catalog_az
                            CatalogOrder.TitleDescending -> Res.string.catalog_za
                            CatalogOrder.ListeningTime -> Res.string.catalog_listening
                        }
                        FilterChip(order == option, {
                            order = option
                            limit = PageSize
                            failed = false
                        }, { Text(stringResource(label)) })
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
