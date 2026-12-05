package com.seaside.showcase

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.seaside.showcase.core.AppState
import com.seaside.showcase.core.BurnInMode
import com.seaside.showcase.core.LocalStrings
import com.seaside.showcase.core.Mode
import com.seaside.showcase.core.SheetKind
import com.seaside.showcase.core.Strings
import com.seaside.showcase.core.rememberAppState
import com.seaside.showcase.data.SHORES
import com.seaside.showcase.liquid.DockTab
import com.seaside.showcase.liquid.LocalBackdrop
import com.seaside.showcase.liquid.LocalGlass
import com.seaside.showcase.liquid.LocalGlassParams
import com.seaside.showcase.liquid.LiquidButton
import com.seaside.showcase.liquid.LiquidDock
import com.seaside.showcase.liquid.LiquidSheet
import com.seaside.showcase.liquid.LocalSheetClose
import com.seaside.showcase.screens.DetailSheet
import com.seaside.showcase.screens.HomeScreen
import com.seaside.showcase.screens.PostcardSheet
import com.seaside.showcase.screens.ShareSheet
import com.seaside.showcase.screens.UpdateSheet
import com.seaside.showcase.ui.onboard.FirstRunGuide
import com.seaside.showcase.ui.i18n.AppPrefs
import com.seaside.showcase.ui.motion.Ease
import com.seaside.showcase.ui.motion.LocalMotion
import com.seaside.showcase.ui.theme.ContentOnAccent
import com.seaside.showcase.ui.theme.LocalAccent
import com.seaside.showcase.ui.theme.SeasideTheme
import com.seaside.showcase.ui.theme.ThemeStyle
import com.seaside.showcase.ui.theme.TideTealPale
import com.seaside.showcase.util.AntiBurnInOverlay
import com.seaside.showcase.util.rememberBurnInDrift
import com.seaside.showcase.util.HapticKind
import com.seaside.showcase.util.LocalHaptics
import com.seaside.showcase.util.Updater
import com.seaside.showcase.util.rememberHaptics

