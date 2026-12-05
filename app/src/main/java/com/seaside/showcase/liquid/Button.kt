package com.seaside.showcase.liquid

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.seaside.showcase.liquid.utils.InteractiveHighlight
import androidx.compose.material3.MaterialTheme
import com.seaside.showcase.util.HapticKind
import com.seaside.showcase.util.LocalHaptics
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/**
 * The reference app's liquid button, ported 1:1 from Catalog's `LiquidButton`:
 *
 * - glass = `vibrancy → blur → lens` on a capsule;
 * - **press feedback fires on touch-DOWN** (via `InteractiveHighlight` +
 *   `inspectDragGestures`), so a plain tap scales the capsule, brightens the rim,
 *   turns on dispersion and follows the finger if you drag;
 * - a light haptic fires on press.
 */
@Composable
fun LiquidButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    surface: Color = Color.Unspecified,
    tint: Color = Color.Unspecified,
    height: Dp = 48.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp),
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val glass = LocalGlass.current
    val backdrop = LocalBackdrop.current
    val params = LocalGlassParams.current
    val haptics = LocalHaptics.current
    val shape = RoundedCornerShape(percent = 50)
    val animationScope = rememberCoroutineScope()
    val interactiveHighlight = remember(animationScope) { InteractiveHighlight(animationScope) }

    LaunchedEffect(interactiveHighlight, enabled) {
        snapshotFlow { interactiveHighlight.pressProgress > 0.01f }
            .distinctUntilChanged()
            .collect { pressed -> if (pressed && enabled) haptics?.fire(HapticKind.Selection) }
    }

    if (!glass || backdrop == null) {
        val scheme = MaterialTheme.colorScheme
        val flat = when {
            tint != Color.Unspecified -> scheme.primary
            surface == Color.Unspecified -> scheme.surfaceContainer
            else -> scheme.surfaceContainerHigh
        }
        Row(
            modifier = modifier
                .height(height)
                .clip(shape)
                .background(flat, shape)
                .clickable(enabled = enabled, onClick = onClick)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
        return
    }

    Row(
        modifier = modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    if (params.saturation == 1.5f) {
                        vibrancy()
                    } else {
                        colorControls(brightness = 0f, contrast = 1f, saturation = params.saturation)
                    }
                    blur(params.blurDp.dp.toPx() * (1f - 0.55f * interactiveHighlight.pressProgress))
                    val measured = runCatching { size.width > 1f && size.height > 1f }.getOrDefault(false)
                    if (measured && params.refractionDp > 0f) {
                        lens(
                            (params.refractionDp / 2f).dp.toPx(),
                            params.refractionDp.dp.toPx(),
                            chromaticAberration = true
                        )
                    }
                },
                layerBlock = if (enabled) {
                    {
                        val width = size.width
                        val height = size.height
                        val progress = interactiveHighlight.pressProgress
                        val scale = lerp(1f, 1f + 4f.dp.toPx() / size.height, progress)
                        val maxOffset = size.minDimension
                        val derivative = 0.05f
                        val offset = interactiveHighlight.offset
                        translationX = maxOffset * tanh(derivative * offset.x / maxOffset)
                        translationY = maxOffset * tanh(derivative * offset.y / maxOffset)
                        val maxDragScale = 4f.dp.toPx() / size.height
                        val angle = atan2(offset.y, offset.x)
                        scaleX = scale + maxDragScale *
                            abs(cos(angle) * offset.x / size.maxDimension) *
                            (width / height).fastCoerceAtMost(1f)
                        scaleY = scale + maxDragScale *
                            abs(sin(angle) * offset.y / size.maxDimension) *
                            (height / width).fastCoerceAtMost(1f)
                    }
                } else {
                    null
                },
                highlight = {
                    Highlight.Default.copy(alpha = params.highlightAlpha * (0.6f + 0.4f * interactiveHighlight.pressProgress))
                },
                onDrawSurface = {
                    if (tint != Color.Unspecified) {
                        drawRect(tint, blendMode = BlendMode.Hue)
                        drawRect(tint.copy(alpha = 0.75f))
                    }
                    if (surface != Color.Unspecified) drawRect(surface)
                }
            )
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Button,
                enabled = enabled,
                onClick = onClick
            )
            .then(if (enabled) interactiveHighlight.modifier else Modifier)
            .then(if (enabled) interactiveHighlight.gestureModifier else Modifier)
            .height(height)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}
