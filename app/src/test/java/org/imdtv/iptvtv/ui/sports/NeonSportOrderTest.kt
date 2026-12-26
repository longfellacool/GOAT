package org.imdtv.iptvtv.ui.sports

import org.imdtv.iptvtv.data.sports.Sport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NeonSportOrderTest {
    @Test fun preferredLeaguesThenAllThenRemainingSports() {
        val enabled = Sport.entries.map { it.key }.toSet()
        val tiles = neonSportOrder(enabled)
        assertEquals(listOf(Sport.AMERICAN_FOOTBALL, Sport.BASKETBALL, Sport.BASEBALL, Sport.HOCKEY,
            Sport.FOOTBALL, Sport.MMA, Sport.BOXING, Sport.F1, null), tiles.take(9))
        assertEquals(Sport.entries.toSet(), tiles.filterNotNull().toSet())
        assertEquals(Sport.entries.size + 1, tiles.size)
    }

    @Test fun respectsEnabledSportsAndAlwaysProvidesAll() {
        assertEquals(listOf(Sport.HOCKEY, null, Sport.TENNIS), neonSportOrder(setOf(Sport.HOCKEY.key, Sport.TENNIS.key)))
        assertEquals(listOf<Sport?>(null), neonSportOrder(emptySet()))
        assertTrue(neonSportOrder(setOf(Sport.BOXING.key)).contains(Sport.BOXING))
    }
}
