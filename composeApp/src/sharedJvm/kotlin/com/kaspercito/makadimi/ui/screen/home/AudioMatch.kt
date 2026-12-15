package com.kaspercito.makadimi.ui.screen.home

import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.*
import kotlinx.serialization.json.*

internal fun waveform(pcm: ByteArray, bpm: Int): ScanAudio {
    require(pcm.size == 256000)
    val data = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN)
    val levels = List(64) {
        var peak = 0
        repeat(2000) { peak = maxOf(peak, kotlin.math.abs(data.short.toInt())) }
        peak
    }
    val max = levels.maxOrNull()?.coerceAtLeast(1) ?: 1
    return ScanAudio(pcm, levels.map { it.toFloat() / max }, bpm)
}

internal actual suspend fun identifyAudio(sample: ByteArray, token: String): SongMatch? = withContext(Dispatchers.IO) {
    require(sample.size == 256000 && token.isNotBlank())
    val boundary = "pulse-" + java.util.UUID.randomUUID()
    val conn = URL("https://api.audd.io/").openConnection() as HttpsURLConnection
    try {
        conn.instanceFollowRedirects = false
        conn.requestMethod = "POST"
        conn.connectTimeout = 8000
        conn.readTimeout = 15000
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            .put("RIFF".encodeToByteArray()).putInt(sample.size + 36).put("WAVEfmt ".encodeToByteArray())
            .putInt(16).putShort(1).putShort(1).putInt(16000).putInt(32000).putShort(2).putShort(16)
            .put("data".encodeToByteArray()).putInt(sample.size).array()
        conn.outputStream.use { stream ->
            stream.write("--$boundary\r\nContent-Disposition: form-data; name=\"api_token\"\r\n\r\n$token\r\n".encodeToByteArray())
            stream.write("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"clip.wav\"\r\nContent-Type: audio/wav\r\n\r\n".encodeToByteArray())
            stream.write(header)
            stream.write(sample)
            stream.write("\r\n--$boundary--\r\n".encodeToByteArray())
        }
        check(conn.responseCode == 200)
        val json = Json.parseToJsonElement(conn.inputStream.bufferedReader().use { it.readText() }).jsonObject
        check(json["status"]?.jsonPrimitive?.content == "success")
        val result = json["result"]?.takeUnless { it is JsonNull }?.jsonObject ?: return@withContext null
        fun field(name: String) = result[name]?.jsonPrimitive?.contentOrNull.orEmpty()
        SongMatch(field("title"), field("artist"), field("album"), field("song_link").takeIf { it.startsWith("https://") })
    } finally { conn.disconnect() }
}
