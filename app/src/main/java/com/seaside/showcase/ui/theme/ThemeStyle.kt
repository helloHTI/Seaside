package com.seaside.showcase.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 两档界面语言：
 *  - [MATERIAL_YOU]：Material You（Android 12+ 直接取壁纸动态色，低版本回落到品牌调色板），
 *    tonal 面、填充卡片、导航条胶囊指示块，背景不再铺照片。
 *  - [GLASS]：液态玻璃，照片 + 折射 + 高光，原样不动。
 */
enum class ThemeStyle { MATERIAL_YOU, GLASS }

val LocalThemeStyle = staticCompositionLocalOf { ThemeStyle.GLASS }

/** 内容色（正文/图标）：玻璃档是纯白，Material You 档是 onBackground。 */
val LocalInk = staticCompositionLocalOf { Color.White }

/** 强调色：玻璃档是 TideTealPale，Material You 档是 primary。 */
val LocalAccent = staticCompositionLocalOf { TideTealPale }

/** 强调色上的内容色：玻璃档是深墨绿，Material You 档是 onPrimary。 */
val LocalOnAccent = staticCompositionLocalOf { Color(0xFF05272A) }

val ContentInk: Color
    @Composable @ReadOnlyComposable get() = LocalInk.current

val ContentAccent: Color
    @Composable @ReadOnlyComposable get() = LocalAccent.current

val ContentOnAccent: Color
    @Composable @ReadOnlyComposable get() = LocalOnAccent.current
