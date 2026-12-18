package com.kaspercito.makadimi.ui.theme

import com.kaspercito.domain.extension.Season
import com.kaspercito.domain.manager.MusicOption
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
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

internal val LocalDecorations = staticCompositionLocalOf { "deep" }
internal const val SNOW = "menu_snow_v1"
private const val DEFAULT = "deep"

@Composable
internal expect fun batterySaverActive(): Boolean

@Composable
internal fun SnowControls() {
    val settings = koinInject<DataStoreManager>()
    val intensity = LocalDecorations.current
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(Res.string.snow_menu), style = MaterialTheme.typography.titleMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("off" to Res.string.snow_none, "still" to Res.string.season_static, "soft" to Res.string.snow_soft, DEFAULT to Res.string.snow_deep)
                .forEach { (id, label) ->
                    FilterChip(selected = intensity == id,
                        onClick = { scope.launch { settings.putString(SNOW, id) } },
                        label = { Text(stringResource(label)) })
                }
        }
        val profile by remember(settings) { settings.musicOption(MusicOption.PROFILE) }.collectAsStateWithLifecycle("1")
        if (intensity != "off") {
            Box(Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                MenuSnow(Modifier.matchParentSize(), profile, preview = true)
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

private fun motif(season: Season, r: Float): Path {
    if (season == Season.Christmas) return crystal(r)
    return Path().apply {
        when (season) {
            Season.Valentine -> {
                moveTo(0f, r)
                cubicTo(-2*r, -r*.3f, -r*.7f, -r*1.6f, 0f, -r*.45f)
                cubicTo(r*.7f, -r*1.6f, 2*r, -r*.3f, 0f, r)
                close()
            }
            Season.Halloween -> {
                moveTo(-r*1.4f, -r*.6f)
                quadraticTo(-r*.65f, -r*.8f, -r*.28f, 0f)
                lineTo(-r*.2f, -r*.55f)
                lineTo(0f, -r*.3f)
                lineTo(r*.2f, -r*.55f)
                lineTo(r*.28f, 0f)
                quadraticTo(r*.65f, -r*.8f, r*1.4f, -r*.6f)
                quadraticTo(r*.95f, -r*.2f, r, r*.3f)
                quadraticTo(r*.35f, r*.08f, 0f, r*.75f)
                quadraticTo(-r*.35f, r*.08f, -r, r*.3f)
                quadraticTo(-r*.95f, -r*.2f, -r*1.4f, -r*.6f)
                close()
            }
            Season.Spring -> {
                moveTo(-r*.7f, r*.85f)
                cubicTo(-r, -r*.35f, -.2f*r, -r, r*.7f, -r*.85f)
                cubicTo(r, r*.45f, .1f*r, r, -r*.7f, r*.85f)
                close()
            }
            Season.Doom -> {
                moveTo(r*.35f, -r)
                lineTo(-r*.64f, r*.14f)
                lineTo(0f, r*.14f)
                lineTo(-r*.35f, r)
                lineTo(r*.64f, -r*.14f)
                lineTo(0f, -r*.14f)
                close()
            }
            Season.NewYear -> repeat(10) { i ->
                val a = i * PI / 5
                val dx = cos(a).toFloat() * r
                val dy = sin(a).toFloat() * r
                moveTo(dx*.32f, dy*.32f)
                lineTo(dx, dy)
            }
            else -> {
                moveTo(0f, -r)
                quadraticTo(r*.1f, -r*.1f, r*.8f, 0f)
                quadraticTo(r*.1f, r*.1f, 0f, r)
                quadraticTo(-r*.1f, r*.1f, -r*.8f, 0f)
                quadraticTo(-r*.1f, -r*.1f, 0f, -r)
                close()
            }
        }
    }
}

private fun palette(event: Season, dark: Boolean) = when (event) {
    Season.Christmas -> listOf(0xFFE6FAFF, 0xFF92EDFF, 0xFFFFD483)
    Season.NewYear -> listOf(0xFFFFD562, 0xFFFFF4BA, 0xFF76F1EA)
    Season.Valentine -> listOf(0xFFFF89AA, 0xFFC9ABFF)
    Season.Spring -> listOf(0xFFFFBBA7, 0xFFCAF597, 0xFFFFF4D5)
    Season.Halloween -> listOf(0xFFFFA040, 0xFFC397FF)
    Season.Doom -> listOf(0xFFBDFF73, 0xFFFFAE56)
    Season.Midnight -> listOf(0xFFB4A5FF, 0xFFEAF5FF)
    else -> listOf(0xFF7ED5FF, 0xFF77FFEF)
}.map { if (dark) Color(it) else androidx.compose.ui.graphics.lerp(Color(it), Color.Black, .49f) }

// A transparent sibling of the menu. Only this layer reads the clock during drawing.
@Composable
internal fun MenuSnow(modifier: Modifier, profile: String, preview: Boolean = false) {
    val event = LocalSeason.current
    if (event == Season.Off) return
    val selection = LocalDecorations.current
    if (selection == "off") return
    val active by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val still = LocalReducedEffects.current || profile == "0" || selection == "still"
    val dark = LocalIsDarkTheme.current
    val soft = selection == "soft"
    val count = when {
        still -> 14
        preview -> if (soft) 12 else 22
        soft -> 22
        profile == "2" -> 48
        else -> 36
    }
    val elapsed = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active, still, profile, soft) {
        if (still || active != Lifecycle.State.RESUMED) return@LaunchedEffect
        val base = elapsed.floatValue
        val origin = TimeSource.Monotonic.markNow()
        val interval = when { soft -> 80L; profile == "2" -> 40L; else -> 55L }
        while (true) {
            delay(interval)
            elapsed.floatValue = base + origin.elapsedNow().inWholeMilliseconds / 1000f
        }
    }
    Spacer(modifier.graphicsLayer { clip = true }.drawWithCache {
        val rng = Random(1225)
        val colors = palette(event, dark)
        val dust = List(count) { i ->
            val layer = when (i % 4) { 0 -> 2; 1 -> 1; else -> 0 }
            val radius = (when (layer) { 2 -> 6f; 1 -> 1.7f; else -> .9f } + rng.nextFloat()).dp.toPx()
            val x = rng.nextFloat()
            val edge = if (layer == 2 && !preview) {
                if (i % 8 == 0) x * .18f else .82f + x * .18f
            } else x
            val opacity = (.25f + layer * .21f) * (if (soft || still) .8f else 1f)
            val tint = colors[(i / 4 + i) % colors.size]
            Flake(edge * size.width, rng.nextFloat(), (12 + 12 * layer + rng.nextInt(10)).dp.toPx(),
                (4 + layer * 4).dp.toPx(), radius, tint.copy(alpha = opacity),
                if (layer == 2) motif(event, radius) else null, if (i % 8 == 0) 13f else -17f)
        }
        val pen = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round)
        val margin = 12.dp.toPx()
        val span = size.height + 2 * margin
        val rainWidth = 1.dp.toPx()
        val speedFactor = when (event) {
            Season.Rain -> 3.6f
            Season.Midnight -> .12f
            Season.NewYear -> .3f
            else -> 1f
        }
        onDrawBehind {
            val seconds = elapsed.floatValue
            for (flake in dust) {
                val travel = (flake.y * span + seconds * flake.speed * speedFactor) % span - margin
                val y = if (event == Season.Ocean || event == Season.Doom) size.height - travel else travel
                val phase = seconds * .85f + flake.y * 12f
                val x = flake.x + sin(phase) * flake.drift
                val center = Offset(x, y)
                val path = flake.pattern
                when {
                    event == Season.Rain -> drawLine(flake.color, center,
                        center + Offset(-flake.radius, flake.radius * 3.5f), rainWidth, StrokeCap.Round)
                    event == Season.Ocean -> drawCircle(flake.color, flake.radius, center, style = pen)
                    path == null -> drawCircle(flake.color, flake.radius, center)
                    else -> translate(x, y) {
                        val angle = when (event) {
                            Season.Christmas, Season.Spring -> seconds * flake.spin + flake.y * 360f
                            else -> sin(phase) * 12f
                        }
                        rotate(angle, Offset.Zero) {
                            when (event) {
                                Season.Christmas -> drawPath(path, flake.color, style = pen)
                                Season.NewYear -> scale(.85f + .48f * sin(phase * 2f), pivot = Offset.Zero) {
                                    drawPath(path, flake.color, style = pen)
                                }
                                else -> drawPath(path, flake.color)
                            }
                        }
                    }
                }
            }
        }
    })
}
