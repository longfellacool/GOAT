package org.imdtv.iptvtv.data.settings

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/** Apply the refreshed defaults once to installs that retained the previous defaults.
 * Other saved choices and all unrelated settings are unchanged. After this migration,
 * users can freely select 24 hours or the original theme colour again.
 */
object GoatDefaultsMigration : DataMigration<Preferences> {
    private val migrated = booleanPreferencesKey("goat_defaults_v103")
    private val interval = intPreferencesKey("playlist_update_hours")
    private val colour = stringPreferencesKey("theme_colour")

    override suspend fun shouldMigrate(currentData: Preferences): Boolean = currentData[migrated] != true

    override suspend fun migrate(currentData: Preferences): Preferences = currentData.toMutablePreferences().apply {
        if (this[interval] == null || this[interval] == 24) this[interval] = DEFAULT_PLAYLIST_UPDATE_HOURS
        if (this[colour] == null || this[colour] == ThemeColour.DEFAULT.name) this[colour] = ThemeColour.GRAPHITE.name
        this[migrated] = true
    }

    override suspend fun cleanUp() = Unit
}
