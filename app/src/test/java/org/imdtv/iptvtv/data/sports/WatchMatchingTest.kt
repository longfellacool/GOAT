package org.imdtv.iptvtv.data.sports

import org.junit.Assert.*
import org.junit.Test

class WatchMatchingTest {
    private fun side(id: String, n: String, short: String, abbr: String) = Side(id, n, short, abbr, null, null)
    private val nfl = Game("1", League(Sport.AMERICAN_FOOTBALL, "nfl", "NFL"), "NFL", null, 1_000L, GameState.IN, "",
        side("1", "Kansas City Chiefs", "Chiefs", "KC"), side("2", "Denver Broncos", "Broncos", "DEN"), listOf("ESPN", "FOX"))
    private val nba = Game("2", League(Sport.BASKETBALL, "nba", "NBA"), "NBA", null, 1_000L, GameState.IN, "",
        side("3", "Los Angeles Lakers", "Lakers", "LAL"), side("4", "Boston Celtics", "Celtics", "BOS"), listOf("ESPN+"))
    @Test fun leagueGroupsRankAboveGeneralSports() {
        assertEquals(0, sportsCategoryRank("US | NFL Sunday Ticket", nfl))
        assertEquals(0, sportsCategoryRank("NBA League Pass", nba))
        assertNull(sportsCategoryRank("NBA League Pass", nfl))
        assertNull(sportsCategoryRank("WNBA", nba))
        assertNull(sportsCategoryRank("NCAA Football", nfl))
        assertNull(sportsCategoryRank("USA | News", nba))
    }
    @Test fun leagueAbbreviationsNeedContextAndBothTeams() {
        assertTrue(specificGameTitle("NFL 04 | KC @ DEN", nfl, 0))
        assertTrue(specificGameTitle("LAL vs BOS", nba, 0))
        assertFalse(specificGameTitle("LAL vs BOS", nba, null))
        assertFalse(specificGameTitle("NFL 04 | KC @ BUF", nfl, 0))
        assertFalse(specificGameTitle("NBA League Pass 03", nba, 0))
    }
    @Test fun currentGuideMustNameTheMatchNotARecapOrDifferentGame() {
        assertTrue(guideNamesGame("Kansas City Chiefs vs Denver Broncos", null, nfl, null))
        assertTrue(guideNamesGame("NFL Football", "Chiefs at Broncos", nfl, 0))
        assertFalse(guideNamesGame("NFL Football", null, nfl, 0))
        assertFalse(guideNamesGame("Chiefs vs Broncos Highlights", null, nfl, 0))
        assertFalse(guideNamesGame("Chiefs vs Bills", "Chiefs vs Broncos", nfl, 0))
        assertFalse(guideNamesGame("SportsCenter", "Chiefs vs Broncos", nfl, 0))
    }
    @Test fun broadcastersAreExactAndPreservePlus() {
        assertTrue(isListedBroadcaster("US: ESPN HD", nfl.broadcasts))
        assertFalse(isListedBroadcaster("ESPN2 HD", nfl.broadcasts))
        assertFalse(isListedBroadcaster("ESPN+ HD", nfl.broadcasts))
        assertTrue(isListedBroadcaster("ESPN+ HD", nba.broadcasts))
        assertFalse(isListedBroadcaster("ESPN HD", nba.broadcasts))
    }
}
