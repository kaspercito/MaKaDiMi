package com.kaspercito.media3.service.download

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.net.toUri
import androidx.media3.common.util.NotificationUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.PlatformScheduler
import androidx.media3.exoplayer.scheduler.Scheduler
import com.kaspercito.common.MERGING_DATA_TYPE
import com.kaspercito.logger.Logger
import com.kaspercito.media3.R
import com.kaspercito.domain.mediaservice.handler.DownloadHandler
import org.koin.android.ext.android.inject

@UnstableApi
internal class MusicDownloadService :
    DownloadService(
        NOTIFICATION_ID,
        1000L,
        CHANNEL_ID,
        R.string.download_channel_name,
        0,
    ) {
    private val downloadUtil: DownloadHandler by inject<DownloadHandler>()

    override fun getDownloadManager() = (downloadUtil as DownloadUtils).downloadManager

    override fun getScheduler(): Scheduler = PlatformScheduler(this, JOB_ID)

    /**
     * Notificación de progreso: "Descargando X de Y" y una barra con el avance de TODA la tanda.
     *
     * La de Media3 promediaba solo las descargas que siguen activas: cuando una canción terminaba (100 %)
     * salía de la lista y el promedio bajaba, y el número de canciones no se movía hasta que la lista
     * entera cambiaba. Parecía una barra global que iba hacia atrás. Aquí las ya terminadas de la tanda
     * (las cuenta [TerminalStateNotificationHelper]) siguen sumando, así que la barra solo avanza.
     */
    override fun getForegroundNotification(
        downloads: MutableList<Download>,
        notMetRequirements: Int,
    ): Notification {
        val utils = downloadUtil as DownloadUtils
        // El video de una canción es otra descarga aparte; el conteo es por canción.
        val pending = downloads.filter { it.state != Download.STATE_REMOVING }
        val audio = pending.filterNot { it.request.id.startsWith(MERGING_DATA_TYPE.VIDEO) }
        val active = audio.ifEmpty { pending }
        val processed = if (audio.isEmpty()) 0 else utils.terminalNotificationHelper.processedCount
        val total = processed + active.size
        var fraction = processed.toFloat()
        active.forEach {
            // percentDownloaded es -1 mientras no se conoce el tamaño.
            fraction += (it.percentDownloaded.coerceAtLeast(0f) / 100f).coerceAtMost(1f)
        }
        val percent = if (total == 0) 0 else ((fraction / total) * 100f).toInt().coerceIn(0, 100)
        val current = (processed + 1).coerceAtMost(total)
        val title = when {
            notMetRequirements != 0 -> getString(R.string.download_waiting)
            total == 0 -> getString(R.string.download_preparing)
            else -> getString(R.string.download_progress, current, total)
        }
        val currentDownload = active.firstOrNull { it.state == Download.STATE_DOWNLOADING } ?: active.firstOrNull()
        val songTitle = currentDownload?.let { Util.fromUtf8Bytes(it.request.data) }
            ?.takeIf { it.isNotBlank() } ?: getString(R.string.download_track_fallback)
        // "37 %" y, si hay más esperando, cuántas quedan detrás de la actual.
        val waiting = active.count { it != currentDownload && it.state == Download.STATE_QUEUED }
        val detail = if (waiting > 0) "$songTitle\n${getString(R.string.download_queue_left, waiting)}" else songTitle
        val progressKnown = processed > 0 || active.any { it.percentDownloaded >= 0f }
        val openDownloads = openDownloadsIntent(this)
        val notification = NotificationCompat
            .Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_download)
            .setColor(ACCENT_COLOR)
            .setContentTitle(title)
            .setContentText(songTitle)
            .setSubText(if (progressKnown) "$percent %" else null)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detail))
            .setProgress(if (progressKnown) 100 else 0, percent, !progressKnown && notMetRequirements == 0)
            .setContentIntent(openDownloads)
            .apply {
                if (openDownloads != null) {
                    addAction(R.drawable.ic_notification_download, getString(R.string.download_open), openDownloads)
                }
            }
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .build()
        if (android.os.Build.VERSION.SDK_INT >= 36 && progressKnown && notMetRequirements == 0) {
            val progress = Notification.ProgressStyle()
                .setProgressSegments(mutableListOf(Notification.ProgressStyle.Segment(100).setColor(ACCENT_COLOR)))
                .setProgress(percent.coerceIn(0, 100))
            return Notification.Builder.recoverBuilder(this, notification)
                .setContentText(detail).setStyle(progress).build()
        }
        return notification
    }

    /**
     * Avisa del resultado de las descargas UNA sola vez por tanda.
     *
     * Antes cada canción publicaba su propia notificación ("descarga completada" o "falló") con un id
     * nuevo cada vez: bajar una lista de 50 canciones dejaba 50 avisos apilados en la barra, y como la
     * canción y su video son dos descargas distintas, las que traían video avisaban dos veces. Ahora se
     * van contando y, cuando ya no queda nada activo (`onIdle`), se publica un resumen de completadas y
     * otro de fallidas, con id fijo para que una tanda nueva reemplace al aviso de la anterior en vez de
     * sumarse a él.
     *
     * Los callbacks de [DownloadManager] llegan todos por el mismo hilo (el de la aplicación), así que
     * los contadores no necesitan sincronización.
     */
    class TerminalStateNotificationHelper(
        private val context: Context,
        /** Devuelve true si la descarga fallida se va a reintentar sola: entonces todavía no es un fallo. */
        private val willRetry: (Download) -> Boolean = { false },
    ) : DownloadManager.Listener {
        private var completedCount = 0
        private var lastCompletedTitle: String? = null
        private var failedCount = 0
        private var lastFailedTitle: String? = null

        /** Canciones de la tanda actual que ya terminaron (bien o mal); las usa la barra de progreso. */
        val processedCount: Int get() = completedCount + failedCount

        override fun onDownloadChanged(
            downloadManager: DownloadManager,
            download: Download,
            finalException: Exception?,
        ) {
            // La parte de video de una canción es una descarga aparte; el aviso es por canción, así que
            // solo cuenta la de audio. (Si falla solo el video, el audio sigue sirviendo.)
            if (download.request.id.startsWith(MERGING_DATA_TYPE.VIDEO)) return
            val title = Util.fromUtf8Bytes(download.request.data)
            when (download.state) {
                Download.STATE_COMPLETED -> {
                    completedCount++
                    lastCompletedTitle = title
                }

                Download.STATE_FAILED -> {
                    // Antes el motivo no quedaba en ningún lado y no había forma de saber por qué fallaba.
                    Logger.e(
                        "DownloadService",
                        "Falló \"$title\" (${download.request.id}), razón ${download.failureReason}: " +
                            (finalException?.message ?: finalException?.toString() ?: "sin detalle"),
                    )
                    // Si se reintentará sola, no se cuenta ni se avisa: el aviso saldrá solo si se rinde.
                    if (willRetry(download)) return
                    failedCount++
                    lastFailedTitle = title
                }
            }
        }

        override fun onIdle(downloadManager: DownloadManager) {
            if (completedCount > 0) {
                val text =
                    if (completedCount == 1 && !lastCompletedTitle.isNullOrBlank()) {
                        lastCompletedTitle
                    } else {
                        context.resources.getQuantityString(R.plurals.n_song, completedCount, completedCount)
                    }
                NotificationUtil.setNotification(
                    context,
                    COMPLETED_NOTIFICATION_ID,
                    resultNotification(
                        context = context,
                        icon = R.drawable.baseline_downloaded,
                        color = ACCENT_COLOR,
                        title = context.getString(R.string.download_complete),
                        text = text,
                    ),
                )
            }
            if (failedCount > 0) {
                val text =
                    if (failedCount == 1 && !lastFailedTitle.isNullOrBlank()) {
                        lastFailedTitle
                    } else {
                        context.resources.getQuantityString(R.plurals.n_song, failedCount, failedCount)
                    }
                NotificationUtil.setNotification(
                    context,
                    FAILED_NOTIFICATION_ID,
                    resultNotification(
                        context = context,
                        icon = R.drawable.baseline_error_outline_24,
                        color = ERROR_COLOR,
                        title = context.getString(R.string.download_failed),
                        text = text,
                    ),
                )
            }
            completedCount = 0
            lastCompletedTitle = null
            failedCount = 0
            lastFailedTitle = null
        }

        override fun onDownloadsPausedChanged(
            downloadManager: DownloadManager,
            downloadsPaused: Boolean,
        ) {
            if (downloadsPaused) {
                downloadManager.resumeDownloads()
            }
        }
    }

    companion object {
        const val ACCENT_COLOR = 0xFFB4D5F1.toInt()
        const val ERROR_COLOR = 0xFFE9B6AA.toInt()

        private fun openDownloadsIntent(context: Context): PendingIntent? =
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launch ->
                launch.action = Intent.ACTION_VIEW
                launch.data = "makadimi://library?type=downloaded".toUri()
                launch.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                PendingIntent.getActivity(context, NOTIFICATION_ID, launch, PendingIntent.FLAG_IMMUTABLE)
            }

        /** Aviso final de una tanda (completada o fallida): se cierra al tocarlo y abre la app. */
        fun resultNotification(
            context: Context,
            icon: Int,
            color: Int,
            title: String,
            text: String?,
        ): Notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(icon)
                .setColor(color)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(openDownloadsIntent(context))
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(true)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()

        const val CHANNEL_ID = "download"
        const val NOTIFICATION_ID = 1000
        const val COMPLETED_NOTIFICATION_ID = NOTIFICATION_ID + 1
        const val FAILED_NOTIFICATION_ID = NOTIFICATION_ID + 2
        const val JOB_ID = 1000
    }
}
