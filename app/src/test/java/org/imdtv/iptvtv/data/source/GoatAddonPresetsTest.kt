package org.imdtv.iptvtv.data.source

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoatAddonPresetsTest {
    @Test fun publicPresetsHaveNoPrivateAddonCredential() {
        assertEquals(2, GOAT_CATALOG_PRESETS.size)
        assertEquals(CINEMETA, GOAT_CATALOG_PRESETS.first())
        assertTrue(GOAT_CATALOG_PRESETS.all { it.startsWith("https://") && it.endsWith("/manifest.json") })
        assertTrue(GOAT_CATALOG_PRESETS.none { it.contains("pengu.uk") || it.contains("hd.plavio.site") || it.contains("auth_token") })
    }
}
