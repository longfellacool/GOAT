package org.imdtv.iptvtv.data.settings

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/** Promote the previous default Glass guide to Royal Neon once; retain custom themes and preferences. */
object GoatNeonMigration : DataMigration<Preferences> {
    private val migrated = booleanPreferencesKey("goat_neon_v113")
    private val theme = stringPreferencesKey("theme")
    private val colour = stringPreferencesKey("theme_colour")
    private val rail = booleanPreferencesKey("rail_docked")
    private val fade = booleanPreferencesKey("preview_fade")
    private val display = stringPreferencesKey("guide_display")

    override suspend fun shouldMigrate(currentData: Preferences): Boolean = currentData[migrated] != true

    override suspend fun migrate(currentData: Preferences): Preferences = currentData.toMutablePreferences().apply {
        val glass = this[theme] == null || this[theme] == ThemeId.CELESTIAL_GLASS.name
        if (glass && (this[colour] == null || this[colour] == ThemeColour.GRAPHITE.name)) {
            this[colour] = ThemeColour.ROYAL_NEON.name
            if (this[rail] != true && this[fade] != false &&
                (this[display] == null || this[display] == GuideChannelDisplay.NAME.name)) {
                this[rail] = true
                this[fade] = false
                this[display] = GuideChannelDisplay.LOGO.name
            }
        } else {
            // A previously selected alternate look keeps its old implicit layout defaults.
            if (this[rail] == null) this[rail] = false
            if (this[fade] == null) this[fade] = true
            if (this[display] == null && this[booleanPreferencesKey("guide_logos")] != true) this[display] = GuideChannelDisplay.NAME.name
        }
        this[migrated] = true
    }

    override suspend fun cleanUp() = Unit
}
