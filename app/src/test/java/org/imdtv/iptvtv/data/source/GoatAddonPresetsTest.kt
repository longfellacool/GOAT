package org.imdtv.iptvtv.data.source

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer

class GoatAddonPresetsTest {
    @Test fun publicPresetsHaveNoPrivateAddonCredential() {
        assertEquals(2, GOAT_CATALOG_PRESETS.size)
        assertEquals(CINEMETA, GOAT_CATALOG_PRESETS.first())
        assertTrue(GOAT_CATALOG_PRESETS.all { it.startsWith("https://") && it.endsWith("/manifest.json") })
        assertTrue(GOAT_CATALOG_PRESETS.none { it.contains("pengu.uk") || it.contains("hd.plavio.site") || it.contains("auth_token") })
    }

    @Test fun penguPresetAcceptsOnlyConfiguredSecureManifest() {
        val sample = "https://pengu.uk/%7B%22auth_token%22%3A%22example-only%22%7D/manifest.json"
        assertEquals(sample, penguAddonManifest("  $sample  "))
        assertEquals(sample, penguAddonManifest(sample.replace("https://", "stremio://")))
        listOf(
            "", "https://pengu.uk/manifest.json", "https://pengu.uk/configure",
            sample.replace("https://", "http://"),
            sample.replace("pengu.uk", "pengu.uk.example.org"),
            sample.replace("pengu.uk", "other.example"),
            sample.replace("pengu.uk", "pengu.uk:8443"),
            sample.replace("pengu.uk", "user:pass@pengu.uk"),
            sample.replace("example-only", ""),
            sample.replace("auth_token", "other"),
            sample.replace("%22example-only%22", "42"),
            "$sample#fragment", "$sample?token=example",
        ).forEach { assertNull(penguAddonManifest(it)) }
    }
    @Test fun importsOnlyConfiguredPenguFromAccountCollection() = runTest {
        val sample = "https://pengu.uk/%7B%22auth_token%22%3A%22example-only%22%7D/manifest.json"
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("""{"result":{"addons":[
                {"transportUrl":"https://other.example/manifest.json"},
                {"transportUrl":"https://pengu.uk/manifest.json"},
                {"transportUrl":"${sample.replace("pengu.uk", "pengu.uk.example.org")}"},
                {"transportUrl":"$sample"}
            ]}}"""))
            val auth = StremioAuth(OkHttpClient(), Json, server.url("/").toString().trimEnd('/'))
            assertEquals(sample, auth.accountPenguManifest("test-account-key"))
            val request = server.takeRequest()
            assertEquals("/api/addonCollectionGet", request.path)
            assertTrue(request.body.readUtf8().contains("test-account-key"))
            server.enqueue(MockResponse().setBody("""{"result":{"addons":[{"transportUrl":"https://pengu.uk/manifest.json"}]}}"""))
            assertNull(auth.accountPenguManifest("test-account-key"))
        }
    }

    @Test fun urlBasedAddonsAreNotAccountCredentials() = runTest {
        val auth = StremioAuth(OkHttpClient(), Json)
        assertTrue(runCatching { auth.accountPenguManifest(STREMIO_ADDONS + CINEMETA) }.isFailure)
    }

}
