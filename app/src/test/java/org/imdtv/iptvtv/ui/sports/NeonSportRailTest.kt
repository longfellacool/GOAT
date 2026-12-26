package org.imdtv.iptvtv.ui.sports

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.imdtv.iptvtv.data.sports.Sport
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NeonSportRailTest {
    @get:Rule val rule = createComposeRule()

    @Test fun quickTileUpdatesExistingSportSelection() {
        val current = mutableStateOf(ALL_SPORTS)
        rule.setContent {
            NeonSportRail(setOf(Sport.HOCKEY.key, Sport.BASKETBALL.key), current.value) { current.value = it }
        }
        rule.onNodeWithText("NHL+").assertIsNotSelected().performClick()
        rule.runOnIdle { assertEquals(Sport.HOCKEY.key, current.value) }
        rule.onNodeWithText("NHL+").assertIsSelected()
        rule.onNodeWithText("NBA+").assertIsNotSelected()
    }
}
