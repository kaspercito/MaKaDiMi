package com.kaspercito.makadimi.ui.screen.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import com.kaspercito.domain.data.model.browse.album.Track
import com.kaspercito.domain.data.model.searchResult.songs.Artist
import com.kaspercito.domain.data.model.searchResult.songs.Thumbnail
import com.kaspercito.domain.manager.DataStoreManager
import com.kaspercito.domain.repository.SongRepository
import org.koin.compose.koinInject
import com.kaspercito.domain.utils.toTrack
import com.kaspercito.makadimi.ui.icon.*
import com.kaspercito.makadimi.viewModel.SharedViewModel
import com.kaspercito.makadimi.viewModel.UIEvent
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Serializable
internal data class RemoteSong(val id: String, val title: String, val artist: String, val explicit: Boolean, val seconds: Int = 0) {
    fun valid() = id.matches(Regex("[a-zA-Z0-9_-]{11}")) && title.length <= 160 && artist.length <= 120 && seconds in 0..86400
    fun track() = Track(null, listOf(Artist(null, artist)), null, seconds.takeIf { it > 0 }, true, explicit, null,
        listOf(Thumbnail(360, "https://i.ytimg.com/vi/$id/hqdefault.jpg", 480)),
        title, id, null, null, null, null)
}
internal data class SharedTaste(
    val shared: List<RemoteSong>,
    val discoveries: List<RemoteSong>,
    val artists: List<String>,
    val blend: List<RemoteSong>,
) {
    val percent: Int get() = if (blend.isEmpty()) 0 else (shared.size * 100 + blend.size / 2) / blend.size
}

internal fun sharedTaste(mine: List<RemoteSong>, theirs: List<RemoteSong>): SharedTaste {
    val a = mine.distinctBy { it.id }
    val b = theirs.distinctBy { it.id }
    val mineIds = a.map { it.id }.toSet()
    val theirIds = b.map { it.id }.toSet()
    // A credit is a whole string. Splitting commas would break some artist names.
    val credits = b.map { it.artist.trim().lowercase() }.toSet()
    val artists = a.map { it.artist.trim() }.filter { it.isNotBlank() && it.lowercase() in credits }
        .distinctBy { it.lowercase() }
    val blend = (0 until maxOf(a.size, b.size)).flatMap { i ->
        listOfNotNull(a.getOrNull(i), b.getOrNull(i))
    }.distinctBy { it.id }
    return SharedTaste(a.filter { it.id in theirIds }, b.filterNot { it.id in mineIds }, artists, blend)
}

private const val BLEND_KEY = "match_saved_v1"

@Composable
private fun LocalBlend(player: SharedViewModel, proposed: List<RemoteSong>? = null) {
    val store = koinInject<DataStoreManager>()
    val scope = rememberCoroutineScope()
    val raw by remember(store) { store.getString(BLEND_KEY) }.collectAsState(null)
    var copiedBlend by remember(raw) { mutableStateOf(false) }
    val saved = remember(raw) {
        runCatching { Json.decodeFromString<List<RemoteSong>>(raw.orEmpty()) }
            .getOrDefault(emptyList()).filter { it.valid() }.distinctBy { it.id }.take(32)
    }
    var failed by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf(false) }
    fun update(list: List<RemoteSong>) {
        scope.launch {
            try {
                store.putString(BLEND_KEY, if (list.isEmpty()) "" else Json.encodeToString(list))
                failed = false
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { failed = true }
        }
    }
    if (proposed != null) {
        OutlinedButton({
            if (saved.isEmpty()) update(proposed) else pending = true
        }, enabled = proposed != saved) {
            Text(stringResource(if (proposed == saved) Res.string.blend_saved else Res.string.blend_save))
        }
    } else if (saved.isNotEmpty()) {
        Text(stringResource(Res.string.blend_saved) + " · " + saved.size, style = MaterialTheme.typography.titleMedium)
        Text(saved.take(3).joinToString(" · ") { it.title }, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            FilledTonalButton({ player.addListToQueue(ArrayList(saved.map { it.track() })) }) {
                Text(stringResource(Res.string.add_to_queue))
            }
            TextButton({
                val list = saved.joinToString("\n") { it.title.replace('\n', ' ') + " · https://music.youtube.com/watch?v=" + it.id }
                com.kaspercito.makadimi.expect.copyToClipboard("MaKa Match", list)
                copiedBlend = true
            }) { Text(stringResource(if (copiedBlend) Res.string.copied_to_clipboard else Res.string.blend_copy)) }
            TextButton({ pending = true }) { Text(stringResource(Res.string.studio_clear)) }
        }
    }
    if (failed) Text(stringResource(Res.string.studio_write_error), color = MaterialTheme.colorScheme.error)
    if (pending) AlertDialog(
        onDismissRequest = { pending = false },
        title = { Text(stringResource(if (proposed == null) Res.string.blend_delete else Res.string.blend_replace)) },
        confirmButton = { TextButton({ update(proposed.orEmpty()); pending = false }) { Text(stringResource(Res.string.blend_confirm)) } },
        dismissButton = { TextButton({ pending = false }) { Text(stringResource(Res.string.catalog_close)) } },
    )
}

