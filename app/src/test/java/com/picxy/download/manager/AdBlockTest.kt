package com.picxy.download.manager

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.picxy.download.manager.browser.AdBlock
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [33])
class AdBlockTest {

    @Test
    fun bundled_blocklist_loads_and_matches_hosts() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AdBlock.load(context)

        assertTrue("blocklist did not load", AdBlock.isLoaded)
        assertTrue("expected tens of thousands of rules, got ${AdBlock.size}", AdBlock.size > 50_000)

        // Ad networks that appear in the merged hosts list.
        assertTrue(AdBlock.shouldBlock("https://doubleclick.net/ad.js"))
        assertTrue(AdBlock.shouldBlock("https://ads.doubleclick.net/pixel.gif"))
        assertTrue(AdBlock.shouldBlock("https://googleadservices.com/pagead/conversion.js"))

        // Subdomains are matched through their parent entry.
        assertTrue(AdBlock.shouldBlock("https://sub.ads.doubleclick.net/x"))

        // Ordinary sites must not be blocked.
        assertFalse(AdBlock.shouldBlock("https://github.com/fusagein/PDM"))
        assertFalse(AdBlock.shouldBlock("https://en.wikipedia.org/wiki/Download"))
    }
}
