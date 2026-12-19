package com.kaspercito.makadimi.ui.screen.home

import com.kaspercito.domain.mediaservice.handler.PlaylistType
import com.kaspercito.domain.mediaservice.handler.QueueData
import androidx.compose.foundation.*
import com.kaspercito.makadimi.ui.theme.snowCap
import com.kaspercito.makadimi.ui.navigation.destination.list.ArtistDestination
import com.kaspercito.makadimi.ui.navigation.destination.list.PlaylistDestination
import com.kaspercito.makadimi.ui.navigation.destination.list.LocalPlaylistDestination
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kaspercito.domain.data.entities.SongEntity
import com.kaspercito.domain.manager.DataStoreManager
import com.kaspercito.domain.repository.SongRepository
import com.kaspercito.domain.utils.toTrack
import com.kaspercito.makadimi.ui.component.*
import com.kaspercito.makadimi.ui.icon.*
import com.kaspercito.makadimi.viewModel.SharedViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private const val PROFILE = "space_profile_v1"
private const val PINS = "space_pins_v1"
private val layouts = listOf("pd", "pqs", "dpsq", "ps", "qpd")
private val fields = "spqd"
internal fun spaceProfileIndex(profile: Int?): Int = profile?.takeIf { it in layouts.indices } ?: 0

internal fun spaceOrder(raw: String?, profile: Int): String {
    val valid = raw?.filter { it in fields }?.toList()?.distinct()?.joinToString("")
    return valid?.takeIf { it.isNotEmpty() } ?: layouts[spaceProfileIndex(profile)]
}

@Composable
private fun setting(store: DataStoreManager, key: String): String? {
    val value by remember(store, key) { store.getString(key) }.collectAsStateWithLifecycle(null)
    return value
}

@Composable
private fun profile(store: DataStoreManager) =
    spaceProfileIndex(setting(store, PROFILE)?.toIntOrNull())

private fun defaultLinks(selected: Int) = if (selected == 4) "10" else "0123"

@Composable
internal fun spaceBackground(base: Color): Color {
    val store = koinInject<DataStoreManager>()
    val tint = when (setting(store, "space_tint_" + profile(store))) {
        "1" -> Color(0xFF1897EF)
        "2" -> Color(0xFFAE68EF)
        "3" -> Color(0xFF20B681)
        else -> return base
    }
    return lerp(base, tint, .13f)
}

