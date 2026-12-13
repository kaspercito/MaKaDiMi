package com.kaspercito.makadimi.ui.theme

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import com.kaspercito.domain.manager.DataStoreManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import makadimi.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlin.time.TimeSource

private const val SNOW = "menu_snow_v1"
private const val DEFAULT = "deep"

@Composable
internal expect fun batterySaverActive(): Boolean

@Composable
internal fun SnowControls() {
    val settings = koinInject<DataStoreManager>()
    val intensity by remember(settings) { settings.getString(SNOW) }.collectAsStateWithLifecycle(null)
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(Res.string.snow_menu), style = MaterialTheme.typography.titleMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("off" to Res.string.snow_none, "soft" to Res.string.snow_soft, DEFAULT to Res.string.snow_deep)
                .forEach { (id, label) ->
                    FilterChip(selected = (intensity ?: DEFAULT) == id,
                        onClick = { scope.launch { settings.putString(SNOW, id) } },
                        label = { Text(stringResource(label)) })
                }
        }
        Text(stringResource(Res.string.snow_note), style = MaterialTheme.typography.bodySmall)
    }
}

private data class Flake(
    val x: Float, val y: Float, val speed: Float, val drift: Float,
    val radius: Float, val color: Color, val pattern: Path?, val spin: Float,
)

private fun crystal(radius: Float) = Path().apply {
    for (arm in 0..5) {
        val angle = arm * PI / 3
        val x = cos(angle).toFloat() * radius
        val y = sin(angle).toFloat() * radius
        moveTo(0f, 0f)
        lineTo(x, y)
        moveTo(x * .82f - y * .21f, y * .82f + x * .21f)
        lineTo(x * .56f, y * .56f)
        lineTo(x * .82f + y * .21f, y * .82f - x * .21f)
    }
}

// A transparent sibling of the menu. Only this layer reads the clock during drawing.
@Composable
internal fun MenuSnow(modifier: Modifier, profile: String) {
    val settings = koinInject<DataStoreManager>()
    val selection by remember(settings) { settings.getString(SNOW) }.collectAsStateWithLifecycle("off")
    if (selection == "off") return
    val active by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val still = LocalReducedEffects.current || profile == "0" || batterySaverActive()
    val dark = LocalIsDarkTheme.current
    val soft = selection == "soft"
    val count = when {
        still -> 10
        soft -> 18
        profile == "2" -> 48
        else -> 36
    }
    val elapsed = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active, still, profile, soft) {
        if (still || active != Lifecycle.State.RESUMED) return@LaunchedEffect
        val base = elapsed.floatValue
        val origin = TimeSource.Monotonic.markNow()
        val interval = if (profile == "2" && !soft) 33L else 50L
        while (true) {
            delay(interval)
            elapsed.floatValue = base + origin.elapsedNow().inWholeMilliseconds / 1000f
        }
    }
    Spacer(modifier.graphicsLayer { clip = true }.drawWithCache {
        val rng = Random(1225)
        val tint = if (dark) Color(0xFFE2F6FF) else Color(0xFF236C8B)
        val dust = List(count) { i ->
            val layer = when (i % 5) { 0 -> 2; 1, 2 -> 1; else -> 0 }
            val radius = (when (layer) { 2 -> 5f; 1 -> 1.6f; else -> .85f } + rng.nextFloat()).dp.toPx()
            val x = rng.nextFloat()
            val edge = if (layer == 2) {
                if (i % 2 == 0) x * .18f else .82f + x * .18f
            } else x
            val opacity = (.23f + layer * .17f) * (if (soft || still) .7f else 1f)
            Flake(edge * size.width, rng.nextFloat(), (13 + 13 * layer + rng.nextInt(9)).dp.toPx(),
                (4 + layer * 4).dp.toPx(), radius, tint.copy(alpha = opacity),
                if (layer == 2) crystal(radius) else null, if (i % 2 == 0) 13f else -17f)
        }
        val pen = Stroke(1.dp.toPx(), cap = StrokeCap.Round)
        val span = size.height + 20.dp.toPx()
        val margin = 10.dp.toPx()
        onDrawBehind {
            val seconds = elapsed.floatValue
            for (flake in dust) {
                val y = (flake.y * span + seconds * flake.speed) % span - margin
                val x = flake.x + sin(seconds * .72f + flake.y * 12f) * flake.drift
                val path = flake.pattern
                if (path == null) drawCircle(flake.color, flake.radius, Offset(x, y))
                else translate(x, y) {
                    rotate(seconds * flake.spin + flake.y * 360f, Offset.Zero) {
                        drawPath(path, flake.color, style = pen)
                    }
                }
            }
        }
    })
}
