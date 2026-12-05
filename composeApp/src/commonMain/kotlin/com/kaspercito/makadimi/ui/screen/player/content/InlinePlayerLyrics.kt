package com.kaspercito.makadimi.ui.screen.player.content

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

@Composable
internal fun InlinePlayerLyrics(state: NowPlayingContentState) {
    if (state.screenData.fullscreenCanvas() != null) return
    var visible by rememberSaveable { mutableStateOf(false) }
    val lyrics = state.screenData.lyricsData
    val line = lyrics?.lyrics?.lines?.getOrNull(state.currentLyricLineIndex)
    val start = line?.startTimeMs?.toLongOrNull()
    val translation = if (visible && start != null) {
        lyrics?.translatedLyrics?.first?.lines.orEmpty()
            .mapNotNull { candidate -> candidate.startTimeMs.toLongOrNull()?.let { abs(it - start) to candidate.words } }
            .minByOrNull { it.first }
            ?.takeIf { it.first <= 1_000 }?.second?.stripRichSyncTimestamps()?.takeIf { it.isNotBlank() }
    } else null
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (visible) translation ?: line?.words?.stripRichSyncTimestamps() ?: stringResource(Res.string.inline_lyrics_unavailable) else "",
            modifier = Modifier.weight(1f),
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        TextButton(onClick = { visible = !visible }) {
            Text(stringResource(if (visible) Res.string.inline_lyrics_hide else Res.string.inline_lyrics_show), color = Color.White)
        }
    }
}
