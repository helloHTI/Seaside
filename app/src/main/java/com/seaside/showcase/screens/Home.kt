package com.seaside.showcase.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.alpha
import com.seaside.showcase.core.MOTION_STOPS
import com.seaside.showcase.core.SettingsPage
import com.seaside.showcase.core.SheetKind
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seaside.showcase.R
import com.seaside.showcase.core.AppState
import com.seaside.showcase.core.BURN_IN_STOPS
import com.seaside.showcase.core.BurnInMode
import com.seaside.showcase.core.Filter
import com.seaside.showcase.core.Mode
import com.seaside.showcase.core.Strings
import androidx.compose.ui.platform.LocalContext
import com.seaside.showcase.data.SHORES
import com.seaside.showcase.data.Shore
import com.seaside.showcase.liquid.Capsule
import com.seaside.showcase.liquid.GlassLabel
import com.seaside.showcase.liquid.LiquidButton
import com.seaside.showcase.liquid.LiquidChip
import com.seaside.showcase.liquid.LiquidIconButton
import com.seaside.showcase.liquid.LiquidSlider
import com.seaside.showcase.liquid.LiquidToggle
import com.seaside.showcase.liquid.LocalGlassParams
import com.seaside.showcase.liquid.SettingRow
import com.seaside.showcase.liquid.liquid
import com.seaside.showcase.ui.i18n.AppLanguage
import com.seaside.showcase.ui.i18n.AppPrefs
import com.seaside.showcase.ui.theme.ContentInk
import com.seaside.showcase.ui.theme.ContentOnAccent
import com.seaside.showcase.ui.theme.ThemeStyle
import com.seaside.showcase.util.HapticKind
import com.seaside.showcase.util.LocalHaptics
import com.seaside.showcase.util.rememberBackMotion
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    state: AppState,
    strings: Strings,
    accent: Color,
    onOpen: (Shore) -> Unit,
    onPostcard: () -> Unit,
    onShare: (Shore) -> Unit
) {
    when (state.mode) {
        Mode.OVERVIEW -> OverviewScreen(state, strings, accent, onOpen, onShare)
        Mode.GALLERY -> GalleryScreen(state, strings, accent, onOpen)
        Mode.SEARCH -> SearchScreen(state, strings, accent, onOpen)
        Mode.SETTINGS -> SettingsMenuScreen(state, strings, accent)
    }
}

// ---------------------------------------------------------------- overview

@Composable
private fun OverviewScreen(
    state: AppState,
    strings: Strings,
    accent: Color,
    onOpen: (Shore) -> Unit,
    onShare: (Shore) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "header") { HeroHeader(state, strings) }
        item(key = "bigcard") { BigCard(state, strings, accent, onOpen, onShare) }
        item(key = "chips") { FilterRail(state, strings, accent) }
        item(key = "today") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(strings.sectionToday, color = ContentInk, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
                Spacer(Modifier.weight(1f))
                GlassLabel("${state.visibleShores.size} / ${SHORES.size}", tint = ContentInk.copy(alpha = 0.70f), size = 12, weight = FontWeight.Normal)
            }
        }
        items(state.visibleShores, key = { it.id }) { shore ->
            ShoreCard(shore, focused = shore.id == state.focusShore.id, saved = state.isSaved(shore.id), accent, onClick = { onOpen(shore) }, onShare = { onShare(shore) }, Modifier.padding(horizontal = 24.dp))
        }
    }
}

@Composable
private fun HeroHeader(state: AppState, strings: Strings) {
    val shore = state.focusShore
    Column(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 20.dp)
    ) {
        Text(strings.appTitle, color = ContentInk, fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp)
        Spacer(Modifier.height(22.dp))
        Text(shore.title, color = ContentInk, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusPill(shore.place.uppercase())
            Spacer(Modifier.width(8.dp))
            StatusPill(shore.pill)
        }
        Spacer(Modifier.height(14.dp))
        Text(shore.caption, color = ContentInk.copy(alpha = 0.88f), fontSize = 14.sp, lineHeight = 21.sp)
    }
}

