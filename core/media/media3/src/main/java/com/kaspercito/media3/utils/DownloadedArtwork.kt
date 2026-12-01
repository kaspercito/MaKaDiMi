package com.kaspercito.media3.utils

import android.content.Context
import android.graphics.Bitmap
import android.util.AtomicFile
import coil3.imageLoader
import coil3.intercept.Interceptor
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.ImageResult
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.kaspercito.common.OfflineMode
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Small local copies shared by downloaded-song rows and the MediaSession artwork loader. */
object DownloadedArtwork {
    private val writes = Mutex()
    private val googleThumbnailSize = Regex("""=w\d+-h\d+[^?]*""")

    private fun file(context: Context, artwork: String): File? {
        if (!artwork.startsWith("https://") && !artwork.startsWith("http://")) return null
        // Google cover URLs can differ only in the requested thumbnail size.
        val host = android.net.Uri.parse(artwork).host.orEmpty()
        val key = if (host.endsWith(".googleusercontent.com") || host.endsWith(".ggpht.com")) {
            artwork.replace(googleThumbnailSize, "")
        } else {
            artwork
        }
        val name = MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
            .joinToString("") { "%02x".format(it) }
        return File(context.filesDir, "download-artwork/$name.webp")
    }

    fun interceptor(context: Context): Interceptor = object : Interceptor {
        override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
            val request = chain.request
            val local = withContext(Dispatchers.IO) {
                file(context, request.data.toString())?.takeIf { it.isFile }
            }
            if (local != null) {
                val result = chain.withRequest(request.newBuilder().data(local).build()).proceed()
                if (result is SuccessResult) return result
            }
            return chain.proceed()
        }
    }

    internal suspend fun store(context: Context, artwork: String?): Boolean = withContext(Dispatchers.IO) {
        val cover = artwork ?: return@withContext true
        val target = file(context, cover) ?: return@withContext true
        if (target.isFile) return@withContext true
        if (OfflineMode.enabled) return@withContext false
        writes.withLock {
            if (target.isFile) return@withLock true
            val result = context.imageLoader.execute(
                ImageRequest.Builder(context).data(cover).size(512, 512)
                    .allowHardware(false).memoryCachePolicy(CachePolicy.READ_ONLY).build(),
            ) as? SuccessResult ?: return@withLock false
            val atomic = AtomicFile(target)
            try {
                val stream = atomic.startWrite()
                try {
                    @Suppress("DEPRECATION")
                    val written = result.image.toBitmap().compress(Bitmap.CompressFormat.WEBP, 82, stream)
                    if (!written) throw IOException("Could not encode download artwork")
                    atomic.finishWrite(stream)
                } catch (failure: Exception) {
                    atomic.failWrite(stream)
                    throw failure
                }
                true
            } catch (_: IOException) {
                false
            } catch (_: IllegalArgumentException) {
                false
            } catch (_: IllegalStateException) {
                false
            }
        }
    }
}
