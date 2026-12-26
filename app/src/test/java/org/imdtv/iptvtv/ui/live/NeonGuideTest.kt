package org.imdtv.iptvtv.ui.live

import androidx.compose.ui.graphics.Color
import org.imdtv.iptvtv.data.settings.ThemeId
import org.imdtv.iptvtv.ui.theme.colorsOf
import org.junit.Assert.*
import org.junit.Test

class NeonGuideTest {
    @Test fun channelColoursAreStable() {
        assertEquals(Color(0xFFFF315D), neonChannelAccent("US: ESPN HD"))
        assertEquals(Color(0xFF398CFF), neonChannelAccent("FOX Sports"))
        assertEquals(Color(0xFFFFCA48), neonChannelAccent("NBC"))
        assertEquals(Color(0xFFD14FFF), neonChannelAccent("TNT"))
        assertEquals(neonChannelAccent("Local station"), neonChannelAccent("LOCAL STATION"))
    }
    @Test fun royalChromeUsesOnlyRoyalGlassPreset() {
        val royal = org.imdtv.iptvtv.data.settings.ThemeColour.ROYAL_NEON
        assertTrue(royalNeonEnabled(ThemeId.CELESTIAL_GLASS, royal))
        assertFalse(royalNeonEnabled(ThemeId.CELESTIAL_Q, royal))
        assertFalse(royalNeonEnabled(ThemeId.CELESTIAL_GLASS, org.imdtv.iptvtv.data.settings.ThemeColour.PURPLE))
        val palette = neonColors(colorsOf(ThemeId.CELESTIAL_GLASS, royal))
        assertEquals(Color(0xFF03071A), palette.bg.first())
        assertEquals(NeonFocus, palette.focus)
    }

    @Test fun newGuideDoesNotChangeOtherGridStyles() {
        assertTrue(NEON_GRID.neon)
        assertFalse(GLASS_GRID.neon)
        assertFalse(LIQUID_GRID.neon)
        assertFalse(PLUS_GRID.neon)
        assertFalse(NEON_GRID.focusedProgramme == GLASS_GRID.focusedProgramme)
        assertEquals(NeonFocus, neonColors(colorsOf(ThemeId.CELESTIAL_GLASS)).focus)
    }
}
