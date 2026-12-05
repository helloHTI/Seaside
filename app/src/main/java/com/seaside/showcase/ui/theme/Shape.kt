package com.seaside.showcase.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val SeasideShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object Radii {
    val pill = RoundedCornerShape(999.dp)
    val segmentContainer = RoundedCornerShape(20.dp)
    val segmentThumb = RoundedCornerShape(16.dp)
    val card = RoundedCornerShape(24.dp)
    val hero = RoundedCornerShape(28.dp)
    val sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val dialog = RoundedCornerShape(24.dp)
    val fab = RoundedCornerShape(999.dp)
}

object Spacing {
    val xxs = 4.dp
    val xs = 8.dp
    val s = 12.dp
    val m = 16.dp
    val ms = 20.dp
    val l = 24.dp
    val xl = 32.dp
    val xxl = 40.dp
    val huge = 56.dp

    val screenHorizontal = 20.dp
    val sectionGap = 24.dp
    val cardInner = 16.dp
}