@Composable
fun SeasideApp() {
    val state = rememberAppState()
    val haptics = rememberHaptics(state.hapticsEnabled)
    val strings = remember(AppPrefs.language) { Strings(AppPrefs.language) }

    SeasideTheme(style = AppPrefs.style, motionIntensity = state.motionFactor) {
        val backdrop = rememberLayerBackdrop()
        val accent = LocalAccent.current
        val materialYou = AppPrefs.style == ThemeStyle.MATERIAL_YOU

        CompositionLocalProvider(
            LocalHaptics provides haptics,
            LocalStrings provides strings,
            LocalBackdrop provides backdrop,
            LocalGlass provides (AppPrefs.style == ThemeStyle.GLASS),
            LocalGlassParams provides state.glass
        ) {
            // 强制更新：清单里要求时必须先装新版，面板锁死（不可关、不可拖、返回无效）。
            var forceUpdate by remember { mutableStateOf(false) }
            val context = LocalContext.current

            // 配了更新源就在启动时静默查一次；只有「强制更新」才主动弹面板，
            // 普通更新不打扰，留在 设置 → 关于 → 检查更新。
            LaunchedEffect(Unit) {
                val src = AppPrefs.updateManifest.trim()
                if (src.isBlank() || AppPrefs.guideDone.not()) return@LaunchedEffect
                val (code, name) = Updater.currentVersion(context)
                Updater.fetch(src).onSuccess { info ->
                    val must = Updater.isNewer(code, name, info) &&
                        (info.force || (info.minVersionCode > 0L && code < info.minVersionCode))
                    if (must) {
                        forceUpdate = true
                        state.requestSheet(SheetKind.UPDATE)
                    }
                }
            }

            // 强制更新时吞掉系统返回，否则会被直接退出 App。
            BackHandler(enabled = forceUpdate) { }

            // Back: close the sheet first, then walk back one level at a time
            // (subpage → settings menu → Overview), then exit. Walking straight to
            // Overview from a subpage skipped a level — felt broken on every ROM.
            BackHandler(
                enabled = !forceUpdate && state.sheet == null &&
                    (state.settingsPage != null || state.mode != Mode.OVERVIEW)
            ) {
                if (state.settingsPage != null) state.openSettingsPage(null)
                else state.selectMode(Mode.OVERVIEW)
            }

            // 柔雾模式靠整层微移护屏：每 N 分钟挪 2px，看不出任何图案。
            val drift = rememberBurnInDrift(
                enabled = state.antiBurnIn && state.burnInMode == BurnInMode.DRIFT,
                minutes = state.antiBurnInMinutes
            )

            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = drift.x.toFloat()
                        translationY = drift.y.toFloat()
                    }
                    .background(if (materialYou) MaterialTheme.colorScheme.background else Color(0xFF0B0C0E))
            ) {
                // 1. Backdrop the glass samples. Material You 不铺照片，改 tonal 底。
                Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
                    if (materialYou) MaterialYouBackground() else Wallpaper(state)
                }

                // 2. Interface.
                HomeScreen(
                    state = state,
                    strings = strings,
                    accent = accent,
                    onOpen = { shore ->
                        state.focus(shore)
                        state.requestSheet(SheetKind.DETAIL, shore.id)
                    },
                    onPostcard = {
                        haptics.fire(HapticKind.Selection)
                        state.requestSheet(SheetKind.POSTCARD, state.focusShore.id)
                    },
                    onShare = { shore -> state.requestSheet(SheetKind.SHARE, shore.id) }
                )

                // 3. Floating action, above the Dock.
                if (state.mode == Mode.OVERVIEW || state.mode == Mode.GALLERY) {
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(end = 24.dp, bottom = 84.dp)
                    ) {
                        LiquidButton(
                            onClick = {
                                haptics.fire(HapticKind.Selection)
                                state.requestSheet(SheetKind.POSTCARD, state.focusShore.id)
                            },
                            tint = accent,
                            height = 56.dp
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_plus),
                                contentDescription = null,
                                tint = ContentOnAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(strings.fabPostcard, color = ContentOnAccent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // 4. The bottom Dock.
                LiquidDock(
                    selectedIndex = state.mode.ordinal,
                    onSelect = { index ->
                        haptics.fire(HapticKind.Selection)
                        state.selectMode(Mode.entries[index])
                    },
                    tabs = listOf(
                        DockTab("overview", strings.modeOverview, R.drawable.ic_wave),
                        DockTab("gallery", strings.modeGallery, R.drawable.ic_grid),
                        DockTab("search", strings.modeSearch, R.drawable.ic_search),
                        DockTab("settings", strings.modeSettings, R.drawable.ic_settings)
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp)
                )

                // 5. Sheets.
                state.sheet?.let { kind ->
                    LiquidSheet(
                        onDismiss = { state.dismissSheet() },
                        contentKey = kind,
                        locked = forceUpdate && kind == SheetKind.UPDATE
                    ) {
                        val sheetClose = LocalSheetClose.current
                        when (kind) {
                            SheetKind.DETAIL -> {
                                val shore = state.sheetShore ?: state.focusShore
                                DetailSheet(shore, state, strings, accent)
                            }
                            SheetKind.SHARE -> ShareSheet(
                                shore = state.sheetShore ?: state.focusShore,
                                strings = strings,
                                accent = accent,
                                onClose = sheetClose
                            )
                            SheetKind.POSTCARD -> PostcardSheet(
                                shore = state.sheetShore ?: state.focusShore,
                                state = state,
                                strings = strings,
                                accent = accent,
                                onClose = sheetClose
                            )
                            SheetKind.UPDATE -> UpdateSheet(
                                strings = strings,
                                accent = accent,
                                onClose = sheetClose,
                                onForceChanged = { forceUpdate = it }
                            )
                        }
                    }
                }

                // 6. Anti-burn-in, above everything.
                AntiBurnInOverlay(
                    enabled = state.antiBurnIn,
                    mode = state.burnInMode,
                    minutes = state.antiBurnInMinutes,
                    modifier = Modifier.fillMaxSize()
                )

                // 7. First launch: performance check + a three-step guide, on top of all.
                if (!AppPrefs.guideDone) {
                    FirstRunGuide(onFinish = { })
                }
            }
        }
    }
}

/**
 * Material You 的底：不铺照片，用壁纸动态色推出来的 tonal 渐变。
 * 上方 primaryContainer 最饱和（贴着大标题），中段回到 background，底部用
 * tertiaryContainer 收口，Dock 浮在上面时还有一点色彩层次。
 */
@Composable
private fun MaterialYouBackground() {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxSize()
            .background(scheme.background)
            .background(
                Brush.verticalGradient(
                    0f to scheme.primaryContainer.copy(alpha = 0.90f),
                    0.34f to scheme.background,
                    0.78f to scheme.background,
                    1f to scheme.tertiaryContainer.copy(alpha = 0.70f)
                )
            )
    )
}

/** Full-bleed photo of the focused shore, crossfaded, with a legibility scrim. */@Composable
private fun Wallpaper(state: AppState) {
    val motion = LocalMotion.current
    val focusId = state.focusShore.id

    Box(Modifier.fillMaxSize()) {
        Crossfade(
            targetState = focusId,
            animationSpec = motion.tweenSpec(420, Ease.Standard),
            label = "wallpaper"
        ) { id ->
            val shore = SHORES.firstOrNull { it.id == id } ?: SHORES.first()
            Image(
                painter = painterResource(shore.imageRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        // Transparent bars keep the photo, but the scrim gives them a soft shadow
        // and keeps white type legible.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.40f),
                        0.40f to Color.Black.copy(alpha = 0.05f),
                        0.82f to Color.Black.copy(alpha = 0.18f),
                        1f to Color.Black.copy(alpha = 0.66f)
                    )
                )
        )
    }
}
