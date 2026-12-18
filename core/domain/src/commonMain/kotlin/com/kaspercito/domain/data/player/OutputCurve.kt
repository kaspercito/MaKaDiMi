package com.kaspercito.domain.data.player

import com.kaspercito.domain.manager.DataStoreManager
import kotlinx.coroutines.flow.*

data class OutputCurve(val bands: List<Float>, val preamp: Float) {
    fun encode() = (bands + preamp).joinToString(",")

    companion object {
        fun parse(text: String?): OutputCurve? {
            val parts = text?.split(',') ?: return null
            if (parts.size != 11) return null
            val values = parts.map { it.toFloatOrNull() ?: return null }
            if (values.take(10).any { it !in -12f..12f } || values.last() !in -15f..0f) return null
            return OutputCurve(values.take(10), values.last())
        }
    }
}

// Android output IDs change on reconnect. Match the reported kind and display name locally.
fun AudioOutput.curveKey() = "output_eq_v1_" + kind.name + "_" + name.trim().lowercase()

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
fun outputCurve(outputs: Flow<List<AudioOutput>>, settings: DataStoreManager): Flow<OutputCurve?> =
    outputs.map { list -> list.firstOrNull { it.isActive && it.name.isNotBlank() }?.curveKey() }
        .distinctUntilChanged().flatMapLatest { key ->
            if (key == null) flowOf(null)
            else settings.getString(key).map { OutputCurve.parse(it) }
        }.distinctUntilChanged()
