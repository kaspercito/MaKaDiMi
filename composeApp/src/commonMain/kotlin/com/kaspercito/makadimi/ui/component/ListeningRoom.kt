package com.kaspercito.makadimi.ui.component

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.*
import coil3.compose.AsyncImage
import com.kaspercito.makadimi.ui.icon.*
import com.kaspercito.makadimi.ui.theme.LocalReducedEffects
import com.kaspercito.makadimi.ui.theme.batterySaverActive
import com.kaspercito.makadimi.viewModel.SharedViewModel
import com.kaspercito.makadimi.viewModel.UIEvent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun ListeningRoomButton(
    navController: androidx.navigation.NavController? = null,
    closeParent: () -> Unit = {},
    player: SharedViewModel = koinInject()) {
    var open by remember { mutableStateOf(false) }
    val current by player.nowPlayingState.collectAsStateWithLifecycle()
    val song = current?.songEntity ?: return
    OutlinedButton(onClick = { open = true }, modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth()) {
        Icon(MaKaDiMiIcons.Album, null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(Res.string.studio_room))
    }
    if (!open) return
    val settings = koinInject<com.kaspercito.domain.manager.DataStoreManager>()
    val roomKey = "player_room_mode_v1"
    val saved by remember(settings) { settings.getString(roomKey) }.collectAsStateWithLifecycle(null)
    val mode = saved?.toIntOrNull()?.takeIf { it in 0..2 } ?: 0
    val scope = rememberCoroutineScope()
    var showMoments by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
    val controller by player.controllerState.collectAsStateWithLifecycle()
    val accent = MaterialTheme.colorScheme.primary
    val black = mode == 2
    val back = remember(mode, accent) {
        Brush.verticalGradient(listOf(if (black) Color.Black else accent.copy(alpha = .27f), Color.Black))
    }
    var queue by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        if (queue && navController != null) {
            QueueBottomSheet(onDismiss = { queue = false }, navController = navController,
                onNavigateToOtherScreen = { queue = false; open = false; closeParent() })
        }
        com.kaspercito.makadimi.ui.theme.ForceDarkContent {
            BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).background(back).safeDrawingPadding()) {
                val side = minOf(maxWidth * .78f, maxHeight * .37f, 460.dp)
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
                            listOf(Res.string.studio_vinyl, Res.string.studio_focus, Res.string.studio_oled)
                                .forEachIndexed { i, label ->
                                    TextButton({
                                        scope.launch {
                                            try {
                                                settings.putString(roomKey, i.toString())
                                                saveFailed = false
                                            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                                            catch (_: Exception) { saveFailed = true }
                                        }
                                    }) {
                                        Text(stringResource(label), color = if (mode == i) Color.White else Color.LightGray,
                                            fontWeight = if (mode == i) androidx.compose.ui.text.font.FontWeight.Black else null)
                                    }
                                }
                        }
                        IconButton({ open = false }) { Icon(MaKaDiMiIcons.Close, stringResource(Res.string.studio_exit), tint = Color.White) }
                    }
                    Box(Modifier.size(if (black) side * .64f else side)
                        .pointerInput(song.videoId, navController) {
                            if (navController == null) return@pointerInput
                            var rise = 0f
                            detectVerticalDragGestures(
                                onDragStart = { rise = 0f },
                                onDragCancel = { rise = 0f },
                                onDragEnd = { if (rise > 54.dp.toPx()) queue = true },
                            ) { change, dy -> change.consume(); rise -= dy }
                        }
                        .pointerInput(song.videoId) {
                            var distance = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { distance = 0f },
                                onDragCancel = { distance = 0f },
                                onDragEnd = {
                                    val threshold = maxOf(size.width * .24f, 42.dp.toPx())
                                    if (distance <= -threshold) player.onUIEvent(UIEvent.Next)
                                    else if (distance >= threshold) player.onUIEvent(UIEvent.Previous)
                                },
                            ) { change, dx ->
                                change.consume()
                                distance += dx
                            }
                        }, contentAlignment = Alignment.Center) {
                        if (mode == 0) {
                            Canvas(Modifier.fillMaxSize()) {
                                drawCircle(Color(0xFF12121C))
                                repeat(22) { i ->
                                    drawCircle(Color.White.copy(alpha = if (i % 5 == 0) .17f else .07f),
                                        radius = size.minDimension * (.26f + i * .011f), style = Stroke(1.dp.toPx()))
                                }
                            }
                            RecordLabel(song.thumbnails, controller.isPlaying)
                            Box(Modifier.size(12.dp).background(Color.Black, CircleShape))
                        } else {
                            AsyncImage(song.thumbnails, null, Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)), contentScale = ContentScale.Crop)
                        }
                    }
                    Text(song.title, style = MaterialTheme.typography.headlineSmall, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(song.artistName.orEmpty().joinToString(), color = Color.LightGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!black) Text(stringResource(Res.string.room_swipe), style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
                    RoomTimeline(player, song.videoId)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        IconButton({ player.onUIEvent(UIEvent.Previous) }) {
                            Icon(MaKaDiMiIcons.SkipPrevious, stringResource(Res.string.studio_prev_song), tint = Color.White)
                        }
                        FilledIconButton({ player.onUIEvent(UIEvent.PlayPause) }, Modifier.size(64.dp)) {
                            Icon(if (controller.isPlaying) MaKaDiMiIcons.Pause else MaKaDiMiIcons.PlayArrow,
                                stringResource(if (controller.isPlaying) Res.string.pulse_pause else Res.string.pulse_play))
                        }
                        IconButton({ player.onUIEvent(UIEvent.Next) }) {
                            Icon(MaKaDiMiIcons.SkipNext, stringResource(Res.string.studio_next_song), tint = Color.White)
                        }
                    }
                    if (saveFailed) Text(stringResource(Res.string.studio_write_error))
                    TextButton({ showMoments = !showMoments }) {
                        Icon(MaKaDiMiIcons.History, null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(Res.string.moment_title))
                        Icon(if (showMoments) MaKaDiMiIcons.KeyboardDoubleArrowUp else MaKaDiMiIcons.KeyboardArrowDown, null)
                    }
                    if (showMoments) SegmentControls(player)
                }
            }
        }
    }
}

