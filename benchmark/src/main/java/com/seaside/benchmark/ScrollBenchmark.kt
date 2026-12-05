package com.seaside.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Ten flings down the card list, reporting per-frame timings. */
@RunWith(AndroidJUnit4::class)
class ScrollBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun scrollList() = rule.measureRepeated(
        packageName = "com.seaside.showcase",
        metrics = listOf(FrameTimingMetric()),
        iterations = 10,
        compilationMode = CompilationMode.Partial(),
        setupBlock = {
            pressHome()
            startActivityAndWait()
            device.wait(Until.hasObject(By.pkg("com.seaside.showcase").depth(0)), 5_000)
        }
    ) {
        device.findObject(By.scrollable(true))?.apply {
            setGestureMargin(device.displayWidth / 5)
            fling(Direction.DOWN)
        }
        device.waitForIdle()
    }
}
