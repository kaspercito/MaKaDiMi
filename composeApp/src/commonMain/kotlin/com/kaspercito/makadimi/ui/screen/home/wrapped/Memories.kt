package com.kaspercito.makadimi.ui.screen.home.wrapped

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.kaspercito.domain.extension.now
import com.kaspercito.domain.repository.*
import com.kaspercito.makadimi.expect.shareUrl
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.datetime.*
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private data class Rank(val name: String, val count: Long, val art: String? = null)
private data class Snapshot(
    val tracks: List<Rank>, val artists: List<Rank>, val seconds: Long? = null,
    val calendar: List<Pair<LocalDate, Int>> = emptyList(), val streak: Int = 0, val discoveries: Int = 0,
)

private suspend fun loadMemories(days: Int, history: AnalyticsRepository, songs: SongRepository, artists: ArtistRepository): Snapshot {
    val end = now()
    val start = end.date.minus(days - 1, DateTimeUnit.DAY).atTime(0, 0)
    val stats = history.getPeriodStats(start, end)
    if (stats.isEmpty) {
        val library = songs.getMostPlayedSongs().firstOrNull().orEmpty()
            .filter { it.totalPlayTime > 0 }.distinctBy { it.videoId }.sortedByDescending { it.totalPlayTime }
        val names = library.flatMap { song ->
            song.artistName.orEmpty().distinct().filter { it.isNotBlank() }.map { it to song.totalPlayTime }
        }.groupBy({ it.first }, { it.second }).map { Rank(it.key, it.value.sum()) }.sortedByDescending { it.count }
        return Snapshot(library.take(10).map { Rank(it.title, it.totalPlayTime, it.thumbnails) }, names.take(10))
    }
    val credits = mutableMapOf<String, String>()
    val tracks = history.queryTopPlayedSongsInRange(start, end).firstOrNull().orEmpty().take(10).mapNotNull { row ->
        val song = songs.getSongById(row.videoId).firstOrNull() ?: return@mapNotNull null
        song.artistId.orEmpty().zip(song.artistName.orEmpty()).forEach { (id, name) -> credits[id] = name }
        Rank(song.title, row.playCount.toLong(), song.thumbnails)
    }
    val people = history.queryTopArtistsWithTimeInRange(start, end).firstOrNull().orEmpty().take(10).mapNotNull { row ->
        val artist = artists.getArtistById(row.channelId).firstOrNull()
        val name = artist?.name ?: credits[row.channelId] ?: return@mapNotNull null
        Rank(name, row.playCount.toLong(), artist?.thumbnails)
    }
    val counts = mutableMapOf<LocalDate, Int>()
    var offset = 0
    val cutoff = start.date.minus(1, DateTimeUnit.DAY).atTime(23, 59, 59)
    while (true) {
        currentCoroutineContext().ensureActive()
        val batch = history.getPlaybackEventsByOffsetAndTimestamp(offset, 256, cutoff).firstOrNull().orEmpty()
        batch.filter { it.timestamp in start..end }.forEach { event ->
            val day = event.timestamp.date
            counts[day] = counts.getOrElse(day) { 0 } + 1
        }
        offset += batch.size
        if (batch.size < 256) break
    }
    val calendar = List(days) { index ->
        val day = start.date.plus(index, DateTimeUnit.DAY)
        day to counts.getOrElse(day) { 0 }
    }
    var streak = 0
    var longest = 0
    calendar.forEach { (_, plays) ->
        streak = if (plays == 0) 0 else streak + 1
        longest = maxOf(longest, streak)
    }
    return Snapshot(tracks, people, stats.listenedSeconds, calendar, longest, stats.newArtists)
}

@Composable
internal fun Memories(
    close: () -> Unit,
    history: AnalyticsRepository = koinInject(),
    songs: SongRepository = koinInject(),
    artists: ArtistRepository = koinInject(),
) {
    var days by remember { mutableStateOf(7) }
    var attempt by remember { mutableStateOf(0) }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF30215A), Color(0xFF101422))))
            .safeDrawingPadding().padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("MaKa Memories", Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = close) { Text(stringResource(Res.string.catalog_close), color = Color.White) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(7, 30).forEach { span ->
                    FilterChip(selected = span == days, onClick = { days = span },
                        label = { Text(span.toString() + " d", color = if (span == days) MaterialTheme.colorScheme.onSecondaryContainer else Color.White) })
                }
            }
            key(days, attempt) {
                var result by remember { mutableStateOf<Snapshot?>(null) }
                var failed by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    try {
                        result = withContext(Dispatchers.Default) { loadMemories(days, history, songs, artists) }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) { failed = true }
                }
                val snapshot = result
                when {
                    failed -> Button(onClick = { attempt++ }) { Text(stringResource(Res.string.retry)) }
                    snapshot == null -> CircularProgressIndicator()
                    else -> MemoryBody(snapshot)
                }
            }
        }
    }
}

@Composable
private fun MemoryBody(data: Snapshot) {
    val mint = Color(0xFF99F3DA)
    val coverage = if (data.seconds == null) stringResource(Res.string.flow_library)
        else data.calendar.first().first.toString() + " — " + data.calendar.last().first
    val time = data.seconds?.let { "${it / 3600} h ${it / 60 % 60} min" }.orEmpty()
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(coverage, color = mint)
        if (data.seconds != null) {
            Text(time, style = MaterialTheme.typography.displayMedium, color = Color.White)
            Text(stringResource(Res.string.flow_streak, data.streak, data.discoveries), color = Color.White)
            val peak = data.calendar.maxOf { it.second }.coerceAtLeast(1)
            data.calendar.chunked(7).forEach { week ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    week.forEach { (day, count) ->
                        Column(Modifier.weight(1f).background(mint.copy(alpha = 0.08f + 0.40f * count / peak), RoundedCornerShape(9.dp))
                            .padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(day.toString().takeLast(2), color = Color.White, style = MaterialTheme.typography.labelSmall)
                            Text("×" + count, color = Color.White, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        val groups = listOf(stringResource(Res.string.flow_tracks) to data.tracks, stringResource(Res.string.flow_artists) to data.artists)
        if (groups.all { it.second.isEmpty() }) Text(stringResource(Res.string.flow_no_tracks), color = Color.White)
        groups.filter { it.second.isNotEmpty() }.forEach { (label, group) ->
            Text(label, style = MaterialTheme.typography.titleLarge, color = mint)
            group.forEachIndexed { index, item ->
                Row(Modifier.fillMaxWidth().background(Color.White.copy(alpha = .07f), RoundedCornerShape(16.dp)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text((index + 1).toString(), color = mint)
                    if (item.art != null) AsyncImage(item.art, null, Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                    Text(item.name, Modifier.weight(1f), color = Color.White)
                    Text("×" + item.count, color = mint)
                }
            }
        }
        Button(onClick = {
            val text = groups.filter { it.second.isNotEmpty() }.joinToString("\n") { (title, items) ->
                title + "\n" + items.joinToString("\n") { it.name + " ×" + it.count }
            }
            shareUrl("MaKa Memories", "MaKa Memories\n" + coverage + "\n" + time + "\n" + text)
        }) { Text(stringResource(Res.string.wrapped_share)) }
    }
}
