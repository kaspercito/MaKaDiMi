package com.kaspercito.makadimi.ui.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.updateAll
import com.kaspercito.logger.Logger
import com.kaspercito.makadimi.viewModel.SharedViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal object PlaybackWidgetUpdates {
    private var observer: Job? = null

    @Synchronized
    fun start(context: Context, scope: CoroutineScope, viewModel: () -> SharedViewModel) {
        if (observer?.isActive == true) return
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        val turntable = ComponentName(app, TurntableWidgetReceiver::class.java)
        val playlists = ComponentName(app, PlaylistsWidgetReceiver::class.java)
        if (manager.getAppWidgetIds(turntable).isEmpty() && manager.getAppWidgetIds(playlists).isEmpty()) return

        observer = scope.launch {
            val shared = withContext(Dispatchers.Main.immediate) { viewModel() }
            val compactWidget = TurntableWidget()
            val libraryWidget = PlaylistsWidget()
            combine(shared.controllerState, shared.nowPlayingScreenData) { controls, track ->
                PlaybackDisplay(controls.isPlaying, track.nowPlayingTitle, track.artistName, track.thumbnailURL)
            }.distinctUntilChanged().collect {
                try {
                    if (manager.getAppWidgetIds(turntable).isNotEmpty()) compactWidget.updateAll(app)
                    if (manager.getAppWidgetIds(playlists).isNotEmpty()) libraryWidget.updateAll(app)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    Logger.w("PlaybackWidgets", "Unable to refresh playback widgets: ${error.message}")
                }
            }
        }
    }

    private data class PlaybackDisplay(
        val isPlaying: Boolean,
        val title: String,
        val artist: String,
        val artwork: String?,
    )
}
