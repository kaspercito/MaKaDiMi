package com.kaspercito.makadimi.ui.component

import com.kaspercito.makadimi.ui.theme.LeafShape
import com.kaspercito.makadimi.ui.theme.LeafShapeSmall
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.kaspercito.domain.data.model.library.LibraryCollectionPreview
import com.kaspercito.domain.data.model.library.LibraryOverview
import com.kaspercito.makadimi.ui.component.taste.libraryCardColor
import com.kaspercito.makadimi.ui.icon.History
import com.kaspercito.makadimi.ui.icon.MaKaDiMiIcons
import com.kaspercito.makadimi.ui.navigation.destination.home.RecentlySongsDestination
import com.kaspercito.makadimi.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.kaspercito.makadimi.ui.screen.library.LibraryDynamicPlaylistType
import com.kaspercito.makadimi.ui.theme.typo
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import makadimi.composeapp.generated.resources.Res
import makadimi.composeapp.generated.resources.downloaded
import makadimi.composeapp.generated.resources.favorite
import makadimi.composeapp.generated.resources.followed
import makadimi.composeapp.generated.resources.library_artist_count
import makadimi.composeapp.generated.resources.library_favorite_empty_hint
import makadimi.composeapp.generated.resources.liked_songs_count
import makadimi.composeapp.generated.resources.most_played
import makadimi.composeapp.generated.resources.recently_added

/**
 * The four collections at the top of the Your library tab: Favorite as the wide card, then
 * Followed, Most played and Downloaded. Each card fans out the artwork of its newest items; with
 * nothing in it yet the fan is a set of empty dashed sleeves, so a new user sees the same shapes
 * waiting to be filled rather than a blank card. [overview] is null until the first read lands,
 * and the cards then draw their titles alone.
 */
@Composable
fun LibraryTilingBox(
    navController: NavController,
    overview: LibraryOverview?,
) {
    val container = libraryCardColor()
    val open = { type: LibraryDynamicPlaylistType ->
        navController.navigate(LibraryDynamicPlaylistDestination(type = type.toStringParams()))
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FavoriteCard(overview?.favorite, container) { open(LibraryDynamicPlaylistType.Favorite) }
        OutlinedButton(
            onClick = { navController.navigate(RecentlySongsDestination) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = CardShape,
        ) {
            Icon(MaKaDiMiIcons.History, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                text = stringResource(Res.string.recently_added),
                modifier = Modifier.padding(start = 8.dp),
                style = MaterialTheme.typography.labelLarge,
            )
        }
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
            val narrow = maxWidth / androidx.compose.ui.platform.LocalDensity.current.fontScale < 440.dp
            @Composable
            fun Collections(tile: Modifier, compact: Boolean) {
                CollectionCard(
                    title = Res.string.followed,
                    preview = overview?.followed,
                    countText = overview?.followed?.count?.let { pluralStringResource(Res.plurals.library_artist_count, it, it) },
                    round = true,
                    container = container,
                    modifier = tile,
                    compact = compact,
                ) { open(LibraryDynamicPlaylistType.Followed) }
                CollectionCard(
                    title = Res.string.most_played,
                    preview = overview?.mostPlayed,
                    countText = overview?.mostPlayed?.count?.let { pluralStringResource(Res.plurals.liked_songs_count, it, it) },
                    round = false,
                    container = container,
                    modifier = tile,
                    compact = compact,
                ) { open(LibraryDynamicPlaylistType.MostPlayed) }
                CollectionCard(
                    title = Res.string.downloaded,
                    preview = overview?.downloaded,
                    countText = overview?.downloaded?.count?.let { pluralStringResource(Res.plurals.liked_songs_count, it, it) },
                    round = false,
                    container = container,
                    modifier = tile,
                    compact = compact,
                ) { open(LibraryDynamicPlaylistType.Downloaded) }
            }
            if (narrow) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Collections(Modifier.fillMaxWidth(), true) }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Collections(Modifier.weight(1f), false)
                }
            }
        }
    }
}

