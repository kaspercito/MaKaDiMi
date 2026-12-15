package com.kaspercito.makadimi.ui.screen.home

import java.net.*
import java.io.*
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

private fun localAddress(ip: String): InetAddress {
    require(ip.matches(Regex("[0-9]{1,3}([.][0-9]{1,3}){3}")))
    val octets = ip.split('.').map { it.toInt().also { value -> require(value in 0..255) }.toByte() }.toByteArray()
    return InetAddress.getByAddress(octets).also { require(it is Inet4Address && it.isSiteLocalAddress && it.hostAddress == ip) }
}

internal actual fun validInvite(code: String): Boolean = runCatching {
    val pieces = code.split(':')
    require(pieces.size == 4 && pieces[0] == "MaKa1")
    localAddress(pieces[1])
    require(pieces[2].toInt() in 1024..65535 && pieces[3].length == 43)
    Base64.getUrlDecoder().decode(pieces[3]).size == 32
}.getOrDefault(false)

internal actual suspend fun connectPeer(
    invite: String?, outgoing: Channel<RemoteFrame>,
    onCode: (String) -> Unit, onReady: () -> Unit, receive: (RemoteFrame) -> Unit,
) = withContext(Dispatchers.IO) {
    val host = invite == null
    val key = if (host) ByteArray(32).also { SecureRandom().nextBytes(it) }
        else Base64.getUrlDecoder().decode(requireNotNull(invite).substringAfterLast(':'))
    val socket = if (host) {
        val addr = NetworkInterface.getNetworkInterfaces().toList().filter { it.isUp && !it.isLoopback }
            .sortedBy { net ->
                net.isVirtual || net.name.startsWith("tun") ||
                    listOf("virtual", "vpn", "docker", "wsl", "vmware", "tailscale").any { marker ->
                        net.displayName.orEmpty().contains(marker, true)
                    }
            }
            .flatMap { it.inetAddresses.toList() }.first { it is Inet4Address && it.isSiteLocalAddress }
        ServerSocket(0, 1, addr).use { server ->
            val token = Base64.getUrlEncoder().withoutPadding().encodeToString(key)
            withContext(Dispatchers.Main) { onCode("MaKa1:${addr.hostAddress}:${server.localPort}:$token") }
            server.soTimeout = 600
            var client: Socket? = null
            val start = System.nanoTime()
            while (client == null) {
                ensureActive()
                check(System.nanoTime() - start < 120_000_000_000L)
                try { client = server.accept() } catch (_: SocketTimeoutException) { }
            }
            requireNotNull(client)
        }
    } else {
        val parts = requireNotNull(invite).split(':')
        require(validInvite(invite))
        val s = Socket()
        try { s.connect(InetSocketAddress(localAddress(parts[1]), parts[2].toInt()), 4000); s }
        catch (e: Throwable) { s.close(); throw e }
    }
    runPeer(socket, key, host, outgoing) { first, frame ->
        withContext(Dispatchers.Main) {
            if (first) onReady()
            if (frame.kind != "ping") receive(frame)
        }
    }
}

internal suspend fun runPeer(
    socket: Socket, key: ByteArray, host: Boolean, outgoing: Channel<RemoteFrame>,
    receive: suspend (Boolean, RemoteFrame) -> Unit,
) {
    socket.use { peer ->
        peer.soTimeout = 5000
        peer.tcpNoDelay = true
        val input = DataInputStream(peer.getInputStream())
        val output = DataOutputStream(peer.getOutputStream())
        val challenge = ByteArray(32).also { SecureRandom().nextBytes(it) }
        output.write(challenge)
        output.flush()
        val response = ByteArray(32)
        input.readFully(response)
        val mac = javax.crypto.Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        val secret = SecretKeySpec(mac.doFinal(if (host) challenge + response else response + challenge), "AES")
        fun cipher(mode: Int, index: Long, sender: Boolean): Cipher {
            val nonce = java.nio.ByteBuffer.allocate(12).putInt(if (sender) 1 else 2).putLong(index).array()
            return Cipher.getInstance("AES/GCM/NoPadding").apply { init(mode, secret, GCMParameterSpec(128, nonce)) }
        }
        coroutineScope {
            val writer = launch(Dispatchers.IO) {
                var index = 0L
                try {
                    while (isActive) {
                        val item = withTimeoutOrNull(1200) { outgoing.receive() } ?: RemoteFrame("ping")
                        val data = cipher(Cipher.ENCRYPT_MODE, index++, host).doFinal(Json.encodeToString(item).encodeToByteArray())
                        require(data.size <= 32768)
                        output.writeInt(data.size)
                        output.write(data)
                        output.flush()
                    }
                } finally { peer.close() }
            }
            try {
                var index = 0L
                while (isActive) {
                    val n = input.readInt()
                    require(n in 16..32768)
                    val bytes = ByteArray(n)
                    input.readFully(bytes)
                    val frame = Json.decodeFromString<RemoteFrame>(
                        cipher(Cipher.DECRYPT_MODE, index++, !host).doFinal(bytes).decodeToString()
                    )
                    receive(index == 1L, frame)
                }
            } finally { writer.cancel() }
        }
    }
    Unit
}
