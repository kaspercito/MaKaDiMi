@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.kaspercito.makadimi.ui.screen.home

import com.kaspercito.makadimi.ui.component.MusicPill
import com.kaspercito.makadimi.ui.icon.*
import makadimi.composeapp.generated.resources.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.kaspercito.domain.manager.DataStoreManager
import com.kaspercito.domain.repository.AnalyticsRepository
import com.kaspercito.domain.repository.SongRepository
import com.kaspercito.domain.utils.toTrack
import com.kaspercito.makadimi.expect.shareUrl
import com.kaspercito.makadimi.viewModel.SharedViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flow
import com.kaspercito.domain.extension.now
import kotlinx.datetime.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun StudioEntry() {
    var open by remember { mutableStateOf(false) }
    var start by remember { mutableIntStateOf(0) }
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp).clip(RoundedCornerShape(20.dp))
            .background(Brush.horizontalGradient(listOf(cs.primaryContainer, cs.surfaceContainerHigh)))
            .clickable { start = 0; open = true }.padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(MaKaDiMiIcons.GraphicEq, null, tint = cs.onPrimaryContainer, modifier = Modifier.size(30.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.studio_title), color = cs.onPrimaryContainer,
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(Res.string.studio_hint), color = cs.onSurface, style = MaterialTheme.typography.bodySmall)
        }
        IconButton({ start = 1; open = true }) {
            Icon(MaKaDiMiIcons.MusicCast, "MaKa Connect", tint = cs.onSurface)
        }
        IconButton({ start = 2; open = true }) {
            Icon(MaKaDiMiIcons.Sensors, stringResource(Res.string.identify_song), tint = cs.onSurface)
        }
    }
    if (open) ListeningStudio({ open = false }, start)
}

