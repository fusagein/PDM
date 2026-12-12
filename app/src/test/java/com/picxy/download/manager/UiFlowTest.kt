package com.picxy.download.manager

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xxhdpi")
class UiFlowTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun empty_state_and_add_sheet_work() {
        compose.onNodeWithText("No active downloads").assertIsDisplayed()

        compose.onNodeWithContentDescription("New download").performClick()
        compose.onNodeWithText("Start download").assertIsDisplayed()
        compose.onNodeWithText("Paste a link to continue").assertIsDisplayed()
    }

    @Test
    fun settings_screen_opens() {
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Settings").assertIsDisplayed()
        compose.onNodeWithText("Simultaneous downloads").assertIsDisplayed()
        compose.onNodeWithText("Wi-Fi only").assertIsDisplayed()
    }

    @Test
    fun search_toggles() {
        compose.onNodeWithContentDescription("Search").performClick()
        compose.onNodeWithText("Search downloads").assertIsDisplayed()
    }
}
