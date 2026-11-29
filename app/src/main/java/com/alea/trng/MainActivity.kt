package com.alea.trng

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.Modifier
import com.alea.trng.core.TrngEngine
import com.alea.trng.data.AppStorage
import com.alea.trng.data.HapticsHelper
import com.alea.trng.hardware.EntropyHardwareManager
import com.alea.trng.ui.AleaApp
import com.alea.trng.ui.theme.AleaTheme

class MainActivity : ComponentActivity() {

    private lateinit var storage: AppStorage
    private lateinit var trngEngine: TrngEngine
    private lateinit var hardwareManager: EntropyHardwareManager
    private lateinit var hapticsHelper: HapticsHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        storage = AppStorage(applicationContext)
        val initialConfig = storage.loadEntropyConfig()
        trngEngine = TrngEngine(initialConfig)
        hardwareManager = EntropyHardwareManager(applicationContext, trngEngine)
        hapticsHelper = HapticsHelper(applicationContext) { storage.hapticsEnabled.value }

        lifecycle.addObserver(hardwareManager)

        setContent {
            AleaTheme {
                Box(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
                    AleaApp(
                        trng = trngEngine,
                        storage = storage,
                        hardwareManager = hardwareManager,
                        haptics = hapticsHelper
                    )
                }
            }
        }
    }
}
