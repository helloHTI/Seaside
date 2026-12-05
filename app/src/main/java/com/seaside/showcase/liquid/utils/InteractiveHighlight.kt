package com.seaside.showcase.liquid.utils

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.util.fastCoerceIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Port of Catalog's `inspectDragGestures`.
 *
 * The important difference from `detectDragGestures`: `onDragStart` fires on the
 * **DOWN** event, not after the touch slop. That is what makes a plain tap give
 * immediate press feedback (scale / highlight / dispersion) instead of doing
 * nothing until the finger moves.
 */
suspend fun PointerInputScope.inspectDragGestures(
    onDragStart: (position: Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onDrag: (change: PointerInputChange, dragAmount: Offset) -> Unit
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        onDragStart(down.position)
        var last = down.position
        var ended = false
        try {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (change.changedToUp()) {
                    ended = true
                    break
                }
                val delta = change.position - last
                last = change.position
                if (delta != Offset.Zero) {
                    onDrag(change, delta)
                    change.consume()
                }
            }
        } finally {
            if (ended) onDragEnd() else onDragCancel()
        }
    }
}

/**
 * Port of Catalog's `InteractiveHighlight`: a soft glow that tracks the pointer
 * and brightens while pressed. Press progress is driven by [inspectDragGestures],
 * so it reacts on touch-down.
 */
class InteractiveHighlight(
    val animationScope: CoroutineScope,
    val position: (size: Size, offset: Offset) -> Offset = { _, offset -> offset }
) {

    private val pressProgressAnimationSpec = spring(0.5f, 300f, 0.001f)
    private val positionAnimationSpec = spring(0.5f, 300f, Offset.VisibilityThreshold)

    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val positionAnimation = Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)

    private var startPosition = Offset.Zero
    val pressProgress: Float get() = pressProgressAnimation.value
    val offset: Offset get() = positionAnimation.value - startPosition

    val modifier: Modifier =
        Modifier.drawWithContent {
            val progress = pressProgressAnimation.value
            if (progress > 0f) {
                // Catalog 是两层一起画：先给整个控件铺一层极淡的白（均匀提亮），
                // 再叠一团很软的中心光。只画中心光的话，在暗色玻璃上就是一块
                // 边界清晰的白斑，所以这里必须两层都有。
                drawRect(
                    color = Color.White.copy(alpha = 0.055f * progress),
                    blendMode = BlendMode.Plus
                )
                val pos = position(size, positionAnimation.value)
                val clamped = Offset(
                    pos.x.fastCoerceIn(0f, size.width),
                    pos.y.fastCoerceIn(0f, size.height)
                )
                // 半径收到 0.75 倍、三档停靠点让边缘化开，避免出现“圆饼”。
                val radius = size.minDimension * 0.75f
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0f to Color.White.copy(alpha = 0.07f * progress),
                            0.55f to Color.White.copy(alpha = 0.025f * progress),
                            1f to Color.Transparent
                        ),
                        center = clamped,
                        radius = radius
                    ),
                    radius = radius,
                    center = clamped,
                    blendMode = BlendMode.Plus
                )
            }
            drawContent()
        }

    val gestureModifier: Modifier =
        Modifier.pointerInput(animationScope) {
            inspectDragGestures(
                onDragStart = { down ->
                    startPosition = down
                    animationScope.launch {
                        launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
                        launch { positionAnimation.snapTo(startPosition) }
                    }
                },
                onDragEnd = {
                    animationScope.launch {
                        launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
                        launch { positionAnimation.animateTo(startPosition, positionAnimationSpec) }
                    }
                },
                onDragCancel = {
                    animationScope.launch {
                        launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
                        launch { positionAnimation.animateTo(startPosition, positionAnimationSpec) }
                    }
                }
            ) { change, _ ->
                animationScope.launch { positionAnimation.snapTo(change.position) }
            }
        }
}
