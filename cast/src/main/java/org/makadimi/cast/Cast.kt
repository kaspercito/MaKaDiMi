package org.makadimi.cast

import android.app.Application
import android.content.Context
import android.os.Build
import androidx.media3.cast.CastPlayer
import androidx.media3.common.Player
import androidx.mediarouter.media.MediaRouteSelector
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.kaspercito.logger.Logger

private const val TAG = "Cast"

@Volatile
private var castContext: CastContext? = null

@Volatile
private var castAvailable: Boolean = false

/**
 * Safely initializes the Google Cast framework. Never throws — devices/emulators
 * without Google Play services (or a misconfigured Cast receiver) simply end up
 * with casting disabled instead of crashing the app.
 */
fun initCast(context: Context): Boolean {
    castContext?.let { return castAvailable }

    val appContext = context.applicationContext
    return try {
        val playServicesAvailable =
            GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(appContext) ==
                ConnectionResult.SUCCESS
        if (!playServicesAvailable) {
            Logger.d(TAG, "Google Play services unavailable, Cast disabled")
            castAvailable = false
            return false
        }

        castContext = CastContext.getSharedInstance(appContext)
        castAvailable = true
        true
    } catch (e: Exception) {
        Logger.e(TAG, "Failed to initialize CastContext: ${e.message}", e)
        castContext = null
        castAvailable = false
        false
    }
}

private fun isMainProcess(context: Context): Boolean =
    Build.VERSION.SDK_INT < 28 || Application.getProcessName() == context.packageName

fun isCastAvailable(): Boolean = castAvailable

/**
 * Wraps [localPlayer] in a [CastPlayer] so playback can switch seamlessly between
 * local and remote (Cast) output. Falls back to returning [localPlayer] unchanged
 * when Cast isn't available or the CastPlayer fails to build.
 */
fun wrapWithCastPlayer(
    context: Context,
    localPlayer: Player,
): Player {
    // CastPlayer only works in the main process; the crash screen runs in ":error_activity".
    if (!castAvailable || !isMainProcess(context)) return localPlayer

    return try {
        CastPlayer.Builder(context.applicationContext)
            .setLocalPlayer(localPlayer)
            .build()
    } catch (e: Exception) {
        Logger.e(TAG, "Failed to create CastPlayer, falling back to local player: ${e.message}", e)
        localPlayer
    }
}

/** The route selector the Cast framework registered for this app's receiver, or null without Cast. */
internal fun castRouteSelector(): MediaRouteSelector? =
    try {
        castContext?.mergedSelector
    } catch (e: Exception) {
        Logger.e(TAG, "Failed to read the Cast route selector: ${e.message}", e)
        null
    }

fun currentCastDeviceName(): String? =
    try {
        castContext
            ?.sessionManager
            ?.currentCastSession
            ?.castDevice
            ?.friendlyName
    } catch (e: Exception) {
        Logger.e(TAG, "Failed to read current cast device name: ${e.message}", e)
        null
    }
