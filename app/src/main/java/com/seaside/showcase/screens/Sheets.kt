package com.seaside.showcase.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seaside.showcase.R
import com.seaside.showcase.core.AppState
import com.seaside.showcase.core.SheetKind
import com.seaside.showcase.core.Strings
import com.seaside.showcase.data.Shore
import com.seaside.showcase.liquid.GlassLabel
import com.seaside.showcase.liquid.LiquidButton
import com.seaside.showcase.liquid.LiquidIconButton
import com.seaside.showcase.ui.i18n.AppPrefs
import com.seaside.showcase.ui.theme.ContentInk
import com.seaside.showcase.ui.theme.ContentOnAccent
import com.seaside.showcase.ui.theme.LocalThemeStyle
import com.seaside.showcase.ui.theme.PostcardSwatches
import com.seaside.showcase.ui.theme.ThemeStyle
import com.seaside.showcase.util.HapticKind
import com.seaside.showcase.util.LocalHaptics
import com.seaside.showcase.util.UpdateError
import com.seaside.showcase.util.UpdateException
import com.seaside.showcase.util.UpdateInfo
import com.seaside.showcase.util.Updater
import kotlinx.coroutines.launch


private val InkOnGlass = Color(0xFFEAF4F4)
// 玻璃档用这个固定浅色；Material You 档走主题 ink（见下方 caption）。

@Composable
private fun SheetTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, color = ContentInk, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
}

