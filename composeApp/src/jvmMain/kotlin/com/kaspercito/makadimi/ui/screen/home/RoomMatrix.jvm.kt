package com.kaspercito.makadimi.ui.screen.home

import androidx.compose.runtime.*
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

internal actual fun roomMatrixData(code: String): List<BooleanArray> {
    val matrix = QRCodeWriter().encode(code, BarcodeFormat.QR_CODE, 0, 0)
    return List(matrix.height) { y -> BooleanArray(matrix.width) { x -> matrix.get(x, y) } }
}

@Composable
internal actual fun RoomScanner(onCode: (String) -> Unit) {
}

@Composable
internal actual fun PeerScanner(onCode: (String) -> Unit) = Unit
