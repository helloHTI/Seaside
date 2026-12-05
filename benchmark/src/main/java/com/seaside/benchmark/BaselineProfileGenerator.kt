package com.seaside.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates app/src/main/baseline-prof.txt when run on a device:
 *   ./gradlew :benchmark:generateBaselineProfile
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generateProfile() {
        rule.collect(packageName = "com.seaside.showcase") {
            pressHome()
            startActivityAndWait()
            device.wait(Until.hasObject(By.pkg("com.seaside.showcase").depth(0)), 5_000)
            device.findObject(By.scrollable(true))?.setGestureMargin(device.displayWidth / 5)
            repeat(2) {
                device.findObject(By.scrollable(true))?.fling(Direction.DOWN)
                device.waitForIdle()
                device.findObject(By.scrollable(true))?.fling(Direction.UP)
                device.waitForIdle()
            }
        }
    }
}
