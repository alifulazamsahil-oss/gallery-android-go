package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.example.model.TransparencyMode
import com.example.model.WatercolorPreset
import com.example.model.WatercolorThemeConfig
import com.example.ui.theme.buildWatercolorTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SwipeGestureAndMenuTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `horizontal left-to-right swipe triggers locked folder gate`() {
        var triggered = 0
        var lastProgress = 0f

        composeTestRule.setContent {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .testTag("swipe_surface")
                    .swipeToLockedFolder(
                        enabled = true,
                        triggerDistanceDp = 96f,
                        onProgressChange = { lastProgress = it },
                        onTriggered = { triggered++ }
                    )
            )
        }

        // Swipe left-to-right well past slop (14dp) + trigger (96dp)
        composeTestRule.onNodeWithTag("swipe_surface").performTouchInput {
            down(Offset(20f, 60f))
            moveTo(Offset(100f, 62f))
            moveTo(Offset(240f, 64f))
            moveTo(Offset(380f, 64f))
            up()
        }
        composeTestRule.waitForIdle()

        assertEquals("Expected left-to-right swipe to trigger once", 1, triggered)
        assertEquals("Expected progress to reset cleanly after release", 0f, lastProgress, 0.001f)
    }

    @Test
    fun `vertical scroll does not trigger locked folder gate`() {
        var triggered = 0

        composeTestRule.setContent {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .testTag("scroll_surface")
                    .swipeToLockedFolder(
                        enabled = true,
                        triggerDistanceDp = 96f,
                        onProgressChange = {},
                        onTriggered = { triggered++ }
                    )
            )
        }

        composeTestRule.onNodeWithTag("scroll_surface").performTouchInput {
            down(Offset(100f, 200f))
            moveTo(Offset(120f, 140f))
            moveTo(Offset(135f, 60f))
            up()
        }
        composeTestRule.waitForIdle()

        assertEquals("Vertical scroll must never trigger Locked Folder", 0, triggered)
    }

    @Test
    fun `short tap or slight drag does not trigger locked folder gate`() {
        var triggered = 0

        composeTestRule.setContent {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .testTag("nav_bar_surface")
                    .swipeToLockedFolder(
                        enabled = true,
                        triggerDistanceDp = 96f,
                        onProgressChange = {},
                        onTriggered = { triggered++ }
                    )
            )
        }

        composeTestRule.onNodeWithTag("nav_bar_surface").performTouchInput {
            down(Offset(100f, 40f))
            moveTo(Offset(108f, 41f))
            up()
        }
        composeTestRule.waitForIdle()

        assertEquals("Tab tap must never trigger Locked Folder", 0, triggered)
    }

    @Test
    fun `light and deep transparency modes maintain wcag aa contrast for all presets`() {
        val opacities = listOf(0.08f, 0.22f, 0.35f)
        for (mode in TransparencyMode.entries) {
            for (preset in WatercolorPreset.entries) {
                for (opacity in opacities) {
                    val tokens = buildWatercolorTokens(
                        WatercolorThemeConfig(
                            preset = preset,
                            primaryHue = preset.primaryHue,
                            accentHue = preset.accentHue,
                            washOpacity = opacity,
                            transparencyMode = mode
                        )
                    )
                    assertTrue(
                        "Expected WCAG AA >= 4.5:1 for $mode / $preset / $opacity, got ${tokens.contrastRatio}",
                        tokens.contrastRatio >= 4.5f
                    )
                }
            }
        }
    }
}