@Composable
private fun TasteCard(mine: List<RemoteSong>, theirs: List<RemoteSong>, player: SharedViewModel) {
    val report = remember(mine, theirs) { sharedTaste(mine, theirs) }
    val colors = MaterialTheme.colorScheme
    var explore by remember(report) { mutableStateOf(report.shared.isEmpty()) }
    Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp), color = colors.surfaceContainerHigh) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("MaKa Match", style = MaterialTheme.typography.titleLarge)
            Text(report.percent.toString() + "%", style = MaterialTheme.typography.displaySmall, color = colors.primary)
            LinearProgressIndicator(progress = { report.percent / 100f }, modifier = Modifier.fillMaxWidth())
            Text(stringResource(Res.string.match_ratio, report.shared.size, report.blend.size),
                style = MaterialTheme.typography.bodyMedium)
            if (report.artists.isNotEmpty()) Text(stringResource(Res.string.match_artists) + " · " +
                report.artists.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                com.kaspercito.makadimi.ui.component.MusicPill(stringResource(Res.string.match_same), !explore, { explore = false })
                com.kaspercito.makadimi.ui.component.MusicPill(stringResource(Res.string.match_new), explore, { explore = true })
            }
            val items = if (explore) report.discoveries else report.shared
            if (items.isEmpty()) Text(stringResource(if (explore) Res.string.match_none_new else Res.string.match_none_same))
            items.forEach { song ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(song.title, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(song.artist, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1)
                    }
                    IconButton({ player.addListToQueue(arrayListOf(song.track())) }) {
                        Icon(MaKaDiMiIcons.PlaylistAdd, stringResource(Res.string.add_to_queue) + " · " + song.title)
                    }
                }
            }
            LocalBlend(player, report.blend)
            Button({ player.addListToQueue(ArrayList(report.blend.map { it.track() })) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.peer_blend) + " · " + report.blend.size, color = colors.onPrimary)
            }
        }
    }
}

@Serializable
internal data class RemoteFrame(val kind: String, val text: String = "", val number: Int = 0,
    val songs: List<RemoteSong> = emptyList())

internal expect fun validInvite(code: String): Boolean
internal expect suspend fun connectPeer(invite: String?, outgoing: Channel<RemoteFrame>,
    onCode: (String) -> Unit, onReady: () -> Unit, receive: (RemoteFrame) -> Unit)
@Composable internal expect fun PeerScanner(onCode: (String) -> Unit)

private fun Track.portable() = RemoteSong(videoId, title.take(160), artists.orEmpty().joinToString { it.name }.take(120), isExplicit, durationSeconds?.coerceIn(0, 86400) ?: 0)

