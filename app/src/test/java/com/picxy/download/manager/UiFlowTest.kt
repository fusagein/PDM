package com.picxy.download.manager

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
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
    fun bottom_bar_switches_all_five_tabs() {
        compose.onNodeWithContentDescription("Downloads").performClick()
        compose.onAllNodesWithText("Downloads").onFirst().assertIsDisplayed()

        compose.onNodeWithContentDescription("Files").performClick()
        compose.onAllNodesWithText("Files").onFirst().assertIsDisplayed()

        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Categories").assertIsDisplayed()

        compose.onNodeWithContentDescription("Browser").performClick()
        compose.onNodeWithText("Any link you long-press can be sent straight to the download engine.").assertExists()

        compose.onNodeWithContentDescription("Home").performClick()
        compose.onNodeWithText("Paste or type a link").assertIsDisplayed()
    }

    @Test
    fun downloads_tab_shows_filters_and_add_sheet() {
        compose.onNodeWithContentDescription("Downloads").performClick()
        compose.onNodeWithText("Downloading").assertExists()
        compose.onNodeWithText("Completed").assertExists()
        compose.onNodeWithText("Scheduled").assertExists()

        compose.onNodeWithContentDescription("New download").performClick()
        compose.onNodeWithText("Start").assertIsDisplayed()
        compose.onNodeWithText("Paste a link to continue").assertIsDisplayed()
    }

    @Test
    fun files_tab_has_empty_state() {
        compose.onNodeWithContentDescription("Files").performClick()
        compose.onNodeWithText("No files yet").assertIsDisplayed()
    }

    @Test
    fun settings_shows_categories_and_opens_one() {
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Downloading").assertExists()
        compose.onNodeWithText("Notifications").assertExists()

        compose.onNodeWithText("Downloading").performClick()
        compose.onNodeWithText("Folder for files").assertExists()
        compose.onNodeWithText("Threads per download").assertExists()
    }

    @Test
    fun browser_opens_with_start_screen() {
        compose.onNodeWithContentDescription("Browser").performClick()
        compose.onNodeWithText("Any link you long-press can be sent straight to the download engine.").assertExists()
    }

    @Test
    fun search_toggles_on_downloads() {
        compose.onNodeWithContentDescription("Downloads").performClick()
        compose.onNodeWithContentDescription("Search").performClick()
        compose.onNodeWithText("Search name or URL").assertIsDisplayed()
    }

    @Test
    fun help_sheet_opens_from_home() {
        compose.onNodeWithContentDescription("Help").performClick()
        compose.onNodeWithText("How PDM works").assertIsDisplayed()
    }
}
