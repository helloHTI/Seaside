package com.seaside.showcase.liquid

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow

/** The layer every glass surface samples. Provided once at the root. */
val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** False when the user picked the flat style: glass falls back to solid panes. */
val LocalGlass = staticCompositionLocalOf { true }

/**
 * The user-tunable glass material, exposed by the "自定义玻璃" section in
 * settings. The defaults are Catalog's own numbers, so a fresh install looks
 * exactly like `com.kyant.backdrop.catalog`:
 *
 *  - `blurDp` = 2  (Catalog button blur)
 *  - `refractionDp` = 24 (Catalog lens amount; height is always half of it)
 *  - `saturation` = 1.5 (Catalog `vibrancy()`)
 *  - `highlightAlpha` = 1
 */
@Immutable
data class GlassParams(
    val blurDp: Float = 2f,
    val refractionDp: Float = 24f,
    val saturation: Float = 1.5f,
    val highlightAlpha: Float = 1f
)

val LocalGlassParams = staticCompositionLocalOf { GlassParams() }

/**
 * The shared glass primitive: `vibrancy/colorControls → blur → lens`, then a
 * polished rim highlight, a drop shadow and a faint inner shadow.
 *
 * No container colour is ever painted by the glass itself: `surface` / `tint`
 * are only drawn as a thin layer in `onDrawSurface`, so even a fully tinted
 * pill still blurs and bends whatever sits behind it.
 */
@Composable
fun Modifier.liquid(
    shape: Shape,
    surface: Color = Color.Unspecified,
    tint: Color = Color.Unspecified,
    pressed: Float = 0f,
    elevation: Dp = 6.dp,
    chromatic: Boolean = true,
    scaleOnPress: Boolean = false,
    depth: Boolean = false
): Modifier {
    val enabled = LocalGlass.current
    val backdrop = LocalBackdrop.current
    val params = LocalGlassParams.current

    if (!enabled || backdrop == null) {
        // Material You: 放弃白色半透明，改用 M3 的 tonal 面。
        //  call site 传进来的 surface/tint 是给玻璃用的白色系，这里只当作
        //  "有没有着色 / 是不是强调色" 的信号，真正的颜色一律取 colorScheme。
        val scheme = MaterialTheme.colorScheme
        val fill = when {
            tint != Color.Unspecified -> scheme.primary
            surface == Color.Unspecified -> scheme.surfaceContainer
            else -> scheme.surfaceContainerHigh
        }
        return this.clip(shape).background(fill, shape)
    }

    val p = pressed.coerceIn(0f, 1f)
    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            if (params.saturation == 1.5f) {
                vibrancy()
            } else {
                colorControls(brightness = 0f, contrast = 1f, saturation = params.saturation)
            }
            blur(params.blurDp.dp.toPx() * (1f - 0.55f * p))
            // The effect block runs once before the node is measured; the lens
            // needs a real size, so wait for one.
            val measured = runCatching { size.width > 1f && size.height > 1f }.getOrDefault(false)
            if (measured && params.refractionDp > 0f) {
                lens(
                    (params.refractionDp / 2f).dp.toPx(),
                    params.refractionDp.dp.toPx(),
                    depthEffect = depth,
                    chromaticAberration = chromatic
                )
            }
        },
        highlight = {
            Highlight.Default.copy(alpha = params.highlightAlpha * (0.6f + 0.4f * p))
        },
        shadow = {
            Shadow(radius = elevation, color = Color.Black.copy(alpha = 0.16f))
        },
        innerShadow = {
            InnerShadow(radius = 3.dp, alpha = 0.14f + 0.20f * p)
        },
        layerBlock = if (scaleOnPress) {
            {
                val s = 1f + 0.05f * p
                scaleX = s
                scaleY = s
            }
        } else {
            null
        },
        onDrawSurface = {
            if (surface != Color.Unspecified) drawRect(surface)
            if (tint != Color.Unspecified) drawRect(tint.copy(alpha = 0.86f))
        }
    )
}

/** Hairline used by the flat style, so solid panes still have an edge. */
@Composable
fun Modifier.hairline(shape: Shape, color: Color): Modifier =
    if (LocalGlass.current) this else this.border(1.dp, color, shape)
