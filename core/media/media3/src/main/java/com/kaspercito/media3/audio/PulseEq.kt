package com.kaspercito.media3.audio

import java.nio.ByteBuffer

internal object PulseEq {
    @Volatile private var loaded = false

    init {
        // The first active block uses Kotlin while the loader resolves the shared object.
        runCatching {
            kotlin.concurrent.thread(name = "PulseLoader", isDaemon = true) {
                loaded = runCatching { System.loadLibrary("makadimi_pulse") }.isSuccess
            }
        }
    }

    private external fun render(
        input: ByteBuffer, offset: Int, output: ByteBuffer, bytes: Int, channels: Int,
        gain: Double, coefficients: DoubleArray, state: DoubleArray,
    ): Boolean

    fun processBlock(
        input: ByteBuffer, output: ByteBuffer, channels: Int,
        gain: Double, coefficients: DoubleArray, state: DoubleArray,
    ): Boolean {
        if (!loaded || !input.isDirect || !output.isDirect || output.position() != 0 ||
            output.isReadOnly || output.remaining() < input.remaining()
        ) return false
        val bytes = input.remaining()
        return try {
            if (!render(input, input.position(), output, bytes, channels, gain, coefficients, state)) return false
            input.position(input.limit())
            output.position(bytes)
            true
        } catch (_: LinkageError) {
            loaded = false
            false
        }
    }
}
