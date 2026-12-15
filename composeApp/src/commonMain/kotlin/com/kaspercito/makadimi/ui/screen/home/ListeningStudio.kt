package com.kaspercito.makadimi.ui.screen.home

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
import com.kaspercito.makadimi.ui.icon.*
import com.kaspercito.makadimi.viewModel.SharedViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flow
import com.kaspercito.domain.extension.now
import kotlinx.datetime.*
import makadimi.composeapp.generated.resources.*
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

private fun duration(seconds: Long) = if (seconds < 60) "$seconds s" else "${seconds / 3600} h ${seconds / 60 % 60} min"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListeningStudio(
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
    var mode by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var warning by remember { mutableStateOf<String?>(null) }
    val error = stringResource(Res.string.pulse_error)
    val empty = stringResource(Res.string.studio_no_mix)
    val title = stringResource(Res.string.studio_title)
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(studioScroll).navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val tabs = listOf(title, "MaKa Connect", stringResource(Res.string.identify_song))
            Text(tabs[tab], style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEachIndexed { i, label -> FilterChip(tab == i, { tab = i }, { Text(label) }) }
            }
            if (tab == 1) {
                ConnectPanel(player, settings)
                return@Column
            }
            if (tab == 2) {
                RecognitionPanel()
                return@Column
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(7, 30, 90).forEach { n ->
                    FilterChip(span == n, { span = n }, { Text("$n " + stringResource(Res.string.studio_days)) })
                }
            }
            key(span) {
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
                    else -> Report(snapshot, title)
                }
            }
            HorizontalDivider()
            TimeCapsule(settings, player)
            HorizontalDivider()
            Text(stringResource(Res.string.pulse_mix), style = MaterialTheme.typography.titleLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(Res.string.studio_hour, Res.string.studio_new, Res.string.studio_return, Res.string.studio_favs)
                    .forEachIndexed { index, name ->
                        FilterChip(selected = index == mode, onClick = { mode = index; warning = null },
                            label = { Text(stringResource(name)) }, enabled = !busy)
                    }
            }
            Text(stringResource(Res.string.studio_mix_note), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            warning?.let { Text(it, color = cs.error) }
            Button(
                onClick = {
                    busy = true
                    scope.launch {
                        try {
                            val tracks = withContext(Dispatchers.Default) { personalMix(mode, repo, history, settings).map { it.toTrack() } }
                            if (tracks.isEmpty()) { warning = empty; return@launch }
                            settings.setAiDj(false)
                            player.startDjSession(tracks.first(), emptyList(), flow { for (track in tracks.drop(1)) emit(track) })
                            close()
                        } catch (e: CancellationException) { throw e } catch (_: Exception) { warning = error }
                        finally { busy = false }
                    }
                }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(22.dp))
                else Text(stringResource(Res.string.pulse_play), color = cs.onPrimary)
            }
        }
    }
}

@Composable
private fun Report(report: ListeningDNA, title: String) {
    val cs = MaterialTheme.colorScheme
    val days = stringResource(Res.string.studio_days)
    val summary = "${report.unique} " + stringResource(Res.string.studio_tracks) + "  ·  ${report.days} $days"
    val time = duration(report.seconds)
    Surface(shape = RoundedCornerShape(24.dp), color = cs.surfaceContainerHigh) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(time, style = MaterialTheme.typography.displaySmall, color = cs.primary, fontWeight = FontWeight.Black)
            Text(summary)
            Canvas(Modifier.fillMaxWidth().height(74.dp).padding(vertical = 8.dp)) {
                val step = size.width / report.rhythm.size
                val peak = report.rhythm.maxOrNull()?.coerceAtLeast(1L) ?: 1L
                report.rhythm.forEachIndexed { i, seconds ->
                    val x = (i + .5f) * step
                    val y = size.height * (1f - seconds.toFloat() / peak)
                    drawLine(if (seconds == peak) cs.primary else cs.secondary.copy(alpha = if (seconds == 0L) .2f else .75f),
                        Offset(x, size.height), Offset(x, y), minOf(10.dp.toPx(), step * .56f), StrokeCap.Round)
                }
            }
            Text(stringResource(Res.string.studio_prev) + " · " + duration(report.previous))
            report.hour?.let { Text(stringResource(Res.string.studio_peak) + " · " + it.toString().padStart(2, '0') + ":00") }
            report.completion?.let { Text(stringResource(Res.string.studio_completion) + " · $it%") }
        }
    }
    Text(stringResource(Res.string.studio_rank), style = MaterialTheme.typography.titleLarge)
    report.ranking.forEachIndexed { index, (song, count) ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("0${index+1}", color = cs.primary)
            AsyncImage(model = song.thumbnails, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(cs.surfaceContainerHigh))
            Column(Modifier.weight(1f)) {
                Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                Text(song.artistName.orEmpty().joinToString(), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Text("×$count", color = cs.secondary)
        }
    }
    if (report.artists.isNotEmpty()) {
        Text(stringResource(Res.string.studio_artists), style = MaterialTheme.typography.titleMedium)
        Text(report.artists.joinToString("   ·   ") { "${it.first} ×${it.second}" }, color = cs.onSurfaceVariant)
    }
    Text(stringResource(Res.string.studio_badges), style = MaterialTheme.typography.titleMedium)
    listOf(
        Triple(Res.string.studio_streak, report.streak, 7),
        Triple(Res.string.studio_night, (report.night / 3600).toInt(), 5),
        Triple(Res.string.studio_explore, report.unique, 100),
    ).forEach { (name, value, target) ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(if (value >= target) MaKaDiMiIcons.Star else MaKaDiMiIcons.AutoGraph, null,
                tint = if (value >= target) cs.primary else cs.onSurfaceVariant)
            Text(stringResource(name), Modifier.weight(1f))
            Text("$value / $target")
        }
    }
    OutlinedButton(onClick = {
        val top = report.ranking.mapIndexed { i, pair -> "${i+1}. ${pair.first.title} ×${pair.second}" }.joinToString("\n")
        shareUrl(title, "MaKaDiMi · $title · ${report.rhythm.size} $days\n$time · $summary\n$top")
    }) { Text(stringResource(Res.string.wrapped_share)) }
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
                    FilterChip(days == n, { days = n }, { Text(n.toString() + " " + stringResource(Res.string.studio_days)) })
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
