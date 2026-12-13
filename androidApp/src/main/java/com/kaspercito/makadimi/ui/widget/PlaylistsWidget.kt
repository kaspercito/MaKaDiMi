package com.kaspercito.makadimi.ui.widget

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.kaspercito.common.Config
import com.kaspercito.domain.data.entities.AlbumEntity
import com.kaspercito.domain.data.entities.ArtistEntity
import com.kaspercito.domain.data.entities.PlaylistEntity
import com.kaspercito.domain.data.entities.SongEntity
import com.kaspercito.domain.data.type.RecentlyType
import com.kaspercito.domain.repository.CommonRepository
import com.kaspercito.domain.utils.toTrack
import com.kaspercito.makadimi.MainActivity
import com.kaspercito.makadimi.MakadimiApplication
import com.kaspercito.makadimi.R
import com.kaspercito.makadimi.viewModel.SharedViewModel
import kotlinx.coroutines.flow.firstOrNull
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

private const val RECENT_TILE_COUNT = 5
private const val TILE_DECODE_PX = 192
private val libraryBand = Color(0xFF131C2A)

class PlaylistsWidget : GlanceAppWidget(), KoinComponent {
    override val sizeMode: SizeMode = SizeMode.Exact
    private val sharedViewModel by inject<SharedViewModel>()
    private val commonRepository by inject<CommonRepository>()
    private val songs by inject<com.kaspercito.domain.repository.SongRepository>()

