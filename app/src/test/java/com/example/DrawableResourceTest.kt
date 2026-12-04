package com.example

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.onboarding.OnboardingScreen
import com.example.ui.theme.VanRakshakTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DrawableResourceTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `raster drawable resources have valid headers and decode to bitmaps`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resources = context.resources

        val jpegDrawables = listOf(
            R.drawable.img_forest_command_hero,
            R.drawable.img_wildlife_corridor,
            R.drawable.img_app_icon_fg
        )

        jpegDrawables.forEach { resId ->
            resources.openRawResource(resId).use { stream ->
                val header = ByteArray(3)
                assertEquals(3, stream.read(header))
                assertEquals(0xFF.toByte(), header[0])
                assertEquals(0xD8.toByte(), header[1])
                assertEquals(0xFF.toByte(), header[2])
            }
            val bitmap = BitmapFactory.decodeResource(resources, resId)
            assertNotNull("Expected bitmap to decode for resId=$resId", bitmap)
            assertTrue(bitmap.width > 0 && bitmap.height > 0)
        }
    }

    @Test
    fun `onboarding renders hero and wildlife drawables without resource resolution error`() {
        var finished = false
        composeRule.setContent {
            VanRakshakTheme {
                OnboardingScreen(onFinishOnboarding = { finished = true })
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Protected forest canopy at sunrise")
            .assertIsDisplayed()

        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Forest guardian along river wildlife corridor")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_get_started_button").performClick()
        composeRule.waitForIdle()
        assertTrue(finished)
    }
}
