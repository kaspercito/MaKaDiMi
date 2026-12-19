package com.kaspercito.makadimi.ui.screen.player.content
import com.kaspercito.makadimi.ui.component.lyrics.ShareLyricsSheet
import com.kaspercito.makadimi.ui.component.lyrics.toShareLyricsLines

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kaspercito.domain.dj.DjSession
import com.kaspercito.domain.manager.DataStoreManager
import com.kaspercito.domain.manager.MusicOption
import com.kaspercito.makadimi.expect.shareUrl
import com.kaspercito.makadimi.viewModel.SharedViewModel
import com.kaspercito.makadimi.viewModel.UIEvent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.math.abs

@Composable
internal fun InlinePlayerLyrics(state: NowPlayingContentState, onExpand: (() -> Unit)? = null) {
    val settings = koinInject<DataStoreManager>()
    val scope = rememberCoroutineScope()
    val mode by remember(settings) { settings.musicOption(MusicOption.LYRICS) }.collectAsState("0")
    var options by remember { mutableStateOf(false) }
    val data = state.screenData.lyricsData
    val line = data?.lyrics?.lines?.getOrNull(state.currentLyricLineIndex)
    val original = line?.words?.stripRichSyncTimestamps().orEmpty()
    val start = line?.startTimeMs?.toLongOrNull()
    val translated = remember(mode, start, data?.translatedLyrics) {
        if (mode == "0" || mode == "1" || start == null) null else
            data?.translatedLyrics?.first?.lines.orEmpty()
                .minByOrNull { abs((it.startTimeMs.toLongOrNull() ?: -10000L) - start) }
                ?.takeIf { abs((it.startTimeMs.toLongOrNull() ?: -10000L) - start) <= 1000L }
                ?.words?.stripRichSyncTimestamps()?.takeIf { it.isNotBlank() && it != original }
    }
    val visible = mode != "0"
    val text = when {
        original.isBlank() -> stringResource(Res.string.inline_lyrics_unavailable)
        translated == null -> original
        mode == "3" -> original + "\n" + translated
        else -> translated
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (visible && com.kaspercito.makadimi.ui.theme.winterEffect("winter_lyrics")) {
            Text("❄ ", color = if (state.currentLyricLineIndex % 2 == 0) androidx.compose.ui.graphics.Color(0xFF97EBDA)
                else androidx.compose.ui.graphics.Color(0xFFFFDDA8))
        }
        Text(if (visible) text else "", Modifier.weight(1f).clickable { if (onExpand != null) onExpand() else options = true },
            style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        TextButton(onClick = { scope.launch { settings.setMusicOption(MusicOption.LYRICS, if (visible) "0" else "3") } }) {
            Text(stringResource(if (visible) Res.string.inline_lyrics_hide else Res.string.inline_lyrics_show))
        }
        TextButton(onClick = { options = true }) { Text("ES/EN") }
    }
    var sharing by remember(state.screenData.nowPlayingTitle) { mutableStateOf(false) }
    if (sharing && data != null) {
        ShareLyricsSheet(
            lines = data.toShareLyricsLines(), songTitle = state.screenData.nowPlayingTitle,
            artistName = state.screenData.artistName, artwork = state.screenData.bitmap,
            seedColor = state.startColor.value, initialLineIndex = state.currentLyricLineIndex,
            onDismiss = { sharing = false },
        )
    }
    if (!options) return
    val exclusions by remember(settings) { settings.musicOption(MusicOption.DISLIKED) }.collectAsState("")
    val blocked = remember(exclusions) { exclusions.lines().filter { it.isNotBlank() && it != "0" }.distinct() }
    var confirmReset by remember(exclusions) { mutableStateOf(false) }
    val vm = koinInject<SharedViewModel>()
    val now by vm.nowPlayingState.collectAsState()
    val songId = now?.mediaItem?.mediaId
    val saved by remember(settings) { settings.musicOption(MusicOption.QUOTES) }.collectAsState("")
    val quotes = remember(saved) { saved.lines().filter { it.isNotBlank() && it != "0" } }
    val title = state.screenData.nowPlayingTitle
    val language by remember(settings) { settings.translationLanguage }.collectAsState("es")
    val auto by remember(settings) { settings.musicOption(MusicOption.AUTO_LANGUAGE) }.collectAsState("0")
    val quote = (original + "  —  " + title).replace('\n', ' ')
    AlertDialog(
        onDismissRequest = { options = false },
        title = { Text(stringResource(Res.string.flow_options)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    FilterChip(selected = auto == "1" && mode != "1", onClick = {
                        scope.launch {
                            settings.setMusicOption(MusicOption.AUTO_LANGUAGE, "1")
                            settings.setMusicOption(MusicOption.LYRICS, "3")
                        }
                    }, label = { Text("Auto") })
                    listOf("es", "en").forEach { code ->
                        FilterChip(selected = auto != "1" && language == code && mode in listOf("2", "3"), onClick = {
                            scope.launch {
                                settings.setMusicOption(MusicOption.AUTO_LANGUAGE, "0")
                                settings.setTranslationLanguage(code)
                                settings.setMusicOption(MusicOption.LYRICS, "2")
                            }
                        }, label = { Text(code.uppercase()) })
                    }
                    FilterChip(selected = mode == "1", onClick = {
                        scope.launch { settings.setMusicOption(MusicOption.LYRICS, "1") }
                    }, label = { Text(stringResource(Res.string.flow_original)) })
                    FilterChip(selected = mode == "3", onClick = {
                        scope.launch { settings.setMusicOption(MusicOption.LYRICS, "3") }
                    }, label = { Text(stringResource(Res.string.flow_both)) })
                }
                Text(text)
                if (mode in listOf("2", "3") && translated == null) Text(stringResource(Res.string.flow_missing), style = MaterialTheme.typography.bodySmall)
                TextButton(enabled = original.isNotBlank() && quote !in quotes, onClick = {
                    scope.launch { settings.setMusicOption(MusicOption.QUOTES, (listOf(quote) + quotes).take(100).joinToString("\n")) }
                }) { Text(stringResource(Res.string.flow_save)) }
                TextButton(enabled = original.isNotBlank(), onClick = { options = false; sharing = true }) {
                    Text(stringResource(Res.string.share_lyrics))
                }
                TextButton(enabled = songId != null, onClick = {
                    scope.launch {
                        val id = songId ?: return@launch
                        val current = settings.musicOption(MusicOption.DISLIKED).first().lines()
                            .filter { it.isNotBlank() && it != "0" }
                        val remove = id in current
                        val ids = if (remove) current.filterNot { it == id } else (listOf(id) + current).distinct().take(500)
                        settings.setMusicOption(MusicOption.DISLIKED, ids.joinToString("\n"))
                        DjSession.rejected = ids.toSet()
                        if (!remove && vm.nowPlayingState.value?.mediaItem?.mediaId == id) vm.onUIEvent(UIEvent.Next)
                        options = false
                    }
                }) { Text(stringResource(if (songId != null && songId in blocked) Res.string.dj_restore_song else Res.string.flow_reject)) }
                if (blocked.isNotEmpty()) {
                    TextButton(onClick = {
                        if (!confirmReset) confirmReset = true
                        else scope.launch {
                            settings.setMusicOption(MusicOption.DISLIKED, "")
                            DjSession.rejected = emptySet()
                            confirmReset = false
                        }
                    }) {
                        Text(if (confirmReset) stringResource(Res.string.dj_confirm_reset, blocked.size)
                            else stringResource(Res.string.flow_reset))
                    }
                }
                if (quotes.isNotEmpty()) Text(stringResource(Res.string.flow_saved), style = MaterialTheme.typography.titleMedium)
                quotes.forEach { entry ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(modifier = Modifier.weight(1f), onClick = { shareUrl("MaKaDiMi", entry) }) { Text(entry) }
                        TextButton(onClick = { scope.launch {
                            settings.setMusicOption(MusicOption.QUOTES, (quotes - entry).joinToString("\n"))
                        } }) { Text("×") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { options = false }) { Text(stringResource(Res.string.catalog_close)) } },
    )
}
