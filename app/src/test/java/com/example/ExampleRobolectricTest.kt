package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app name matches Haris Munazra`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Haris Munazra", appName)
    }

    @Test
    fun `main activity launches and navigates between Arena Debate and Vault`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("arena_custom_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("arena_begin_button").assertExists()

        composeTestRule.onNodeWithTag("nav_debate").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("debate_input_field").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_vault").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vault_search_input").assertIsDisplayed()
    }
}
