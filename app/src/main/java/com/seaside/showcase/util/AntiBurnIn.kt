package com.seaside.showcase.util

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import com.seaside.showcase.core.BurnInMode
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Two different philosophies, both user-selectable in Settings → 防烧屏:
 *
 * - [BurnInMode.CHECKER] the classic pixel-rest board. Half the pixels are
 *   dimmed in a 1-px checkerboard, and every N minutes the resting half swaps.
 *   Strongest protection, costs brightness.
 * - [BurnInMode.DRIFT] an almost invisible 4.5 % veil plus a 2-px whole-screen
 *   shift every N minutes. Nothing ever looks like a grid; burn-in is avoided by
 *   redistributing the pixels instead of switching them off.
 */
@Composable
fun AntiBurnInOverlay(
    enabled: Boolean,
    mode: BurnInMode,
    minutes: Int,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    when (mode) {
        BurnInMode.CHECKER -> CheckerOverlay(minutes, modifier)
        BurnInMode.DRIFT -> DriftVeil(modifier)
    }
}

// ---------------------------------------------------------------- checker mode

/**
 * Tile size in raw px. A 2×2 shader (the old version) is so small that any
 * resample — low-end GPU texture filtering, a scaled render surface, a
 * screenshot — blows the 1-px cells up into visibly huge blocks. A 64-px tile
 * cannot be magnified that way.
 */
private const val CHECKER_TILE = 64

/** Cell size inside the tile, in px. One physical pixel. */
private const val CHECKER_CELL = 1

/**
 * Only half of the "resting" cells are fully black — the rest are 50 % black —
 * so the screen loses about a quarter of its brightness instead of half.
 */
private const val CHECKER_ALPHA = 0.5f

@Composable
private fun CheckerOverlay(minutes: Int, modifier: Modifier) {
    var parity by remember { mutableStateOf(false) }
    LaunchedEffect(minutes) {
        while (true) {
            delay(minutes * 60_000L)
            parity = !parity
        }
    }

    val shader = remember(parity) {
        val n = CHECKER_TILE
        val offset = if (parity) CHECKER_CELL else 0
        val dark = android.graphics.Color.argb((255 * CHECKER_ALPHA).roundToInt(), 0, 0, 0)
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        for (y in 0 until n) {
            for (x in 0 until n) {
                val lit = (x / CHECKER_CELL + y / CHECKER_CELL + offset) % 2 == 0
                bmp.setPixel(x, y, if (lit) android.graphics.Color.TRANSPARENT else dark)
            }
        }
        BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }

    Canvas(modifier) {
        val paint = Paint().apply {
            this.shader = shader
            // All three off on purpose: the board must be sampled 1:1. With
            // filtering on, the shader smears 1-px cells into big soft blocks on
            // exactly the devices that render slightly scaled.
            isAntiAlias = false
            isFilterBitmap = false
            isDither = false
        }
        // Integer-aligned bounds, so no half-pixel sampling can shift the grid.
        drawContext.canvas.nativeCanvas.drawRect(
            0f,
            0f,
            size.width.toInt().toFloat(),
            size.height.toInt().toFloat(),
            paint
        )
    }
}

// ---------------------------------------------------------------- drift mode

/** Barely-there dimming veil. Land far below "the whole UI looks muddy". */
private const val DRIFT_VEIL = 0.045f

@Composable
private fun DriftVeil(modifier: Modifier) {
    Canvas(modifier) {
        drawRect(Color.Black.copy(alpha = DRIFT_VEIL))
    }
}

/**
 * The whole-screen micro shift that pairs with [BurnInMode.DRIFT]: a 2-px step
 * every [minutes], cycling through four positions so every pixel gets to rest.
 * Applied as a layer translation, so it stays pixel-crisp and cannot produce a
 * pattern of any kind.
 */
@Composable
fun rememberBurnInDrift(enabled: Boolean, minutes: Int): IntOffset {
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(enabled, minutes) {
        step = 0
        if (!enabled) return@LaunchedEffect
        while (true) {
            delay(minutes * 60_000L)
            step = (step + 1) % 4
        }
    }
    return when (step) {
        1 -> IntOffset(2, 0)
        2 -> IntOffset(2, 2)
        3 -> IntOffset(0, 2)
        else -> IntOffset.Zero
    }
}
