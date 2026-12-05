package com.seaside.showcase.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

enum class HapticKind { Selection, Tick, LongPress, Reject }

/**
 * The single gate for every haptic in the app.
 *
 * Uses [Vibrator] directly instead of `View.performHapticFeedback`, because on
 * many ROMs (MIUI included) the platform haptic is silenced by the system
 * "touch feedback" switch, which made the in-app haptics feel dead. A short
 * one-shot vibration fires regardless of that setting.
 */
@Immutable
class Haptics(
    private val view: View,
    private val vibrator: Vibrator?,
    private val enabled: Boolean
) {
    private val supportsAmplitude: Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            runCatching { vibrator?.hasAmplitudeControl() == true }.getOrDefault(false)

    fun fire(kind: HapticKind) {
        if (!enabled) return
        val duration = when (kind) {
            HapticKind.Selection -> 12L
            HapticKind.Tick -> 8L
            HapticKind.LongPress -> 26L
            HapticKind.Reject -> 20L
        }
        val amplitude = when (kind) {
            HapticKind.Selection -> 110
            HapticKind.Tick -> 70
            HapticKind.LongPress -> 200
            HapticKind.Reject -> 160
        }
        val v = vibrator
        val fired = if (v != null) {
            runCatching {
                if (!v.hasVibrator()) return@runCatching false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = if (supportsAmplitude) {
                        VibrationEffect.createOneShot(duration, amplitude.coerceIn(1, 255))
                    } else {
                        VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE)
                    }
                    v.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(duration)
                }
                true
            }.getOrDefault(false)
        } else {
            false
        }
        if (!fired) {
            val constant = when (kind) {
                HapticKind.Selection -> HapticFeedbackConstants.KEYBOARD_TAP
                HapticKind.Tick -> HapticFeedbackConstants.CLOCK_TICK
                HapticKind.LongPress -> HapticFeedbackConstants.LONG_PRESS
                HapticKind.Reject -> HapticFeedbackConstants.CLOCK_TICK
            }
            runCatching { view.performHapticFeedback(constant) }
        }
    }
}

val LocalHaptics = staticCompositionLocalOf<Haptics?> { null }

@Composable
fun rememberHaptics(enabled: Boolean): Haptics {
    val view = LocalView.current
    val context = LocalContext.current
    return remember(view, context, enabled) {
        val vibrator: Vibrator? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        Haptics(view, vibrator, enabled)
    }
}
