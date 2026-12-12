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
        compose.onNodeWithText("Nothing in the queue").assertIsDisplayed()

        compose.onNodeWithContentDescription("New download").performClick()
        compose.onNodeWithText("Start").assertIsDisplayed()
        compose.onNodeWithText("Paste a link to continue").assertIsDisplayed()
        compose.onNodeWithText("New download").assertExists()
    }

    @Test
    fun bottom_bar_switches_tabs() {
        compose.onNodeWithContentDescription("Finished").performClick()
        compose.onNodeWithText("Nothing finished yet").assertIsDisplayed()

        compose.onNodeWithContentDescription("Queue").performClick()
        compose.onNodeWithText("Nothing in the queue").assertIsDisplayed()
    }

    @Test
    fun browser_opens_with_start_screen() {
        compose.onNodeWithContentDescription("Browser").performClick()
        compose.onNodeWithText("Any link you long-press can be sent straight to the download engine.").assertExists()
    }

    @Test
    fun settings_is_a_menu_of_categories_that_open() {
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Settings").assertIsDisplayed()
        compose.onNodeWithText("Downloading").assertExists()
        compose.onNodeWithText("Notifications").assertExists()
        compose.onNodeWithText("Automation").assertExists()
        compose.onNodeWithText("Scheduler").assertExists()
        compose.onNodeWithText("Browser").assertExists()
        compose.onNodeWithText("Data").assertExists()

        compose.onNodeWithText("Downloading").performClick()
        compose.onNodeWithText("Folder for files").assertExists()
        compose.onNodeWithText("Simultaneous downloads").assertExists()
        compose.onNodeWithText("Threads per download").assertExists()
    }

    @Test
    fun browser_settings_open() {
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Browser").performClick()
        compose.onNodeWithText("AdBlock").assertExists()
        compose.onNodeWithText("Desktop user agent").assertExists()
    }

    @Test
    fun help_sheet_opens() {
        compose.onNodeWithContentDescription("Help").performClick()
        compose.onNodeWithText("How PDM works").assertIsDisplayed()
    }

    @Test
    fun search_toggles() {
        compose.onNodeWithContentDescription("Search").performClick()
        compose.onNodeWithText("Search name or URL").assertIsDisplayed()
    }
}
