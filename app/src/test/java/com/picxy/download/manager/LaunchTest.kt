package com.picxy.download.manager

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xxhdpi")
class LaunchTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun app_launches_on_the_dashboard() {
        compose.onNodeWithText("Paste or type a link").assertExists()
        compose.onNodeWithText("Active tasks").assertExists()
        compose.onNodeWithText("Throughput").assertExists()
    }
}
