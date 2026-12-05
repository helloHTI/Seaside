package com.seaside.showcase.core

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.seaside.showcase.data.Mood
import com.seaside.showcase.data.SHORES
import com.seaside.showcase.data.Shore
import com.seaside.showcase.liquid.GlassParams

enum class Mode { OVERVIEW, GALLERY, SEARCH, SETTINGS }

enum class Filter { ALL, CALM, WILD, GOLDEN }

enum class SheetKind { DETAIL, SHARE, POSTCARD, UPDATE }

enum class SettingsPage { GLASS, HAPTIC, LANGUAGE, BURNIN, ABOUT, DIALOG_PREVIEW }

/** Motion intensity stops, in percent. Index 3 == 100%. */
val MOTION_STOPS = listOf(25, 50, 75, 100, 125)

/** Anti-burn-in flip intervals (minutes). */
val BURN_IN_STOPS = listOf(1, 2, 5, 10)

/**
 * Two anti-burn-in strategies, both exposed to the user:
 * - [CHECKER] half the pixels rest in turns (strongest, dims the screen);
 * - [DRIFT] faint veil + a 2-px screen shift (invisible, no grid pattern).
 */
enum class BurnInMode { CHECKER, DRIFT }

@Stable
class AppState(
    mode: Mode = Mode.OVERVIEW,
    filter: Filter = Filter.ALL,
    focusIndex: Int = 0,
    savedIds: Set<String> = emptySet(),
    hapticsEnabled: Boolean = true,
    motionStop: Int = 3,
    sheet: SheetKind? = null,
    sheetShoreId: String? = null,
    postcardSwatch: Int = 0,
    postcardText: String = "",
    searchQuery: String = "",
    glass: GlassParams = GlassParams(),
    antiBurnIn: Boolean = true,
    antiBurnInMinutes: Int = 5,
    burnInMode: BurnInMode = BurnInMode.DRIFT
) {
    var mode by mutableStateOf(mode)
        private set
    var filter by mutableStateOf(filter)
        private set
    var focusIndex by mutableStateOf(focusIndex)
        private set
    var savedIds by mutableStateOf(savedIds)
        private set
    var hapticsEnabled by mutableStateOf(hapticsEnabled)
        private set
    var motionStop by mutableIntStateOf(motionStop)
        private set
    var sheet by mutableStateOf(sheet)
        private set
    var sheetShoreId by mutableStateOf(sheetShoreId)
        private set
    var postcardSwatch by mutableIntStateOf(postcardSwatch)
        private set
    var postcardText by mutableStateOf(postcardText)
        private set
    var searchQuery by mutableStateOf(searchQuery)
        private set
    var glass by mutableStateOf(glass)
        private set
    var antiBurnIn by mutableStateOf(antiBurnIn)
        private set
    var antiBurnInMinutes by mutableIntStateOf(antiBurnInMinutes)
        private set
    var burnInMode by mutableStateOf(burnInMode)
        private set
    var settingsPage by mutableStateOf<SettingsPage?>(null)
        private set
    var versionTaps by mutableIntStateOf(0)
        private set
    var dialogPreviewUnlocked by mutableStateOf(false)
        private set

    private var lastSheetAt: Long = 0L

    val motionFactor: Float get() = MOTION_STOPS[motionStop].toFloat() / 100f

    val focusShore: Shore get() = SHORES[focusIndex.coerceIn(0, SHORES.lastIndex)]

    val sheetShore: Shore?
        get() = sheetShoreId?.let { id -> SHORES.firstOrNull { it.id == id } }

    val visibleShores: List<Shore>
        get() = when (filter) {
            Filter.ALL -> SHORES
            Filter.CALM -> SHORES.filter { it.mood == Mood.CALM }
            Filter.WILD -> SHORES.filter { it.mood == Mood.WILD }
            Filter.GOLDEN -> SHORES.filter { it.mood == Mood.GOLDEN }
        }

    val searchResults: List<Shore>
        get() {
            val q = searchQuery.trim()
            if (q.isEmpty()) return SHORES
            return SHORES.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.place.contains(q, ignoreCase = true) ||
                    it.caption.contains(q, ignoreCase = true)
            }
        }

    fun countFor(filter: Filter): Int = when (filter) {
        Filter.ALL -> SHORES.size
        Filter.CALM -> SHORES.count { it.mood == Mood.CALM }
        Filter.WILD -> SHORES.count { it.mood == Mood.WILD }
        Filter.GOLDEN -> SHORES.count { it.mood == Mood.GOLDEN }
    }

    fun selectMode(newMode: Mode) {
        mode = newMode
    }

    fun chooseFilter(newFilter: Filter) {
        filter = when {
            newFilter == Filter.ALL -> Filter.ALL
            filter == newFilter -> Filter.ALL
            else -> newFilter
        }
    }

    fun setFocus(index: Int) {
        val size = SHORES.size
        focusIndex = ((index % size) + size) % size
    }

    fun focus(shore: Shore) {
        val index = SHORES.indexOfFirst { it.id == shore.id }
        if (index >= 0) focusIndex = index
    }

    fun toggleSave(id: String) {
        savedIds = if (id in savedIds) savedIds - id else savedIds + id
    }

    fun isSaved(id: String): Boolean = id in savedIds

    fun setHaptics(value: Boolean) {
        hapticsEnabled = value
    }

    fun applyMotionStop(stop: Int) {
        motionStop = stop.coerceIn(0, MOTION_STOPS.lastIndex)
    }

    fun choosePostcardSwatch(index: Int) {
        postcardSwatch = index
    }

    fun updatePostcardText(text: String) {
        postcardText = text
    }

    fun updateSearchQuery(query: String) {
        searchQuery = query
    }

    fun setGlassBlur(v: Float) {
        glass = glass.copy(blurDp = v)
    }

    fun setGlassRefraction(v: Float) {
        glass = glass.copy(refractionDp = v)
    }

    fun setGlassSaturation(v: Float) {
        glass = glass.copy(saturation = v)
    }

    fun setGlassHighlight(v: Float) {
        glass = glass.copy(highlightAlpha = v)
    }

    fun applyAntiBurnIn(enabled: Boolean) {
        antiBurnIn = enabled
    }

    fun applyAntiBurnInMinutes(minutes: Int) {
        antiBurnInMinutes = minutes
    }

    fun applyBurnInMode(mode: BurnInMode) {
        burnInMode = mode
    }

    fun openSettingsPage(page: SettingsPage?) {
        if (page == SettingsPage.ABOUT) versionTaps = 0
        settingsPage = page
    }

    fun tapVersion() {
        versionTaps += 1
        if (versionTaps >= 10) dialogPreviewUnlocked = true
    }

    fun applyDialogPreviewUnlocked(value: Boolean) {
        dialogPreviewUnlocked = value
    }

    /** Single gate: one sheet at a time, and never two within 250 ms. */
    fun requestSheet(which: SheetKind, shoreId: String? = null): Boolean {
        val now = SystemClock.uptimeMillis()
        if (sheet != null) return false
        if (now - lastSheetAt < 250L) return false
        lastSheetAt = now
        sheetShoreId = shoreId
        sheet = which
        return true
    }

    fun dismissSheet() {
        sheet = null
        sheetShoreId = null
    }

    /** Swap the pane's content without closing it (detail → share). */
    fun replaceSheet(which: SheetKind, shoreId: String? = null) {
        sheetShoreId = shoreId
        sheet = which
    }

    companion object {
        val Saver: Saver<AppState, Any> = listSaver(
            save = { state ->
                listOf(
                    state.mode.ordinal,
                    state.filter.ordinal,
                    state.focusIndex,
                    state.savedIds.toList(),
                    state.hapticsEnabled,
                    state.motionStop,
                    state.sheet?.ordinal ?: -1,
                    state.sheetShoreId ?: "",
                    state.postcardSwatch,
                    state.postcardText,
                    state.searchQuery,
                    state.glass.blurDp,
                    state.glass.refractionDp,
                    state.glass.saturation,
                    state.glass.highlightAlpha,
                    state.antiBurnIn,
                    state.antiBurnInMinutes,
                    state.burnInMode.ordinal
                )
            },
            restore = { saved ->
                @Suppress("UNCHECKED_CAST")
                AppState(
                    mode = Mode.entries[saved[0] as Int],
                    filter = Filter.entries[saved[1] as Int],
                    focusIndex = saved[2] as Int,
                    savedIds = (saved[3] as List<String>).toSet(),
                    hapticsEnabled = saved[4] as Boolean,
                    motionStop = saved[5] as Int,
                    sheet = (saved[6] as Int).takeIf { it >= 0 }?.let { SheetKind.entries[it] },
                    sheetShoreId = (saved[7] as String).takeIf { it.isNotEmpty() },
                    postcardSwatch = saved[8] as Int,
                    postcardText = saved[9] as String,
                    searchQuery = saved[10] as String,
                    glass = GlassParams(
                        blurDp = saved[11] as Float,
                        refractionDp = saved[12] as Float,
                        saturation = saved[13] as Float,
                        highlightAlpha = saved[14] as Float
                    ),
                    antiBurnIn = saved[15] as Boolean,
                    antiBurnInMinutes = saved[16] as Int,
                    // 旧存档没有这一项：默认走柔雾（不改外观，也不发黑）
                    burnInMode = (saved.getOrNull(17) as? Int)
                        ?.let { BurnInMode.entries[it] }
                        ?: BurnInMode.DRIFT
                )
            }
        )
    }
}

@Composable
fun rememberAppState(): AppState =
    rememberSaveable(saver = AppState.Saver) { AppState() }
