package com.seaside.showcase.util

import android.app.ActivityManager
import android.content.Context
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * 首次运行的一次性性能体检。
 *
 * 不做假数据：在评估界面上同时跑一段满屏模糊 + 位移的“压力画面”，期间用
 * `withFrameNanos` 采 90 帧真实间隔，拿 p90 帧时长和卡顿率，再结合内存与核数
 * 给一个 0…100 的分。分数够高才推荐液态玻璃，否则推荐 Material You（不采样
 * 照片、只有 tonal 底，代价低得多）。
 */
data class PerfReport(
    val ramMb: Int,
    val cores: Int,
    val p90FrameMs: Float,
    val jankPct: Int,
    val score: Int
) {
    val prefersGlass: Boolean get() = score >= 62
    val tier: String
        get() = when {
            score >= 78 -> "流畅"
            score >= 55 -> "够用"
            else -> "吃紧"
        }
}

suspend fun measurePerformance(context: Context): PerfReport {
    val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val ramMb = if (manager != null) {
        val info = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)
        (info.totalMem / (1024L * 1024L)).toInt()
    } else 0
    val cores = Runtime.getRuntime().availableProcessors()

    // 压力画面要先铺满、blur 层要先真正上去，否则采到的是空转帧（实测同一台机
    // 前后两次能差出 97 分与 54 分）。先空转 350ms 把首帧抖动与合成预热吃掉。
    delay(350)

    val frames = ArrayList<Float>(192)
    var last = 0L
    var count = 0
    while (count < 150) {
        withFrameNanos { now ->
            if (last != 0L) frames += (now - last) / 1_000_000f
            last = now
            count++
        }
    }
    // 前 15 帧仍在爬坡（首帧合成、字体排版），丢掉再算。
    val usable = if (frames.size > 20) frames.drop(15) else frames
    val sorted = usable.sorted()
    val median = if (sorted.isEmpty()) 16.7f else sorted[sorted.size / 2]
    val p90 = if (sorted.isEmpty()) 16.7f else sorted[(sorted.size * 0.9f).toInt().coerceAtMost(sorted.lastIndex)]
    // 卡顿阈值跟着这台机的实际帧率走：60Hz→24ms，120Hz→13.5ms。
    val jankLine = (median * 1.6f).coerceIn(12f, 34f)
    val jank = if (usable.isEmpty()) 0 else (usable.count { it > jankLine } * 100f / usable.size).roundToInt()

    // 中位帧时长决定主体分（抗单帧毛刺）：16.7ms → 60 分，33ms → 0 分。
    val frameScore = (((33f - median).coerceIn(0f, 16f)) / 16f) * 60f
    // p90 再扣一道，防止“中位很快但一直掉帧”。
    val tailPenalty = ((p90 - 24f).coerceIn(0f, 12f) * 0.8f)
    val jankScore = (20 - jank).coerceIn(0, 20).toFloat()
    val ramScore = when {
        ramMb >= 8000 -> 20f
        ramMb >= 6000 -> 15f
        ramMb >= 4000 -> 10f
        else -> 4f
    }
    val coreBonus = (cores - 4).coerceIn(0, 4).toFloat()
    val score = (frameScore + jankScore + ramScore + coreBonus - tailPenalty).roundToInt().coerceIn(0, 100)
    return PerfReport(ramMb = ramMb, cores = cores, p90FrameMs = p90, jankPct = jank, score = score)
}