@Composable
private fun StatusPill(text: String) {
    Box(
        Modifier.height(30.dp).liquid(Capsule, surface = ContentInk.copy(alpha = 0.02f), elevation = 2.dp).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = ContentInk.copy(alpha = 0.92f), fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp)
    }
}

/** The new "big card" area: a large hero photo of the focused shore. */
@Composable
private fun BigCard(
    state: AppState,
    strings: Strings,
    accent: Color,
    onOpen: (Shore) -> Unit,
    onShare: (Shore) -> Unit
) {
    val shore = state.focusShore
    Box(
        Modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            .height(300.dp)
            .clip(RoundedCornerShape(28.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onOpen(shore) }
    ) {
        Image(
            painter = painterResource(shore.imageRes),
            contentDescription = shore.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0.40f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.72f)
                )
            )
        )
        Column(
            Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 18.dp, end = 100.dp)
        ) {
            Text(shore.title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp)
            Spacer(Modifier.height(4.dp))
            Text("${shore.place} · ${shore.temperature}° · ${shore.windKnots} kn", color = Color.White.copy(alpha = 0.80f), fontSize = 13.sp)
        }
        Row(
            Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (state.isSaved(shore.id)) {
                Box(
                    Modifier.height(30.dp).liquid(Capsule, tint = accent, elevation = 2.dp).padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) { Text("★", color = ContentOnAccent, fontSize = 13.sp) }
            }
            LiquidIconButton(onClick = { onShare(shore) }, size = 40.dp) {
                Icon(painterResource(R.drawable.ic_share), null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun FilterRail(state: AppState, strings: Strings, accent: Color) {
    val entries = listOf(
        Filter.ALL to strings.filterAll,
        Filter.CALM to strings.filterCalm,
        Filter.WILD to strings.filterWild,
        Filter.GOLDEN to strings.filterGolden
    )
    LazyRow(contentPadding = PaddingValues(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(entries, key = { it.first.name }) { (filter, label) ->
            LiquidChip("$label ${state.countFor(filter)}", state.filter == filter, accent) { state.chooseFilter(filter) }
        }
    }
}

@Composable
private fun ShoreCard(
    shore: Shore,
    focused: Boolean,
    saved: Boolean,
    accent: Color,
    onClick: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(32.dp)
    CompositionLocalProvider(
        LocalGlassParams provides LocalGlassParams.current.copy(blurDp = 0f, refractionDp = 32f)
    ) {
        Row(
            modifier
                .fillMaxWidth()
                .height(160.dp)
                .liquid(shape, surface = ContentInk.copy(alpha = 0.05f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(painterResource(shore.imageRes), shore.title, contentScale = ContentScale.Crop, modifier = Modifier.size(96.dp).clip(RoundedCornerShape(20.dp)))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(shore.title, color = ContentInk, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp)
                Spacer(Modifier.height(4.dp))
                Text("${shore.place} · ${shore.temperature}° · ${shore.windKnots} kn", color = ContentInk.copy(alpha = 0.78f), fontSize = 12.sp)
                if (saved) { Spacer(Modifier.height(6.dp)); Text("★", color = accent, fontSize = 12.sp) }
            }
            LiquidIconButton(onClick = onShare, size = 36.dp) {
                Icon(painterResource(R.drawable.ic_share), null, tint = ContentInk, modifier = Modifier.size(15.dp))
            }
        }
    }
}

// ---------------------------------------------------------------- gallery

@Composable
private fun GalleryScreen(state: AppState, strings: Strings, accent: Color, onOpen: (Shore) -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text(strings.modeGallery, color = ContentInk, fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp, modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 16.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 148.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(SHORES, key = { it.id }) { shore ->
                Box(
                    Modifier.fillMaxWidth().aspectRatio(0.78f).clip(RoundedCornerShape(22.dp))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onOpen(shore) }
                ) {
                    Image(painterResource(shore.imageRes), shore.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f))))
                    Text(shore.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 12.dp, end = 12.dp))
                }
            }
        }
    }
}

// ---------------------------------------------------------------- search

