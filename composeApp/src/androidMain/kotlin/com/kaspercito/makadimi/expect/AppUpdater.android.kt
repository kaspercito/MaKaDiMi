package com.kaspercito.makadimi.expect

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.kaspercito.domain.data.model.update.UpdateData
import com.kaspercito.makadimi.utils.BrandLinks
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.koin.mp.KoinPlatform.getKoin
import java.io.File
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

private val appContext get() = getKoin().get<Context>().applicationContext

actual fun canInstallUpdateInApp(): Boolean = true

actual fun canDownloadUpdateAutomatically(): Boolean {
    val manager = appContext.getSystemService(ConnectivityManager::class.java) ?: return false
    val network = manager.activeNetwork ?: return false
    val caps = manager.getNetworkCapabilities(network) ?: return false
    return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) &&
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
}

actual fun hasInstallPermission(): Boolean = appContext.packageManager.canRequestPackageInstalls()

actual suspend fun downloadAndInstallUpdate(
    release: UpdateData,
    install: Boolean,
    canOpen: () -> Boolean,
    onProgress: (Float) -> Unit,
): UpdateInstallResult {
    val name = release.assetName ?: return UpdateInstallResult.Failed
    if (!Regex("""v[0-9]+(?:\.[0-9]+){2}(?:-[A-Za-z0-9.-]+)?""").matches(release.tagName) ||
        !Regex("""[a-zA-Z0-9_.-]+\.apk""").matches(name) ||
        release.assetUrl != "${BrandLinks.REPO_URL}/releases/download/${release.tagName}/$name"
    ) return UpdateInstallResult.InvalidPackage
    return try {
        val context = appContext
        val apk = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val target = File(dir, name)
            if (!target.isFile || !isValidUpdate(context, target, release)) {
                dir.listFiles()?.filter { it.isFile }?.forEach { it.delete() }
                val partial = File(dir, "$name.part.apk")
                try {
                    downloadApk(release, partial, !install, onProgress)
                    if (!isValidUpdate(context, partial, release)) return@withContext null
                    check(partial.renameTo(target))
                } finally {
                    partial.delete()
                }
            }
            target
        } ?: return UpdateInstallResult.InvalidPackage
        if (!install) return UpdateInstallResult.Ready
        withContext(Dispatchers.Main.immediate) {
            if (!canOpen()) return@withContext UpdateInstallResult.Ready
            if (!hasInstallPermission()) {
                val permission = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri())
                context.startActivity(permission.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                UpdateInstallResult.NeedsPermission
            } else {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.FileProvider", apk)
                val intent = Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(intent)
                UpdateInstallResult.InstallerOpened
            }
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (e: Exception) {
        android.util.Log.w("MaKaDiMiUpdate", "Update failed: ${e.javaClass.simpleName}")
        UpdateInstallResult.Failed
    }
}

@Suppress("DEPRECATION")
private fun isValidUpdate(context: Context, apk: File, release: UpdateData): Boolean {
    if (apk.length() <= 0 || apk.length() != release.assetSize) return false
    release.assetDigest?.let { expected ->
        val digest = MessageDigest.getInstance("SHA-256")
        apk.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        val hex = digest.digest().joinToString("") { "%02x".format(it) }
        if (!expected.equals("sha256:$hex", ignoreCase = true)) return false
    }
    val pm = context.packageManager
    val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
    val candidate = pm.getPackageArchiveInfo(apk.path, flags) ?: return false
    val installed = pm.getPackageInfo(context.packageName, flags)
    if (candidate.packageName != context.packageName || candidate.versionName != release.tagName.removePrefix("v")) return false
    fun PackageInfo.code() = if (Build.VERSION.SDK_INT >= 28) longVersionCode else versionCode.toLong()
    if (candidate.code() <= installed.code()) return false
    if (Build.VERSION.SDK_INT >= 28) {
        val current = installed.signingInfo?.apkContentsSigners?.toSet().orEmpty()
        val next = candidate.signingInfo ?: return false
        return current.isNotEmpty() && (current == next.apkContentsSigners?.toSet() ||
            (current.size == 1 && next.signingCertificateHistory?.contains(current.first()) == true))
    }
    return !installed.signatures.isNullOrEmpty() && installed.signatures?.toSet() == candidate.signatures?.toSet()
}

private suspend fun downloadApk(
    release: UpdateData,
    target: File,
    wifiOnly: Boolean,
    onProgress: (Float) -> Unit,
) {
    val total = requireNotNull(release.assetSize)
    require(total > 0)
    val url = URL(requireNotNull(release.assetUrl))
    val connection = if (wifiOnly) {
        val network = requireNotNull(appContext.getSystemService(ConnectivityManager::class.java)?.activeNetwork)
        check(canDownloadUpdateAutomatically())
        network.openConnection(url) as HttpsURLConnection
    } else url.openConnection() as HttpsURLConnection
    connection.connectTimeout = 15_000
    connection.readTimeout = 30_000
    connection.instanceFollowRedirects = true
    connection.setRequestProperty("User-Agent", "${BrandLinks.APP_NAME}-updater")
    connection.setRequestProperty("Accept-Encoding", "identity")
    try {
        check(connection.responseCode == 200)
        var done = 0L
        connection.inputStream.use { input ->
            target.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var lastPercent = -1
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = input.read(buffer)
                    if (read < 0) break
                    done += read
                    check(done <= total)
                    output.write(buffer, 0, read)
                    val percent = (done * 100 / total).toInt()
                    if (percent != lastPercent) {
                        if (wifiOnly) check(canDownloadUpdateAutomatically())
                        lastPercent = percent
                        onProgress(done.toFloat() / total)
                    }
                }
            }
        }
        check(done == total)
    } finally {
        connection.disconnect()
    }
}
