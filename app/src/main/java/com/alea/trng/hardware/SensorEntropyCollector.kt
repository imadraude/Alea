package com.alea.trng.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.alea.trng.core.EntropySource
import com.alea.trng.core.TrngEngine
import kotlin.math.sqrt
import kotlin.math.tanh

class SensorEntropyCollector(
    context: Context,
    private val trngEngine: TrngEngine
) : SensorEventListener {

    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val batch = ByteArray(32)
    private var batchIndex = 0
    private var lastTimestamp = 0L
    private val prevMagBySensor = HashMap<Int, Float>(4)
    private val waveBatch = FloatArray(4)
    private var waveIdx = 0

    @Volatile
    var isRunning: Boolean = false
        private set

    fun start(): Boolean {
        if (isRunning) return true
        prevMagBySensor.clear()
        waveIdx = 0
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
        prevMagBySensor.clear()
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

        // Maintain independent baseline per sensor type so switching between
        // accelerometer (~9.8 m/s²), gyroscope (~0 rad/s) and magnetometer (~45 µT)
        // never creates artificial square-wave jumps on the oscilloscope.
        val sensorType = event.sensor.type
        val mag = sqrt(magSq)
        val prev = prevMagBySensor.put(sensorType, mag)
        val normalizedSample = if (prev == null) {
            0f
        } else {
            val gain = when (sensorType) {
                Sensor.TYPE_ACCELEROMETER -> 12.0
                Sensor.TYPE_GYROSCOPE -> 36.0
                Sensor.TYPE_MAGNETIC_FIELD -> 2.4
                else -> 6.0
            }
            tanh((mag - prev).toDouble() * gain).toFloat()
        }
        if (waveIdx < waveBatch.size) {
            waveBatch[waveIdx++] = normalizedSample
        }

        if (batchIndex >= batch.size) {
            val copy = batch.copyOf()
            val samples = if (waveIdx > 0) waveBatch.copyOf(waveIdx) else floatArrayOf(normalizedSample)
            batchIndex = 0
            waveIdx = 0
            trngEngine.feedPhysicalEntropy(
                source = EntropySource.SENSORS,
                rawBytes = copy,
                waveformSamples = samples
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
