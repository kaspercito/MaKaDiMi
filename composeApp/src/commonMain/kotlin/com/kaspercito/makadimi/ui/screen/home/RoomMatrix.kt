package com.kaspercito.makadimi.ui.screen.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.floor

internal expect fun roomMatrixData(code: String): List<BooleanArray>

@Composable
internal expect fun RoomScanner(onCode: (String) -> Unit)

@Composable
internal fun RoomMatrix(code: String) {
    if (!code.matches(Regex("[a-zA-Z0-9]{8}")) && !validInvite(code)) return
    val matrix = remember(code) { roomMatrixData(code) }
    Canvas(Modifier.size(196.dp)) {
        drawRect(Color.White)
        val unit = floor(size.minDimension / matrix.size)
        val origin = floor((size.minDimension - matrix.size * unit) / 2)
        matrix.forEachIndexed { y, row ->
            row.forEachIndexed { x, dark ->
                if (dark) drawRect(Color.Black, Offset(origin + x * unit, origin + y * unit), Size(unit, unit))
            }
        }
    }
}
