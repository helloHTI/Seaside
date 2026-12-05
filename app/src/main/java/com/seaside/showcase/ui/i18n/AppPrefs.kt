package com.seaside.showcase.ui.i18n

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.seaside.showcase.ui.theme.ThemeStyle
import java.util.Locale

/** The two languages the app ships with. */
enum class AppLanguage(val tag: String) {
    ZH("zh"),
    EN("en");
}

/**
 * App-wide, persisted preferences. Language and surface style are read once
 * before the first frame and written straight back to disk, so a cold start
 * never flashes the wrong language.
 */
object AppPrefs {

    private const val FILE = "seaside.prefs"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_STYLE = "style"
    private const val KEY_GUIDE = "guide_done"
    private const val KEY_UPDATE_URL = "update_manifest"

    private var prefs: android.content.SharedPreferences? = null

    var language by mutableStateOf(AppLanguage.ZH)
        private set

    var style by mutableStateOf(ThemeStyle.GLASS)
        private set

    /** 首次引导是否已完成；null 表示还没从磁盘读过。 */
    var guideDone by mutableStateOf(true)
        private set

    /** 更新清单地址；空串表示没配，App 只支持本地 APK 安装。 */
    var updateManifest by mutableStateOf("")
        private set

    fun init(context: Context) {
        if (prefs != null) return
        val store = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        prefs = store

        language = store.getString(KEY_LANGUAGE, null)
            ?.let { tag -> AppLanguage.entries.firstOrNull { it.tag == tag } }
            ?: if (Locale.getDefault().language == "zh") AppLanguage.ZH else AppLanguage.EN

        // 老存档里写的是 "CLASSIC"（旧经典档），现在这一档已经变成 Material You。
        style = store.getString(KEY_STYLE, null)
            ?.let { name ->
                if (name == "CLASSIC") ThemeStyle.MATERIAL_YOU
                else ThemeStyle.entries.firstOrNull { it.name == name }
            }
            ?: ThemeStyle.GLASS

        guideDone = store.getBoolean(KEY_GUIDE, false)
        updateManifest = store.getString(KEY_UPDATE_URL, "") ?: ""
    }

    fun completeGuide() {
        if (guideDone) return
        guideDone = true
        prefs?.edit()?.putBoolean(KEY_GUIDE, true)?.apply()
    }

    fun applyUpdateManifest(value: String) {
        updateManifest = value.trim()
        prefs?.edit()?.putString(KEY_UPDATE_URL, updateManifest)?.apply()
    }

    fun applyLanguage(value: AppLanguage) {
        if (language == value) return
        language = value
        prefs?.edit()?.putString(KEY_LANGUAGE, value.tag)?.apply()
    }

    fun applyStyle(value: ThemeStyle) {
        if (style == value) return
        style = value
        prefs?.edit()?.putString(KEY_STYLE, value.name)?.apply()
    }
}

/**
 * Re-resolves every string on screen against the chosen language by handing the
 * tree a context whose configuration carries that locale. No activity restart,
 * no locale juggling in the manifest.
 */
@Composable
fun AppLanguageProvider(language: AppLanguage, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val localized = remember(context, language) {
        val locale = Locale.forLanguageTag(language.tag)
        val base = context.resources.configuration
        val config = Configuration(base)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        context.createConfigurationContext(config)
    }
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalConfiguration provides localized.resources.configuration,
        content = content
    )
}
