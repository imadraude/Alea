package com.alea.trng.core

enum class EntropySource(val labelUk: String) {
    SENSORS("Датчики"),
    MICROPHONE("Мікрофон"),
    CAMERA("Камера"),
    HARDWARE_OS("TRNG процесора")
}

data class EntropyConfig(
    val useSensors: Boolean = true,
    val useMicrophone: Boolean = false,
    val useCamera: Boolean = false,
    val useHardwareOsRng: Boolean = true,
    val useVonNeumann: Boolean = true
)

data class EntropyTelemetry(
    val totalRawBits: Long = 0L,
    val totalDebiasedBits: Long = 0L,
    val bitsPerSecond: Int = 0,
    val rawBitsPerSecond: Int = 0,
    val debiasedBitsPerSecond: Int = 0,
    val sensorBytes: Long = 0L,
    val micBytes: Long = 0L,
    val cameraBytes: Long = 0L,
    val recentRawBytes: ByteArray = ByteArray(0),
    val recentOutputBytes: ByteArray = ByteArray(0),
    val recentWaveform: FloatArray = FloatArray(64),
    val vonNeumannEfficiency: Double = 0.0
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is EntropyTelemetry) return false
        return totalRawBits == other.totalRawBits &&
            totalDebiasedBits == other.totalDebiasedBits &&
            bitsPerSecond == other.bitsPerSecond &&
            rawBitsPerSecond == other.rawBitsPerSecond &&
            debiasedBitsPerSecond == other.debiasedBitsPerSecond &&
            sensorBytes == other.sensorBytes &&
            micBytes == other.micBytes &&
            cameraBytes == other.cameraBytes &&
            vonNeumannEfficiency == other.vonNeumannEfficiency &&
            recentRawBytes.contentEquals(other.recentRawBytes) &&
            recentOutputBytes.contentEquals(other.recentOutputBytes) &&
            recentWaveform.contentEquals(other.recentWaveform)
    }

    override fun hashCode(): Int {
        var result = totalRawBits.hashCode()
        result = 31 * result + totalDebiasedBits.hashCode()
        result = 31 * result + bitsPerSecond
        result = 31 * result + rawBitsPerSecond
        result = 31 * result + debiasedBitsPerSecond
        result = 31 * result + sensorBytes.hashCode()
        result = 31 * result + micBytes.hashCode()
        result = 31 * result + cameraBytes.hashCode()
        result = 31 * result + recentRawBytes.contentHashCode()
        result = 31 * result + recentOutputBytes.contentHashCode()
        result = 31 * result + recentWaveform.contentHashCode()
        result = 31 * result + vonNeumannEfficiency.hashCode()
        return result
    }
}

data class EntropyStats(
    val sampleCount: Int,
    val shannonEntropyBitsPerByte: Double,
    val onesRatio: Double,
    val monobitZScore: Double,
    val monobitPassed: Boolean,
    val chiSquared: Double,
    val chiSquaredPassed: Boolean,
    val chiSquaredApplicable: Boolean = true,
    val lag1Autocorrelation: Double,
    val runsCount: Int,
    val expectedRuns: Double,
    val runsZScore: Double = 0.0,
    val runsPassed: Boolean = false,
    val vonNeumannEfficiency: Double
)
