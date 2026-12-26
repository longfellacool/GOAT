package org.imdtv.iptvtv.ui.sports

import org.imdtv.iptvtv.data.db.ChannelEntity
import org.imdtv.iptvtv.data.repo.GuideProgramme
import org.imdtv.iptvtv.data.sports.WatchEvidence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BestGuidePreviewTest {
    private fun feed(id: Long, name: String, start: Long, stop: Long, evidence: WatchEvidence = WatchEvidence.GUIDE) =
        OnTv(ChannelEntity(id = id, providerId = 1, categoryId = null, remoteId = id.toString(), name = name,
            logo = null, number = null, tvgId = null, streamUrl = "https://example.invalid/$id"),
            GuideProgramme("Game", null, null, start, stop), evidence, gameStart = 0)

    @Test fun onAirGuideMatchBeatsUpcomingMatch() {
        val upcoming = feed(1, "NFL 1", 150, 250)
        val live = feed(2, "NFL 2", 50, 140)
        assertEquals(live, bestGuidePreview(listOf(upcoming, live), 100))
        assertEquals(upcoming, bestGuidePreview(listOf(upcoming), 100))
    }

    @Test fun unconfirmedAndRadioNeverAutoplay() {
        val named = feed(1, "NFL teams", 50, 150, WatchEvidence.EVENT_NAME)
        val radio = feed(2, "NFL Radio", 50, 150)
        assertNull(bestGuidePreview(listOf(named, radio), 100))
    }
}
