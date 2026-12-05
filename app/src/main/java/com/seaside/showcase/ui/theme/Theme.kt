package com.seaside.showcase.ui.theme

import android.os.Build
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.seaside.showcase.ui.motion.LocalMotion
import com.seaside.showcase.ui.motion.Motion

private val LightScheme = lightColorScheme(
    primary = TideTeal,
    onPrimary = Color.White,
    primaryContainer = TideTealLight,
    onPrimaryContainer = TideTealDeep,
    inversePrimary = TideTealPale,
    secondary = WetSand,
    onSecondary = Color.White,
    secondaryContainer = WetSandPale,
    onSecondaryContainer = WetSandDeep,
    tertiary = SeaFog,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD5E1E6),
    onTertiaryContainer = Color(0xFF1B2F38),
    background = PaperSand,
    onBackground = Ink,
    surface = SurfaceLight,
    onSurface = Ink,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = InkSoft,
    surfaceTint = TideTeal,
    inverseSurface = Ink,
    inverseOnSurface = PaperSand,
    error = ErrorLight,
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    outline = OutlineLight,
    outlineVariant = Color(0xFFE2DCD2),
    scrim = ScrimBlack
)

private val DarkScheme = darkColorScheme(
    primary = TideTealPale,
    onPrimary = TideTealDeep,
    primaryContainer = TideTealMid,
    onPrimaryContainer = TideTealLight,
    inversePrimary = TideTeal,
    secondary = WetSandDark,
    onSecondary = Color(0xFF3E2A10),
    secondaryContainer = WetSandDeep,
    onSecondaryContainer = WetSandPale,
    tertiary = Color(0xFFAEC6CF),
    onTertiary = Color(0xFF10232B),
    tertiaryContainer = Color(0xFF2C4450),
    onTertiaryContainer = Color(0xFFD5E1E6),
    background = NightSea,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightInkSoft,
    surfaceTint = TideTealPale,
    inverseSurface = NightInk,
    inverseOnSurface = NightSea,
    error = ErrorDark,
    onError = Color(0xFF561E16),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF2B8B0),
    outline = OutlineDark,
    outlineVariant = Color(0xFF2A3639),
    scrim = ScrimBlack
)

/**
 * Palette swap is a 320 ms crossfade of the surfaces that actually move under
 * the user's eye, not a hard cut. Dark is its own art direction, not an inversion.
 *
 * `style` decides where the palette comes from: [ThemeStyle.MATERIAL_YOU] asks
 * Android 12+ for the wallpaper's dynamic scheme (and falls back to the Seaside
 * brand palette below 31), [ThemeStyle.GLASS] always uses the brand palette.
 */
@Composable
fun SeasideTheme(
    style: ThemeStyle = ThemeStyle.GLASS,
    motionIntensity: Float,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val materialYou = style == ThemeStyle.MATERIAL_YOU
    val dynamic = materialYou && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val target = when {
        dynamic && darkTheme -> dynamicDarkColorScheme(context)
        dynamic -> dynamicLightColorScheme(context)
        darkTheme -> DarkScheme
        else -> LightScheme
    }
    val paletteSpec = tween<Color>(durationMillis = 320)
    val animatorScale = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
    }

    val background by animateColorAsState(target.background, paletteSpec, label = "background")
    val surface by animateColorAsState(target.surface, paletteSpec, label = "surface")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, paletteSpec, label = "surfaceVariant")
    val primary by animateColorAsState(target.primary, paletteSpec, label = "primary")
    val onBackground by animateColorAsState(target.onBackground, paletteSpec, label = "onBackground")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, paletteSpec, label = "onSurfaceVariant")

    val scheme = target.copy(
        background = background,
        surface = surface,
        surfaceVariant = surfaceVariant,
        primary = primary,
        onBackground = onBackground,
        onSurfaceVariant = onSurfaceVariant
    )

    val motion = Motion(
        intensity = motionIntensity,
        systemScale = animatorScale
    )

    CompositionLocalProvider(
        LocalMotion provides motion,
        LocalThemeStyle provides style,
        LocalInk provides if (materialYou) scheme.onBackground else Color.White,
        LocalAccent provides if (materialYou) scheme.primary else TideTealPale,
        LocalOnAccent provides if (materialYou) scheme.onPrimary else Color(0xFF05272A)
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = SeasideTypography,
            shapes = SeasideShapes,
            content = content
        )
    }
}
