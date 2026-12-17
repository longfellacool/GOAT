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
        assertTrue(GOAT_CATALOG_PRESETS.none { it.contains("pengu.uk") || it.contains("hd.plavio.site") || it.contains("auth_token") })
    }

    @Test fun acceptsOnlyHttpsPenguHost() {
        val example = "https://pengu.uk/example/manifest.json"
        assertEquals(example, penguManifest(example))
        assertNull(penguManifest("http://pengu.uk/example/manifest.json"))
        assertNull(penguManifest("https://pengu.uk.example.com/example/manifest.json"))
        assertNull(penguManifest("https://example.com/pengu.uk/manifest.json"))
    }

    @Test fun acceptsOnlyHttpsPlavioHost() {
        val example = "https://hd.plavio.site/u/example/manifest.json"
        assertEquals(example, plavioManifest(example))
        assertNull(plavioManifest("http://hd.plavio.site/u/example/manifest.json"))
        assertNull(plavioManifest("https://hd.plavio.site.example.com/u/example/manifest.json"))
        assertNull(plavioManifest("https://user@hd.plavio.site/u/example/manifest.json"))
    }
}
