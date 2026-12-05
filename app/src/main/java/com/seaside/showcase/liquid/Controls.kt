package com.seaside.showcase.liquid

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.seaside.showcase.liquid.utils.DampedDragAnimation
import com.seaside.showcase.ui.motion.LocalMotion
import com.seaside.showcase.ui.theme.ContentInk
import com.seaside.showcase.ui.theme.ContentOnAccent
import com.seaside.showcase.ui.motion.Springs
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs
import kotlin.math.roundToInt

val Capsule: Shape = RoundedCornerShape(percent = 50)
val Pane: Shape = RoundedCornerShape(28.dp)

@Composable
fun GlassLabel(
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    size: Int = 14,
    weight: FontWeight = FontWeight.Medium
) {
    val ink = if (tint == Color.Unspecified) ContentInk else tint
    Text(text, modifier = modifier, color = ink, fontSize = size.sp, fontWeight = weight, letterSpacing = (-0.1).sp)
}

@Composable
fun LiquidIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    surface: Color = Color.Unspecified,
    tint: Color = Color.Unspecified,
    content: @Composable () -> Unit
) {
    val motion = LocalMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 1f else 0f, motion.springSpec(Springs.stiff()), label = "press")
    Box(
        modifier = modifier
            .size(size)
            .liquid(CircleShape, surface = surface, tint = tint, pressed = press, chromatic = press > 0.01f, scaleOnPress = true)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
fun LiquidChip(
    text: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val motion = LocalMotion.current
    val label by animateColorAsState(
        targetValue = if (selected) ContentOnAccent else ContentInk.copy(alpha = 0.92f),
        animationSpec = motion.tweenSpec(160),
        label = "chipLabel"
    )
    LiquidButton(
        onClick = onClick,
        modifier = modifier,
        tint = if (selected) accent else Color.Unspecified,
        surface = if (selected) Color.Unspecified else Color.White.copy(alpha = 0.06f),
        height = 42.dp,
        contentPadding = PaddingValues(horizontal = 20.dp)
    ) { GlassLabel(text, tint = label, size = 14) }
}

/** Port of Catalog's `LiquidToggle`: 64×28 glass rail + 40×24 glass knob that refracts the rail and follows the finger. */
@Composable
fun LiquidToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val backdrop = LocalBackdrop.current
    val glass = LocalGlass.current
    val params = LocalGlassParams.current

    if (!glass || backdrop == null) {
        Box(
            modifier
                .width(64.dp).height(28.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(if (checked) accent else Color.Black.copy(alpha = 0.20f))
                .clickable { onCheckedChange(!checked) }
        ) {
            Box(
                Modifier.align(Alignment.CenterStart)
                    .offset(x = if (checked) 22.dp else 2.dp)
                    .size(40.dp, 24.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Color.White)
            )
        }
        return
    }

    val dragWidth = with(LocalDensity.current) { 20.dp.toPx() }
    val scope = rememberCoroutineScope()
    var didDrag by remember { mutableStateOf(false) }
    var fraction by remember { mutableFloatStateOf(if (checked) 1f else 0f) }
    val trackBackdrop = rememberLayerBackdrop()

    val damped = remember(scope) {
        DampedDragAnimation(
            animationScope = scope,
            initialValue = fraction,
            valueRange = 0f..1f,
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = 1.5f,
            onDragStarted = {},
            onDragStopped = {
                if (didDrag) {
                    fraction = if (targetValue >= 0.5f) 1f else 0f
                    onCheckedChange(fraction == 1f)
                    didDrag = false
                } else {
                    fraction = if (checked) 0f else 1f
                    onCheckedChange(fraction == 1f)
                }
            },
            onDrag = { _, dragAmount ->
                if (dragAmount.x != 0f) didDrag = true
                fraction = (fraction + dragAmount.x / dragWidth).coerceIn(0f, 1f)
            }
        )
    }
    LaunchedEffect(damped) { snapshotFlow { fraction }.collectLatest { damped.updateValue(it) } }
    LaunchedEffect(checked) {
        snapshotFlow { checked }.collectLatest { on ->
            val target = if (on) 1f else 0f
            if (abs(target - fraction) > 0.01f) {
                fraction = target
                damped.animateToValue(target)
            }
        }
    }

    val trackColor = Color(0xFF787878).copy(alpha = 0.36f)
    Box(
        modifier
            .width(64.dp)
            .height(28.dp)
            .pointerInput(checked) { detectTapGestures { onCheckedChange(!checked) } },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier
                .layerBackdrop(trackBackdrop)
                .clip(RoundedCornerShape(percent = 50))
                .drawBehind { drawRect(androidx.compose.ui.graphics.lerp(trackColor, accent, damped.value)) }
                .size(64.dp, 28.dp)
        )
        Box(
            Modifier
                .graphicsLayer {
                    val padding = 2.dp.toPx()
                    translationX = lerp(padding, padding + dragWidth, damped.value)
                }
                .then(damped.modifier)
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(
                        backdrop,
                        rememberBackdrop(trackBackdrop) { drawBackdrop ->
                            val p = damped.pressProgress
                            scale(lerp(2f / 3f, 0.75f, p), lerp(0f, 0.75f, p)) { drawBackdrop() }
                        }
                    ),
                    shape = { RoundedCornerShape(percent = 50) },
                    effects = {
                        val p = damped.pressProgress
                        blur(params.blurDp.dp.toPx() * (1f - p))
                        val measured = runCatching { size.width > 1f && size.height > 1f }.getOrDefault(false)
                        if (measured) {
                            lens(
                                (params.refractionDp * 0.21f).dp.toPx() * p,
                                (params.refractionDp * 0.42f).dp.toPx() * p,
                                chromaticAberration = true
                            )
                        }
                    },
                    highlight = {
                        Highlight.Ambient.copy(
                            width = Highlight.Ambient.width / 1.5f,
                            blurRadius = Highlight.Ambient.blurRadius / 1.5f,
                            alpha = damped.pressProgress
                        )
                    },
                    shadow = { Shadow(radius = 4.dp, color = Color.Black.copy(alpha = 0.05f)) },
                    innerShadow = { InnerShadow(radius = 4.dp * damped.pressProgress, alpha = damped.pressProgress) },
                    layerBlock = { scaleX = damped.scaleX; scaleY = damped.scaleY },
                    onDrawSurface = { drawRect(Color.White.copy(alpha = 1f - damped.pressProgress)) }
                )
                .size(40.dp, 24.dp)
        )
    }
}