@Composable
private fun RoomTimeline(player: SharedViewModel, songId: String) {
    val time by player.timeline.collectAsStateWithLifecycle()
    if (time.total <= 0L || time.isLive) return
    var drag by remember(songId, time.total, time.isCrossfading) { mutableStateOf<Float?>(null) }
    val progress = drag ?: (time.current.toFloat() / time.total).coerceIn(0f, 1f)
    val enabled = !time.isCrossfading && !time.loading
    fun seek(value: Float) {
        if (enabled && player.nowPlayingState.value?.songEntity?.videoId == songId) {
            player.onUIEvent(UIEvent.UpdateProgress(value.coerceIn(0f, 1f) * 100f))
        }
    }
    Column(Modifier.fillMaxWidth(.94f).widthIn(max = 540.dp)) {
        Slider(value = progress, onValueChange = { drag = it }, enabled = enabled,
            onValueChangeFinished = { drag?.let { seek(it) }; drag = null })
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text(positionLabel((progress * time.total).toLong()), color = Color.White)
            IconButton({ seek(progress - 5000f / time.total) }, enabled = enabled) {
                Icon(MaKaDiMiIcons.Replay5, stringResource(Res.string.room_back))
            }
            IconButton({ seek(progress + 5000f / time.total) }, enabled = enabled) {
                Icon(MaKaDiMiIcons.Forward5, stringResource(Res.string.room_next))
            }
            Text(positionLabel(time.total), color = Color.White)
        }
    }
}

@Composable
private fun RecordLabel(artwork: String?, playing: Boolean) {
    val angle = remember(artwork) { mutableFloatStateOf(0f) }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val animate = playing && !LocalReducedEffects.current && !batterySaverActive() && lifecycle == Lifecycle.State.RESUMED
    LaunchedEffect(animate, angle) {
        if (animate) while (true) {
            delay(50)
            angle.floatValue = (angle.floatValue + 1.5f) % 360f
        }
    }
    AsyncImage(artwork, null, Modifier.fillMaxSize(.50f).graphicsLayer { rotationZ = angle.floatValue }.clip(CircleShape),
        contentScale = ContentScale.Crop)
}
