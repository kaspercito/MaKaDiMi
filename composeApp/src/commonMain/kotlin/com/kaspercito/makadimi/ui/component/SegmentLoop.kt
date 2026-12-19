package com.kaspercito.makadimi.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaspercito.makadimi.viewModel.SharedViewModel
import com.kaspercito.makadimi.viewModel.UIEvent
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.catch
import com.kaspercito.domain.utils.toTrack
import kotlinx.coroutines.launch
import com.kaspercito.domain.manager.DataStoreManager
import com.kaspercito.makadimi.expect.shareUrl
import com.kaspercito.makadimi.ui.icon.*
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private data class Segment(val id: String, val start: Long, val end: Long? = null)
private var pending by mutableStateOf<Segment?>(null)
private var segment by mutableStateOf<Segment?>(null)

@Composable
internal fun SegmentObserver(player: SharedViewModel) {
    val request = pending
    if (request != null) LaunchedEffect(request, player) {
        segment = null
        kotlinx.coroutines.withTimeoutOrNull(20_000L) {
            player.nowPlayingState.first { it?.mediaItem?.mediaId == request.id }
            val timeline = player.timeline.first { !it.loading && !it.isCrossfading && it.total > request.start }
            if (player.nowPlayingState.value?.mediaItem?.mediaId == request.id && !timeline.isLive) {
                player.onUIEvent(UIEvent.UpdateProgress(request.start * 100f / timeline.total))
                if (request.end != null && request.end < timeline.total) segment = request
            }
        }
        if (pending == request) pending = null
    }
    val selected = segment ?: return
    LaunchedEffect(selected, player) {
        player.nowPlayingState.collect { track ->
            if (track?.mediaItem?.mediaId != selected.id) segment = null
        }
    }
    val end = selected.end ?: return
    LaunchedEffect(selected, player, end) {
        var returning = false
        player.timeline.collect { t ->
            if (player.nowPlayingState.value?.mediaItem?.mediaId != selected.id ||
                t.isLive || t.isCrossfading || t.total < end
            ) {
                segment = null
            } else if (!t.loading && t.current < end) {
                returning = false
            } else if (!t.loading && !returning && t.current >= end) {
                returning = true
                player.onUIEvent(UIEvent.UpdateProgress(selected.start * 100f / t.total))
            }
        }
    }
}

internal fun positionLabel(ms: Long) = (ms / 60000).toString() + ":" + (ms / 1000 % 60).toString().padStart(2, '0')

@Composable
internal fun SegmentControls(player: SharedViewModel = koinInject()) {
    val track by player.nowPlayingState.collectAsStateWithLifecycle()
    val t by player.timeline.collectAsStateWithLifecycle()
    val id = track?.mediaItem?.mediaId?.takeIf { it.isNotBlank() } ?: return
    if (t.isLive || t.total <= 3_000L || t.isCrossfading) return
    val current = segment?.takeIf { it.id == id }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Text(stringResource(Res.string.studio_loop), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(Res.string.moment_help), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = current != null, onClick = { segment = Segment(id, t.current) },
                enabled = !t.loading && t.current in 0L..(t.total - 3000L),
                label = { Text("A  " + positionLabel(current?.start ?: t.current)) })
            FilterChip(selected = current?.end != null, onClick = { segment = current?.copy(end = t.current) },
                enabled = !t.loading && current != null && t.current >= current.start + 2000L && t.current < t.total - 500L,
                label = { Text("B  " + (current?.end?.let(::positionLabel) ?: "—")) })
            if (current != null) TextButton({ segment = null }) { Text(stringResource(Res.string.studio_clear)) }
        }
        key(id) {
            MomentList(player, id, current ?: Segment(id, t.current), t.total, !t.loading)
        }
    }
}

private val shareableId = Regex("[A-Za-z0-9_-]{11}")

internal fun decodeMoments(raw: String, total: Long): List<Pair<Long, Long?>> =
    raw.split(',').mapNotNull { token ->
        val start = token.substringBefore(':').toLongOrNull() ?: return@mapNotNull null
        if (start !in 0L until total) return@mapNotNull null
        val end = if (':' in token) token.substringAfter(':').toLongOrNull() ?: return@mapNotNull null else null
        if (end != null && (end >= total - 500L || end - start < 2000L)) return@mapNotNull null
        start to end
    }.distinct().sortedBy { it.first }.take(12)

