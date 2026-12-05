package com.seaside.showcase.liquid

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.seaside.showcase.ui.motion.Ease
import com.seaside.showcase.ui.motion.LocalMotion
import com.seaside.showcase.ui.theme.ContentInk
import com.seaside.showcase.ui.motion.Springs
import com.seaside.showcase.util.rememberBackMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 面板内部的关闭入口。面板自己的 ✕ / 取消按钮必须走这里，而不是直接
 * `state.dismissSheet()` —— 后者会把面板从组合里摘掉，一帧消失，什么动画都看不到。
 */
val LocalSheetClose = androidx.compose.runtime.staticCompositionLocalOf<() -> Unit> { {} }

/**
 * The only sheet in the app: a draggable glass pane that samples the photograph
 * behind it.
 * - one `Animatable` owns the position, so drag, the back gesture and the settle
 *   all write the same value and no frame can snap back;
 * - only the grabber is a drag region — a vertical drag over the list, the
 *   slider or the text field never yanks the pane;
 * - the content scrolls on its own and pads for the IME, so a tall settings
 *   list and the postcard keyboard stay fully reachable;
 * - back is predictive on Android 14+ (follow the finger) and a deliberate,
 *   vendor-timed exit on 13 and below (the OS never reports progress frames).
 */
@Composable
fun LiquidSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    contentKey: Any? = null,
    locked: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val motion = LocalMotion.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(topStart = 48.dp, topEnd = 48.dp)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxH = with(density) { maxHeight.toPx() }
        val offset = remember(maxH) { Animatable(maxH) }
        // 0 = 完全不透明；退场「演」的那段把它推到 backMotion.fade，顺带缩一点。
        val dissolve = remember { Animatable(0f) }
        val backMotion = rememberBackMotion()
        val scrollState = rememberScrollState()

        LaunchedEffect(maxH) {
            offset.animateTo(0f, motion.springSpec(Springs.smooth()))
        }

        // A replaced pane (detail → share) keeps the glass but starts from the top.
        LaunchedEffect(contentKey) {
            if (scrollState.value != 0) scrollState.scrollTo(0)
        }

        fun close() {
            if (locked) return
            scope.launch {
                offset.animateTo(maxH, tween(backMotion.exitMs, easing = Ease.Exit))
                onDismiss()
            }
        }

        fun settle(velocity: Float) {
            if (locked) return
            val target = when {
                velocity < -400f -> 0f
                velocity > 400f -> maxH
                offset.value > maxH * 0.32f -> maxH
                else -> 0f
            }
            scope.launch {
                if (target >= maxH) {
                    offset.animateTo(maxH, tween(backMotion.exitMs, easing = Ease.Exit))
                    onDismiss()
                } else {
                    offset.animateTo(0f, motion.springSpec(Springs.smooth()))
                }
            }
        }

        // Back. Two paths, chosen by the vendor table + what the OS actually sends:
        //  - progress frames (14+ and the ROM forwards them): the pane follows the
        //    finger 1:1, so it *is* the system animation;
        //  - completion event only (13 and below, MIUI/ColorOS/HarmonyOS…): the edge
        //    swipe never reaches us, so the pane cannot follow. Instead of flying the
        //    whole screen — which stacks a second animation on top of the system's
        //    window animation and reads as fake — it slips down a short fraction,
        //    fades and shrinks slightly, timed to that ROM's own exit.
        PredictiveBackHandler(enabled = !locked) { flow ->
            var previews = 0
            try {
                flow.collect { event ->
                    if (event.progress > 0.001f && event.progress < 0.999f) previews++
                    offset.snapTo(maxH * event.progress)
                }
            } catch (cancelled: CancellationException) {
                dissolve.animateTo(0f, tween(120, easing = Ease.Standard))
                offset.animateTo(0f, motion.springSpec(Springs.smooth()))
                throw cancelled
            }
            if (previews == 0) {
                coroutineScope {
                    launch {
                        dissolve.animateTo(
                            backMotion.fade,
                            tween(backMotion.exitMs + 60, easing = Ease.Exit)
                        )
                    }
                    launch {
                        offset.snapTo(0f)
                        offset.animateTo(maxH * 0.06f, tween(60, easing = Ease.Standard))
                        offset.animateTo(
                            maxH * backMotion.slideFraction,
                            tween(backMotion.exitMs, easing = Ease.Exit)
                        )
                    }
                }
            } else {
                offset.animateTo(maxH, tween(motion.duration(240), easing = Ease.Exit))
            }
            onDismiss()
        }

        val fraction = (1f - offset.value / maxH).coerceIn(0f, 1f)

        // Scrim, continuous with the drag fraction and with the exit dissolve.
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.40f * fraction * (1f - dissolve.value)))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { settle(600f) }
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer {
                    translationY = offset.value
                    val d = dissolve.value
                    alpha = 1f - d
                    scaleX = lerp(1f, backMotion.scale, d)
                    scaleY = lerp(1f, backMotion.scale, d)
                    transformOrigin = TransformOrigin(0.5f, 1f)
                }
                .liquid(shape = shape, surface = Color.Black.copy(alpha = 0.46f), elevation = 18.dp, depth = true)
        ) {
            DragHandle(
                fraction = fraction,
                enabled = !locked,
                onDrag = { delta ->
                    scope.launch { offset.snapTo((offset.value + delta).coerceIn(0f, maxH)) }
                },
                onDragStopped = { velocity -> settle(velocity) }
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .imePadding()
            ) {
                CompositionLocalProvider(LocalSheetClose provides {
                    if (!locked) {
                        scope.launch {
                            if (offset.value < maxH) {
                                offset.animateTo(maxH, tween(backMotion.exitMs, easing = Ease.Exit))
                            }
                            onDismiss()
                        }
                    }
                }) {
                    content()
                }
                Spacer(Modifier.navigationBarsPadding().height(16.dp))
            }
        }
    }
}

/** Grabber that widens and brightens as the sheet opens; it is also the drag region. */
@Composable
private fun DragHandle(
    fraction: Float,
    enabled: Boolean = true,
    onDrag: (Float) -> Unit,
    onDragStopped: (Float) -> Unit
) {
    val f = fraction.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .then(
                if (enabled) Modifier.draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { onDrag(it) },
                    onDragStopped = { onDragStopped(it) }
                ) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .graphicsLayer { alpha = 0.35f + 0.45f * f }
                .size(width = (26f + 14f * f).dp, height = 4.dp)
                .background(if (LocalGlass.current) Color.White else ContentInk.copy(alpha = 0.75f), RoundedCornerShape(999.dp))
        )
    }
}