@Composable
internal fun SpaceSettings(store: DataStoreManager) {
    val selected = profile(store)
    val key = "space_layout_$selected"
    val order = spaceOrder(setting(store, key), selected)
    val scope = rememberCoroutineScope()
    var failed by remember { mutableStateOf(false) }
    fun put(k: String, v: String) {
        scope.launch {
            try { store.putString(k, v); failed = false }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { failed = true }
        }
    }
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text("MaKa Space", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(stringResource(Res.string.space_help), style = MaterialTheme.typography.bodySmall)
        val names = listOf(Res.string.space_default, Res.string.space_study, Res.string.space_game, Res.string.space_sleep, Res.string.space_travel)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            names.forEachIndexed { i, label ->
                MusicPill(stringResource(label), selected == i, { put(PROFILE, i.toString()) })
            }
        }
        TextButton({ expanded = !expanded }) {
            Text(stringResource(Res.string.space_edit))
            Icon(if (expanded) MaKaDiMiIcons.KeyboardDoubleArrowUp else MaKaDiMiIcons.KeyboardArrowDown, null)
        }
        if (expanded) {
            val size = setting(store, "cover_size_$selected")?.toIntOrNull() ?: 1
            val recent = setting(store, "recent_$selected")?.let { it == "1" } ?: (selected == 0)
            Text(stringResource(Res.string.space_size), style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(Res.string.space_compact, Res.string.space_regular, Res.string.space_large).forEachIndexed { i, label ->
                    MusicPill(stringResource(label), size == i, { put("cover_size_$selected", i.toString()) })
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.space_recent), Modifier.weight(1f))
                Switch(recent, { put("recent_$selected", if (it) "1" else "0") })
            }
            val tint = setting(store, "space_tint_$selected") ?: "0"
            Text(stringResource(Res.string.space_surface), style = MaterialTheme.typography.titleSmall)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(Res.string.space_default_tint, Res.string.space_sea, Res.string.space_iris, Res.string.space_mint).forEachIndexed { i, title ->
                    MusicPill(stringResource(title), tint == i.toString(), { put("space_tint_$selected", i.toString()) })
                }
            }
            if ('q' in order) {
                val visible = setting(store, "space_links_$selected") ?: defaultLinks(selected)
                Text(stringResource(Res.string.space_access), style = MaterialTheme.typography.titleSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(Res.string.favorite, Res.string.downloaded, Res.string.most_played, Res.string.home_history).forEachIndexed { i, label ->
                        val id = i.toString()
                        MusicPill(stringResource(label), id in visible, {
                            if (id !in visible || visible.length > 1) {
                                put("space_links_$selected", if (id in visible) visible.replace(id, "") else visible + id)
                            }
                        })
                    }
                }
            }
            val labels = listOf(Res.string.studio_title, Res.string.catalog_now_playing, Res.string.space_access, Res.string.dj_title)
            for (code in order + fields.filterNot { it in order }) {
                val i = order.indexOf(code)
                val title = stringResource(labels[fields.indexOf(code)])
                fun move(to: Int) {
                    val list = order.toMutableList()
                    list.add(to, list.removeAt(i))
                    put(key, list.joinToString(""))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    var delta by remember(code, order) { mutableFloatStateOf(0f) }
                    Text(title, Modifier.weight(1f).heightIn(min = 44.dp)
                        .then(if (i < 0) Modifier else Modifier.pointerInput(code, order, selected) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { delta = 0f },
                                onDragCancel = { delta = 0f },
                                onDragEnd = {
                                    val target = (i + (delta / 48.dp.toPx()).roundToInt()).coerceIn(order.indices)
                                    delta = 0f
                                    if (target != i) move(target)
                                },
                            ) { change, amount -> change.consume(); delta += amount.y }
                        }).offset { androidx.compose.ui.unit.IntOffset(0, delta.roundToInt()) }
                        .padding(vertical = 10.dp),
                        color = if (delta == 0f) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary)
                    IconButton({ move(i - 1) }, enabled = i > 0) {
                        Icon(MaKaDiMiIcons.KeyboardDoubleArrowUp, stringResource(Res.string.space_up) + " " + title)
                    }
                    IconButton({ move(i + 1) }, enabled = i >= 0 && i < order.lastIndex) {
                        Icon(MaKaDiMiIcons.KeyboardDoubleArrowDown, stringResource(Res.string.space_down) + " " + title)
                    }
                    Checkbox(i >= 0, { checked ->
                        put(key, if (checked) order + code else order.filterNot { it == code })
                    }, enabled = i < 0 || order.length > 1)
                }
            }
            TextButton({
                put(key, layouts[selected])
                put("space_links_$selected", defaultLinks(selected))
                put("space_tint_$selected", "0")
                put("cover_size_$selected", "1")
                put("recent_$selected", if (selected == 0) "1" else "0")
            }) { Text(stringResource(Res.string.space_reset)) }
        }
        if (failed) Text(stringResource(Res.string.studio_write_error), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
internal fun SpaceDashboard(nav: androidx.navigation.NavController, openPlayer: () -> Unit, model: com.kaspercito.makadimi.viewModel.HomeViewModel) {
    val settings = koinInject<DataStoreManager>()
    val selected = profile(settings)
    val order = spaceOrder(setting(settings, "space_layout_$selected"), selected)
    val hideStudio = setting(settings, "studio_hide") == "1"
    val hideDj = setting(settings, "studio_hide_dj") == "1"
    val gap = if (selected == 0) 10.dp else 6.dp
    val player = koinInject<SharedViewModel>()
    val now by player.nowPlayingState.collectAsStateWithLifecycle()
    val unavailable = now?.mediaItem?.metadata?.title.isNullOrBlank()
    val blocks = order.filterNot { (it == 'p' && unavailable) || (it == 's' && hideStudio) || (it == 'd' && hideDj) }
    @Composable fun block(code: Char) {
        key(code) {
            when (code) {
                's' -> StudioEntry()
                'p' -> HomeListeningCard(openPlayer)
                'q' -> Box(Modifier.padding(horizontal = 14.dp)) { HomeQuickAccess(nav, setting(settings, "space_links_$selected") ?: defaultLinks(selected)) }
                'd' -> MusicLaunch(showDj = true, showMix = true)
                else -> Unit
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        PinnedDestinations(settings, nav)
        PinnedSongs(settings)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= 760.dp && blocks.length > 1) {
                Row(Modifier.fillMaxWidth()) {
                    for (column in 0..1) Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap)) {
                        for (i in column until blocks.length step 2) block(blocks[i])
                    }
                }
            } else Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                for (code in blocks) block(code)
            }
        }
        val recent = setting(settings, "recent_$selected")?.let { it == "1" } ?: (selected == 0)
        if (recent) {
            val width = when (setting(settings, "cover_size_$selected")) {
                "0" -> 96.dp
                "2" -> 176.dp
                else -> 126.dp
            }
            RecentCovers(model, width)
        }
    }
}

