package com.kaspercito.makadimi.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.kaspercito.domain.extension.now
import kotlinx.coroutines.delay
import com.kaspercito.domain.extension.Season
import com.kaspercito.domain.extension.seasonFor
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kaspercito.domain.manager.DataStoreManager
import com.kaspercito.makadimi.expect.ui.SystemBarAppearanceEffect
import com.kaspercito.makadimi.expect.ui.platformDynamicColorScheme
import com.materialkolor.PaletteStyle
import com.materialkolor.rememberDynamicColorScheme

/**
 * Semantic colors that sit outside the Material 3 ColorScheme.
 * Read them via [LocalAppColors] inside composables.
 */
@Immutable
data class AppColors(
    val favorite: Color,
    val lyricActive: Color,
    val shimmerBackground: Color,
    val shimmerLine: Color,
    val overlay: Color,
    val overlayHeavy: Color,
)

private val DarkAppColors =
    AppColors(
        favorite = favoriteColor,
        lyricActive = lyricActiveColor,
        shimmerBackground = shimmerBackground,
        shimmerLine = shimmerLine,
        overlay = overlay,
        overlayHeavy = blackMoreOverlay,
    )

// Overlays stay dark in both themes: they cover artwork, where content is always light.
private val LightAppColors =
    DarkAppColors.copy(
        shimmerBackground = shimmerBackgroundLight,
        shimmerLine = shimmerLineLight,
    )

val LocalAppColors = staticCompositionLocalOf { DarkAppColors }

/** True in dark theme. Provided by [AppTheme] so platform glass (blur/tint) can adapt reliably. */
val LocalIsDarkTheme = staticCompositionLocalOf { true }

val LocalLiquidGlassEnabled = staticCompositionLocalOf { true }

/**
 * The dark scheme to use for immersive screens while the app itself is on the light theme.
 * Provided by [AppTheme], consumed by [ForceDarkContent]; null only outside of [AppTheme].
 */
val LocalForcedDarkColorScheme = staticCompositionLocalOf<ColorScheme?> { null }

/** Parses "RRGGBB" or "AARRGGBB" (optionally "#"-prefixed) into a [Color]; null if malformed. */
fun parseThemeColorHex(hex: String): Color? {
    val clean = hex.trim().removePrefix("#")
    val argb =
        when (clean.length) {
            6 -> "FF$clean"
            8 -> clean
            else -> return null
        }
    return argb.toLongOrNull(16)?.let { Color(it) }
}

private val MidnightDark = darkColorScheme(
    primary = ReferenceIce, onPrimary = ReferenceNavy,
    primaryContainer = Color(0xFF174743), onPrimaryContainer = Color(0xFFEAF5FF),
    secondary = ReferenceLilac, onSecondary = Color(0xFF2B2441),
    secondaryContainer = Color(0xFF3C3451), onSecondaryContainer = Color(0xFFE8DEFF),
    tertiary = Color(0xFFAFC3DA), onTertiary = Color(0xFF263748),
    background = ReferenceNavy, onBackground = Color.White,
    surface = ReferencePanel, onSurface = Color.White,
    surfaceContainerLowest = ReferenceNavy, surfaceContainerLow = ReferencePanel,
    surfaceContainer = Color(0xFF171934), surfaceContainerHigh = Color(0xFF212346),
    surfaceContainerHighest = Color(0xFF292B50), surfaceVariant = Color(0xFF292B50),
    onSurfaceVariant = ReferenceMuted, outline = ReferenceStroke,
    outlineVariant = Color(0xFF414569), surfaceTint = ReferenceIce,
)

private val IceLight = lightColorScheme(
    primary = Color(0xFF155F65), onPrimary = Color.White,
    primaryContainer = Color(0xFFB7F6E9), onPrimaryContainer = Color(0xFF10283D),
    secondary = Color(0xFF655581), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9DFF8), onSecondaryContainer = Color(0xFF261B37),
    tertiary = Color(0xFF884D32), onTertiary = Color.White,
    background = Color(0xFFF5F4FF), onBackground = Color(0xFF162130),
    surface = Color.White, onSurface = Color(0xFF162130),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF5F4FF),
    surfaceContainer = Color(0xFFEAF0F8), surfaceContainerHigh = Color(0xFFE3EBF5),
    surfaceContainerHighest = Color(0xFFDCE6F2), surfaceVariant = Color(0xFFDCE6F2),
    onSurfaceVariant = Color(0xFF43556A), outline = Color(0xFF64768B),
    outlineVariant = Color(0xFFBFCBDD), surfaceTint = Color(0xFF155F65),
)