@Composable
private fun TintTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(ContentInk.copy(alpha = 0.10f))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        GlassLabel(label, tint = ContentInk.copy(alpha = 0.62f), size = 11, weight = FontWeight.Normal)
        Spacer(Modifier.height(4.dp))
        Text(value, color = ContentInk, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ---------------------------------------------------------------- detail

@Composable
fun ColumnScope.DetailSheet(shore: Shore, state: AppState, strings: Strings, accent: Color) {
    val haptics = LocalHaptics.current
    val saved = state.isSaved(shore.id)

    Column(Modifier.padding(horizontal = 20.dp)) {
        Image(
            painter = painterResource(shore.imageRes),
            contentDescription = shore.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(26.dp))
        )
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(shore.title, color = ContentInk, fontSize = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
                Spacer(Modifier.height(4.dp))
                GlassLabel("${shore.place} · ${shore.timeOfDay}", tint = ContentInk.copy(alpha = 0.70f), size = 13)
            }
            LiquidIconButton(
                onClick = { state.toggleSave(shore.id); haptics?.fire(if (saved) HapticKind.Tick else HapticKind.Selection) },
                size = 42.dp,
                tint = if (saved) accent else Color.Unspecified,
                surface = if (saved) Color.Unspecified else ContentInk.copy(alpha = 0.06f)
            ) {
                Text(if (saved) "★" else "☆", color = if (saved) ContentOnAccent else ContentInk, fontSize = 17.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(shore.caption, color = if (LocalThemeStyle.current == ThemeStyle.MATERIAL_YOU) ContentInk.copy(alpha = 0.86f) else InkOnGlass, fontSize = 14.sp, lineHeight = 22.sp)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TintTile(strings.temp, "${shore.temperature}°", Modifier.weight(1f))
            TintTile(strings.wind, "${shore.windKnots} kn", Modifier.weight(1f))
            TintTile(strings.tide, shore.tideLabel, Modifier.weight(1f))
        }
        Spacer(Modifier.height(20.dp))
        LiquidButton(
            onClick = { haptics?.fire(HapticKind.LongPress); state.replaceSheet(SheetKind.SHARE, shore.id) },
            tint = accent,
            modifier = Modifier.fillMaxWidth(),
            height = 52.dp
        ) {
            Icon(painterResource(R.drawable.ic_share), null, tint = ContentOnAccent, modifier = Modifier.size(16.dp))
            Text(strings.share, color = ContentOnAccent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

// ------------------------------------------------------------------ share

@Composable
fun ColumnScope.ShareSheet(shore: Shore, strings: Strings, accent: Color, onClose: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHaptics.current
    var flash by remember { mutableStateOf<String?>(null) }

    Column(Modifier.padding(horizontal = 22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SheetTitle(strings.shareTo, Modifier.weight(1f))
            LiquidIconButton(
                onClick = onClose,
                size = 40.dp,
                surface = ContentInk.copy(alpha = 0.12f)
            ) { Text("✕", color = ContentInk, fontSize = 16.sp, fontWeight = FontWeight.Medium) }
        }
        Spacer(Modifier.height(6.dp))
        GlassLabel("${shore.title} · ${shore.place}", tint = ContentInk.copy(alpha = 0.62f), size = 13)
        Spacer(Modifier.height(18.dp))

        LiquidButton(
            onClick = {
                clipboard.setText(AnnotatedString("${shore.title} — ${shore.place} #Seaside"))
                haptics?.fire(HapticKind.Selection)
                flash = strings.copied
            },
            tint = accent,
            modifier = Modifier.fillMaxWidth(),
            height = 52.dp
        ) { Text(strings.shareCopy, color = ContentOnAccent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
        Spacer(Modifier.height(10.dp))
        LiquidButton(
            onClick = { haptics?.fire(HapticKind.Selection); flash = strings.sentTo },
            surface = ContentInk.copy(alpha = 0.08f),
            modifier = Modifier.fillMaxWidth(),
            height = 52.dp
        ) { Text(strings.shareFriend, color = ContentInk, fontSize = 15.sp, fontWeight = FontWeight.Medium) }
        Spacer(Modifier.height(10.dp))
        LiquidButton(
            onClick = { haptics?.fire(HapticKind.Tick); flash = strings.savedToAlbum },
            surface = ContentInk.copy(alpha = 0.08f),
            modifier = Modifier.fillMaxWidth(),
            height = 52.dp
        ) { Text(strings.shareImage, color = ContentInk, fontSize = 15.sp, fontWeight = FontWeight.Medium) }

        Spacer(Modifier.height(14.dp))
        GlassLabel(flash ?: " ", tint = ContentInk.copy(alpha = 0.72f), size = 12)
    }
}

// ------------------------------------------------------------------- update

@Composable
fun ColumnScope.UpdateSheet(
    strings: Strings,
    accent: Color,
    onClose: () -> Unit,
    onForceChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    val (currentCode, currentName) = remember { Updater.currentVersion(context) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var remote by remember { mutableStateOf<UpdateInfo?>(null) }
    var source by remember { mutableStateOf(AppPrefs.updateManifest) }
    var progress by remember { mutableIntStateOf(-1) }

    // 强制更新：清单里写了 force，或者本机版本低于清单要求的最低版本。
    val forced = remote?.let {
        Updater.isNewer(currentCode, currentName, it) &&
            (it.force || (it.minVersionCode > 0L && currentCode < it.minVersionCode))
    } == true

    fun installFile(file: java.io.File) {
        val started = Updater.install(context, file)
        if (!started) status = strings.updateInstallBlocked
    }

    LaunchedEffect(forced) { onForceChanged(forced) }

    fun check() {
        val src = AppPrefs.updateManifest.trim()
        if (src.isBlank()) {
            status = strings.updateError(UpdateError.NO_SOURCE.code)
            return
        }
        if (busy) return
        scope.launch {
            busy = true
            status = null
            progress = -1
            Updater.fetch(src)
                .onSuccess { info ->
                    remote = info
                    status = if (Updater.isNewer(currentCode, currentName, info)) {
                        strings.updateLatest(if (info.versionCode > 0) "${info.versionName} (${info.versionCode})" else info.versionName)
                    } else {
                        strings.updateUpToDate
                    }
                }
                .onFailure { e ->
                    remote = null
                    status = strings.updateError((e as? UpdateException)?.kind?.code ?: UpdateError.NETWORK.code)
                }
            busy = false
        }
    }

    // 打开面板就自动查一次（配了源的话），省一次点击。
    LaunchedEffect(Unit) {
        if (AppPrefs.updateManifest.isNotBlank()) check()
    }

    fun downloadAndInstall(info: UpdateInfo) {
        if (busy) return
        scope.launch {
            busy = true
            progress = 0
            status = strings.updateDownloadingPct(0)
            Updater.download(context, info.url) { p ->
                progress = p
                status = strings.updateDownloadingPct(p)
            }.onSuccess { file ->
                val bad = info.sha256.isNotBlank() && !Updater.sha256(file).equals(info.sha256, ignoreCase = true)
                if (bad) {
                    file.delete()
                    status = strings.updateVerifyFailed
                } else {
                    installFile(file)
                }
            }.onFailure { e ->
                status = strings.updateError((e as? UpdateException)?.kind?.code ?: UpdateError.NETWORK.code)
            }
            busy = false
            progress = -1
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            status = null
            Updater.copyPicked(context, uri).onSuccess { installFile(it) }
                .onFailure { status = strings.updateError(UpdateError.PARSE.code) }
            busy = false
        }
    }

    Column(Modifier.padding(horizontal = 22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SheetTitle(strings.updateTitle, Modifier.weight(1f))
            if (!forced) {
                LiquidIconButton(onClick = onClose, size = 38.dp) { Text("✕", color = ContentInk, fontSize = 15.sp) }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassLabel(
                strings.updateCurrent("$currentName ($currentCode)"),
                tint = ContentInk.copy(alpha = 0.62f),
                size = 13
            )
            if (forced) {
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(accent.copy(alpha = 0.18f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(strings.updateForceBadge, color = accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (forced) {
            Spacer(Modifier.height(8.dp))
            val minNote = remote?.takeIf { it.minVersionCode > 0L }?.let { strings.updateMinNote(it.minVersionCode) }
            GlassLabel(minNote ?: strings.updateForceNote, tint = ContentInk.copy(alpha = 0.7f), size = 12)
        }
        Spacer(Modifier.height(16.dp))

        if (AppPrefs.updateManifest.isBlank() && !forced) {
            GlassLabel(strings.updateNoSource, tint = ContentInk.copy(alpha = 0.66f), size = 12)
            Spacer(Modifier.height(12.dp))
        }

        LiquidButton(
            onClick = { check() },
            tint = accent,
            modifier = Modifier.fillMaxWidth(),
            height = 52.dp
        ) {
            Text(
                if (busy && progress < 0) strings.updateDownloading else strings.checkUpdate,
                color = ContentOnAccent,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (!forced) {
            Spacer(Modifier.height(10.dp))
            LiquidButton(
                onClick = {
                    haptics?.fire(HapticKind.Selection)
                    picker.launch(arrayOf("application/vnd.android.package-archive", "*/*"))
                },
                surface = ContentInk.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth(),
                height = 52.dp
            ) { Text(strings.updatePickLocal, color = ContentInk, fontSize = 15.sp, fontWeight = FontWeight.Medium) }
        }

        // 进度条：只在下载时出现。
        if (progress >= 0) {
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(ContentInk.copy(alpha = 0.12f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progress / 100f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(accent)
                )
            }
        }

        remote?.let { info ->
            if (Updater.isNewer(currentCode, currentName, info)) {
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassLabel(if (info.versionCode > 0) info.versionName else info.versionName, size = 15, weight = FontWeight.SemiBold)
                    if (info.sizeBytes > 0) {
                        Spacer(Modifier.width(8.dp))
                        GlassLabel(
                            strings.updateSize("%.1f".format(info.sizeBytes / 1024f / 1024f)),
                            tint = ContentInk.copy(alpha = 0.5f),
                            size = 11
                        )
                    }
                }
                if (info.notes.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    GlassLabel(strings.updateNotesLabel, tint = ContentInk.copy(alpha = 0.55f), size = 12)
                    Spacer(Modifier.height(6.dp))
                    info.notes.forEach { line ->
                        Row(Modifier.padding(bottom = 4.dp)) {
                            Text("·", color = accent, fontSize = 13.sp)
                            Spacer(Modifier.width(6.dp))
                            Text(line, color = ContentInk.copy(alpha = 0.78f), fontSize = 13.sp, lineHeight = 19.sp)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                LiquidButton(
                    onClick = { downloadAndInstall(info) },
                    tint = accent,
                    modifier = Modifier.fillMaxWidth(),
                    height = 52.dp
                ) {
                    Text(
                        if (busy && progress >= 0) strings.updateDownloading else strings.updateInstall,
                        color = ContentOnAccent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        status?.let {
            Spacer(Modifier.height(12.dp))
            GlassLabel(it, tint = ContentInk.copy(alpha = 0.75f), size = 12)
        }

        if (!forced) {
            Spacer(Modifier.height(18.dp))
            GlassLabel(strings.updateSourceLabel, tint = ContentInk.copy(alpha = 0.55f), size = 12)
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ContentInk.copy(alpha = 0.07f))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                BasicTextField(
                    value = source,
                    onValueChange = {
                        source = it
                        AppPrefs.applyUpdateManifest(it)
                    },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = ContentInk, fontSize = 12.sp),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier.fillMaxWidth()
                )
                if (source.isBlank()) {
                    Text(
                        strings.updateSourceHint,
                        color = ContentInk.copy(alpha = 0.38f),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

// --------------------------------------------------------------- postcard

@Composable
fun ColumnScope.PostcardSheet(shore: Shore, state: AppState, strings: Strings, accent: Color, onClose: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHaptics.current
    var flash by remember { mutableStateOf<String?>(null) }
    val swatch = PostcardSwatches[state.postcardSwatch.coerceIn(0, PostcardSwatches.lastIndex)]
    // 墨色跟着色卡走：深色卡（青、藏蓝、墨黑）上写白字，浅色卡（沙、奶油）上写深字。
    // 以前一律写死深墨，深青卡上字几乎看不见，这就是那条「对比度有问题」。
    val cardInk = if (swatch.luminance() < 0.45f) Color.White else Color(0xFF10201F)

    Column(Modifier.padding(horizontal = 22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SheetTitle(strings.postcard, Modifier.weight(1f))
            LiquidIconButton(
                onClick = onClose,
                size = 40.dp,
                surface = ContentInk.copy(alpha = 0.12f)
            ) { Text("✕", color = ContentInk, fontSize = 16.sp, fontWeight = FontWeight.Medium) }
        }
        Spacer(Modifier.height(14.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(swatch)
                .padding(14.dp)
        ) {
            Image(painterResource(shore.imageRes), shore.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(16.dp)))
            Spacer(Modifier.height(12.dp))
            Text(shore.title, color = cardInk, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(shore.place, color = cardInk.copy(alpha = 0.72f), fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
                if (state.postcardText.isEmpty()) {
                    Text(strings.postcardHint, color = cardInk.copy(alpha = 0.58f), fontSize = 14.sp)
                }
                BasicTextField(
                    value = state.postcardText,
                    onValueChange = { state.updatePostcardText(it) },
                    textStyle = androidx.compose.ui.text.TextStyle(color = cardInk, fontSize = 14.sp, lineHeight = 21.sp),
                    cursorBrush = SolidColor(if (cardInk == Color.White) Color.White else Color(0xFF0E7C86)),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        GlassLabel(strings.pickColour, tint = ContentInk.copy(alpha = 0.62f), size = 12)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PostcardSwatches.forEachIndexed { index, colour ->
                val on = index == state.postcardSwatch
                Box(
                    Modifier
                        .size(if (on) 36.dp else 30.dp)
                        .clip(CircleShape)
                        .background(colour)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            state.choosePostcardSwatch(index)
                            haptics?.fire(HapticKind.Selection)
                        }
                ) {
                    if (on) {
                        Box(Modifier.align(Alignment.Center).size(10.dp).clip(CircleShape).background(accent))
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        LiquidButton(
            onClick = {
                val body = state.postcardText.ifBlank { shore.caption }
                clipboard.setText(AnnotatedString("${shore.title} · ${shore.place}\n$body"))
                haptics?.fire(HapticKind.Selection)
                flash = strings.copied
            },
            tint = accent,
            modifier = Modifier.fillMaxWidth(),
            height = 52.dp
        ) { Text(strings.postcardCopy, color = ContentOnAccent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
        Spacer(Modifier.height(10.dp))
        GlassLabel(flash ?: " ", tint = ContentInk.copy(alpha = 0.72f), size = 12)
    }
}