private fun pins(raw: String?) = raw.orEmpty().lines().filter { it.isNotBlank() }.distinct().take(12)

@Composable
internal fun PinCurrentSong() {
    val player = koinInject<SharedViewModel>()
    val current by player.nowPlayingState.collectAsStateWithLifecycle()
    current?.songEntity?.videoId?.let { id ->
        Box(Modifier.padding(horizontal = 20.dp)) { PinSongButton(id) }
    }
}

@Composable
internal fun PinSongButton(id: String, store: DataStoreManager = koinInject()) {
    val raw by remember(store) { store.getString(PINS).map { it.orEmpty() } }.collectAsStateWithLifecycle(null)
    val ids = remember(raw) { pins(raw) }
    val active = id in ids
    val scope = rememberCoroutineScope()
    var failed by remember { mutableStateOf(false) }
    TextButton({
        scope.launch {
            try {
                val list = if (active) ids - id else listOf(id) + ids
                store.putString(PINS, list.joinToString("\n"))
                failed = false
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { failed = true }
        }
    }, enabled = raw != null && id.isNotBlank() && (active || ids.size < 12)) {
        Icon(MaKaDiMiIcons.Home, null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(when {
            failed -> Res.string.studio_write_error
            active -> Res.string.space_unpin
            ids.size >= 12 -> Res.string.space_full
            else -> Res.string.space_pin
        }))
    }
}

@Composable
private fun PinnedSongs(store: DataStoreManager) {
    val raw = setting(store, PINS)
    val ids = remember(raw) { pins(raw) }
    if (ids.isEmpty()) return
    val repo = koinInject<SongRepository>()
    val player = koinInject<SharedViewModel>()
    val songs by remember(ids, repo) {
        repo.getSongsByListVideoId(ids).catch { emit(emptyList()) }
    }.collectAsStateWithLifecycle(emptyList())
    val byId = remember(songs) { songs.associateBy { it.videoId } }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ids.forEach { id ->
            val song = byId[id]
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(Modifier.width(174.dp).padding(10.dp)) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(enabled = song != null) {
                        song?.let { player.addListToQueue(arrayListOf(it.toTrack())) }
                    }, verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(song?.thumbnails, null, Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                        Text(song?.title ?: id, Modifier.weight(1f).padding(horizontal = 6.dp), maxLines = 2,
                            overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
                        Icon(MaKaDiMiIcons.PlaylistAdd, stringResource(Res.string.add_to_queue), Modifier.size(18.dp))
                    }
                    PinSongButton(id, store)
                }
            }
        }
    }
}

