package org.imdtv.iptvtv.data.settings

import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class GoatDefaultsTest {
    private val interval = intPreferencesKey("playlist_update_hours")
    private val colour = stringPreferencesKey("theme_colour")
    private val unrelated = stringPreferencesKey("unrelated")

    @Test fun newDefaultsAndFallback() {
        val defaults = AppSettings()
        assertEquals(6, defaults.playlistUpdateHours)
        assertEquals(ThemeColour.GRAPHITE, defaults.themeColour)
        assertEquals(6, defaults.copy(playlistUpdateHours = -1).clamped().playlistUpdateHours)
        assertEquals(12, defaults.epgUpdateIntervalHours)
    }

    @Test fun movesLegacyDefaultsOnce() = runBlocking {
        val old = preferencesOf(interval to 24, colour to "DEFAULT", unrelated to "keep")
        val migrated = GoatDefaultsMigration.migrate(old)
        assertEquals(6, migrated[interval])
        assertEquals("GRAPHITE", migrated[colour])
        assertEquals("keep", migrated[unrelated])
        assertFalse(GoatDefaultsMigration.shouldMigrate(migrated))
    }

    @Test fun preservesCustomChoices() = runBlocking {
        val old = preferencesOf(interval to 48, colour to "PURPLE")
        val migrated = GoatDefaultsMigration.migrate(old)
        assertEquals(48, migrated[interval])
        assertEquals("PURPLE", migrated[colour])
    }
}