@Composable
internal fun ConnectPanel(player: SharedViewModel, settings: DataStoreManager) {
    var running by remember { mutableStateOf(false) }
    var invite by remember { mutableStateOf<String?>(null) }
    var failure by remember { mutableStateOf(false) }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    if (!running) {
        Text(stringResource(Res.string.peer_help))
        if (failure) Text(stringResource(Res.string.peer_error), color = MaterialTheme.colorScheme.error)
        if (com.kaspercito.makadimi.getPlatform() == com.kaspercito.makadimi.Platform.Desktop) Button({ invite = null; running = true }) { Text(stringResource(Res.string.peer_host)) }
        PeerScanner { invite = it; running = true }
        LocalBlend(player)
        return
    }
    DisposableEffect(owner) {
        val listener = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) running = false
        }
        owner.lifecycle.addObserver(listener)
        onDispose { owner.lifecycle.removeObserver(listener) }
    }
    val scope = rememberCoroutineScope()
    val host = invite == null
    val pipe = remember { Channel<RemoteFrame>(32) }
    var qr by remember { mutableStateOf("") }
    var ready by remember { mutableStateOf(false) }
    var remote by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var chat by remember { mutableStateOf(listOf<String>()) }
    val reactions = listOf("♡", "🔥", "🎧", "✨")
    var reactionsSent by remember { mutableStateOf(0) }
    var reactionsReceived by remember { mutableStateOf(0) }
    var sharedTitles by remember { mutableStateOf(emptyList<String>()) }
    var summaryVisible by remember { mutableStateOf(false) }
    var queue by remember { mutableStateOf<RemoteFrame?>(null) }
    var grant by remember { mutableStateOf(false) }
    var allowed by remember { mutableStateOf(false) }
    var theirPicks by remember { mutableStateOf(emptyList<RemoteSong>()) }
    var myPicks by remember { mutableStateOf(emptyList<RemoteSong>()) }
    var peerVote by remember { mutableStateOf(false) }
    var myVote by remember { mutableStateOf(false) }
    val songs = koinInject<SongRepository>()
    val own by player.nowPlayingState.collectAsState()
    val ownId = own?.mediaItem?.mediaId
    var hostSong by remember { mutableStateOf("") }
    var pickProblem by remember { mutableStateOf(false) }
    LaunchedEffect(ownId) {
        if (host) {
            myVote = false
            peerVote = false
            hostSong = ownId.orEmpty()
            pipe.trySend(RemoteFrame("song", hostSong))
        }
    }
    LaunchedEffect(grant) { if (host) pipe.trySend(RemoteFrame("grant", number = if (grant) 1 else 0)) }
    LaunchedEffect(myVote, peerVote, ownId) {
        if (host && myVote && peerVote && hostSong.isNotEmpty() && hostSong == ownId) {
            peerVote = false
            myVote = false
            player.onUIEvent(UIEvent.Next)
        }
    }
    val me = stringResource(Res.string.peer_me)
    val other = stringResource(Res.string.peer_other)
    fun post(s: String) {
        if (s.isNotBlank() && pipe.trySend(RemoteFrame("chat", s.take(180))).isSuccess) {
            chat = (chat + "$me · $s").takeLast(12)
            if (s in reactions) reactionsSent++
            if (s == message) message = ""
        }
    }
    LaunchedEffect(Unit) {
        failure = false
        try {
            connectPeer(invite, pipe, { qr = it }, { ready = true; qr = "" }) { frame ->
                when (frame.kind) {
                    "picks" -> if (frame.songs.size in 1..16 && frame.songs.all { it.valid() }) theirPicks = frame.songs.distinctBy { it.id }
                    "grant" -> if (!host) allowed = frame.number == 1
                    "song" -> if (!host) {
                        hostSong = frame.text.take(100)
                        myVote = false
                        peerVote = false
                    }
                    "vote" -> if (hostSong.isNotBlank() && frame.text == hostSong) peerVote = frame.number == 1
                    "chat" -> {
                        if (frame.text in reactions) reactionsReceived++
                        chat = (chat + "$other · " + frame.text.take(180)).takeLast(12)
                    }
                    "state" -> remote = frame.text.take(300)
                    "queue" -> if (frame.songs.size in 1..16 && frame.songs.all { it.valid() }) queue = frame
                    "play" -> if (host && grant) player.onUIEvent(UIEvent.PlayPause)
                    "next" -> if (host && grant) player.onUIEvent(UIEvent.Next)
                    "prev" -> if (host && grant) player.onUIEvent(UIEvent.Previous)
                    "volume" -> if (host && grant) player.onUIEvent(UIEvent.UpdateVolume(frame.number.coerceIn(0,100) / 100f))
                }
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { failure = true }
        finally { running = false; pipe.close() }
    }
    OutlinedButton({ running = false }) { Text(stringResource(Res.string.peer_stop)) }
    if (!ready) {
        if (qr.isNotEmpty()) RoomMatrix(qr) else LinearProgressIndicator(Modifier.fillMaxWidth())
        return
    }
    Text(stringResource(Res.string.peer_ready), style = MaterialTheme.typography.titleLarge)
    Text(stringResource(Res.string.peer_other) + " · " + remote)
    val controlState by player.controllerState.collectAsState()
    val title = own?.songEntity?.title.orEmpty().trim()
    val together = controlState.isPlaying && title.length in 1..159 &&
        remote.startsWith("▶ ") && remote.drop(2).trim().equals(title, ignoreCase = true)
    LaunchedEffect(together, title, ownId) {
        if (together) {
            kotlinx.coroutines.delay(10_000L)
            if (sharedTitles.none { it.equals(title, ignoreCase = true) }) {
                sharedTitles = (sharedTitles + title).takeLast(100)
            }
        }
    }
    TextButton({ summaryVisible = !summaryVisible }) {
        Text(stringResource(Res.string.session_together, sharedTitles.size))
    }
    if (summaryVisible) {
        Text(stringResource(Res.string.session_hint), style = MaterialTheme.typography.bodySmall)
        Text(stringResource(Res.string.session_reactions, reactionsSent, reactionsReceived))
        sharedTitles.takeLast(5).asReversed().forEach { name -> Text("♪  " + name) }
    }
    LaunchedEffect(player) {
        combine(player.nowPlayingState, player.controllerState) { track, control ->
            (if (control.isPlaying) "▶ " else "Ⅱ ") + track?.songEntity?.title.orEmpty().take(160)
        }.distinctUntilChanged().collect { pipe.trySend(RemoteFrame("state", it)) }
    }
    if (host) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.peer_grant), Modifier.weight(1f))
            Switch(grant, { grant = it })
        }
    } else {
        Row {
            listOf("prev" to MaKaDiMiIcons.SkipPrevious, "play" to MaKaDiMiIcons.PlayCircle,
                "next" to MaKaDiMiIcons.SkipNext).forEach { (kind, icon) ->
                IconButton({ pipe.trySend(RemoteFrame(kind)) }, enabled = allowed) {
                    Icon(icon, stringResource(when (kind) {
                        "prev" -> Res.string.studio_prev_song
                        "next" -> Res.string.studio_next_song
                        else -> Res.string.peer_toggle
                    }))
                }
            }
        }
        var volume by remember { mutableFloatStateOf(.5f) }
        Text(stringResource(Res.string.peer_volume))
        Slider(volume, { volume = it }, enabled = allowed, onValueChangeFinished = {
            pipe.trySend(RemoteFrame("volume", number = (volume * 100).toInt()))
        })
    }
    if (hostSong.isNotBlank()) {
        FilterChip(selected = myVote, onClick = {
            myVote = !myVote
            pipe.trySend(RemoteFrame("vote", hostSong, if (myVote) 1 else 0))
        }, label = { Text(stringResource(Res.string.peer_vote) + " · " + listOf(myVote, peerVote).count { it } + "/2") })
    }
    OutlinedButton({
        scope.launch {
            try {
                val picks = withContext(Dispatchers.Default) {
                    songs.getLikedSongs().first().asSequence().map { it.toTrack().portable() }
                        .filter { it.valid() }.distinctBy { it.id }.take(16).toList()
                }
                pickProblem = picks.isEmpty() || !pipe.trySend(RemoteFrame("picks", songs = picks)).isSuccess
                if (!pickProblem) myPicks = picks
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { pickProblem = true }
        }
    }) { Text(stringResource(Res.string.peer_picks)) }
    if (pickProblem) Text(stringResource(Res.string.peer_missing))
    if (myPicks.isNotEmpty()) Text(stringResource(Res.string.peer_sent) + " · " + myPicks.size)
    if (theirPicks.isNotEmpty()) {
        Text(stringResource(Res.string.peer_inbox) + " · " + theirPicks.size)
        if (myPicks.isNotEmpty()) {
            TasteCard(myPicks, theirPicks, player)
        }
    }
    val current = own
    var unsupported by remember { mutableStateOf(false) }
    OutlinedButton(onClick = {
        val seed = current?.songEntity?.toTrack()?.portable()
        if (seed == null || !seed.valid()) unsupported = true
        else {
            unsupported = false
            val list = player.getQueueDataState().value?.data?.listTracks.orEmpty()
            val i = list.indexOfFirst { it.videoId == seed.id }
            val next = if (i < 0) emptyList() else list.asSequence().drop(i + 1).take(15).toList().map { it.portable() }.filter { it.valid() }
            pipe.trySend(RemoteFrame("queue", number = (player.timeline.value.current / 1000).toInt(), songs = listOf(seed) + next))
        }
    }) { Text(stringResource(Res.string.peer_send)) }
    if (unsupported) Text(stringResource(Res.string.peer_missing))
    queue?.let { offer ->
        Text(offer.songs.first().title + " · " + offer.songs.size + " " + stringResource(Res.string.peer_count))
        Button(onClick = {
            queue = null
            scope.launch {
                val seed = offer.songs.first()
                settings.setAiDj(false)
                player.startDjSession(seed.track(), emptyList(), flow { offer.songs.drop(1).forEach { emit(it.track()) } })
                if (offer.number > 0) withTimeoutOrNull(12_000) {
                    player.nowPlayingState.first { it?.mediaItem?.mediaId == seed.id }
                    val t = player.timeline.first { it.total > 0 && !it.loading }
                    if (!t.isLive && player.nowPlayingState.value?.mediaItem?.mediaId == seed.id &&
                        offer.number * 1000L < t.total) player.onUIEvent(UIEvent.UpdateProgress(offer.number * 100000f / t.total))
                }
            }
        }) { Text(stringResource(Res.string.peer_accept)) }
        OutlinedButton({ player.addListToQueue(ArrayList(offer.songs.map { it.track() })); queue = null }) {
            Text(stringResource(Res.string.peer_append))
        }
        TextButton({ queue = null }) { Text(stringResource(Res.string.studio_clear)) }
    }
    chat.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
    Row { reactions.forEach { reaction -> TextButton({ post(reaction) }) { Text(reaction) } } }
    OutlinedTextField(message, { message = it.take(180) }, modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(Res.string.peer_chat)) }, trailingIcon = {
            IconButton({ post(message) }) { Icon(MaKaDiMiIcons.ArrowForwardIos, stringResource(Res.string.peer_message)) }
        })
}