@Composable
private fun MusicLaunch(showDj: Boolean, showMix: Boolean) {
    val cs = MaterialTheme.colorScheme
    var dj by remember { mutableStateOf(false) }
    var mix by remember { mutableStateOf(false) }
    val settings = koinInject<DataStoreManager>()
    val active by settings.aiDj.collectAsStateWithLifecycle(DataStoreManager.FALSE)
    val tracking by settings.localTrackingEnabled.collectAsStateWithLifecycle(DataStoreManager.FALSE)
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        for (radio in listOf(true, false)) {
            if (if (radio) !showDj else !showMix) continue
            val accent = if (radio) cs.primary else cs.tertiary
            val label = when {
                !radio -> Res.string.mix_hint
                active == DataStoreManager.TRUE -> Res.string.dj_active
                tracking == DataStoreManager.TRUE -> Res.string.learn_hint
                else -> Res.string.dj_taste_hint
            }
            Column(Modifier.weight(1f).clip(RoundedCornerShape(21.dp))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(
                    accent.copy(alpha = .22f), cs.surfaceContainerHigh)))
                .snowCap().clickable { if (radio) dj = true else mix = true }.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (radio) MaKaDiMiIcons.GraphicEq else MaKaDiMiIcons.LibraryMusic, null, tint = accent)
                    Icon(MaKaDiMiIcons.PlayArrow, null, tint = cs.surface, modifier = Modifier
                        .size(28.dp).background(accent, androidx.compose.foundation.shape.CircleShape).padding(4.dp))
                }
                Text(stringResource(if (radio) Res.string.dj_title else Res.string.daily_tab),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(label), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                    minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    if (dj) DjSheet(onDismiss = { dj = false })
    if (mix) ListeningStudio({ mix = false }, 3)
}

