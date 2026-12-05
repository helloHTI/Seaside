package com.seaside.showcase.util

import android.os.Build

/**
 * 各厂商的「返回」动效档案。
 *
 * 关键事实：预测性返回真正下发 `progress`（0…1 跟手帧）的只有 AOSP / Pixel 系。
 * MIUI/HyperOS、ColorOS、OriginOS、HarmonyOS、One UI、Flyme 在多数机型上只回调
 * 一次「完成」，界面由系统自己把整个窗口演一遍。所以适配分成两条路：
 *
 *  - 有跟手帧：面板 1:1 跟手，同时缩放、淡化，和系统动画是一次动作；
 *  - 只有完成事件：**不能跟手**（边缘手势被系统吃掉，拿不到坐标），只能「演」。
 *    这时绝不能把面板推满一屏，否则会和系统整窗返场叠成两段动作、看着像假动画。
 *    改成：下滑一小段（[slideFraction]）+ 淡出（[fade]）+ 轻微缩放，时长对齐
 *    该厂商的系统返场（[systemExitMs]），看起来才是一条线。
 *
 * 表里都是有依据的粗值，按机型微调直接改这个枚举即可。
 */
enum class BackVendor(
    val label: String,
    /** 系统整窗返场动画时长（ms）。没有跟手帧时，我们演的这段按它对齐。 */
    val systemExitMs: Int,
    /** 系统整窗返场的缩放终值（1 = 不缩放）。 */
    val systemScale: Float,
    /** 这一家在新系统上会不会转发跟手帧（仍需 SDK ≥ 34 才能真正收到 0…1）。 */
    val forwardsProgress: Boolean,
    /** 没有跟手帧时，面板下滑的比例（相对屏高）。越大越抢戏。 */
    val slideFraction: Float,
    /** 没有跟手帧时，面板叠的淡出强度（0…1）。 */
    val fade: Float
) {
    AOSP("AOSP / Pixel", 320, 0.92f, true, 1f, 0f),
    MIUI("MIUI / HyperOS", 280, 0.94f, true, 0.34f, 0.55f),
    COLOROS("ColorOS / realme", 300, 0.94f, true, 0.34f, 0.55f),
    ORIGINOS("OriginOS / iQOO", 300, 0.94f, true, 0.34f, 0.55f),
    HARMONYOS("HarmonyOS", 300, 0.94f, false, 0.30f, 0.60f),
    ONE_UI("One UI", 260, 0.93f, true, 0.36f, 0.50f),
    FLYME("Flyme", 280, 0.94f, false, 0.32f, 0.55f),
    OTHER("其他", 280, 0.94f, true, 0.34f, 0.55f);

    companion object {
        fun current(): BackVendor {
            val manufacturer = (Build.MANUFACTURER ?: "").lowercase()
            val brand = (Build.BRAND ?: "").lowercase()
            val model = (Build.MODEL ?: "").lowercase()
            val tags = "$manufacturer $brand $model"
            return when {
                listOf("xiaomi", "redmi", "poco", "mi ").any { it in tags } -> MIUI
                listOf("oppo", "realme", "oneplus").any { it in tags } -> COLOROS
                listOf("vivo", "iqoo").any { it in tags } -> ORIGINOS
                listOf("huawei", "honor").any { it in "$manufacturer $brand" } -> HARMONYOS
                listOf("samsung").any { it in tags } -> ONE_UI
                listOf("meizu").any { it in tags } -> FLYME
                listOf("google").any { it in tags } -> AOSP
                else -> OTHER
            }
        }
    }
}
