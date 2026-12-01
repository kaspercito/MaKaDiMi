package com.kaspercito.makadimi.ui.widget

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.kaspercito.makadimi.MainActivity
import com.kaspercito.makadimi.MakadimiApplication
import com.kaspercito.makadimi.R
import com.kaspercito.makadimi.viewModel.SharedViewModel
import com.kaspercito.makadimi.viewModel.UIEvent
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

internal val widgetSurface = Color(0xFF0B0F17)
internal val widgetAccent = Color(0xFFB4D5F1)
internal val widgetSecondary = Color(0xFFA9B8CC)

class TurntableWidget : GlanceAppWidget(), KoinComponent {
    override val sizeMode: SizeMode = SizeMode.Exact
    private val sharedViewModel by inject<SharedViewModel>()

    @SuppressLint("RestrictedApi")
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        (context.applicationContext as MakadimiApplication).startPlaybackWidgetUpdates()
        provideContent {
            GlanceTheme {
                val controls by sharedViewModel.controllerState.collectAsState()
                val track by sharedViewModel.nowPlayingScreenData.collectAsState()
                val artworkUrl = track.thumbnailURL
                var artwork by remember(artworkUrl) { mutableStateOf<Bitmap?>(null) }
                LaunchedEffect(artworkUrl) {
                    artwork = context.loadBitmap(artworkUrl, "widget-player:$artworkUrl", 384)
                }
                val size = LocalSize.current
                Box(
                    modifier = GlanceModifier.fillMaxSize().background(ColorProvider(widgetSurface))
                        .clickable(actionStartActivity<MainActivity>(), rippleOverride = R.drawable.no_ripple),
                ) {
                    artwork?.let { bitmap ->
                        Image(
                            provider = ImageProvider(bitmap),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = GlanceModifier.fillMaxSize(),
                        )
                    }
                    Column(
                        modifier = GlanceModifier.fillMaxSize()
                            .background(ImageProvider(R.drawable.widget_artwork_scrim))
                            .padding(6.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            text = track.nowPlayingTitle.ifBlank { context.getString(R.string.widget_now_playing) },
                            maxLines = 1,
                            style = TextStyle(color = ColorProvider(Color.White), fontSize = 13.sp, fontWeight = FontWeight.Bold),
                            modifier = GlanceModifier.padding(horizontal = 4.dp),
                        )
                        if (size.height >= 135.dp && track.artistName.isNotBlank()) {
                            Text(
                                text = track.artistName,
                                maxLines = 1,
                                style = TextStyle(color = ColorProvider(widgetSecondary), fontSize = 11.sp),
                                modifier = GlanceModifier.padding(horizontal = 4.dp),
                            )
                        }
                        Row(
                            modifier = GlanceModifier.fillMaxWidth().padding(top = 4.dp)
                                .background(ImageProvider(R.drawable.widget_control_pill)),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            WidgetPlaybackControls(
                                context,
                                controls.isPlaying,
                                minOf(44.dp, (size.width - 12.dp) / 3),
                            ) { sharedViewModel.onUIEvent(it) }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("RestrictedApi")
@Composable
internal fun WidgetPlaybackControls(
    context: Context,
    isPlaying: Boolean,
    buttonSize: Dp,
    onEvent: (UIEvent) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        WidgetTransportButton(context, R.drawable.rounded_skip_previous_24, R.string.widget_previous, buttonSize) {
            onEvent(UIEvent.Previous)
        }
        WidgetTransportButton(
            context,
            if (isPlaying) R.drawable.rounded_pause_24 else R.drawable.rounded_play_arrow_24,
            if (isPlaying) R.string.widget_pause else R.string.widget_play,
            buttonSize,
            primary = true,
        ) { onEvent(UIEvent.PlayPause) }
        WidgetTransportButton(context, R.drawable.rounded_skip_next_24, R.string.widget_next, buttonSize) {
            onEvent(UIEvent.Next)
        }
    }
}

@SuppressLint("RestrictedApi")
@Composable
private fun WidgetTransportButton(
    context: Context,
    icon: Int,
    label: Int,
    buttonSize: Dp,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = GlanceModifier.size(buttonSize).clickable(rippleOverride = R.drawable.no_ripple) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        if (primary) {
            Box(modifier = GlanceModifier.size(buttonSize - 4.dp).background(ImageProvider(R.drawable.widget_play_disc))) {}
        }
        Image(
            provider = ImageProvider(icon),
            contentDescription = context.getString(label),
            colorFilter = ColorFilter.tint(ColorProvider(if (primary) widgetSurface else widgetAccent)),
            modifier = GlanceModifier.size(22.dp),
        )
    }
}