    @SuppressLint("RestrictedApi")
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        (context.applicationContext as MakadimiApplication).startPlaybackWidgetUpdates()
        provideContent {
            GlanceTheme {
                val controls by sharedViewModel.controllerState.collectAsState()
                val track by sharedViewModel.nowPlayingScreenData.collectAsState()
                val artworkUrl = track.thumbnailURL
                var artwork by remember(artworkUrl) { mutableStateOf<Bitmap?>(null) }
                var tiles by remember { mutableStateOf<List<PlaylistTile>>(emptyList()) }
                val size = LocalSize.current
                val showLibrary = size.height >= 110.dp
                val compact = size.height < 152.dp
                val tileCount = if (size.width >= 245.dp) RECENT_TILE_COUNT else 4

                LaunchedEffect(artworkUrl) {
                    artwork = context.loadBitmap(artworkUrl, "widget-player:$artworkUrl", 384)
                }
                val localHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                val offline = com.kaspercito.common.OfflineMode.enabled
                LaunchedEffect(showLibrary, tileCount, localHour, offline) {
                    tiles = if (showLibrary) {
                        val picks = when {
                            offline -> songs.getDownloadedSongs().firstOrNull().orEmpty()
                            localHour < 12 -> songs.getLikedSongs().firstOrNull().orEmpty()
                            else -> songs.getMostPlayedSongs().firstOrNull().orEmpty()
                        }.take(24)
                        val rotated = if (picks.isEmpty()) picks else {
                            val start = (localHour * tileCount) % picks.size
                            picks.drop(start) + picks.take(start)
                        }
                        val entries: List<RecentlyType> = if (offline || rotated.size >= tileCount) rotated
                            else rotated + commonRepository.getAllRecentData().firstOrNull().orEmpty()
                        entries.take(tileCount).mapNotNull { it.toTile(context) }
                    } else {
                        emptyList()
                    }
                }

                Column(
                    modifier = GlanceModifier.fillMaxSize().background(ColorProvider(widgetSurface))
                        .clickable(actionStartActivity<MainActivity>(), rippleOverride = R.drawable.no_ripple),
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().defaultWeight()
                            .padding(horizontal = 12.dp, vertical = if (compact) 3.dp else 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = GlanceModifier.size(if (compact) 38.dp else if (size.width >= 245.dp) 56.dp else 42.dp)
                                .background(ImageProvider(R.drawable.widget_shortcut_tile)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                provider = artwork?.let { ImageProvider(it) } ?: ImageProvider(R.drawable.rounded_playlist_play_24),
                                contentDescription = null,
                                contentScale = if (artwork != null) ContentScale.Crop else ContentScale.Fit,
                                modifier = if (artwork != null) GlanceModifier.fillMaxSize().cornerRadius(10.dp)
                                    else GlanceModifier.size(24.dp),
                                colorFilter = if (artwork == null) ColorFilter.tint(ColorProvider(widgetAccent)) else null,
                            )
                        }
                        Column(modifier = GlanceModifier.defaultWeight().padding(start = 10.dp)) {
                            Text(
                                text = track.nowPlayingTitle.ifBlank { context.getString(R.string.widget_now_playing) },
                                maxLines = 1,
                                style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp, fontWeight = FontWeight.Bold),
                            )
                            if ((!showLibrary || size.height >= 170.dp) && track.artistName.isNotBlank()) {
                                Text(
                                    text = track.artistName,
                                    maxLines = 1,
                                    style = TextStyle(color = ColorProvider(widgetSecondary), fontSize = 11.sp),
                                )
                            }
                            val buttonSize = when {
                                compact -> 30.dp
                                size.width >= 245.dp -> 40.dp
                                else -> 36.dp
                            }
                            WidgetPlaybackControls(context, controls.isPlaying, buttonSize) {
                                sharedViewModel.onUIEvent(it)
                            }
                        }
                    }
                    if (showLibrary) {
                        Column(
                            modifier = GlanceModifier.fillMaxWidth().background(ColorProvider(libraryBand))
                                .padding(horizontal = 12.dp, vertical = if (compact) 4.dp else 7.dp),
                        ) {
                            Text(
                                text = context.getString(if (offline) R.string.tile_downloads else R.string.widget_for_now),
                                style = TextStyle(color = ColorProvider(widgetAccent), fontSize = 11.sp, fontWeight = FontWeight.Medium),
                                modifier = GlanceModifier.padding(bottom = 4.dp),
                            )
                            if (tiles.isEmpty()) {
                                Text(
                                    text = context.getString(R.string.widget_recently_empty),
                                    maxLines = 1,
                                    style = TextStyle(color = ColorProvider(widgetSecondary), fontSize = 11.sp),
                                )
                            } else {
                                val tileSide = minOf(48.dp, (size.width - 40.dp) / tileCount, size.height - 82.dp)
                                Row(modifier = GlanceModifier.fillMaxWidth()) {
                                    tiles.forEachIndexed { index, tile ->
                                        if (index > 0) Spacer(GlanceModifier.width(4.dp))
                                        PlaylistCover(context, tile, tileSide) { song ->
                                            sharedViewModel.loadMediaItemFromTrack(song.toTrack(), Config.SONG_CLICK)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class PlaylistTile(
    val title: String,
    val cover: Bitmap?,
    val uri: String,
    /**
     * Set only for a song, and when set the tile plays it instead of opening the app.
     *
     * A widget runs inside the app's own process, so it can reach SharedViewModel directly — the
     * same way the transport buttons above already do. Routing a song through a deep link meant
     * launching MainActivity, parsing a URI and navigating, only to end up calling this. The
     * other three types genuinely need a screen, so they keep the deep link.
     */
    val song: SongEntity? = null,
)

/**
 * Maps one entry of the recently-added list onto a tile.
 *
 * Every branch reads a different field for the same thing — songs keep artwork in `thumbnails`
 * as a plain URL, albums and playlists carry their own, and the deep link differs per type, so
 * a tap lands on the album page rather than dumping the user in the library.
 */
private suspend fun RecentlyType.toTile(context: Context): PlaylistTile? =
    when (objectType()) {
        RecentlyType.Type.SONG ->
            (this as? SongEntity)?.let {
                PlaylistTile(
                    title = it.title,
                    cover = context.loadBitmap(it.thumbnails, "RS${it.videoId}", TILE_DECODE_PX),
                    uri = "makadimi://watch?v=${it.videoId}",
                    song = it,
                )
            }

        RecentlyType.Type.ALBUM ->
            (this as? AlbumEntity)?.let {
                PlaylistTile(
                    title = it.title,
                    cover = context.loadBitmap(it.thumbnails, "RA${it.browseId}", TILE_DECODE_PX),
                    uri = "makadimi://album?id=${it.browseId}",
                )
            }

        RecentlyType.Type.PLAYLIST ->
            (this as? PlaylistEntity)?.let {
                PlaylistTile(
                    title = it.title,
                    cover = context.loadBitmap(it.thumbnails, "RP${it.id}", TILE_DECODE_PX),
                    uri = "makadimi://playlist?list=${it.id}",
                )
            }

        RecentlyType.Type.ARTIST ->
            (this as? ArtistEntity)?.let {
                PlaylistTile(
                    title = it.name,
                    cover = context.loadBitmap(it.thumbnails, "RAr${it.channelId}", TILE_DECODE_PX),
                    uri = "makadimi://channel/${it.channelId}",
                )
            }
    }

@SuppressLint("RestrictedApi")
@Composable
private fun PlaylistCover(
    context: Context,
    tile: PlaylistTile,
    side: androidx.compose.ui.unit.Dp,
    onPlay: (SongEntity) -> Unit,
) {
    val song = tile.song
    Box(
        modifier =
            GlanceModifier
                .size(side)
                .background(ImageProvider(R.drawable.widget_shortcut_tile))
                .let { base ->
                    if (song != null) {
                        base.clickable(rippleOverride = R.drawable.no_ripple) { onPlay(song) }
                    } else {
                        base.clickable(
                            actionStartActivity(context.openAppIntent(tile.uri)),
                            rippleOverride = R.drawable.no_ripple,
                        )
                    }
                },
        contentAlignment = Alignment.Center,
    ) {
        tile.cover?.let {
            Image(
                provider = ImageProvider(it),
                contentDescription = tile.title,
                contentScale = ContentScale.Crop,
                modifier = GlanceModifier.fillMaxSize().cornerRadius(8.dp),
            )
        } ?: Image(
            provider = ImageProvider(R.drawable.rounded_playlist_play_24),
            contentDescription = tile.title,
            colorFilter = ColorFilter.tint(ColorProvider(Color.White)),
            modifier = GlanceModifier.size(22.dp),
        )
    }
}

/**
 * Intent for opening the app from the widget, optionally on a deep link.
 *
 * FLAG_ACTIVITY_NEW_TASK is not optional here: the widget fires this from a non-Activity
 * context, and without the flag Android drops the start silently — the tap simply does nothing.
 */
internal fun Context.openAppIntent(uri: String): Intent =
    Intent(Intent.ACTION_VIEW, uri.toUri())
        .setClass(this, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

/** Decodes a cover for the widget; null when there is no URL or the fetch fails. */
internal suspend fun Context.loadBitmap(
    url: String?,
    cacheKey: String,
    sizePx: Int? = null,
): Bitmap? {
    if (url.isNullOrBlank()) return null
    val request =
        ImageRequest
            .Builder(this)
            .data(url)
            .diskCachePolicy(CachePolicy.ENABLED)
            .diskCacheKey(cacheKey)
            .allowHardware(false)
            // Decoding to the size it is drawn at is not an optimisation, it is what keeps the
            // widget on screen at all. Every bitmap is copied into the RemoteViews and the system
            // caps that at ~20 MB per update; a YouTube cover arrives around 1145 px, which is
            // 5.2 MB each, so a handful of them blows the cap and the launcher shows its
            // "Can't show content" placeholder instead — with the real cause only in logcat.
            .apply { if (sizePx != null) size(sizePx, sizePx) }
            .build()
    return (imageLoader.execute(request) as? SuccessResult)?.image?.toBitmap()
}