private fun duration(seconds: Long) = if (seconds < 60) "$seconds s" else if (seconds < 3600) "${seconds / 60} min" else "${seconds / 3600} h ${seconds / 60 % 60} min"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListeningStudio(
    close: () -> Unit,
    start: Int,
    repo: SongRepository = koinInject(),
    history: AnalyticsRepository = koinInject(),
    settings: DataStoreManager = koinInject(),
    player: SharedViewModel = koinInject(),
) {
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(start) }
    val studioScroll = rememberScrollState()
    LaunchedEffect(tab) { studioScroll.scrollTo(0) }
    var span by remember { mutableIntStateOf(7) }
    var mode by remember { mutableIntStateOf(4) }
    var busy by remember { mutableStateOf(false) }
    var warning by remember { mutableStateOf<String?>(null) }
    val error = stringResource(Res.string.pulse_error)
    val empty = stringResource(Res.string.studio_no_mix)
    val title = stringResource(Res.string.studio_title)
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(studioScroll).navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val sections = listOf(title, "MaKa Connect", stringResource(Res.string.identify_song), stringResource(Res.string.pulse_mix))
                Text(sections[tab], Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(close) { Icon(MaKaDiMiIcons.Close, stringResource(Res.string.catalog_close)) }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0 to Res.string.dna_profile, 3 to Res.string.daily_tab, 1 to Res.string.dna_connect,
                    2 to Res.string.dna_recognize).forEach { (i, label) ->
                    MusicPill(stringResource(label), tab == i, { tab = i }, enabled = !busy)
                }
            }
            if (tab == 1) {
                ConnectPanel(player, settings)
                return@Column
            }
            if (tab == 2) {
                RecognitionPanel()
                return@Column
            }
            if (tab == 0) {
                Text(stringResource(Res.string.dna_history), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(7, 30, 90).forEach { n ->
                        MusicPill("$n " + stringResource(Res.string.studio_days), span == n, { span = n })
                    }
                }
                key(span, com.kaspercito.makadimi.ui.theme.LocalSeasonDate.current) {
                    var data by remember { mutableStateOf<ListeningDNA?>(null) }
                    var failure by remember { mutableStateOf(false) }
                    var attempt by remember { mutableIntStateOf(0) }
                    LaunchedEffect(attempt) {
                        failure = false
                        try {
                            data = withContext(Dispatchers.Default) { readDNA(span, repo, history, settings) }
                        } catch (e: CancellationException) { throw e } catch (_: Exception) { failure = true }
                    }
                    val snapshot = data
                    when {
                        failure -> TextButton({ attempt++ }) { Text(error + " · " + stringResource(Res.string.retry)) }
                        snapshot == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                        !snapshot.tracking -> Text(stringResource(Res.string.studio_private))
                        snapshot.seconds == 0L -> Text(stringResource(Res.string.studio_empty))
                        else -> Report(snapshot, title, player)
                    }
                }
                HorizontalDivider()
                TimeCapsule(settings, player)
                return@Column
            }
            val labels = listOf(Res.string.studio_hour, Res.string.studio_new, Res.string.studio_return,
                Res.string.studio_favs, Res.string.daily_pick, Res.string.mix_time_machine)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(4, 5, 0, 1, 2, 3).forEach { index ->
                    MusicPill(stringResource(labels[index]), index == mode, { mode = index }, enabled = !busy)
                }
            }
            if (mode == 4) Text(stringResource(Res.string.daily_note), style = MaterialTheme.typography.bodyMedium)
            var refresh by remember { mutableIntStateOf(0) }
            val day = com.kaspercito.makadimi.ui.theme.LocalSeasonDate.current
            var monthsBack by remember { mutableIntStateOf(1) }
            var focusMinutes by remember { mutableIntStateOf(0) }
            if (mode == 5) {
                val tracking by remember(settings) { settings.localTrackingEnabled }.collectAsState(null)
                if (tracking == null) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    return@Column
                }
                if (tracking != DataStoreManager.TRUE) {
                    Text(stringResource(Res.string.studio_private), color = cs.onSurfaceVariant)
                    return@Column
                }
                val names = listOf(Res.string.month_short_jan, Res.string.month_short_feb, Res.string.month_short_mar,
                    Res.string.month_short_apr, Res.string.month_short_may, Res.string.month_short_jun,
                    Res.string.month_short_jul, Res.string.month_short_aug, Res.string.month_short_sep,
                    Res.string.month_short_oct, Res.string.month_short_nov, Res.string.month_short_dec)
                Text(stringResource(Res.string.mix_time_note), color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 3, 6, 12).forEach { n ->
                        val date = replayMonthBounds(day, n).first.date
                        MusicPill(stringResource(names[date.month.ordinal]) + " " + date.year,
                            n == monthsBack, { monthsBack = n }, enabled = !busy)
                    }
                }
            }
            key(mode, refresh, day, monthsBack) {
                var preview by remember { mutableStateOf<List<com.kaspercito.domain.data.entities.SongEntity>?>(null) }
                var failure by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    warning = null
                    try {
                        preview = withContext(Dispatchers.Default) {
                            if (mode == 5) replayMonthMix(day, monthsBack, repo, history, settings)
                            else personalMix(mode, repo, history, settings)
                        }
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { failure = true }
                }
                val songs = preview
                when {
                    failure || songs?.isEmpty() == true -> {
                        Text(when {
                            failure -> error
                            mode == 5 -> stringResource(Res.string.mix_time_empty)
                            else -> empty
                        })
                        TextButton({ refresh++ }) { Text(stringResource(Res.string.retry)) }
                    }
                    songs == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    else -> {
                        var showAll by remember { mutableStateOf(false) }
                        val seconds = songs.sumOf { it.durationSeconds.toLong().coerceAtLeast(0L) }
                        val length = if (songs.all { it.durationSeconds > 0 }) " · " + duration(seconds) else ""
                        Text(stringResource(Res.string.daily_size, songs.size) + length,
                            style = MaterialTheme.typography.titleMedium, color = cs.primary)
                        Text(stringResource(Res.string.studio_mix_note), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        val timer by player.sleepTimerState.collectAsState()
                        val remaining = timer.timeRemaining
                        FocusPanel(focusMinutes, remaining, busy, { focusMinutes = it }, { player.stopSleepTimer() })
                        warning?.let { Text(it, color = cs.error) }
                        Button(
                            onClick = {
                                busy = true
                                scope.launch {
                                    try {
                                        val tracks = songs.map { it.toTrack() }
                                        settings.setAiDj(false)
                                        player.startDjSession(
                                            tracks.first(), emptyList(), flow { for (track in tracks.drop(1)) emit(track) },
                                            focusMinutes = if (remaining == 0) focusMinutes else 0,
                                        )
                                        close()
                                    } catch (e: CancellationException) { throw e }
                                    catch (_: Exception) { warning = error }
                                    finally { busy = false }
                                }
                            }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        ) {
                            if (busy) CircularProgressIndicator(Modifier.size(22.dp))
                            else Text(stringResource(Res.string.pulse_play), color = cs.onPrimary)
                        }
                        songs.take(if (showAll) songs.size else 4).forEach { song ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                AsyncImage(song.thumbnails, null, contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(cs.surfaceContainerHigh))
                                Column(Modifier.weight(1f)) {
                                    Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                                    Text(song.artistName.orEmpty().joinToString(), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                                IconButton({ player.addListToQueue(arrayListOf(song.toTrack())) }, enabled = !busy) {
                                    Icon(MaKaDiMiIcons.PlaylistAdd, stringResource(Res.string.add_to_queue) + " · " + song.title)
                                }
                            }
                        }
                        if (!showAll && songs.size > 4) TextButton({ showAll = true }) {
                            Text(stringResource(Res.string.catalog_more))
                        }
                    }
                }
            }

        }
    }
}

