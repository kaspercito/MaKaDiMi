package com.kaspercito.makadimi
import com.kaspercito.common.OFFLINE_MODE
import com.kaspercito.common.OfflineMode
import com.kaspercito.domain.manager.DataStoreManager
import android.service.quicksettings.Tile
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.service.quicksettings.TileService

abstract class MusicTile(private val route: String) : TileService() {
    @Suppress("DEPRECATION")
    override fun onClick() {
        super.onClick()
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("makadimi://" + route), this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            startActivityAndCollapse(intent)
        }
    }
}

class DjTile : MusicTile("dj")
class DailyMixTile : MusicTile("daily")
class TogetherTile : MusicTile("together")
class FavoritesTile : MusicTile("library?type=favorite")
class OfflineTile : TileService(), KoinComponent {
    private val settings by inject<DataStoreManager>()
    private val scope = MainScope()
    private var pending: Job? = null

    private fun display(enabled: Boolean) {
        qsTile?.apply {
            state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onStartListening() {
        super.onStartListening()
        scope.launch { display(settings.getString(OFFLINE_MODE).first() == DataStoreManager.TRUE) }
    }

    override fun onClick() {
        super.onClick()
        if (pending?.isActive == true) return
        pending = scope.launch {
            val enable = settings.getString(OFFLINE_MODE).first() != DataStoreManager.TRUE
            settings.putString(OFFLINE_MODE, if (enable) DataStoreManager.TRUE else DataStoreManager.FALSE)
            OfflineMode.enabled = enable
            display(enable)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}

class DownloadsTile : MusicTile("library?type=downloaded")