@Composable
private fun SearchScreen(state: AppState, strings: Strings, accent: Color, onOpen: (Shore) -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text(strings.modeSearch, color = ContentInk, fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp, modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp))
        GlassSearchField(state, strings, Modifier.padding(horizontal = 24.dp, vertical = 14.dp))
        if (state.searchResults.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                GlassLabel(strings.searchEmpty, tint = ContentInk.copy(alpha = 0.55f), size = 14)
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 148.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.searchResults, key = { it.id }) { shore ->
                    Row(
                        // 原来这里是 Capsule（84dp 高的整颗药丸），和里面 12dp 的方图圆角
                        // 差太远。改成 26dp 圆角矩形，缩略图 12dp = 26 − 14 内边距，同心。
                        Modifier.fillMaxWidth().height(84.dp).liquid(RoundedCornerShape(26.dp), surface = ContentInk.copy(alpha = 0.05f))
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onOpen(shore) }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(painterResource(shore.imageRes), shore.title, contentScale = ContentScale.Crop, modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(shore.title, color = ContentInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(2.dp))
                            Text(shore.place, color = ContentInk.copy(alpha = 0.62f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassSearchField(state: AppState, strings: Strings, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .liquid(Capsule, surface = ContentInk.copy(alpha = 0.06f)),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_search), null, tint = ContentInk.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (state.searchQuery.isEmpty()) {
                    Text(strings.searchHint, color = ContentInk.copy(alpha = 0.45f), fontSize = 15.sp)
                }
                BasicTextField(
                    value = state.searchQuery,
                    onValueChange = { state.updateSearchQuery(it) },
                    textStyle = androidx.compose.ui.text.TextStyle(color = ContentInk, fontSize = 15.sp),
                    cursorBrush = SolidColor(Color(0xFF7FD3D8)),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ---------------------------------------------------------------- settings

@Composable
private fun SettingsScreen(state: AppState, strings: Strings, accent: Color) {
    val haptics = LocalHaptics.current

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 148.dp)
    ) {
        Text(strings.settings, color = ContentInk, fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))

        SettingRow(strings.haptics, subtitle = strings.hapticsSub) {
            LiquidToggle(state.hapticsEnabled, { state.setHaptics(it); haptics?.fire(HapticKind.Selection) }, accent)
        }

        // Motion.
        Column(Modifier.padding(vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassLabel(strings.motion, size = 16)
                Spacer(Modifier.weight(1f))
                GlassLabel("${com.seaside.showcase.core.MOTION_STOPS[state.motionStop]}%", tint = ContentInk.copy(alpha = 0.62f), size = 12)
            }
            Spacer(Modifier.height(8.dp))
            LiquidSlider(state.motionStop, com.seaside.showcase.core.MOTION_STOPS.size, { state.applyMotionStop(it); haptics?.fire(HapticKind.Tick) }, accent)
        }

        // Language.
        GlassLabel(strings.languageLabel, size = 16)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LiquidChip(strings.languageZh, AppPrefs.language == AppLanguage.ZH, accent) { haptics?.fire(HapticKind.Selection); AppPrefs.applyLanguage(AppLanguage.ZH) }
            LiquidChip(strings.languageEn, AppPrefs.language == AppLanguage.EN, accent) { haptics?.fire(HapticKind.Selection); AppPrefs.applyLanguage(AppLanguage.EN) }
        }

        Spacer(Modifier.height(20.dp))
        // Surface style.
        GlassLabel(strings.surfaceLabel, size = 16)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LiquidChip(strings.styleGlass, AppPrefs.style == ThemeStyle.GLASS, accent) { haptics?.fire(HapticKind.Selection); AppPrefs.applyStyle(ThemeStyle.GLASS) }
            LiquidChip(strings.styleFlat, AppPrefs.style == ThemeStyle.MATERIAL_YOU, accent) { haptics?.fire(HapticKind.Selection); AppPrefs.applyStyle(ThemeStyle.MATERIAL_YOU) }
        }
        Spacer(Modifier.height(8.dp))
        GlassLabel(strings.glassNote, tint = ContentInk.copy(alpha = 0.55f), size = 12)

        // Custom glass.
        Spacer(Modifier.height(22.dp))
        SectionDivider()
        Spacer(Modifier.height(16.dp))
        GlassLabel(strings.glassTitle, size = 20, weight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        GlassSliderRow(strings.glassBlur, state.glass.blurDp.roundToInt().toString(), state.glass.blurDp.roundToInt(), 17, accent) { state.setGlassBlur(it.toFloat()) }
        GlassSliderRow(strings.glassRefraction, state.glass.refractionDp.roundToInt().toString(), state.glass.refractionDp.roundToInt(), 31, accent) { state.setGlassRefraction(it.toFloat()) }
        GlassSliderRow(strings.glassSaturation, "%.1f".format(state.glass.saturation), ((state.glass.saturation - 1f) * 10f).roundToInt(), 11, accent) { state.setGlassSaturation(1f + it * 0.1f) }
        GlassSliderRow(strings.glassHighlight, "%.1f".format(state.glass.highlightAlpha), (state.glass.highlightAlpha * 10f).roundToInt(), 11, accent) { state.setGlassHighlight(it * 0.1f) }

        // Anti burn-in.
        Spacer(Modifier.height(22.dp))
        SectionDivider()
        Spacer(Modifier.height(16.dp))
        SettingRow(strings.burnIn, subtitle = strings.burnInSub) {
            LiquidToggle(state.antiBurnIn, { state.applyAntiBurnIn(it); haptics?.fire(HapticKind.Selection) }, accent)
        }
        GlassLabel(strings.burnInInterval, size = 16)
        Spacer(Modifier.height(8.dp))
        val burnIdx = BURN_IN_STOPS.indexOf(state.antiBurnInMinutes).coerceAtLeast(0)
        LiquidSlider(burnIdx, BURN_IN_STOPS.size, { state.applyAntiBurnInMinutes(BURN_IN_STOPS[it]) }, accent)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BURN_IN_STOPS.forEach { m -> GlassLabel("$m${strings.minute}", tint = ContentInk.copy(alpha = 0.5f), size = 10) }
        }

        // About.
        Spacer(Modifier.height(22.dp))
        SectionDivider()
        Spacer(Modifier.height(16.dp))
        GlassLabel(strings.about, size = 16)
        Spacer(Modifier.height(6.dp))
        Text(strings.aboutBody, color = ContentInk.copy(alpha = 0.86f), fontSize = 13.sp, lineHeight = 20.sp)
        Spacer(Modifier.height(6.dp))
        GlassLabel(strings.credit, tint = ContentInk.copy(alpha = 0.45f), size = 11)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun GlassSliderRow(label: String, value: String, index: Int, stopCount: Int, accent: Color, onChange: (Int) -> Unit) {
    Column(Modifier.padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassLabel(label, size = 15)
            Spacer(Modifier.weight(1f))
            GlassLabel(value, tint = ContentInk.copy(alpha = 0.62f), size = 12)
        }
        Spacer(Modifier.height(4.dp))
        LiquidSlider(index, stopCount, onChange, accent)
    }
}

@Composable
private fun SectionDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(ContentInk.copy(alpha = 0.12f)))
}