@Composable
private fun Report(report: ListeningDNA, title: String, player: SharedViewModel) {
    val cs = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val span = report.rhythm.size
    val today = now().date
    fun date(index: Int) = today.minus(span - 1 - index, DateTimeUnit.DAY).toString().substring(5).split("-").reversed().joinToString("/")
    val period = date(0) + " – " + date(span - 1)
    val peak = report.rhythm.maxOrNull() ?: return
    val best = report.rhythm.indexOf(peak)
    val time = duration(report.seconds)
    val summary = stringResource(Res.string.dna_summary, report.days, span, report.unique)
    val lead = report.ranking.firstOrNull()
    val shape = RoundedCornerShape(24.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(Brush.linearGradient(
        listOf(cs.surfaceContainerHigh, cs.surfaceContainer))).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.dna_total), style = type.labelLarge, color = cs.onSurfaceVariant)
                Text(time, style = type.headlineLarge, color = cs.primary, fontWeight = FontWeight.Black)
            }
            if (lead != null && !lead.first.thumbnails.isNullOrBlank()) {
                AsyncImage(lead.first.thumbnails, lead.first.title, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)))
            }
        }
        Text(summary, style = type.bodyMedium)
        Text(stringResource(Res.string.dna_average, duration(report.seconds / report.days.coerceAtLeast(1))),
            style = type.bodySmall, color = cs.onSurfaceVariant)
        if (report.previous > 0) {
            Text(stringResource(Res.string.dna_before, span, duration(report.previous)),
                style = type.bodySmall, color = cs.onSurfaceVariant)
        }
        HorizontalDivider(color = cs.outline.copy(alpha = .2f))
        Text(stringResource(Res.string.dna_daily), style = type.titleSmall)
        Canvas(Modifier.fillMaxWidth().height(70.dp).padding(vertical = 6.dp)) {
            val step = size.width / span
            val stroke = minOf(12.dp.toPx(), step * .60f)
            report.rhythm.forEachIndexed { i, seconds ->
                val x = (i + .5f) * step
                val y = size.height * (1f - seconds.toFloat() / peak.coerceAtLeast(1L))
                drawLine(cs.onSurface.copy(alpha = .07f), Offset(x, size.height), Offset(x, 0f), stroke, StrokeCap.Round)
                if (seconds > 0) drawLine(if (seconds == peak) cs.primary else cs.secondary.copy(alpha = .8f),
                    Offset(x, size.height), Offset(x, y), stroke, StrokeCap.Round)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(0, span / 2, span - 1).forEach {
                Text(date(it), style = type.labelSmall, color = cs.onSurfaceVariant)
            }
        }
        Text(stringResource(Res.string.dna_best, date(best), duration(peak)), color = cs.primary, style = type.bodyMedium)
        report.hour?.let {
            val hour = it.toString().padStart(2, '0')
            Text(stringResource(Res.string.dna_hour, hour), style = type.bodySmall)
        }
        report.completion?.let {
            Text(stringResource(Res.string.dna_finish, it.toString() + "%", "85%"), style = type.bodySmall, color = cs.onSurfaceVariant)
        }
    }
    if (report.ranking.isNotEmpty()) {
        var artists by remember { mutableStateOf(false) }
        Text(stringResource(Res.string.dna_top), style = type.titleLarge, fontWeight = FontWeight.Bold)
        if (report.artists.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MusicPill(stringResource(Res.string.dna_tracks), !artists, { artists = false })
            MusicPill(stringResource(Res.string.dna_artists), artists, { artists = true })
        }
        Text(stringResource(if (artists) Res.string.dna_artist_note else Res.string.dna_track_note),
            style = type.bodySmall, color = cs.onSurfaceVariant)
        if (artists) report.artists.forEachIndexed { i, (name, count) ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("#" + (i + 1) + "  ", color = cs.primary)
                    Text(name, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Text(count.toString(), color = cs.secondary)
                }
                LinearProgressIndicator(progress = { count.toFloat() / report.artists.first().second },
                    modifier = Modifier.fillMaxWidth(), color = cs.secondary, trackColor = cs.surfaceContainerHigh)
            }
        } else report.ranking.forEachIndexed { i, (song, count) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("#" + (i + 1), color = cs.primary, style = type.labelLarge)
                AsyncImage(song.thumbnails, null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(cs.surfaceContainerHigh))
                Column(Modifier.weight(1f)) {
                    Text(song.title, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                    Text(song.artistName.orEmpty().joinToString(), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        color = cs.onSurfaceVariant, style = type.bodySmall)
                }
                Text(count.toString(), color = cs.secondary)
                IconButton({ player.addListToQueue(arrayListOf(song.toTrack())) }) {
                    Icon(MaKaDiMiIcons.PlaylistAdd, stringResource(Res.string.add_to_queue) + " · " + song.title)
                }
            }
        }
    }
    var expanded by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cs.surfaceContainerHigh)
        .clickable { expanded = !expanded }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(MaKaDiMiIcons.Star, null, tint = cs.primary)
        Text(stringResource(Res.string.studio_badges), Modifier.weight(1f).padding(horizontal = 12.dp), style = type.titleMedium)
        Icon(if (expanded) MaKaDiMiIcons.KeyboardDoubleArrowUp else MaKaDiMiIcons.KeyboardArrowDown, null)
    }
    if (expanded) listOf(
        Triple(Res.string.studio_streak, report.streak, 7),
        Triple(Res.string.studio_night, (report.night / 3600).toInt(), 5),
        Triple(Res.string.studio_explore, report.unique, 100),
    ).forEach { (name, value, target) ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(if (value >= target) MaKaDiMiIcons.CheckCircle else MaKaDiMiIcons.AutoGraph, null,
                tint = if (value >= target) cs.primary else cs.onSurfaceVariant)
            Text(stringResource(name), Modifier.weight(1f))
            Text("$value / $target")
        }
    }
    OutlinedButton(onClick = {
        val top = report.ranking.mapIndexed { i, pair -> "${i+1}. ${pair.first.title} ×${pair.second}" }.joinToString("\n")
        shareUrl(title, "MaKaDiMi · $title · $period\n$time · $summary\n$top")
    }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.wrapped_share)) }
}