private val DoomsdayDark = MidnightDark.copy(
    primary = Color(0xFF89F8CD),
    onPrimary = Color(0xFF062A26),
    primaryContainer = Color(0xFF174841),
    onPrimaryContainer = Color(0xFFE3FFB8),
    secondary = Color(0xFFA3D7CA),
    onSecondary = Color(0xFF102D26),
    secondaryContainer = Color(0xFF233D34),
    onSecondaryContainer = Color(0xFFC5EFE3),
    tertiary = Color(0xFFF4BD80),
    background = Color(0xFF080F1D),
    surface = Color(0xFF11182D),
    surfaceContainerLowest = Color(0xFF080F1D),
    surfaceContainerLow = Color(0xFF11182D),
    surfaceContainer = Color(0xFF14213A),
    surfaceContainerHigh = Color(0xFF1C2946),
    surfaceContainerHighest = Color(0xFF283655),
    surfaceVariant = Color(0xFF283655),
    onSurfaceVariant = Color(0xFFC1CFC5),
    outline = Color(0xFF9CAB9D),
    outlineVariant = Color(0xFF475A4C),
    surfaceTint = Color(0xFF89F8CD),
)

private val DoomsdayLight = IceLight.copy(
    primary = Color(0xFF3B591B),
    primaryContainer = Color(0xFFD4EBAB),
    onPrimaryContainer = Color(0xFF192B07),
    secondary = Color(0xFF315C50),
    secondaryContainer = Color(0xFFD0E8DB),
    onSecondaryContainer = Color(0xFF12392D),
    tertiary = Color(0xFF824821),
    background = Color(0xFFF3F7ED),
    onBackground = Color(0xFF19231C),
    surface = Color(0xFFFBFFF7),
    onSurface = Color(0xFF19231C),
    surfaceContainerLowest = Color(0xFFFBFFF7),
    surfaceContainerLow = Color(0xFFF3F7ED),
    surfaceContainer = Color(0xFFE8EFE1),
    surfaceContainerHigh = Color(0xFFE0EADD),
    surfaceContainerHighest = Color(0xFFD6E2D4),
    surfaceVariant = Color(0xFFD6E2D4),
    onSurfaceVariant = Color(0xFF3C5042),
    outline = Color(0xFF627565),
    outlineVariant = Color(0xFFB9CABA),
    surfaceTint = Color(0xFF3B591B),
)

