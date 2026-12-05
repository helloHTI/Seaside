package com.seaside.showcase.util

import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlin.math.roundToInt

/**
 * 一次「返回」实际要用的参数：厂商档案 + 系统动画倍速 + 当前 SDK 能力。
 *
 * @property progressFrames 是否可能收到 0…1 的跟手帧。只有 14+ 且该厂商会转发
 *   才为 true；为 false 时干脆不等跟手，直接演一段短、淡的收尾。
 * @property exitMs 演的这段收尾时长（已乘系统「动画时长」倍率）。
 */
@Immutable
data class BackMotion(
    val vendor: BackVendor,
    val progressFrames: Boolean,
    val exitMs: Int,
    val slideFraction: Float,
    val fade: Float,
    val scale: Float
) {
    val summary: String
        get() = if (progressFrames) "${vendor.label} · 跟手预览"
        else "${vendor.label} · 系统整窗 · ${exitMs}ms"
}

@Composable
fun rememberBackMotion(): BackMotion {
    val context = LocalContext.current
    return remember(context) {
        val vendor = BackVendor.current()
        val systemScale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f).coerceIn(0f, 2.5f)
        val progress = Build.VERSION.SDK_INT >= 34 && vendor.forwardsProgress
        BackMotion(
            vendor = vendor,
            progressFrames = progress,
            // 0 倍速（系统里关了动画）就贴近瞬切，别硬留 140ms。
            exitMs = (vendor.systemExitMs * systemScale).roundToInt().coerceIn(1, 720),
            slideFraction = vendor.slideFraction,
            fade = vendor.fade,
            scale = vendor.systemScale
        )
    }
}
