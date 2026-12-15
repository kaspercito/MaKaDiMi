package com.kaspercito.makadimi.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kaspercito.makadimi.viewModel.SharedViewModel
import com.kaspercito.makadimi.viewModel.UIEvent
import kotlinx.coroutines.flow.collect
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private data class Segment(val id: String, val start: Long, val end: Long? = null)
private var segment by mutableStateOf<Segment?>(null)

@Composable
internal fun SegmentObserver(player: SharedViewModel) {
    val selected = segment ?: return
    LaunchedEffect(selected, player) {
        player.nowPlayingState.collect { track ->
            if (track?.mediaItem?.mediaId != selected.id) segment = null
        }
    }
    val end = selected.end ?: return
    LaunchedEffect(selected, player, end) {
        var returning = false
        player.timeline.collect { t ->
            if (player.nowPlayingState.value?.mediaItem?.mediaId != selected.id ||
                t.isLive || t.isCrossfading || t.total < end
            ) {
                segment = null
            } else if (!t.loading && t.current < end) {
                returning = false
            } else if (!t.loading && !returning && t.current >= end) {
                returning = true
                player.onUIEvent(UIEvent.UpdateProgress(selected.start * 100f / t.total))
            }
        }
    }
}

private fun positionLabel(ms: Long) = (ms / 60000).toString() + ":" + (ms / 1000 % 60).toString().padStart(2, '0')

@Composable
internal fun SegmentControls(player: SharedViewModel = koinInject()) {
    val track by player.nowPlayingState.collectAsStateWithLifecycle()
    val t by player.timeline.collectAsStateWithLifecycle()
    val id = track?.mediaItem?.mediaId?.takeIf { it.isNotBlank() } ?: return
    if (t.isLive || t.total <= 3000L || t.isCrossfading) return
    val current = segment?.takeIf { it.id == id }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Text(stringResource(Res.string.studio_loop), style = MaterialTheme.typography.titleSmall)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = current != null, onClick = { segment = Segment(id, t.current) },
                enabled = !t.loading && t.current in 0L..(t.total - 3000L),
                label = { Text("A  " + positionLabel(current?.start ?: t.current)) })
            FilterChip(selected = current?.end != null, onClick = { segment = current?.copy(end = t.current) },
                enabled = !t.loading && current != null && t.current >= current.start + 2000L && t.current < t.total - 500L,
                label = { Text("B  " + (current?.end?.let(::positionLabel) ?: "—")) })
            if (current != null) TextButton({ segment = null }) { Text(stringResource(Res.string.studio_clear)) }
        }
    }
}
