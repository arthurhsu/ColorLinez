package com.resomi.tinygamez.colorlinez

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import com.resomi.tinygamez.colorlinez.ui.game.BoardTestTags
import com.resomi.tinygamez.colorlinez.ui.game.HudTestTags
import org.junit.Rule
import org.junit.Test

class MainActivitySmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launchRendersBoardAndHudControls() {
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule
                .onAllNodesWithTag(BoardTestTags.BOARD_SURFACE)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule.onNodeWithTag(BoardTestTags.BOARD_SURFACE).assertIsDisplayed()
        composeRule.onNodeWithTag(HudTestTags.SCORE).assertIsDisplayed()
        composeRule.onNodeWithTag(HudTestTags.BEST).assertIsDisplayed()
        composeRule.onNodeWithTag(HudTestTags.NEXT).assertIsDisplayed()
        composeRule.onNodeWithTag(HudTestTags.BTN_MUTE).assertIsDisplayed()
        composeRule.onNodeWithTag(HudTestTags.BTN_RULES).assertIsDisplayed()
        composeRule.onNodeWithTag(HudTestTags.BTN_RESTART).assertIsDisplayed()
    }
}
