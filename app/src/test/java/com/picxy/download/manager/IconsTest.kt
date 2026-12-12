package com.picxy.download.manager

import com.picxy.download.manager.ui.PdmIcons
import org.junit.Assert.assertNotNull
import org.junit.Test

/** Every icon is parsed at runtime, so a bad path string would crash the first frame. */
class IconsTest {

    @Test
    fun all_icons_parse() {
        val icons = listOf(
            PdmIcons.Add, PdmIcons.Close, PdmIcons.Play, PdmIcons.Pause,
            PdmIcons.Trash, PdmIcons.Share, PdmIcons.Check, PdmIcons.Tune,
            PdmIcons.Download, PdmIcons.Refresh, PdmIcons.Back, PdmIcons.Folder,
            PdmIcons.Clipboard, PdmIcons.Link, PdmIcons.Bolt, PdmIcons.Wifi,
            PdmIcons.Bell, PdmIcons.Info, PdmIcons.Alert
        )
        icons.forEach { assertNotNull(it) }
    }
}