// ---------------------------------------------------------------- settings v2 (sub-menus + about + easter egg)

@Composable
private fun SettingsMenuScreen(state: AppState, strings: Strings, accent: Color) {
    AnimatedContent(
        targetState = state.settingsPage,
        transitionSpec = {
            val forward = targetState != null
            val enter = if (forward) {
                slideInHorizontally { it / 5 } + fadeIn()
            } else {
                slideInHorizontally { -it / 5 } + fadeIn()
            }
            val exit = if (forward) {
                slideOutHorizontally { -it / 5 } + fadeOut()
            } else {
                slideOutHorizontally { it / 5 } + fadeOut()
            }
            enter togetherWith exit
        },
        modifier = Modifier.fillMaxSize(),
        label = "settingsPage"
    ) { page ->
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 148.dp)
        ) {
            if (page != null) {
                Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                    LiquidButton(
                        onClick = { state.openSettingsPage(null) },
                        height = 38.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        Text("‹", color = ContentInk, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(strings.back, color = ContentInk, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(pageTitle(page, strings), color = ContentInk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                when (page) {
                    SettingsPage.GLASS -> GlassContent(state, strings, accent)
                    SettingsPage.HAPTIC -> HapticContent(state, strings, accent)
                    SettingsPage.LANGUAGE -> LanguageContent(state, strings, accent)
                    SettingsPage.BURNIN -> BurnInContent(state, strings, accent)
                    SettingsPage.ABOUT -> AboutContent(state, strings, accent)
                    SettingsPage.DIALOG_PREVIEW -> DialogPreviewContent(state, strings, accent)
                }
            } else {
                Text(
                    strings.settings,
                    color = ContentInk,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp,
                    modifier = Modifier.padding(top = 20.dp, bottom = 16.dp)
                )
                GlassGroup {
                    MenuRow(if (AppPrefs.style == ThemeStyle.MATERIAL_YOU) strings.appearancePage else strings.glassPage, if (AppPrefs.style == ThemeStyle.GLASS) strings.styleGlass else strings.styleFlat) { state.openSettingsPage(SettingsPage.GLASS) }
                    MenuDivider()
                    MenuRow(strings.hapticPage, "${MOTION_STOPS[state.motionStop]}%") { state.openSettingsPage(SettingsPage.HAPTIC) }
                    MenuDivider()
                    MenuRow(strings.languagePage, if (AppPrefs.language == AppLanguage.ZH) strings.languageZh else strings.languageEn) { state.openSettingsPage(SettingsPage.LANGUAGE) }
                    MenuDivider()
                    MenuRow(strings.burnInPage, if (state.antiBurnIn) "${state.antiBurnInMinutes}${strings.minute}" else "—") { state.openSettingsPage(SettingsPage.BURNIN) }
                    MenuDivider()
                    MenuRow(strings.aboutPage, "") { state.openSettingsPage(SettingsPage.ABOUT) }
                    if (state.dialogPreviewUnlocked) {
                        MenuDivider()
                        MenuRow(strings.dialogPreview, "") { state.openSettingsPage(SettingsPage.DIALOG_PREVIEW) }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassGroup(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .liquid(RoundedCornerShape(24.dp), surface = ContentInk.copy(alpha = 0.05f)),
        content = content
    )
}

@Composable
private fun MenuDivider() {
    Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(1.dp).background(ContentInk.copy(alpha = 0.08f)))
}

@Composable
private fun MenuRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassLabel(title, size = 16, weight = FontWeight.Medium)
        Spacer(Modifier.weight(1f))
        if (value.isNotEmpty()) GlassLabel(value, tint = ContentInk.copy(alpha = 0.5f), size = 13)
        Spacer(Modifier.width(8.dp))
        Text("›", color = ContentInk.copy(alpha = 0.4f), fontSize = 18.sp)
    }
}

private fun pageTitle(page: SettingsPage, strings: Strings): String = when (page) {
    SettingsPage.GLASS -> if (AppPrefs.style == ThemeStyle.MATERIAL_YOU) strings.appearancePage else strings.glassPage
    SettingsPage.HAPTIC -> strings.hapticPage
    SettingsPage.LANGUAGE -> strings.languagePage
    SettingsPage.BURNIN -> strings.burnInPage
    SettingsPage.ABOUT -> strings.aboutPage
    SettingsPage.DIALOG_PREVIEW -> strings.dialogPreview
}

@Composable
private fun GlassContent(state: AppState, strings: Strings, accent: Color) {
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LiquidChip(strings.styleGlass, AppPrefs.style == ThemeStyle.GLASS, accent) { AppPrefs.applyStyle(ThemeStyle.GLASS) }
        LiquidChip(strings.styleFlat, AppPrefs.style == ThemeStyle.MATERIAL_YOU, accent) { AppPrefs.applyStyle(ThemeStyle.MATERIAL_YOU) }
    }
    Spacer(Modifier.height(8.dp))
    if (AppPrefs.style == ThemeStyle.MATERIAL_YOU) {
        // Material You 没有玻璃参数可调，两档的说明也不同。
        GlassLabel(strings.materialYouNote, tint = ContentInk.copy(alpha = 0.55f), size = 12)
    } else {
        GlassLabel(strings.glassNote, tint = ContentInk.copy(alpha = 0.55f), size = 12)
        Spacer(Modifier.height(18.dp))
        GlassLabel(strings.glassTitle, size = 18, weight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        GlassSliderRow(strings.glassBlur, state.glass.blurDp.roundToInt().toString(), state.glass.blurDp.roundToInt(), 17, accent) { state.setGlassBlur(it.toFloat()) }
        GlassSliderRow(strings.glassRefraction, state.glass.refractionDp.roundToInt().toString(), state.glass.refractionDp.roundToInt(), 31, accent) { state.setGlassRefraction(it.toFloat()) }
        GlassSliderRow(strings.glassSaturation, "%.1f".format(state.glass.saturation), ((state.glass.saturation - 1f) * 10f).roundToInt(), 11, accent) { state.setGlassSaturation(1f + it * 0.1f) }
        GlassSliderRow(strings.glassHighlight, "%.1f".format(state.glass.highlightAlpha), (state.glass.highlightAlpha * 10f).roundToInt(), 11, accent) { state.setGlassHighlight(it * 0.1f) }
    }
    Spacer(Modifier.height(20.dp))
    // 返回动效诊断：这台机器命中了哪一档、能不能跟手，一眼看得见，好按机型调。
    val back = rememberBackMotion()
    GlassLabel(strings.backMotionLabel, size = 16)
    Spacer(Modifier.height(6.dp))
    GlassLabel(strings.backMotionDetail(back.summary), tint = ContentInk.copy(alpha = 0.55f), size = 12)
}

@Composable
private fun HapticContent(state: AppState, strings: Strings, accent: Color) {
    val haptics = LocalHaptics.current
    Spacer(Modifier.height(10.dp))
    SettingRow(strings.haptics, subtitle = strings.hapticsSub) {
        LiquidToggle(state.hapticsEnabled, { state.setHaptics(it); haptics?.fire(HapticKind.Selection) }, accent)
    }
    Spacer(Modifier.height(12.dp))
    GlassLabel(strings.motion, size = 16)
    Spacer(Modifier.height(6.dp))
    LiquidSlider(state.motionStop, MOTION_STOPS.size, { state.applyMotionStop(it); haptics?.fire(HapticKind.Tick) }, accent)
}

@Composable
private fun LanguageContent(state: AppState, strings: Strings, accent: Color) {
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LiquidChip(strings.languageZh, AppPrefs.language == AppLanguage.ZH, accent) { AppPrefs.applyLanguage(AppLanguage.ZH) }
        LiquidChip(strings.languageEn, AppPrefs.language == AppLanguage.EN, accent) { AppPrefs.applyLanguage(AppLanguage.EN) }
    }
}

@Composable
private fun BurnInContent(state: AppState, strings: Strings, accent: Color) {
    val haptics = LocalHaptics.current
    Spacer(Modifier.height(10.dp))
    SettingRow(strings.burnIn, subtitle = strings.burnInSub) {
        LiquidToggle(state.antiBurnIn, { state.applyAntiBurnIn(it); haptics?.fire(HapticKind.Selection) }, accent)
    }
    Spacer(Modifier.height(10.dp))
    GlassLabel(strings.burnInModeLabel, size = 16)
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LiquidChip(strings.burnInModeChecker, state.burnInMode == BurnInMode.CHECKER, accent) {
            haptics?.fire(HapticKind.Selection)
            state.applyBurnInMode(BurnInMode.CHECKER)
        }
        LiquidChip(strings.burnInModeDrift, state.burnInMode == BurnInMode.DRIFT, accent) {
            haptics?.fire(HapticKind.Selection)
            state.applyBurnInMode(BurnInMode.DRIFT)
        }
    }
    Spacer(Modifier.height(6.dp))
    GlassLabel(strings.burnInModeNote, tint = ContentInk.copy(alpha = 0.5f), size = 11)
    Spacer(Modifier.height(12.dp))
    GlassLabel(strings.burnInInterval, size = 16)
    Spacer(Modifier.height(6.dp))
    val idx = BURN_IN_STOPS.indexOf(state.antiBurnInMinutes).coerceAtLeast(0)
    LiquidSlider(idx, BURN_IN_STOPS.size, { state.applyAntiBurnInMinutes(BURN_IN_STOPS[it]) }, accent)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        BURN_IN_STOPS.forEach { m -> GlassLabel("$m${strings.minute}", tint = ContentInk.copy(alpha = 0.5f), size = 10) }
    }
}

@Composable
private fun AboutContent(state: AppState, strings: Strings, accent: Color) {
    val context = LocalContext.current
    val flash = remember { Animatable(1f) }
    LaunchedEffect(state.versionTaps) {
        if (state.versionTaps in 7..9) {
            flash.snapTo(0f)
            flash.animateTo(1f, tween(280))
        }
    }
    Spacer(Modifier.height(10.dp))
    Text(strings.aboutBody, color = ContentInk.copy(alpha = 0.86f), fontSize = 14.sp, lineHeight = 21.sp)
    Spacer(Modifier.height(20.dp))
    GlassGroup {
        InfoRow(strings.aboutData, strings.aboutDataValue)
        MenuDivider()
        InfoRow(strings.aboutPrivacy, strings.aboutPrivacyValue)
        MenuDivider()
        InfoRow(strings.aboutOpenSource, strings.aboutOpenSourceValue)
        MenuDivider()
        InfoRow(strings.aboutMotion, strings.aboutMotionValue)
        MenuDivider()
        MenuRow(strings.checkUpdate, "") { state.requestSheet(SheetKind.UPDATE) }
    }
    Spacer(Modifier.height(24.dp))
    Text(strings.credit, color = ContentInk.copy(alpha = 0.45f), fontSize = 12.sp)
    Spacer(Modifier.height(32.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        GlassLabel(strings.version, tint = ContentInk.copy(alpha = 0.5f), size = 13)
        Spacer(Modifier.weight(1f))
        Text(
            remember { com.seaside.showcase.util.Updater.currentVersion(context).second },
            color = ContentInk.copy(alpha = 0.5f),
            fontSize = 13.sp,
            modifier = Modifier
                .alpha(flash.value)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { state.tapVersion() }
        )
    }
    if (state.dialogPreviewUnlocked) {
        Spacer(Modifier.height(6.dp))
        GlassLabel(strings.hiddenUnlocked, tint = accent, size = 11)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassLabel(label, size = 15)
        Spacer(Modifier.weight(1f))
        GlassLabel(value, tint = ContentInk.copy(alpha = 0.6f), size = 13)
    }
}

@Composable
private fun DialogPreviewContent(state: AppState, strings: Strings, accent: Color) {
    Spacer(Modifier.height(10.dp))
    GlassLabel(strings.dialogPreviewHint, tint = ContentInk.copy(alpha = 0.55f), size = 12)
    Spacer(Modifier.height(14.dp))
    val shore = state.focusShore
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LiquidButton(onClick = { state.requestSheet(SheetKind.DETAIL, shore.id) }, tint = accent, modifier = Modifier.fillMaxWidth(), height = 50.dp) {
            Text(strings.previewDetail, color = ContentOnAccent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        LiquidButton(onClick = { state.requestSheet(SheetKind.SHARE, shore.id) }, surface = ContentInk.copy(alpha = 0.08f), modifier = Modifier.fillMaxWidth(), height = 50.dp) {
            Text(strings.previewShare, color = ContentInk, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
        LiquidButton(onClick = { state.requestSheet(SheetKind.POSTCARD, shore.id) }, surface = ContentInk.copy(alpha = 0.08f), modifier = Modifier.fillMaxWidth(), height = 50.dp) {
            Text(strings.previewPostcard, color = ContentInk, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
    Spacer(Modifier.height(16.dp))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        GlassLabel(strings.dialogPreview, size = 14)
        Spacer(Modifier.weight(1f))
        LiquidToggle(state.dialogPreviewUnlocked, { state.applyDialogPreviewUnlocked(it) }, accent)
    }
}
