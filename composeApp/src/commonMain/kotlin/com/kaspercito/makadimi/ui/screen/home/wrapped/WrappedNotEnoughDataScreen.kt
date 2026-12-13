package com.kaspercito.makadimi.ui.screen.home.wrapped
import androidx.compose.runtime.*

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kaspercito.makadimi.viewModel.WrappedUiState
import kotlinx.coroutines.launch
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource

private data class LibraryStory(val title: String, val figure: String, val caption: String, val ink: Color, val ground: Color)

@Composable
fun WrappedNotEnoughDataScreen(
    state: WrappedUiState.NotEnoughData,
    onBack: () -> Unit,
) {
    val topArtists = state.topLocalSongs.flatMap { song ->
        song.artistName.orEmpty().filter { it.isNotBlank() }.distinct().map { it to song.totalPlayTime }
    }.groupBy({ it.first }, { it.second }).mapValues { (_, plays) -> plays.sum() }
        .entries.sortedByDescending { it.value }.take(10)
    val stories = listOfNotNull(
        LibraryStory(
            stringResource(Res.string.wrapped_local_title), state.year.toString(),
            stringResource(Res.string.wrapped_local_story_note), Color(0xFFDFFF69), Color(0xFF331161),
        ),
        LibraryStory(stringResource(Res.string.downloaded), state.downloads.toString(), stringResource(Res.string.wrapped_story_downloads_caption), Color(0xFF8FFFD1), Color(0xFF073F41)),
        LibraryStory(stringResource(Res.string.favorite), state.favorites.toString(), stringResource(Res.string.wrapped_story_favorites_caption), Color(0xFFFFB7ED), Color(0xFF591B46)),
        state.topLocalSongs.firstOrNull()?.let { song ->
            LibraryStory(stringResource(Res.string.wrapped_local_story_top), song.title, "", Color(0xFFFFD285), Color(0xFF552822))
        },
        topArtists.firstOrNull()?.let { artist ->
            LibraryStory(stringResource(Res.string.wrapped_library_artists), artist.key, "", Color(0xFFAFE8FF), Color(0xFF203669))
        },
    )
    var memories by remember { mutableStateOf(false) }
    if (memories) Memories(close = { memories = false })
    val pager = rememberPagerState(pageCount = { stories.size })
    val scope = rememberCoroutineScope()
    val active = stories[pager.currentPage.coerceIn(stories.indices)]
    Box(Modifier.fillMaxSize().background(Color(0xFF100D19))) {
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.Top,
        ) { index ->
            val story = stories[index]
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(story.ground, Color(0xFF100D19))))) {
                Canvas(Modifier.fillMaxSize()) {
                    val origin = Offset(size.width * 0.78f, size.height * 0.36f)
                    for (ring in 1..7) {
                        drawCircle(
                            story.ink.copy(alpha = 0.18f + ring * 0.045f),
                            radius = size.minDimension * ring * 0.075f,
                            center = origin,
                            style = Stroke((if (ring % 2 == 0) 3.dp else 1.dp).toPx()),
                        )
                    }
                }
                Column(
                    Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(start = 24.dp, end = 24.dp, top = 94.dp, bottom = 90.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (index == 0 && state.libraryArtwork.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.libraryArtwork.forEach { artwork ->
                                AsyncImage(artwork, null, Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
                            }
                        }
                    } else if (index == 3) {
                        state.topLocalSongs.firstOrNull()?.thumbnails?.takeIf { it.isNotBlank() }?.let { artwork ->
                            AsyncImage(artwork, null, modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(22.dp)), contentScale = ContentScale.Crop)
                        }
                    } else {
                        Spacer(Modifier.height(40.dp))
                    }
                    Text(story.title, color = Color.White, style = MaterialTheme.typography.titleLarge)
                    BasicText(
                        story.figure,
                        style = MaterialTheme.typography.headlineLarge.copy(color = story.ink, fontWeight = FontWeight.Black),
                        maxLines = if (index >= 3) 4 else 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = if (index >= 3) 56.sp else 104.sp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (index == 0) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LibraryStat(state.downloads, stringResource(Res.string.downloaded), Modifier.weight(1f))
                            LibraryStat(state.favorites, stringResource(Res.string.favorite), Modifier.weight(1f))
                        }
                    }
                    if (index == 3) {
                        state.topLocalSongs.take(10).forEachIndexed { rank, song ->
                            Row(Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.33f), RoundedCornerShape(12.dp)).padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text((rank + 1).toString(), color = story.ink, style = MaterialTheme.typography.titleMedium)
                                AsyncImage(song.thumbnails, null, Modifier.size(42.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                                Text(song.title, color = Color.White, modifier = Modifier.weight(1f), maxLines = 2)
                                Text("×" + song.totalPlayTime, color = story.ink)
                            }
                        }
                    }
                    if (index == 4) {
                        Text(stringResource(Res.string.wrapped_library_artists_note), color = Color.White, style = MaterialTheme.typography.bodyMedium)
                        topArtists.forEachIndexed { rank, artist ->
                            Text("${rank + 1}. ${artist.key}  ×${artist.value}", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    if (story.caption.isNotEmpty()) Text(story.caption, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 18.dp, vertical = 10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                stories.indices.forEach { index ->
                    Box(Modifier.weight(1f).height(4.dp).background(
                        if (index <= pager.currentPage) active.ink else Color.White.copy(alpha = 0.24f),
                        RoundedCornerShape(4.dp),
                    ))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${pager.currentPage + 1} / ${stories.size}", color = Color.White, style = MaterialTheme.typography.labelLarge)
                TextButton(onClick = { memories = true }) { Text("Memories ↗", color = Color.White) }
                TextButton(onClick = onBack) { Text(stringResource(Res.string.catalog_close), color = Color.White) }

            }
        }
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars).padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(
                enabled = pager.currentPage > 0,
                onClick = { scope.launch { pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0)) } },
            ) { Text(stringResource(Res.string.wrapped_story_previous), color = Color.White.copy(alpha = if (pager.currentPage > 0) 1f else 0.35f)) }
            Button(
                onClick = {
                    val next = pager.currentPage + 1
                    if (next == stories.size) onBack() else scope.launch { pager.animateScrollToPage(next) }
                },
                colors = ButtonDefaults.buttonColors(containerColor = active.ink, contentColor = Color(0xFF100D19)),
            ) {
                Text(stringResource(if (pager.currentPage == stories.lastIndex) Res.string.catalog_close else Res.string.wrapped_story_next), color = Color(0xFF100D19))
            }
        }
    }
}

@Composable
private fun LibraryStat(value: Int, label: String, modifier: Modifier) {
    Column(modifier.background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(14.dp)).padding(12.dp)) {
        Text(formatCount(value), color = Color(0xFFDFFF69), style = MaterialTheme.typography.headlineMedium)
        Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium)
    }
}