@Composable
private fun FavoriteCard(
    preview: LibraryCollectionPreview?,
    container: Color,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(132.dp),
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = container),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp).height(132.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = 14.dp)) {
                Text(
                    text = stringResource(Res.string.favorite),
                    style = typo().headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (preview != null) {
                    Text(
                        text =
                            if (preview.count == 0) {
                                stringResource(Res.string.library_favorite_empty_hint)
                            } else {
                                pluralStringResource(Res.plurals.liked_songs_count, preview.count, preview.count)
                            },
                        style = typo().bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            SleeveFan(
                thumbnails = preview?.thumbnails,
                slots = 3,
                sleeve = 74.dp,
                spread = 40.dp,
                tilt = 11f,
                round = false,
                ring = container,
                modifier = Modifier.size(width = 150.dp, height = 110.dp),
            )
        }
    }
}

@Composable
private fun CollectionCard(
    title: StringResource,
    preview: LibraryCollectionPreview?,
    countText: String?,
    round: Boolean,
    container: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    if (compact) {
        Card(onClick = onClick, modifier = modifier, shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = container),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .5f))) {
            Row(Modifier.fillMaxWidth().heightIn(min = 74.dp).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                SleeveFan(thumbnails = preview?.thumbnails, slots = 2, sleeve = 40.dp, spread = 18.dp, tilt = 7f,
                    round = round, ring = container, modifier = Modifier.size(64.dp, 46.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    if (countText != null) Text(countText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        return
    }
    Card(
        onClick = onClick,
        modifier = modifier.height(132.dp),
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = container),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
    ) {
        Box(Modifier.fillMaxWidth().height(132.dp)) {
            SleeveFan(
                thumbnails = preview?.thumbnails,
                slots = 2,
                sleeve = 40.dp,
                spread = 20.dp,
                tilt = 9f,
                round = round,
                ring = container,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 10.dp)
                        .size(width = 62.dp, height = 46.dp),
            )
            Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                Text(
                    text = stringResource(title),
                    style = typo().labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (countText != null) {
                    Text(
                        text = countText,
                        style = typo().bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Up to [slots] sleeves fanned out from the centre, each [tilt] degrees and [spread] further out
 * than the last, the newest artwork on top. No artwork at all draws every slot as an empty dashed
 * sleeve; null (not loaded yet) draws nothing, so a library that has items never flashes as empty.
 */
@Composable
private fun SleeveFan(
    thumbnails: List<String>?,
    slots: Int,
    sleeve: Dp,
    spread: Dp,
    tilt: Float,
    round: Boolean,
    ring: Color,
    modifier: Modifier = Modifier,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        if (thumbnails == null) return@Box
        val shape = if (round) CircleShape else LeafShapeSmall
        val covers = thumbnails.take(slots)
        val count = if (covers.isEmpty()) slots else covers.size
        for (i in 0 until count) {
            val step = i - (count - 1) / 2f
            val placed =
                Modifier.size(sleeve).graphicsLayer {
                    translationX = (spread * step).toPx()
                    rotationZ = tilt * step
                }
            if (covers.isEmpty()) {
                EmptySleeve(shape, placed)
            } else {
                // Oldest first, so the newest is drawn last and lands on top.
                AsyncImage(
                    model =
                        ImageRequest
                            .Builder(LocalPlatformContext.current)
                            .data(covers[count - 1 - i])
                            .crossfade(true)
                            .build(),
                    placeholder = rememberHolderPainter(),
                    error = rememberHolderPainter(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = placed.clip(shape).border(2.dp, ring, shape),
                )
            }
        }
    }
}

@Composable
private fun EmptySleeve(
    shape: Shape,
    modifier: Modifier,
) {
    val outline = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    val fill = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.02f)
    Box(
        modifier.drawBehind {
            val sleeveOutline = shape.createOutline(size, layoutDirection, this)
            drawOutline(sleeveOutline, fill)
            drawOutline(
                outline = sleeveOutline,
                color = outline,
                style =
                    Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.5.dp.toPx())),
                    ),
            )
        },
    )
}

private val CardShape = LeafShape