/** Port of Catalog's `LiquidSlider`: glass rail + accent fill + 40×24 glass thumb that follows the finger. Discrete API kept. */
@Composable
fun LiquidSlider(
    index: Int,
    stopCount: Int,
    onIndexChange: (Int) -> Unit,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val backdrop = LocalBackdrop.current
    val glass = LocalGlass.current
    val params = LocalGlassParams.current
    val maxIndex = (stopCount - 1).coerceAtLeast(1)

    if (!glass || backdrop == null) {
        BoxWithConstraints(modifier.fillMaxWidth().height(46.dp), contentAlignment = Alignment.CenterStart) {
            val travel = maxWidth - 26.dp
            val f = index.toFloat() / maxIndex
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(percent = 50)).background(Color.Black.copy(alpha = 0.20f)))
            Box(Modifier.width(travel * f + 13.dp).height(6.dp).clip(RoundedCornerShape(percent = 50)).background(accent))
            Box(Modifier.offset(x = travel * f).size(26.dp).clip(CircleShape).background(Color.White))
        }
        return
    }

    BoxWithConstraints(modifier.fillMaxWidth().height(46.dp), contentAlignment = Alignment.CenterStart) {
        val travel = maxWidth - 26.dp
        val travelPx = with(LocalDensity.current) { travel.toPx() }
        val scope = rememberCoroutineScope()
        var didDrag by remember { mutableStateOf(false) }
        val trackBackdrop = rememberLayerBackdrop()

        val damped = remember(scope, travelPx) {
            DampedDragAnimation(
                animationScope = scope,
                initialValue = index.toFloat() / maxIndex,
                valueRange = 0f..1f,
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = 1.5f,
                onDragStarted = {},
                onDragStopped = {
                    if (didDrag) onIndexChange((targetValue * maxIndex).roundToInt().coerceIn(0, maxIndex))
                },
                onDrag = { _, dragAmount ->
                    if (dragAmount.x != 0f) didDrag = true
                    updateValue((targetValue + dragAmount.x / travelPx).coerceIn(0f, 1f))
                }
            )
        }
        LaunchedEffect(index) { damped.animateToValue(index.toFloat() / maxIndex) }

        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(percent = 50)).background(Color.Black.copy(alpha = 0.20f)))
            Box(Modifier.width(travel * damped.value + 13.dp).height(6.dp).clip(RoundedCornerShape(percent = 50)).background(accent))
            Box(
                Modifier.fillMaxSize().pointerInput(travelPx, maxIndex) {
                    detectTapGestures { pos ->
                        val f = (pos.x / travelPx).coerceIn(0f, 1f)
                        onIndexChange((f * maxIndex).roundToInt())
                    }
                }
            )
            Box(
                Modifier
                    .offset(x = travel * damped.value)
                    .then(damped.modifier)
                    .drawBackdrop(
                        backdrop = rememberCombinedBackdrop(
                            backdrop,
                            rememberBackdrop(trackBackdrop) { drawBackdrop ->
                                val p = damped.pressProgress
                                scale(lerp(2f / 3f, 1f, p), lerp(0f, 1f, p)) { drawBackdrop() }
                            }
                        ),
                        shape = { RoundedCornerShape(percent = 50) },
                        effects = {
                            val p = damped.pressProgress
                            blur(params.blurDp.dp.toPx() * (1f - p))
                            val measured = runCatching { size.width > 1f && size.height > 1f }.getOrDefault(false)
                            if (measured) {
                                lens(
                                    (params.refractionDp * 0.42f).dp.toPx() * p,
                                    (params.refractionDp * 0.58f).dp.toPx() * p,
                                    chromaticAberration = true
                                )
                            }
                        },
                        highlight = {
                            Highlight.Ambient.copy(
                                width = Highlight.Ambient.width / 1.5f,
                                blurRadius = Highlight.Ambient.blurRadius / 1.5f,
                                alpha = damped.pressProgress
                            )
                        },
                        shadow = { Shadow(radius = 4.dp, color = Color.Black.copy(alpha = 0.05f)) },
                        innerShadow = { InnerShadow(radius = 4.dp * damped.pressProgress, alpha = damped.pressProgress) },
                        layerBlock = { scaleX = damped.scaleX; scaleY = damped.scaleY },
                        onDrawSurface = { drawRect(Color.White.copy(alpha = 1f - damped.pressProgress)) }
                    )
                    .size(40.dp, 24.dp)
            )
        }
    }
}

@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    control: @Composable () -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth().height(60.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            GlassLabel(title, size = 16, weight = FontWeight.Medium)
            if (subtitle != null) {
                GlassLabel(subtitle, tint = ContentInk.copy(alpha = 0.62f), size = 12, weight = FontWeight.Normal)
            }
        }
        control()
    }
}
