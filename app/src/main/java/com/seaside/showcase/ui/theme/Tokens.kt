package com.seaside.showcase.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix

/**
 * One photo pipeline, shared by the hero, the cards and the detail header:
 * saturation pulled to 92%, contrast lifted 4%, a vertical scrim, then type.
 * The filter is allocated once and reused for every frame of every image.
 */
object PhotoTreatment {

    private const val SATURATION = 0.92f
    private const val CONTRAST = 1.04f

    private val lumR = 0.213f
    private val lumG = 0.715f
    private val lumB = 0.072f

    private val matrix: ColorMatrix = run {
        val s = SATURATION
        val c = CONTRAST
        val offset = 128f * (1f - c)
        ColorMatrix(
            floatArrayOf(
                (lumR * (1f - s) + s) * c, lumG * (1f - s) * c, lumB * (1f - s) * c, 0f, offset,
                lumR * (1f - s) * c, (lumG * (1f - s) + s) * c, lumB * (1f - s) * c, 0f, offset,
                lumR * (1f - s) * c, lumG * (1f - s) * c, (lumB * (1f - s) + s) * c, 0f, offset,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }

    val grade: ColorFilter = ColorFilter.colorMatrix(matrix)

    /** Transparent until 45% height, then black at 62% alpha at the bottom edge. */
    val scrim: Brush = Brush.verticalGradient(
        0f to Color.Transparent,
        0.45f to Color.Transparent,
        0.62f to ScrimBlack.copy(alpha = 0.22f),
        1f to ScrimBlack.copy(alpha = 0.62f)
    )

    /** Scrim used behind the small floating pill, so type stays legible on bright foam. */
    val pillBacking: Color = ScrimBlack.copy(alpha = 0.28f)
}
