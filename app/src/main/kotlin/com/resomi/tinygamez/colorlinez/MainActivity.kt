package com.resomi.tinygamez.colorlinez

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.resomi.tinygamez.colorlinez.audio.SynthesizedSoundPlayer
import com.resomi.tinygamez.colorlinez.data.DataStoreGameStorage
import com.resomi.tinygamez.colorlinez.data.colorLinezDataStore
import com.resomi.tinygamez.colorlinez.ui.game.GameScreen
import com.resomi.tinygamez.colorlinez.ui.game.GameViewModel
import com.resomi.tinygamez.colorlinez.ui.game.HingeLayout
import com.resomi.tinygamez.colorlinez.ui.game.HingeOrientation
import com.resomi.tinygamez.colorlinez.ui.theme.ColorLinezTheme

class MainActivity : ComponentActivity() {
    private val gameViewModel: GameViewModel by viewModels {
        val appContext = applicationContext
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(GameViewModel::class.java)) {
                    "Unknown ViewModel class: ${modelClass.name}"
                }
                return GameViewModel(
                    storage = DataStoreGameStorage(appContext.colorLinezDataStore),
                    soundPlayer = SynthesizedSoundPlayer(),
                ) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val windowLayoutFlow = remember(this) {
                WindowInfoTracker.getOrCreate(this).windowLayoutInfo(this)
            }
            val windowLayoutInfo by windowLayoutFlow.collectAsStateWithLifecycle(initialValue = null)
            val density = LocalDensity.current
            val hingeLayout = remember(windowLayoutInfo, density) {
                windowLayoutInfo
                    ?.displayFeatures
                    ?.filterIsInstance<FoldingFeature>()
                    ?.firstOrNull { it.isSeparating || it.state == FoldingFeature.State.HALF_OPENED }
                    ?.toHingeLayout(density)
            }

            ColorLinezTheme {
                GameScreen(
                    viewModel = gameViewModel,
                    hingeLayout = hingeLayout,
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        gameViewModel.onAppBackgrounded()
    }
}

internal fun FoldingFeature.toHingeLayout(density: Density): HingeLayout = with(density) {
    when (orientation) {
        FoldingFeature.Orientation.VERTICAL -> HingeLayout(
            orientation = HingeOrientation.VERTICAL,
            startEdgeDp = bounds.left.toDp(),
            thicknessDp = bounds.width().toDp(),
        )

        FoldingFeature.Orientation.HORIZONTAL -> HingeLayout(
            orientation = HingeOrientation.HORIZONTAL,
            startEdgeDp = bounds.top.toDp(),
            thicknessDp = bounds.height().toDp(),
        )

        else -> HingeLayout(
            orientation = HingeOrientation.VERTICAL,
            startEdgeDp = bounds.left.toDp(),
            thicknessDp = bounds.width().toDp(),
        )
    }
}
