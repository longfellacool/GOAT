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
        assertEquals(ThemeColour.ROYAL_NEON, defaults.themeColour)
        assertEquals(true, defaults.previewFade)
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

    @Test fun promotesDefaultGuideOnlyOnce() = runBlocking {
        val old = preferencesOf(colour to "GRAPHITE", unrelated to "keep")
        val migrated = GoatNeonMigration.migrate(old)
        assertEquals("ROYAL_NEON", migrated[colour])
        assertEquals("LOGO", migrated[stringPreferencesKey("guide_display")])
        assertEquals(true, migrated[androidx.datastore.preferences.core.booleanPreferencesKey("rail_docked")])
        assertEquals(false, migrated[androidx.datastore.preferences.core.booleanPreferencesKey("preview_fade")])
        assertEquals("keep", migrated[unrelated])
        assertFalse(GoatNeonMigration.shouldMigrate(migrated))
        assertEquals("PURPLE", GoatNeonMigration.migrate(preferencesOf(colour to "PURPLE"))[colour])
    }

    @Test fun restoresRoyalNeonFadeWithoutChangingOtherSettings() = runBlocking {
        val fade = androidx.datastore.preferences.core.booleanPreferencesKey("preview_fade")
        val theme = stringPreferencesKey("theme")
        val old = preferencesOf(colour to "ROYAL_NEON", theme to "CELESTIAL_GLASS", fade to false, unrelated to "keep")
        val migrated = GoatNeonFadeMigration.migrate(old)
        assertEquals(true, migrated[fade])
        assertEquals("keep", migrated[unrelated])
        assertFalse(GoatNeonFadeMigration.shouldMigrate(migrated))
        val other = preferencesOf(colour to "PURPLE", fade to false)
        assertEquals(false, GoatNeonFadeMigration.migrate(other)[fade])
        val alternate = preferencesOf(colour to "ROYAL_NEON", theme to "CELESTIAL_Q", fade to false)
        assertEquals(false, GoatNeonFadeMigration.migrate(alternate)[fade])
        val fresh = GoatNeonFadeMigration.migrate(GoatNeonMigration.migrate(GoatDefaultsMigration.migrate(preferencesOf())))
        assertEquals(true, fresh[fade])
    }

    @Test fun preservesCustomChoices() = runBlocking {
        val old = preferencesOf(interval to 48, colour to "PURPLE")
        val migrated = GoatDefaultsMigration.migrate(old)
        assertEquals(48, migrated[interval])
        assertEquals("PURPLE", migrated[colour])
    }
}