private val MakadimiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AppTheme(
    themeMode: String = DataStoreManager.THEME_MODE_DARK,
    themeColorSource: String = DataStoreManager.THEME_COLOR_DEFAULT,
    customThemeColor: Color? = null,
    liquidGlassEnabled: Boolean = true,
    reducedEffects: Boolean = false,
    oled: Boolean = false,
    seasonMode: String = "auto",
    decorations: String = "deep",
    content:
        @Composable()
        () -> Unit,
) {
    val isDark = isDarkTheme(themeMode)
    val lifecycle = LocalLifecycleOwner.current.lifecycle.currentStateAsState().value
    val date = androidx.compose.runtime.produceState(now().date, lifecycle, seasonMode) {
        value = now().date
        if (lifecycle != Lifecycle.State.RESUMED) return@produceState
        while (true) {
            val local = now()
            value = local.date
            val remaining = 86400 - local.hour * 3600 - local.minute * 60 - local.second
            delay(remaining.coerceIn(1, 3600) * 1000L)
        }
    }.value
    val selected = seasonFor(seasonMode, date)
    val event = selected.id
    val christmas = selected == Season.Christmas
    val isDoomsday = selected == Season.Doom
    val wallpaperScheme =
        if (!isDoomsday && themeColorSource == DataStoreManager.THEME_COLOR_WALLPAPER) {
            platformDynamicColorScheme(isDark)
        } else {
            null
        }
    val customSeed = customThemeColor.takeIf { !isDoomsday && themeColorSource == DataStoreManager.THEME_COLOR_CUSTOM }
    val baseScheme = wallpaperScheme ?: if (customSeed != null) {
        rememberDynamicColorScheme(seedColor = customSeed, isDark = isDark, style = PaletteStyle.Vibrant)
    } else {
        if (isDoomsday) {
            if (isDark) DoomsdayDark else DoomsdayLight
        } else {
            if (isDark) MidnightDark else IceLight
        }
    }
    val seasonal = when {
        wallpaperScheme != null || customSeed != null -> baseScheme
        christmas -> baseScheme.christmas(isDark)
        selected == Season.Spring -> baseScheme.copy(
            primary = if (isDark) Color(0xFFBBED98) else Color(0xFF366324),
            secondary = if (isDark) Color(0xFFFFCCAD) else Color(0xFF8F491F))
        selected == Season.Ocean -> baseScheme.copy(
            primary = if (isDark) Color(0xFF72EBEA) else Color(0xFF006863),
            secondary = if (isDark) Color(0xFF93CAFF) else Color(0xFF165685))
        selected == Season.Midnight -> baseScheme.copy(
            primary = if (isDark) Color(0xFFC3ADFF) else Color(0xFF603599),
            surfaceContainerHigh = if (isDark) Color(0xFF292342) else Color(0xFFF0EAFF))
        selected == Season.Rain -> baseScheme.copy(
            primary = if (isDark) Color(0xFF98D2FF) else Color(0xFF21567E),
            secondary = if (isDark) Color(0xFFA7ECD3) else Color(0xFF195D50))
        event == "halloween" -> baseScheme.copy(
            primary = if (isDark) Color(0xFFFFBA74) else Color(0xFF883A00),
            secondary = if (isDark) Color(0xFFC8AFFF) else Color(0xFF62318A),
            surfaceContainerHigh = if (isDark) Color(0xFF312040) else Color(0xFFF0E4FF))
        event == "newyear" -> baseScheme.copy(
            primary = if (isDark) Color(0xFFFFDE8B) else Color(0xFF705000),
            secondary = if (isDark) Color(0xFF88E8E1) else Color(0xFF075D55))
        event == "valentine" -> baseScheme.copy(
            primary = if (isDark) Color(0xFFE0B7FF) else Color(0xFF703580),
            surfaceContainerHigh = if (isDark) Color(0xFF382040) else Color(0xFFF5E4FC))
        else -> baseScheme
    }
    val colorScheme = if (oled && isDark) seasonal.copy(
        background = Color.Black, surface = Color.Black, surfaceContainerLowest = Color.Black,
    ) else seasonal
    val baseForcedDarkScheme =
        when {
            isDark -> colorScheme
            isDoomsday -> DoomsdayDark
            customSeed != null ->
                rememberDynamicColorScheme(seedColor = customSeed, isDark = true, style = PaletteStyle.Vibrant)
            else -> MidnightDark
        }
    val forcedDarkScheme = if (isDark || !christmas) baseForcedDarkScheme else baseForcedDarkScheme.christmas(true)
    SystemBarAppearanceEffect(isDark)
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        content = {
            CompositionLocalProvider(
                LocalDoomsday provides isDoomsday,
                LocalChristmas provides christmas,
                LocalSeason provides selected,
                LocalSeasonDate provides date,
                LocalDecorations provides decorations,
                LocalRippleConfiguration provides SoftRippleConfiguration,
                LocalContentColor provides colorScheme.onSurfaceVariant,
                LocalAppColors provides if (isDark) DarkAppColors else LightAppColors,
                LocalIsDarkTheme provides isDark,
                LocalForcedDarkColorScheme provides forcedDarkScheme,
                LocalLiquidGlassEnabled provides (liquidGlassEnabled && !reducedEffects),
                LocalReducedEffects provides reducedEffects,
            ) {
                content()
            }
        },
        shapes = if (isDoomsday) DoomsdayShapes else MakadimiShapes,
        typography = typo(colorScheme),
    )
}

