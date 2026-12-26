package org.imdtv.iptvtv.data.sports

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PrimaryLeagueArtworkTest {
    @Test fun actualProviderLeagueMarks() {
        for (slug in listOf("nfl", "nba", "nhl", "ufc")) {
            val root = Json.parseToJsonElement(javaClass.getResource("/espn/scoreboard-$slug.json")!!.readText())
            assertEquals("https://a.espncdn.com/i/teamlogos/leagues/500/$slug.png", parseLeagueArtwork(root, slug))
        }
    }

    @Test fun logoAvailableWithoutScheduledGames() {
        val root = Json.parseToJsonElement("""{"leagues":[{"slug":"mlb","logos":[{"href":"https://a.espncdn.com/i/teamlogos/leagues/500/mlb.png"}]}],"events":[]}""")
        assertEquals("https://a.espncdn.com/i/teamlogos/leagues/500/mlb.png", parseLeagueArtwork(root, "mlb"))
        assertNull(parseLeagueArtwork(root, "nba"))
    }

    @Test fun noUntrustedOrMissingArtwork() {
        val root = Json.parseToJsonElement("""{"leagues":[{"slug":"nba","logos":[{"href":"http://a.espncdn.com/nba.png"},{"href":"https://a.espncdn.com.example.net/nba.png"}]}]}""")
        assertNull(parseLeagueArtwork(root, "nba"))
        assertNull(parseLeagueArtwork(Json.parseToJsonElement("{}"), "nfl"))
    }
}
