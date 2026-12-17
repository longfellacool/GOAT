package org.imdtv.iptvtv.data.source

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GoatAddonQrTest {
    @Test fun acceptsCompleteSecureManifestsWithoutDroppingTokens() {
        val link = "https://example.org/u/mock%2Ftoken/manifest.json?key=example"
        assertEquals(link, qrAddonManifest("  $link  "))
        assertEquals(link, qrAddonManifest(link.replace("https://", "stremio://")))
    }

    @Test fun rejectsInsecureAndIncompleteLinks() {
        for (bad in listOf("", "http://example.org/manifest.json", "https://example.org/configure",
            "https://user:pass@example.org/manifest.json", "https://example.org/manifest.json#fragment",
            "https://example.org/my token/manifest.json", "javascript:alert(1)")) {
            assertNull(qrAddonManifest(bad))
        }
    }
}
