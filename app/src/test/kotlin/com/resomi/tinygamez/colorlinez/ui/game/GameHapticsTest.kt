package com.resomi.tinygamez.colorlinez.ui.game

import android.os.Build
import android.view.HapticFeedbackConstants
import org.junit.Assert.assertEquals
import org.junit.Test

class GameHapticsTest {
    @Test
    fun api24To29UsesSafeFallbackConstants() {
        for (sdk in listOf(Build.VERSION_CODES.N, Build.VERSION_CODES.O, Build.VERSION_CODES.Q)) {
            assertEquals(
                HapticFeedbackConstants.CLOCK_TICK,
                GameHaptics.hapticConstantFor(HapticCue.SELECT, sdkInt = sdk),
            )
            assertEquals(
                HapticFeedbackConstants.LONG_PRESS,
                GameHaptics.hapticConstantFor(HapticCue.BLOCKED, sdkInt = sdk),
            )
            assertEquals(
                HapticFeedbackConstants.CONTEXT_CLICK,
                GameHaptics.hapticConstantFor(HapticCue.CLEAR, sdkInt = sdk),
            )
            assertEquals(
                HapticFeedbackConstants.CONTEXT_CLICK,
                GameHaptics.hapticConstantFor(HapticCue.HIGH_SCORE, sdkInt = sdk),
            )
        }
    }

    @Test
    fun api30AndAboveUsesConfirmAndRejectConstants() {
        for (sdk in listOf(Build.VERSION_CODES.R, Build.VERSION_CODES.TIRAMISU, 36)) {
            assertEquals(
                HapticFeedbackConstants.CLOCK_TICK,
                GameHaptics.hapticConstantFor(HapticCue.SELECT, sdkInt = sdk),
            )
            assertEquals(
                HapticFeedbackConstants.REJECT,
                GameHaptics.hapticConstantFor(HapticCue.BLOCKED, sdkInt = sdk),
            )
            assertEquals(
                HapticFeedbackConstants.CONFIRM,
                GameHaptics.hapticConstantFor(HapticCue.CLEAR, sdkInt = sdk),
            )
            assertEquals(
                HapticFeedbackConstants.CONFIRM,
                GameHaptics.hapticConstantFor(HapticCue.HIGH_SCORE, sdkInt = sdk),
            )
        }
    }
}
