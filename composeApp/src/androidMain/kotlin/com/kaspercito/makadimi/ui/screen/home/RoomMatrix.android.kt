package com.kaspercito.makadimi.ui.screen.home

import androidx.compose.runtime.*
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kaspercito.makadimi.ui.component.QrScanner
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource

internal actual fun roomMatrixData(code: String): List<BooleanArray> {
    val matrix = QRCodeWriter().encode(code, BarcodeFormat.QR_CODE, 0, 0)
    return List(matrix.height) { y -> BooleanArray(matrix.width) { x -> matrix.get(x, y) } }
}

@Composable
internal actual fun RoomScanner(onCode: (String) -> Unit) = CaptureCode(false, onCode)

@Composable
internal actual fun PeerScanner(onCode: (String) -> Unit) = CaptureCode(true, onCode)

@Composable
private fun CaptureCode(peer: Boolean, onCode: (String) -> Unit) {
    var scanning by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val permissions = if (peer && android.os.Build.VERSION.SDK_INT >= 37)
        arrayOf(Manifest.permission.CAMERA, "android.permission.ACCESS_LOCAL_NETWORK")
    else arrayOf(Manifest.permission.CAMERA)
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        scanning = permissions.all { grants[it] == true }
        failed = !scanning
    }
    OutlinedButton(onClick = {
        failed = false
        if (scanning) scanning = false
        else if (permissions.all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }) scanning = true
        else permission.launch(permissions)
    }) { Text(stringResource(if (scanning) Res.string.studio_hide_qr else Res.string.studio_scan)) }
    if (scanning) QrScanner(
        onResult = { text ->
            if (scanning && (if (peer) validInvite(text) else text.matches(Regex("[A-Za-z0-9]{8}")))) {
                scanning = false
                failed = false
                onCode(text)
            } else if (scanning) failed = true
        },
        onCameraUnavailable = { scanning = false; failed = true },
        modifier = Modifier.size(222.dp),
    )
    if (failed) Text(stringResource(if (peer) Res.string.peer_error else Res.string.studio_camera), color = MaterialTheme.colorScheme.error)
}