@Composable
internal fun RecentCovers(viewModel: com.kaspercito.makadimi.viewModel.HomeViewModel, coverSize: androidx.compose.ui.unit.Dp) {
    val settings = koinInject<DataStoreManager>()
    val enabled by settings.localTrackingEnabled.collectAsStateWithLifecycle(DataStoreManager.FALSE)
    if (enabled != DataStoreManager.TRUE) return
    val history = koinInject<com.kaspercito.domain.repository.AnalyticsRepository>()
    val repo = koinInject<SongRepository>()
    val player = koinInject<SharedViewModel>()
    val current by player.nowPlayingState.collectAsStateWithLifecycle()
    val id = current?.songEntity?.videoId
    val songs by remember(id, repo, history) {
        flow {
            val ids = history.getPlaybackEventsByOffset(0, 80).first()
                .filter { it.listenedSecond > 0 && it.videoId != id }.map { it.videoId }.distinct().take(12)
            if (ids.isNotEmpty()) {
                val map = repo.getSongsByListVideoId(ids).first().associateBy { it.videoId }
                emit(ids.mapNotNull { map[it] }.filter { it.isAvailable })
            } else emit(emptyList())
        }.catch { emit(emptyList()) }.flowOn(Dispatchers.Default)
    }.collectAsStateWithLifecycle(emptyList())
    if (songs.isEmpty()) return
    val label = stringResource(Res.string.home_replay_recent)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold)
        androidx.compose.foundation.lazy.LazyRow(contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(songs, key = { it.videoId }) { song ->
                Column(Modifier.width(coverSize).clip(RoundedCornerShape(14.dp)).clickable {
                    val track = song.toTrack()
                    viewModel.setQueueData(QueueData.Data(listTracks = arrayListOf(track), firstPlayedTrack = track,
                        playlistId = "RDAMVM" + song.videoId, playlistName = song.title + " Radio",
                        playlistType = PlaylistType.RADIO, continuation = null))
                    viewModel.loadMediaItem(track, type = com.kaspercito.common.Config.SONG_CLICK)
                }) {
                    Box(Modifier.size(coverSize).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                        Icon(MaKaDiMiIcons.LibraryMusic, null, Modifier.align(Alignment.Center))
                        AsyncImage(song.thumbnails, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                        Icon(MaKaDiMiIcons.PlayArrow, null, Modifier.align(Alignment.BottomEnd).padding(8.dp)
                            .size(32.dp).background(androidx.compose.ui.graphics.Color.Black.copy(alpha = .64f),
                                androidx.compose.foundation.shape.CircleShape).padding(5.dp), tint = androidx.compose.ui.graphics.Color.White)
                    }
                    Text(song.title, Modifier.padding(top = 6.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    Text(song.artistName.orEmpty().joinToString(), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private const val LINKS = "space_links_v1"

private fun links(raw: String?) = raw.orEmpty().lineSequence().mapNotNull {
    val key = it.substringBefore('\t')
    val label = it.substringAfter('\t', "").trim()
    if (key.length !in 2..300 || key.first() !in "apyl" || label.isEmpty()) null else key to label
}.distinctBy { it.first }.take(12).toList()

private fun encodeLinks(items: List<Pair<String, String>>) =
    items.joinToString("\n") { it.first + "\t" + it.second }

@Composable
internal fun PinDestination(id: String, title: String) {
    if (title.isBlank() || id.length !in 2..300 || id.any { it.isWhitespace() }) return
    val store = koinInject<DataStoreManager>()
    val raw by remember(store) { store.getString(LINKS).map { it.orEmpty() } }.collectAsStateWithLifecycle(null)
    val current = remember(raw) { links(raw) }
    val pinned = current.any { it.first == id }
    val scope = rememberCoroutineScope()
    var failed by remember { mutableStateOf(false) }
    val full = !pinned && current.size >= 12
    TextButton({
        scope.launch {
            val updated = if (pinned) current.filterNot { it.first == id }
                else listOf(id to title.replace(Regex("\\s+"), " ").trim().take(100)) + current
            try {
                store.putString(LINKS, encodeLinks(updated))
                failed = false
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { failed = true }
        }
    }, enabled = raw != null && !full) {
        Icon(if (pinned) MaKaDiMiIcons.Check else MaKaDiMiIcons.Home, null, tint = androidx.compose.ui.graphics.Color.White,
            modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(when {
            failed -> Res.string.studio_write_error
            full -> Res.string.space_full
            pinned -> Res.string.space_unpin
            else -> Res.string.space_pin
        }), color = androidx.compose.ui.graphics.Color.White)
    }
}

@Composable
private fun PinnedDestinations(store: DataStoreManager, nav: androidx.navigation.NavController) {
    val raw = setting(store, LINKS)
    val current = remember(raw) { links(raw) }
    val scope = rememberCoroutineScope()
    var failed by remember { mutableStateOf(false) }
    if (current.isEmpty()) return
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((id, label) in current) {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.clickable {
                        val target = id.drop(1)
                        when (id.first()) {
                            'a' -> nav.navigate(ArtistDestination(target))
                            'l' -> target.toLongOrNull()?.let { nav.navigate(LocalPlaylistDestination(it)) }
                            else -> nav.navigate(PlaylistDestination(target, id.first() == 'y'))
                        }
                    }.padding(start = 12.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (id.first() == 'a') MaKaDiMiIcons.Groups else MaKaDiMiIcons.LibraryMusic, null,
                            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(label, Modifier.padding(start = 6.dp).widthIn(max = 152.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton({
                        scope.launch {
                            try { store.putString(LINKS, encodeLinks(current.filterNot { it.first == id })); failed = false }
                            catch (e: CancellationException) { throw e }
                            catch (_: Exception) { failed = true }
                        }
                    }) { Icon(MaKaDiMiIcons.Close, stringResource(Res.string.space_unpin) + " " + label, Modifier.size(16.dp)) }
                }
            }
        }
    }
    if (failed) Text(stringResource(Res.string.studio_write_error), color = MaterialTheme.colorScheme.error)
}
