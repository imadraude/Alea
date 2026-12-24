package com.alea.trng.hardware

import android.content.Context
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.alea.trng.core.EntropyConfig
import com.alea.trng.core.TrngEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SourceRunState {
    IDLE,
    STARTING,
    ACTIVE,
    ERROR
}

data class HardwareStatus(
    val sensorsActive: Boolean = false,
    val micActive: Boolean = false,
    val cameraActive: Boolean = false,
    val micState: SourceRunState = SourceRunState.IDLE,
    val cameraState: SourceRunState = SourceRunState.IDLE,
    val micError: String? = null,
    val cameraError: String? = null
)

class EntropyHardwareManager(
    context: Context,
    private val trngEngine: TrngEngine,
    private val onConfigReverted: (EntropyConfig) -> Unit = {}
) : DefaultLifecycleObserver {

    val sensorCollector = SensorEntropyCollector(context, trngEngine)
    val audioCollector = AudioEntropyCollector(context, trngEngine) { refreshStatus() }
    val cameraCollector = CameraEntropyCollector(context, trngEngine) { refreshStatus() }

    private var foreground = false

    private val _status = MutableStateFlow(HardwareStatus())
    val status: StateFlow<HardwareStatus> = _status.asStateFlow()

    fun applyConfig(config: EntropyConfig) {
        trngEngine.updateConfig(config)
        if (foreground) {
            syncCollectors(config)
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        foreground = true
        syncCollectors(trngEngine.config.value)
    }

    override fun onStop(owner: LifecycleOwner) {
        foreground = false
        stopAll()
    }

    fun refreshStatus() {
        _status.value = HardwareStatus(
            sensorsActive = sensorCollector.isRunning,
            micActive = audioCollector.isRunning,
            cameraActive = cameraCollector.isRunning,
            micState = audioCollector.runState,
            cameraState = cameraCollector.runState,
            micError = audioCollector.lastError,
            cameraError = cameraCollector.lastError
        )
    }

    private fun syncCollectors(config: EntropyConfig) {
        if (config.useSensors) sensorCollector.start() else sensorCollector.stop()

        var nextConfig = config
        var reverted = false

        if (config.useMicrophone) {
            val ok = audioCollector.start()
            if (!ok && !audioCollector.hasPermission()) {
                nextConfig = nextConfig.copy(useMicrophone = false)
                reverted = true
            }
        } else {
            audioCollector.stop()
        }

        if (config.useCamera) {
            val ok = cameraCollector.start()
            if (!ok && !cameraCollector.hasPermission()) {
                nextConfig = nextConfig.copy(useCamera = false)
                reverted = true
            }
        } else {
            cameraCollector.stop()
        }

        if (reverted) {
            trngEngine.updateConfig(nextConfig)
            onConfigReverted(nextConfig)
        }
        refreshStatus()
    }

    private fun stopAll() {
        sensorCollector.stop()
        audioCollector.stop()
        cameraCollector.stop()
        refreshStatus()
    }
}
