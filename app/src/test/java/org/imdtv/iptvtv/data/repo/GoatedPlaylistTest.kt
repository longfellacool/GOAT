package org.imdtv.iptvtv.data.repo

import android.app.Application
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.imdtv.iptvtv.data.db.AppDatabase
import org.imdtv.iptvtv.data.db.ProviderType
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class GoatedPlaylistTest {
    @get:Rule val folder = TemporaryFolder()

    private fun withRepository(block: suspend (AppDatabase, ProviderRepository) -> Unit) = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Application>(), AppDatabase::class.java
        ).build()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val prefs = PreferenceDataStoreFactory.create(scope = scope) {
            folder.root.resolve("settings.preferences_pb")
        }
        val repo = ProviderRepository(db, CatalogueSync(db), { error("Registration must not make network requests") }, prefs)
        try {
            block(db, repo)
        } finally {
            scope.cancel()
            db.close()
        }
    }

    @Test fun freshInstallRegistersPlaylistAndGuideOnlyOnce() = withRepository { db, repo ->
        // Launch and catalogue worker may both register the preset at startup.
        coroutineScope {
            val a = async { repo.ensureGoatedPlaylist() }
            val b = async { repo.ensureGoatedPlaylist() }
            a.await()
            b.await()
        }
        val p = db.providerDao().all().single()
        assertEquals("GOATED", p.name)
        assertEquals(ProviderType.M3U, p.type)
        assertEquals(GoatedPlaylist.URL, p.url)
        assertNull(p.username)
        assertNull(p.password)
        assertNull(p.lastSync)
        assertEquals(p.id, repo.activeProviderId.first())
        assertEquals(listOf(GoatedPlaylist.EPG), db.epgDao().sources(p.id).map { it.url })
        repo.remove(p.id)
        repo.ensureGoatedPlaylist()
        assertTrue(db.providerDao().all().isEmpty())
    }

    @Test fun updateDoesNotReplaceExistingPlaylistSelection() = withRepository { db, repo ->
        val existing = GoatedPlaylist.provider().copy(name = "My existing playlist", url = "https://example.com/playlist.m3u")
        // Simulate an older install with an implicit selection instead of an explicit preference.
        val id = db.providerDao().insert(existing)
        repo.ensureGoatedPlaylist()
        assertEquals(2, db.providerDao().all().size)
        assertEquals(id, repo.activeProviderId.first())
        assertEquals(existing.copy(id = id), db.providerDao().get(id))
    }

    @Test fun existingCopyRetainsItsNameAndSettings() = withRepository { db, repo ->
        val existing = GoatedPlaylist.provider().copy(name = "My USA and Mexico channels", enabled = false)
        val id = repo.add(existing)
        repo.ensureGoatedPlaylist()
        assertEquals(existing.copy(id = id), db.providerDao().all().single())
    }
}
