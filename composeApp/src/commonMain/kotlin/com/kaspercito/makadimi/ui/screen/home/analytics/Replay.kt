package com.kaspercito.makadimi.ui.screen.home.analytics

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import com.kaspercito.domain.data.model.analytics.AnalyticsPeriodStats
import com.kaspercito.makadimi.viewModel.AnalyticsUiState
import com.kaspercito.makadimi.viewModel.SharedViewModel
import com.kaspercito.domain.utils.toTrack
import com.kaspercito.makadimi.ui.icon.*
import com.kaspercito.makadimi.ui.theme.LocalReducedEffects
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private data class ReplayLine(val name: String, val art: String?, val count: String)

@Composable
internal fun Replay(ui: AnalyticsUiState) {
    var open by remember { mutableStateOf(false) }
    val stats = ui.stats.data ?: return
    val songs = ui.topTracks.data.orEmpty().take(100)
    if (songs.isEmpty()) return
    val duration = formatListeningTime(stats.listenedSeconds)
    val period = listOfNotNull(ui.periodStart, ui.periodEnd).joinToString(" — ") { it.toString().take(10) }
    Surface(onClick = { open = true }, shape = RoundedCornerShape(22.dp)) {
        Row(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF30296A), Color(0xFF16465E))))
            .padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AsyncImage(songs.first().second.thumbnails, null, Modifier.size(66.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
            Column(Modifier.weight(1f)) {
                Text("MaKa Replay", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Text(duration + " · " + stringResource(Res.string.replay_start), color = Color(0xFFBDF4E4))
            }
            Icon(MaKaDiMiIcons.PlayArrow, null, tint = Color.White)
        }
    }
    if (!open) return
    val player = koinInject<SharedViewModel>()
    val artists = ui.topArtists.data.orEmpty().take(50)
    val pages = buildList {
        add(0)
        add(1)
        if (artists.isNotEmpty()) add(2)
        if (stats.busiestDay != null) add(3)
        add(4)
    }
    var page by remember(period) { mutableIntStateOf(0) }
    val position = page.coerceIn(pages.indices)
    val active = pages[position]
    val reduced = LocalReducedEffects.current
    Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFF0B0E1E)).safeDrawingPadding().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().widthIn(max = 700.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pages.indices.forEach { i ->
                    Spacer(Modifier.weight(1f).height(4.dp).background(if (i <= position) Color(0xFF97ECDD) else Color.DarkGray))
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Replay  ·  " + period, color = Color.White, modifier = Modifier.weight(1f))
                IconButton({ open = false }) { Icon(MaKaDiMiIcons.Close, stringResource(Res.string.catalog_close), tint = Color.White) }
            }
            androidx.compose.animation.Crossfade(targetState = active,
                animationSpec = androidx.compose.animation.core.tween(if (reduced) 0 else 260),
                modifier = Modifier.weight(1f).widthIn(max = 700.dp).fillMaxWidth()) { story ->
                val accent = listOf(Color(0xFF9AF3D8), Color(0xFFCFB3FF), Color(0xFFFFCB95), Color(0xFF91DDFF), Color(0xFFFFB4CA))[story]
                val label = when (story) {
                    1 -> Res.string.your_top_tracks
                    2 -> Res.string.your_top_artists
                    3 -> Res.string.replay_days
                    4 -> Res.string.replay_rhythm
                    else -> Res.string.replay_total
                }
                val rows = when (story) {
                    1 -> songs.map { (s, t) -> ReplayLine(t.title, t.thumbnails, s.playCount.toString()) }
                    2 -> artists.map { (s, a) -> ReplayLine(a.name, a.thumbnails, s.playCount.toString()) }
                    else -> emptyList()
                }
                LazyColumn(Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp))
                    .background(Brush.verticalGradient(listOf(accent.copy(alpha = .26f), Color.Transparent))),
                    contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item { Text(stringResource(label), style = MaterialTheme.typography.headlineMedium,
                        color = Color.White, fontWeight = FontWeight.Black) }
                    if (story == 1) item {
                        FilledTonalButton({
                            player.addListToQueue(songs.mapTo(arrayListOf()) { it.second.toTrack() })
                        }) { Text(stringResource(Res.string.replay_enqueue, songs.size)) }
                    }
                    if (story == 4) item {
                        ReplayRhythm(ui, stats, accent)
                    } else if (rows.isEmpty()) item {
                        Text(if (story == 0) duration else stats.busiestDay?.toString().orEmpty(),
                            style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Black, color = accent)
                        Text((if (story == 0) stats.plays else stats.busiestDayPlays).toString() +
                            " " + stringResource(Res.string.lower_plays), color = Color.White)
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            songs.take(3).forEach { (_, song) ->
                                AsyncImage(song.thumbnails, song.title, Modifier.weight(1f).aspectRatio(1f)
                                    .clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Crop)
                            }
                        }
                    }
                    itemsIndexed(rows) { index, row ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text((index+1).toString(), color = accent, fontWeight = FontWeight.Black)
                            AsyncImage(row.art, null, Modifier.size(50.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                            Text(row.name, color = Color.White, modifier = Modifier.weight(1f))
                            Text(row.count, color = accent)
                            if (story == 1) IconButton({ player.addListToQueue(arrayListOf(songs[index].second.toTrack())) }) {
                                Icon(MaKaDiMiIcons.PlaylistAdd, stringResource(Res.string.add_to_queue), tint = Color.White)
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton({ page = position - 1 }, enabled = position > 0) { Text("‹  " + (position+1) + "/" + pages.size, color = Color.White) }
                Button({ if (position == pages.lastIndex) open = false else page = position + 1 }) {
                    Text(if (position == pages.lastIndex) stringResource(Res.string.replay_done) else stringResource(Res.string.replay_next))
                }
            }
        }
    }
}