@Composable
private fun MomentList(
    player: SharedViewModel, id: String, point: Segment, total: Long, enabled: Boolean,
    settings: DataStoreManager = koinInject(),
) {
    val key = "music_moments_v1_$id"
    val scope = rememberCoroutineScope()
    val raw by remember(key) { settings.getString(key).map { it.orEmpty() } }.collectAsStateWithLifecycle(null)
    val entries = remember(raw, total) { decodeMoments(raw.orEmpty(), total) }
    var error by remember { mutableStateOf(false) }
    var writing by remember { mutableStateOf(false) }
    fun save(items: List<Pair<Long, Long?>>) {
        if (writing || raw == null) return
        writing = true
        error = false
        scope.launch {
            try {
                settings.putString(key, items.joinToString(",") { (start, end) ->
                    start.toString() + (end?.let { ":$it" } ?: "")
                })
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { error = true }
            finally { writing = false }
        }
    }
    val mark = point.start to point.end
    val canSave = enabled && !writing && raw != null && entries.size < 12 &&
        point.start in 0L until total && mark !in entries
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(Res.string.moment_title) + " · " + entries.size + "/12",
            Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        TextButton({ save(entries + mark) }, enabled = canSave) {
            Text(stringResource(Res.string.moment_save))
        }
    }
    if (error) Text(stringResource(Res.string.studio_write_error), color = MaterialTheme.colorScheme.error)
    entries.forEach { item ->
        val (start, end) = item
        val caption = positionLabel(start) + (end?.let { " – " + positionLabel(it) } ?: "")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton({
                if (player.nowPlayingState.value?.mediaItem?.mediaId == id) {
                    segment = if (end == null) null else Segment(id, start, end)
                    player.onUIEvent(UIEvent.UpdateProgress(start * 100f / total))
                }
            }, enabled = enabled, modifier = Modifier.weight(1f)) {
                Icon(MaKaDiMiIcons.PlayArrow, null)
                Text(caption)
            }
            if (shareableId.matches(id)) IconButton({
                shareUrl("MaKaDiMi · $caption", "https://music.youtube.com/watch?v=$id&t=${start / 1000}s")
            }) { Icon(MaKaDiMiIcons.Share, stringResource(Res.string.moment_share) + " " + caption) }
            IconButton({
                save(entries - item)
                if (segment == Segment(id, start, end)) segment = null
            }, enabled = !writing) { Icon(MaKaDiMiIcons.Delete, stringResource(Res.string.studio_clear) + " " + caption) }
        }
    }
}

@Composable
internal fun ColumnScope.MomentShelf(
    query: String, store: DataStoreManager, repo: com.kaspercito.domain.repository.SongRepository,
    player: SharedViewModel, close: () -> Unit,
) {
    var retry by remember { mutableIntStateOf(0) }
    var failed by remember(retry) { mutableStateOf(false) }
    val source = remember(store, repo, retry) {
        store.savedMoments.map { saved ->
            val songs = saved.keys.chunked(400).flatMap { repo.getSongsByListVideoId(it).first() }
            songs.sortedBy { it.title.lowercase() }.flatMap { song ->
                decodeMoments(saved[song.videoId].orEmpty(), Long.MAX_VALUE).map { (start, end) ->
                    song to Segment(song.videoId, start, end)
                }
            }
        }.flowOn(kotlinx.coroutines.Dispatchers.Default).catch { failed = true }
    }
    val all by source.collectAsStateWithLifecycle(null)
    val rows = remember(all, query) {
        all?.filter { (song, _) ->
            song.title.contains(query.trim(), true) || song.artistName.orEmpty().any { it.contains(query.trim(), true) }
        }
    }
    when {
        failed -> TextButton({ retry++ }) { Text(stringResource(Res.string.catalog_retry)) }
        rows == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
        rows.isEmpty() -> Text(stringResource(if (query.isBlank()) Res.string.moment_empty else Res.string.catalog_empty))
        else -> androidx.compose.foundation.lazy.LazyColumn(Modifier.weight(1f, fill = false)) {
            items(rows.size) { index ->
                val (song, point) = rows[index]
                val caption = positionLabel(point.start) + (point.end?.let { " – " + positionLabel(it) } ?: "")
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(song.title, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(caption, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton({
                        pending = point
                        if (player.nowPlayingState.value?.mediaItem?.mediaId != point.id) {
                            player.loadMediaItemFromTrack(song.toTrack(), com.kaspercito.common.Config.SONG_CLICK)
                        } else if (!player.controllerState.value.isPlaying) player.onUIEvent(UIEvent.PlayPause)
                        close()
                    }) { Icon(MaKaDiMiIcons.PlayArrow, stringResource(Res.string.pulse_play) + " " + caption) }
                    if (shareableId.matches(song.videoId)) IconButton({
                        shareUrl("MaKaDiMi · $caption", "https://music.youtube.com/watch?v=${song.videoId}&t=${point.start / 1000}s")
                    }) { Icon(MaKaDiMiIcons.Share, stringResource(Res.string.moment_share)) }
                }
            }
        }
    }
}
