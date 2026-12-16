package org.imdtv.iptvtv.data.source

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoatAddonPresetsTest {
    @Test fun publicPresetsHaveNoPrivatePenguCredential() {
        assertEquals(2, GOAT_CATALOG_PRESETS.size)
        assertEquals(CINEMETA, GOAT_CATALOG_PRESETS.first())
        assertTrue(GOAT_CATALOG_PRESETS.all { it.startsWith("https://") && it.endsWith("/manifest.json") })
        assertTrue(GOAT_CATALOG_PRESETS.none { it.contains("pengu.uk") || it.contains("auth_token") })
    }

    @Test fun acceptsOnlyHttpsPenguHost() {
        val example = "https://pengu.uk/example/manifest.json"
        assertEquals(example, penguManifest(example))
        assertNull(penguManifest("http://pengu.uk/example/manifest.json"))
        assertNull(penguManifest("https://pengu.uk.example.com/example/manifest.json"))
        assertNull(penguManifest("https://example.com/pengu.uk/manifest.json"))
    }
}
