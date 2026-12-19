package com.kaspercito.makadimi.ui.screen.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.*
import androidx.lifecycle.Lifecycle
import coil3.compose.AsyncImage
import com.kaspercito.domain.repository.SongRepository
import com.kaspercito.domain.utils.toTrack
import com.kaspercito.makadimi.ui.theme.*
import com.kaspercito.makadimi.viewModel.SharedViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WinterGift() {
    val player = koinInject<SharedViewModel>()
    val controller by player.controllerState.collectAsStateWithLifecycle()
    val date = LocalSeasonDate.current
    val december = date.month == kotlinx.datetime.Month.DECEMBER
    val unlocked = if (december) date.day.coerceAtMost(25) else 1
    var day by remember(date) { mutableIntStateOf(unlocked) }
    var open by remember { mutableStateOf(false) }
    val life by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val animate = !LocalReducedEffects.current && !batterySaverActive() && LocalDecorations.current != "still" &&
        life == Lifecycle.State.RESUMED
    val phase = remember { mutableIntStateOf(0) }
    LaunchedEffect(animate, open) {
        while (animate && !open) {
            delay(350)
            phase.intValue = (phase.intValue + 1) % 120
        }
    }
    val title = when {
        !december || date.day > 25 -> stringResource(Res.string.daily_pick)
        date.day == 25 -> stringResource(Res.string.season_merry)
        date.day == 24 -> stringResource(Res.string.season_eve)
        else -> stringResource(Res.string.season_count, 25 - date.day)
    }
    val entry = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(date) {
        if (animate && december && date.day == 25) {
            entry.snapTo(.86f)
            entry.animateTo(1f, androidx.compose.animation.core.tween(850))
        }
    }
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { open = true }) {
        HolidayLights(MaterialTheme.colorScheme.primary, phase)
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(title + "  ›", color = Color.White, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f).padding(end = 6.dp))
            val lit = controller.isPlaying || open
            Canvas(Modifier.size(44.dp)) {
                val s = size.width * entry.value
                repeat(3) { n ->
                    val y = s * (.12f + .17f*n)
                    val r = s * (.18f + n*.065f)
                    drawPath(Path().apply {
                        moveTo(center.x, y)
                        lineTo(center.x-r, y+s*.39f)
                        lineTo(center.x+r, y+s*.39f)
                        close()
                    }, if (lit) Color(0xFF2BD69D) else Color(0xFF34716B))
                    repeat(3) { i ->
                        drawCircle(if (lit && (phase.intValue+n+i)%3 != 0) Color(0xFFFFDA73) else Color.White,
                            s*.032f, Offset(center.x + (i-1)*r*.48f, y+s*(.27f+i*.022f)))
                    }
                }
                drawCircle(Color(0xFFFFE59D), s*.06f, Offset(center.x,s*.14f))
            }
        }
    }
    if (!open) return
    val repo = koinInject<SongRepository>()
    val picks by remember(repo, date.year) {
        flow {
            val liked = repo.getLikedSongs().first()
            val played = repo.getMostPlayedSongs().first()
            val downloads = repo.getDownloadedSongs().first().orEmpty()
            emit((liked + played + downloads).distinctBy { it.videoId }.filter { it.isAvailable }
                .sortedBy { (date.year.toString() + it.videoId).hashCode() xor it.videoId.reversed().hashCode() }.take(25))
        }.catch { emit(emptyList()) }.flowOn(kotlinx.coroutines.Dispatchers.Default)
    }.collectAsStateWithLifecycle(null)
    ModalBottomSheet(onDismissRequest = { open = false }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.winter_calendar), style = MaterialTheme.typography.headlineSmall)
            if (december) repeat(5) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(5) { col ->
                        val index = row*5+col+1
                        Surface(onClick = { day = index }, enabled = index <= unlocked,
                            modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp),
                            color = if (day == index) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Box(Modifier.height(48.dp), contentAlignment = Alignment.Center) {
                                Text(index.toString(), color = when {
                                    day == index -> MaterialTheme.colorScheme.onPrimaryContainer
                                    index > unlocked -> MaterialTheme.colorScheme.onSurface.copy(alpha = .38f)
                                    else -> MaterialTheme.colorScheme.onSurface
                                })
                            }
                        }
                    }
                }
            }
            val songs = picks.orEmpty()
            val gift = if (songs.isEmpty()) null else songs[(day-1) % songs.size]
            if (picks == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            else if (gift == null) Text(stringResource(Res.string.studio_no_mix))
            else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(gift.thumbnails, null, Modifier.size(74.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(gift.title, style = MaterialTheme.typography.titleMedium)
                    Text(gift.artistName.orEmpty().joinToString(), style = MaterialTheme.typography.bodySmall)
                    TextButton({
                        player.addListToQueue(arrayListOf(gift.toTrack()))
                        open = false
                    }) { Text(stringResource(Res.string.add_to_queue)) }
                }
            }
        }
    }
}
