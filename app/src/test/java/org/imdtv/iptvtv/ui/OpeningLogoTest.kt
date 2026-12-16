package org.imdtv.iptvtv.ui

import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpeningLogoTest {
    @Test fun revealStartsHiddenAndEndsAtRest() {
        assertEquals(0f, openingFrame(0f).reveal, .001f)
        assertEquals(.88f, openingFrame(0f).scale, .001f)
        val settled = openingFrame(OPENING_MS.toFloat())
        assertEquals(1f, settled.reveal, .001f)
        assertEquals(1f, settled.scale, .001f)
        assertEquals(settled, openingFrame(10_000f))
        assertTrue(openingFrame(350f).reveal in 0f..1f)
    }

    @Test fun artworkFitsTelevisionAndPortraitWithoutStretching() {
        for (viewport in listOf(Size(1920f, 1080f), Size(720f, 1280f), Size(3840f, 2160f))) {
            val fitted = openingSize(viewport, 1200, 900)
            assertTrue(fitted.width <= viewport.width * .47f + .01f)
            assertTrue(fitted.height <= viewport.height * .63f + .01f)
            assertEquals(4f / 3f, fitted.width / fitted.height, .001f)
        }
    }
}
