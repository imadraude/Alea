package com.alea.trng.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.alea.trng.core.EntropySource
import com.alea.trng.core.TrngEngine
import kotlin.math.sqrt

class SensorEntropyCollector(
    context: Context,
    private val trngEngine: TrngEngine
) : SensorEventListener {

    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val batch = ByteArray(32)
    private var batchIndex = 0
    private var lastTimestamp = 0L
    private var prevMagnitude = 0f

    @Volatile
    var isRunning: Boolean = false
        private set

    fun start(): Boolean {
        if (isRunning) return true
        val types = listOf(
            Sensor.TYPE_ACCELEROMETER,
            Sensor.TYPE_GYROSCOPE,
            Sensor.TYPE_MAGNETIC_FIELD
        )
        var registeredAny = false
        for (type in types) {
            val sensor = sensorManager.getDefaultSensor(type)
            if (sensor != null) {
                val ok = sensorManager.registerListener(
                    this,
                    sensor,
                    SensorManager.SENSOR_DELAY_GAME
                )
                if (ok) registeredAny = true
            }
        }
        isRunning = registeredAny
        return registeredAny
    }

    fun stop() {
        if (!isRunning) return
        sensorManager.unregisterListener(this)
        isRunning = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!isRunning) return
        val values = event.values
        val dt = event.timestamp - lastTimestamp
        lastTimestamp = event.timestamp

        var magSq = 0f
        for (v in values) {
            magSq += v * v
            val bits = v.toRawBits()
            appendByte((bits and 0xFF).toByte())
            appendByte(((bits ushr 8) and 0xFF).toByte())
        }
        appendByte((dt and 0xFFL).toByte())
        appendByte(((dt ushr 8) and 0xFFL).toByte())

        val mag = sqrt(magSq)
        val delta = ((mag - prevMagnitude) * 6f).coerceIn(-1f, 1f)
        prevMagnitude = mag

        if (batchIndex >= batch.size) {
            val copy = batch.copyOf()
            batchIndex = 0
            trngEngine.feedPhysicalEntropy(
                source = EntropySource.SENSORS,
                rawBytes = copy,
                waveformSamples = floatArrayOf(delta)
            )
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun appendByte(b: Byte) {
        if (batchIndex < batch.size) {
            batch[batchIndex++] = b
        }
    }
}