@Composable
private fun TimeCapsule(settings: DataStoreManager, player: SharedViewModel) {
    val saved by remember(settings) { settings.getString("studio_capsule_v1") }.collectAsState(null)
    val current by player.nowPlayingState.collectAsState()
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(false) }
    var days by remember { mutableIntStateOf(30) }
    var note by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val parts = saved.orEmpty().split('\n', limit = 3)
    val unlock = parts.firstOrNull()?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    fun store(value: String) {
        scope.launch {
            try {
                settings.putString("studio_capsule_v1", value)
                note = ""
                confirm = false
                failed = false
            } catch (e: CancellationException) { throw e } catch (_: Exception) { failed = true }
        }
    }
    Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(MaKaDiMiIcons.CalendarToday, null, tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(Res.string.studio_capsule), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Icon(if (expanded) MaKaDiMiIcons.KeyboardDoubleArrowUp else MaKaDiMiIcons.KeyboardDoubleArrowDown, null)
    }
    if (!expanded) return
    if (unlock != null && parts.size == 3) {
        if (now().date < unlock) {
            Text(stringResource(Res.string.studio_open_date) + " " + unlock)
        } else {
            Text(parts[1], style = MaterialTheme.typography.titleMedium)
            Text(parts[2])
        }
        OutlinedButton(onClick = { if (confirm) store("") else confirm = true }) {
            Text(stringResource(if (confirm) Res.string.studio_confirm else Res.string.studio_delete))
        }
    } else {
        val song = current?.songEntity
        if (song == null) Text(stringResource(Res.string.studio_pick))
        else {
            val caption = (song.title + " · " + song.artistName.orEmpty().joinToString()).replace('\n', ' ')
            Text(caption, style = MaterialTheme.typography.titleMedium)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(7, 30, 365).forEach { n ->
                    MusicPill("$n " + stringResource(Res.string.studio_days), days == n, { days = n })
                }
            }
            OutlinedTextField(note, { note = it.take(300) }, modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(Res.string.studio_note)) }, maxLines = 4)
            OutlinedButton(onClick = {
                val date = now().date.plus(days, DateTimeUnit.DAY)
                store(date.toString() + "\n" + caption + "\n" + note.trim())
            }, enabled = note.isNotBlank()) { Text(stringResource(Res.string.studio_save)) }
        }
    }
    if (failed) Text(stringResource(Res.string.studio_write_error), color = MaterialTheme.colorScheme.error)
}

@Composable
private fun FocusPanel(
    minutes: Int,
    remaining: Int,
    busy: Boolean,
    select: (Int) -> Unit,
    stopTimer: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(cs.surfaceContainerHigh).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("MaKa Focus", style = MaterialTheme.typography.titleMedium, color = cs.primary)
        if (remaining != 0) {
            Text(if (remaining < 0) stringResource(Res.string.sleep_timer_end_of_song)
                else stringResource(Res.string.sleep_timer, remaining.toString()))
            TextButton(onClick = { select(0); stopTimer() }, enabled = !busy) {
                Text(stringResource(Res.string.focus_cancel))
            }
        } else {
            Text(stringResource(Res.string.focus_hint), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0, 15, 25, 45, 60, 90).forEach { n ->
                    MusicPill(if (n == 0) stringResource(Res.string.focus_free) else "$n min",
                        minutes == n, { select(n) }, enabled = !busy)
                }
            }
        }
    }
}
