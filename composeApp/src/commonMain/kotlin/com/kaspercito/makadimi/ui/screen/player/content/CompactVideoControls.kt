package com.kaspercito.makadimi.ui.screen.player.content

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.kaspercito.makadimi.ui.icon.*
import com.kaspercito.makadimi.viewModel.UIEvent
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun BoxScope.CompactVideoControls(state: NowPlayingContentState, actions: NowPlayingContentActions) {
    val controls = state.controllerState
    val timeline = state.timelineState
    Row(Modifier.align(Alignment.Center).fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        TransportButton(MaKaDiMiIcons.SkipPrevious, stringResource(Res.string.video_previous), controls.isPreviousAvailable) { actions.onUIEvent(UIEvent.Previous) }
        TransportButton(MaKaDiMiIcons.Replay5, "−5 s") { actions.onUIEvent(UIEvent.Backward) }
        TransportButton(
            if (controls.isPlaying) MaKaDiMiIcons.Pause else MaKaDiMiIcons.PlayArrow,
            stringResource(if (controls.isPlaying) Res.string.video_pause else Res.string.video_play),
        ) { actions.onUIEvent(UIEvent.PlayPause) }
        TransportButton(MaKaDiMiIcons.Forward5, "+5 s") { actions.onUIEvent(UIEvent.Forward) }
        TransportButton(MaKaDiMiIcons.SkipNext, stringResource(Res.string.video_next), controls.isNextAvailable) { actions.onUIEvent(UIEvent.Next) }
    }
    if (!timeline.isLive && timeline.total > 0) {
        var drag by remember(state.currentOrderIndex) { mutableStateOf<Float?>(null) }
        Slider(
            value = drag ?: (timeline.current.toFloat() / timeline.total).coerceIn(0f, 1f),
            onValueChange = { drag = it },
            onValueChangeFinished = {
                drag?.let { actions.onUIEvent(UIEvent.UpdateProgress(it * 100f)) }
                drag = null
            },
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 14.dp),
        )
    }
}

@Composable
private fun TransportButton(icon: ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(icon, label, tint = Color.White.copy(alpha = if (enabled) 1f else 0.45f))
    }
}
