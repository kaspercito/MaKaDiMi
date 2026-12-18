package com.kaspercito.makadimi.ui.screen.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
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
private val layouts = listOf("spqd", "pqs", "dpsq", "ps")
private val fields = "spqd"
internal fun spaceOrder(raw: String?, profile: Int): String {
    val valid = raw?.filter { it in fields }?.toList()?.distinct()?.joinToString("")
    return valid?.takeIf { it.isNotEmpty() } ?: layouts[profile.coerceIn(layouts.indices)]
}

@Composable
private fun setting(store: DataStoreManager, key: String): String? {
    val value by remember(store, key) { store.getString(key) }.collectAsStateWithLifecycle(null)
    return value
}

@Composable
private fun profile(store: DataStoreManager) =
    setting(store, PROFILE)?.toIntOrNull()?.coerceIn(layouts.indices) ?: 0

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
        val names = listOf(Res.string.space_default, Res.string.space_study, Res.string.space_game, Res.string.space_sleep)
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
                    Text(title, Modifier.weight(1f))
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
            TextButton({ put(key, layouts[selected]) }) { Text(stringResource(Res.string.space_reset)) }
        }
        if (failed) Text(stringResource(Res.string.studio_write_error), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
internal fun SpaceDashboard(nav: androidx.navigation.NavController, openPlayer: () -> Unit) {
    val settings = koinInject<DataStoreManager>()
    val selected = profile(settings)
    val order = spaceOrder(setting(settings, "space_layout_$selected"), selected)
    val hideStudio = setting(settings, "studio_hide") == "1"
    val hideDj = setting(settings, "studio_hide_dj") == "1"
    val gap = if (selected == 0) 10.dp else 6.dp
    val blocks = order.filterNot { (it == 's' && hideStudio) || (it == 'd' && hideDj) }
    @Composable fun block(code: Char) {
        key(code) {
            when (code) {
                's' -> StudioEntry()
                'p' -> HomeListeningCard(openPlayer)
                'q' -> Box(Modifier.padding(horizontal = 14.dp)) { HomeQuickAccess(nav) }
                'd' -> DjHeroCard()
                else -> Unit
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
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
