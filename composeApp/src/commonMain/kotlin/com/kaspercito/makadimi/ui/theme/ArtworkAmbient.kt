package com.kaspercito.makadimi.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import com.kaspercito.makadimi.expect.ui.toImageBitmap
import com.kaspercito.makadimi.extension.getColorFromPalette
import com.kmpalette.rememberPaletteState

internal val LocalReducedEffects = staticCompositionLocalOf { false }

@Composable
internal fun Modifier.artworkAmbient(artworkUri: String?, fallback: Color, dark: Boolean): Modifier {
    if (LocalReducedEffects.current) return this

    val context = LocalPlatformContext.current
    val cache = remember { LinkedHashMap<String, Color>() }
    var artworkColor by remember { mutableStateOf<Color?>(null) }
    val palette = key(artworkUri) { rememberPaletteState() }
    LaunchedEffect(context, artworkUri) {
        if (artworkUri.isNullOrBlank()) {
            artworkColor = null
            return@LaunchedEffect
        }
        val cachedColor = cache[artworkUri]
        if (cachedColor != null) {
            artworkColor = cachedColor
            return@LaunchedEffect
        }
        val request = ImageRequest.Builder(context).data(artworkUri).size(64, 64).build()
        val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult
        val bitmap = result?.image?.toImageBitmap()
        if (bitmap == null) {
            artworkColor = null
            return@LaunchedEffect
        }
        palette.generate(bitmap)
        val color = palette.palette.getColorFromPalette()
        if (cache.size >= 24) cache.remove(cache.keys.first())
        cache[artworkUri] = color
        artworkColor = color
    }
    val animated by animateColorAsState(artworkColor ?: fallback, tween(360))
    return drawWithCache {
        val wash = Brush.verticalGradient(
            listOf(animated.copy(alpha = if (dark) 0.15f else 0.08f), Color.Transparent),
            endY = size.height * 0.75f,
        )
        onDrawBehind { drawRect(wash) }
    }
}