/**
 * A quieter ripple than the Material default, applied app-wide.
 *
 * Material 3's own alphas are tuned for light surfaces; on the near-black background this app
 * uses they read as a grey flash rather than a touch response. Each value is roughly 40% of
 * the default — enough to register the touch, not enough to wash the surface.
 *
 * The colour is left unspecified on purpose, so the ripple keeps deriving from LocalContentColor
 * and stays correct inside [ForceDarkContent] subtrees, which run a different scheme.
 *
 * This reaches bare `Modifier.clickable` too, not just Material components: MaterialTheme
 * already provides `material3.ripple()` as LocalIndication, and that is the one indication that
 * reads this configuration. Nothing extra has to be provided for it.
 *
 * The (color, rippleAlpha) constructor is deprecated in favour of one that also takes a `focus`,
 * but that three-argument version is internal to material3, and the two public replacements —
 * (color) and (focus, color) — drop rippleAlpha entirely. Adjusting ripple alpha therefore has
 * no non-deprecated path in this version, so the warning is suppressed rather than designed
 * around. Revisit once material3 opens up the full constructor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("DEPRECATION")
private val SoftRippleConfiguration =
    RippleConfiguration(
        // Colour is deliberately left alone. Ripple derives it from LocalContentColor, which is
        // light on the dark theme and dark on the light one — always contrasting with what it
        // covers. Pinning a dark grey here instead made the ripple paint *darker* than the black
        // surface underneath, so a tap read as a sooty smudge rather than a highlight.
        // Alpha is the only lever that softens without changing which way the contrast runs.
        rippleAlpha =
            RippleAlpha(
                draggedAlpha = 0.06f,
                focusedAlpha = 0.04f,
                hoveredAlpha = 0.03f,
                pressedAlpha = 0.04f,
            ),
    )

/**
 * Wraps immersive screens — artist, album, playlist, local playlist, podcast and the players — which
 * always draw over dark artwork and must therefore render dark even on the light theme.
 *
 * [LocalForceDarkText] alone is not enough: it only recolors text through [typo]. Icons, buttons and
 * every other Material default read [LocalContentColor] and [MaterialTheme.colorScheme], which at
 * light theme resolve to dark-on-light and turn grey and unreadable over the artwork. Providing the
 * dark scheme here fixes the whole subtree in one place.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ForceDarkContent(content: @Composable () -> Unit) {
    val darkScheme = LocalForcedDarkColorScheme.current ?: MaterialTheme.colorScheme
    MaterialExpressiveTheme(
        colorScheme = darkScheme,
        content = {
            CompositionLocalProvider(
                LocalForceDarkText provides true,
                LocalIsDarkTheme provides true,
                LocalContentColor provides darkScheme.onSurfaceVariant,
                LocalAppColors provides DarkAppColors,
                content = content,
            )
        },
        shapes = MaterialTheme.shapes,
        typography = typo(darkScheme, forceDark = true),
    )
}

/**
 * Resolves the stored theme mode to a plain boolean.
 *
 * Pulled out of [AppTheme] so chrome living *outside* it can ask the same question — the desktop
 * title bar is drawn before AppTheme is entered, so it has no MaterialTheme to read and would
 * otherwise need its own copy of this `when`.
 */
@Composable
fun isDarkTheme(themeMode: String): Boolean =
    when (themeMode) {
        DataStoreManager.THEME_MODE_LIGHT -> false
        DataStoreManager.THEME_MODE_SYSTEM -> isSystemInDarkTheme()
        else -> true
    }

internal val LocalSeasonDate = staticCompositionLocalOf { now().date }
internal val LocalSeason = staticCompositionLocalOf { Season.Off }
internal val LocalChristmas = staticCompositionLocalOf { false }
val LocalDoomsday = androidx.compose.runtime.staticCompositionLocalOf { false }

private val DoomsdayShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

private fun ColorScheme.christmas(dark: Boolean): ColorScheme {
    val gold = if (dark) Color(0xFFFFD48B) else Color(0xFF735000)
    val ink = if (dark) Color(0xFF081B23) else Color.White
    return copy(
        primary = if (dark) Color(0xFF70EDDB) else Color(0xFF006855),
        onPrimary = ink,
        secondary = if (dark) Color(0xFFB8D9FF) else Color(0xFF295684),
        onSecondary = ink,
        surfaceContainer = if (dark) Color(0xFF131C34) else Color(0xFFE8F4F3),
        surfaceContainerHigh = if (dark) Color(0xFF1E2847) else Color(0xFFDDEDEC),
        tertiary = gold,
        onTertiary = ink,
        outline = if (dark) Color(0xFF929BC0) else Color(0xFF677864),
    )
}

@Composable
internal fun rememberSeasonalEntrance(doomsday: Boolean, christmas: Boolean): Animatable<Float, androidx.compose.animation.core.AnimationVector1D> {
    val reduced = LocalReducedEffects.current
    val state = LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val phase = remember(doomsday, christmas) { Animatable(if (doomsday || christmas) 0f else 1f) }
    LaunchedEffect(state.value, reduced, phase) {
        if (reduced) phase.snapTo(1f)
        else if (state.value.isAtLeast(Lifecycle.State.RESUMED) && phase.value < 1f) {
            phase.animateTo(1f, tween(durationMillis = 650))
        }
    }
    return phase
}
