package com.kaspercito.makadimi.ui.screen.home

import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.test.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel

class ConnectPeerTest {
    @Test
    fun invitationsArePrivateAndBounded() {
        val key = "A".repeat(43)
        assertTrue(validInvite("MaKa1:192.168.1.50:4500:$key"))
        assertFalse(validInvite("MaKa1:8.8.8.8:4500:$key"))
        assertFalse(validInvite("MaKa1:999.0.0.0:4500:$key"))
        assertFalse(validInvite("MaKa1:192.168.1.50:4500:short"))
        assertFalse(validInvite("MaKa1:192.168.1.50:80:$key"))
    }

    @Test
    fun loopbackExchange() = runBlocking {
        withTimeout(12_000) {
            val key = ByteArray(32) { it.toByte() }
            val loopback = InetAddress.getLoopbackAddress()
            ServerSocket(0, 1, loopback).use { listener ->
                Socket(loopback, listener.localPort).use { client ->
                    listener.accept().use { server ->
                        val first = Channel<RemoteFrame>(1)
                        val second = Channel<RemoteFrame>(1)
                        val sent = RemoteFrame("queue", number = 60, songs = listOf(RemoteSong("abcdef12345", "uno", "artista", false)))
                        val reply = RemoteFrame("chat", "¡Listo!")
                        first.send(sent)
                        second.send(reply)
                        val fromClient = CompletableDeferred<RemoteFrame>()
                        val fromServer = CompletableDeferred<RemoteFrame>()
                        supervisorScope {
                            val a = async(Dispatchers.IO) {
                                runPeer(server, key, true, first) { _, f -> fromClient.complete(f) }
                            }
                            val b = async(Dispatchers.IO) {
                                runPeer(client, key, false, second) { _, f -> fromServer.complete(f) }
                            }
                            try {
                                assertEquals(sent, fromServer.await())
                                assertEquals(reply, fromClient.await())
                            } finally {
                                a.cancel()
                                b.cancel()
                                client.close()
                                server.close()
                            }
                        }
                    }
                }
            }
        }
        Unit
    }

    @Test
    fun waveformHandlesSilenceAndFullScale() {
        val pcm = ByteArray(256000)
        assertTrue(waveform(pcm, 0).peaks.all { it == 0f })
        pcm[1] = (-128).toByte()
        assertEquals(1f, waveform(pcm, 0).peaks.first())
    }
}
