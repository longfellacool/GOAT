package org.imdtv.iptvtv.data.settings

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/** v1.1.4 restores the faded preview for Royal Neon once; alternate looks and unrelated settings are untouched. */
object GoatNeonFadeMigration : DataMigration<Preferences> {
    private val migrated = booleanPreferencesKey("goat_neon_fade_v114")
    private val theme = stringPreferencesKey("theme")
    private val colour = stringPreferencesKey("theme_colour")
    private val fade = booleanPreferencesKey("preview_fade")

    override suspend fun shouldMigrate(currentData: Preferences): Boolean = currentData[migrated] != true

    override suspend fun migrate(currentData: Preferences): Preferences = currentData.toMutablePreferences().apply {
        val glass = this[theme] == null || this[theme] == ThemeId.CELESTIAL_GLASS.name
        if (glass && this[colour] == ThemeColour.ROYAL_NEON.name) this[fade] = true
        this[migrated] = true
    }

    override suspend fun cleanUp() = Unit
}
