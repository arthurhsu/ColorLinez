package com.resomi.tinygamez.colorlinez.ui.game

import android.annotation.SuppressLint
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.flow.Flow

/** Maps domain [HapticCue] values to API-24-safe Android [HapticFeedbackConstants]. */
object GameHaptics {
    @SuppressLint("InlinedApi")
    fun hapticConstantFor(
        cue: HapticCue,
        sdkInt: Int = Build.VERSION.SDK_INT,
    ): Int = when (cue) {
        HapticCue.SELECT -> HapticFeedbackConstants.CLOCK_TICK
        HapticCue.BLOCKED -> if (sdkInt >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        HapticCue.CLEAR,
        HapticCue.HIGH_SCORE,
        -> if (sdkInt >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
    }
}

/** Collects [hapticCues] and triggers platform haptic feedback while [isMuted] is false. */
@Composable
fun CollectGameHaptics(
    hapticCues: Flow<HapticCue>,
    isMuted: Boolean,
) {
    val currentView by rememberUpdatedState(LocalView.current)
    val currentIsMuted by rememberUpdatedState(isMuted)

    LaunchedEffect(hapticCues) {
        hapticCues.collect { cue ->
            if (!currentIsMuted) {
                currentView.performHapticFeedback(GameHaptics.hapticConstantFor(cue))
            }
        }
    }
}
