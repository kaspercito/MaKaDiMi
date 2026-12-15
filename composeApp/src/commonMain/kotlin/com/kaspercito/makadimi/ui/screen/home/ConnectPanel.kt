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
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Serializable
internal data class RemoteSong(val id: String, val title: String, val artist: String, val explicit: Boolean, val seconds: Int = 0) {
    fun valid() = id.matches(Regex("[a-zA-Z0-9_-]{11}")) && title.length <= 160 && artist.length <= 120 && seconds in 0..86400
    fun track() = Track(null, listOf(Artist(null, artist)), null, seconds.takeIf { it > 0 }, true, explicit, null,
        listOf(Thumbnail(360, "https://i.ytimg.com/vi/$id/hqdefault.jpg", 480)),
        title, id, null, null, null, null)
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
            message = ""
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
                    "chat" -> chat = (chat + "$other · " + frame.text.take(180)).takeLast(12)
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
            val common = myPicks.map { it.id }.intersect(theirPicks.map { it.id }.toSet())
            Text(stringResource(Res.string.peer_match) + " · " + common.size + " / " + minOf(myPicks.size, theirPicks.size))
            OutlinedButton({
                val blend = (0 until maxOf(myPicks.size, theirPicks.size)).flatMap { i ->
                    listOfNotNull(myPicks.getOrNull(i), theirPicks.getOrNull(i))
                }.distinctBy { it.id }
                player.addListToQueue(ArrayList(blend.map { it.track() }))
            }) { Text(stringResource(Res.string.peer_blend)) }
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
    Row { listOf("♡", "🔥", "🎧", "✨").forEach { reaction -> TextButton({ post(reaction) }) { Text(reaction) } } }
    OutlinedTextField(message, { message = it.take(180) }, modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(Res.string.peer_chat)) }, trailingIcon = {
            IconButton({ post(message) }) { Icon(MaKaDiMiIcons.ArrowForwardIos, stringResource(Res.string.peer_message)) }
        })
}
