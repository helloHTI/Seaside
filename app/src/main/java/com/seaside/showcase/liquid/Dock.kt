package com.seaside.showcase.liquid

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.seaside.showcase.liquid.utils.DampedDragAnimation
import com.seaside.showcase.ui.theme.ContentInk
import com.seaside.showcase.ui.theme.LocalAccent
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/** One destination in the bottom Dock. */
data class DockTab(
    val key: String,
    val label: String,
    @DrawableRes val iconRes: Int
)

private val LocalDockScale = compositionLocalOf { 1f }

/**
 * The bottom Dock (port of Catalog's `LiquidBottomTabs`, Apache-2.0): a frosted
 * glass bar with a moving indicator that refracts both the photograph and the
 * tab labels, and — the point — *follows the finger and deforms* as you drag
 * across it.
 */
@Composable
fun LiquidDock(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    tabs: List<DockTab>,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlass.current
    val backdrop = LocalBackdrop.current
    val params = LocalGlassParams.current

    if (!glass || backdrop == null) {
        // Material You 档：M3 Navigation Bar——tonal 容器 + 胶囊指示块（secondaryContainer）。
        val scheme = MaterialTheme.colorScheme
        Row(
            modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(scheme.surfaceContainer)
                .padding(4.dp)
        ) {
            tabs.forEachIndexed { index, tab ->
                val on = index == selectedIndex
                val content = if (on) scheme.onSecondaryContainer else scheme.onSurfaceVariant
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(2.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(if (on) scheme.secondaryContainer else Color.Transparent)
                        .clickable { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(tab.iconRes),
                        contentDescription = tab.label,
                        tint = content,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        tab.label,
                        color = content,
                        fontSize = 11.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
        return
    }

    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val accent = LocalAccent.current
    val containerColor = Color(0xFF111214).copy(alpha = 0.40f)
    val tabsCount = tabs.size
    val tabsBackdrop = rememberLayerBackdrop()

    BoxWithConstraints(modifier, contentAlignment = Alignment.CenterStart) {
        val tabWidth = with(density) { (constraints.maxWidth.toFloat() - 8f.dp.toPx()) / tabsCount }

        val offsetAnimation = remember { Animatable(0f) }
        val panelOffset by remember(density) {
            derivedStateOf {
                val fraction = (offsetAnimation.value / constraints.maxWidth).fastCoerceIn(-1f, 1f)
                with(density) { 4f.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction)) }
            }
        }

        val animationScope = rememberCoroutineScope()
        var currentIndex by remember { mutableIntStateOf(selectedIndex) }
        val damped = remember(animationScope) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = selectedIndex.toFloat(),
                valueRange = 0f..(tabsCount - 1).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = 78f / 56f,
                onDragStarted = {},
                onDragStopped = {
                    val target = targetValue.fastRoundToInt().coerceIn(0, tabsCount - 1)
                    currentIndex = target
                    animateToValue(target.toFloat())
                    animationScope.launch { offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f)) }
                },
                onDrag = { _, dragAmount ->
                    updateValue(
                        (targetValue + dragAmount.x / tabWidth * if (isLtr) 1f else -1f)
                            .fastCoerceIn(0f, (tabsCount - 1).toFloat())
                    )
                    animationScope.launch { offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x) }
                }
            )
        }
        LaunchedEffect(selectedIndex) {
            snapshotFlow { selectedIndex }.collectLatest { currentIndex = it }
        }
        LaunchedEffect(damped) {
            snapshotFlow { currentIndex }.drop(1).collectLatest { index ->
                damped.animateToValue(index.toFloat())
                onSelect(index)
            }
        }

        // 整个底座一条手势：点击交给每个 DockTabItem 的 clickable，拖动由这里接管。
        // 手势必须挂满 64dp 的整条玻璃，不能只挂在 1/4 宽的指示器上。
        // 拖动期间用「按下时的值 + 手指位移」直接贴住手指（snapToValue），
        // 不做弹簧追赶，所以选中块是 1:1 跟手的；松手才弹到最近的格。
        val dockDrag = Modifier.pointerInput(tabWidth, tabsCount, isLtr) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                damped.press()
                val slop = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                if (slop == null) {
                    // 没过触摸阈值 = 一次点击，选中由 clickable 负责，这里只收尾按压态。
                    damped.release()
                    return@awaitEachGesture
                }
                val originX = slop.position.x
                val originValue = damped.value
                val dir = if (isLtr) 1f else -1f
                val maxValue = (tabsCount - 1).toFloat()
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == slop.id } ?: break
                    if (change.changedToUpIgnoreConsumed()) break
                    val travelled = (change.position.x - originX) / tabWidth * dir
                    damped.snapToValue((originValue + travelled).fastCoerceIn(0f, maxValue))
                    change.consume()
                }
                with(damped) { onDragStopped() }
            }
        }

        // 1. The glass bar (labels drawn on it).
        Row(
            Modifier
                .graphicsLayer { translationX = panelOffset }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { RoundedCornerShape(percent = 50) },
                    effects = {
                        vibrancy()
                        blur(params.blurDp.dp.toPx() * 4f)
                        val measured = runCatching { size.width > 1f && size.height > 1f }.getOrDefault(false)
                        if (measured) lens(params.refractionDp.dp.toPx(), params.refractionDp.dp.toPx())
                    },
                    layerBlock = {
                        val progress = damped.pressProgress
                        val scale = lerp(1f, 1f + 16f.dp.toPx() / size.width, progress)
                        scaleX = scale
                        scaleY = scale
                    },
                    onDrawSurface = { drawRect(containerColor) }
                )
                .then(dockDrag)
                .height(64.dp)
                .fillMaxWidth()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = {
                tabs.forEachIndexed { index, tab ->
                    DockTabItem(tab, index == selectedIndex, onClick = { onSelect(index) })
                }
            }
        )

        // 2. Invisible accent-tinted copy, recorded so the indicator can refract
        //    the labels (and thus show the selected one in the accent colour).
        CompositionLocalProvider(LocalDockScale provides lerp(1f, 1.2f, damped.pressProgress)) {
            Row(
                Modifier
                    .clearAndSetSemantics {}
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .graphicsLayer { translationX = panelOffset }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { RoundedCornerShape(percent = 50) },
                        effects = {
                            val progress = damped.pressProgress
                            vibrancy()
                            blur(params.blurDp.dp.toPx() * 4f)
                            val measured = runCatching { size.width > 1f && size.height > 1f }.getOrDefault(false)
                            if (measured) lens(
                                params.refractionDp.dp.toPx() * progress,
                                params.refractionDp.dp.toPx() * progress
                            )
                        },
                        highlight = {
                            Highlight.Default.copy(alpha = damped.pressProgress)
                        },
                        onDrawSurface = { drawRect(containerColor) }
                    )
                    .height(56.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = {
                    tabs.forEach { tab -> DockTabItem(tab, false, tinted = true) }
                }
            )
        }

        // 3. The moving indicator: refracts wallpaper + labels, follows the finger.
        Box(
            Modifier
                .padding(horizontal = 4.dp)
                .graphicsLayer {
                    translationX =
                        if (isLtr) damped.value * tabWidth + panelOffset
                        else size.width - (damped.value + 1f) * tabWidth + panelOffset
                }
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                    shape = { RoundedCornerShape(percent = 50) },
                    effects = {
                        val progress = damped.pressProgress
                        val measured = runCatching { size.width > 1f && size.height > 1f }.getOrDefault(false)
                        if (measured) lens(
                            (params.refractionDp * 0.42f).dp.toPx() * progress,
                            (params.refractionDp * 0.58f).dp.toPx() * progress,
                            chromaticAberration = true
                        )
                    },
                    highlight = {
                        Highlight.Default.copy(alpha = damped.pressProgress)
                    },
                    shadow = {
                        Shadow(alpha = damped.pressProgress)
                    },
                    innerShadow = {
                        InnerShadow(radius = 8f.dp * damped.pressProgress, alpha = damped.pressProgress)
                    },
                    layerBlock = {
                        scaleX = damped.scaleX
                        scaleY = damped.scaleY
                        val velocity = damped.velocity / 10f
                        scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                        scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                    },
                    onDrawSurface = {
                        val progress = damped.pressProgress
                        drawRect(Color.White.copy(alpha = 0.10f), alpha = 1f - progress)
                        drawRect(Color.Black.copy(alpha = 0.03f * progress))
                    }
                )
                .height(56.dp)
                .fillMaxWidth(1f / tabsCount)
        )
    }
}

@Composable
private fun RowScope.DockTabItem(
    tab: DockTab,
    selected: Boolean,
    tinted: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val scale = LocalDockScale.current
    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = null, indication = null) { onClick() }
                } else {
                    Modifier
                }
            )
            .graphicsLayer {
                val s = if (selected) scale else 1f
                scaleX = s
                scaleY = s
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        Icon(
            painter = painterResource(tab.iconRes),
            contentDescription = tab.label,
            tint = if (selected || tinted) LocalAccent.current else ContentInk.copy(alpha = 0.80f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = tab.label,
            color = if (selected || tinted) LocalAccent.current else ContentInk.copy(alpha = 0.80f),
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}