@Composable
private fun ReplayRhythm(ui: AnalyticsUiState, stats: AnalyticsPeriodStats, accent: Color) {
    val start = ui.periodStart
    val end = ui.periodEnd
    val days = remember(start, end, stats) {
        if (start == null || end == null || start > end) emptyList()
        else List(start.daysUntil(end) + 1) { stats.playsByDate[start.plus(DatePeriod(days = it))] ?: 0 }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(Res.string.replay_streak, stats.longestStreak), color = accent,
            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
        Text(stringResource(Res.string.replay_active, stats.activeDays, stats.newArtists), color = Color.White)
        if (days.isNotEmpty()) {
            val columns = if (days.size <= 35) 7 else 21
            val rows = (days.size + columns - 1) / columns
            val peak = (days.maxOrNull() ?: 1).coerceAtLeast(1)
            Canvas(Modifier.fillMaxWidth().height((rows * 16).dp)) {
                val step = size.width / columns
                val height = size.height / rows
                days.forEachIndexed { index, count ->
                    drawRoundRect(
                        color = if (count == 0) Color.White.copy(alpha = .1f)
                            else accent.copy(alpha = .28f + .72f * count / peak),
                        topLeft = androidx.compose.ui.geometry.Offset(index % columns * step, index / columns * height),
                        size = androidx.compose.ui.geometry.Size(step * .85f, height * .8f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
                    )
                }
            }
            Text(stringResource(Res.string.replay_map), color = Color.White, style = MaterialTheme.typography.bodySmall)
        }
        ui.previousStats?.let { previous ->
            Text(stringResource(Res.string.replay_compare, formatListeningTime(stats.listenedSeconds),
                formatListeningTime(previous.listenedSeconds)), color = accent)
        }
        ui.dailyRecordTitle?.let { title ->
            Text(stringResource(Res.string.replay_repeat_day, stats.dailyRecordDate.toString(), stats.dailyRecordCount),
                style = MaterialTheme.typography.bodyMedium, color = Color.White)
            Text(title, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Bold)
        }
        val badges = listOf(
            Triple(7, stats.longestStreak, Res.string.replay_week),
            Triple(10, stats.newArtists, Res.string.replay_ten),
            Triple(100, stats.distinctTracks, Res.string.replay_hundred),
        )
        badges.forEach { (goal, value, name) ->
            val earned = value >= goal
            Surface(shape = RoundedCornerShape(16.dp), color = if (earned) accent else Color.White.copy(alpha = .09f)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val ink = if (earned) Color.Black else Color.White
                    Text(stringResource(name), Modifier.weight(1f), color = ink)
                    Text(if (earned) "✓" else "$value / $goal", color = ink, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
