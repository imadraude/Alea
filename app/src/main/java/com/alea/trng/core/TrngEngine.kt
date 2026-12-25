package com.alea.trng.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Cryptographically whitened True Random Number Generator engine.
 * Combines physical entropy streams (sensors, mic, camera) through an optional
 * Von Neumann debiaser and a SHA-256 sponge pool, optionally mixed with the
 * platform's hardware-backed SecureRandom.
 */
class TrngEngine(
    initialConfig: EntropyConfig = EntropyConfig()
) {
    private val lock = Any()
    private val sha256: MessageDigest = MessageDigest.getInstance("SHA-256")
    private val secureRandom = SecureRandom()
    val vonNeumann = VonNeumannExtractor()

    private var state = ByteArray(32)
    private var counter = 0L

    private val rawRing = RingByteBuffer(2048)
    private val outputRing = RingByteBuffer(2048)
    private val waveformRing = FloatArray(64)
    private var waveformCursor = 0

    private var totalRawBits = 0L
    private var totalDebiasedBits = 0L
    private var sensorBytes = 0L
    private var micBytes = 0L
    private var cameraBytes = 0L

    private var windowStartMs = System.currentTimeMillis()
    private var windowRawBits = 0L
    private var windowDebiasedBits = 0L
    private var currentRawBitsPerSec = 0
    private var currentDebiasedBitsPerSec = 0
    private var lastPublishMs = 0L

    private val _config = MutableStateFlow(initialConfig)
    val config: StateFlow<EntropyConfig> = _config.asStateFlow()

    private val _telemetry = MutableStateFlow(EntropyTelemetry())
    val telemetry: StateFlow<EntropyTelemetry> = _telemetry.asStateFlow()

    init {
        val bootSeed = ByteArray(32)
        if (initialConfig.useHardwareOsRng) {
            secureRandom.nextBytes(bootSeed)
        } else {
            ByteBuffer.wrap(bootSeed).apply {
                putLong(System.nanoTime())
                putLong(System.currentTimeMillis())
                putLong(Runtime.getRuntime().freeMemory())
                putLong(Thread.currentThread().id)
            }
        }
        state = sha256.digest(bootSeed)
    }

    fun updateConfig(newConfig: EntropyConfig) {
        synchronized(lock) {
            _config.value = newConfig
            publishTelemetryLocked()
        }
    }

    fun feedPhysicalEntropy(
        source: EntropySource,
        rawBytes: ByteArray,
        waveformSamples: FloatArray? = null
    ) {
        if (rawBytes.isEmpty()) return
        synchronized(lock) {
            rawRing.append(rawBytes)
            val rawBits = rawBytes.size.toLong() * 8L
            totalRawBits += rawBits
            windowRawBits += rawBits

            when (source) {
                EntropySource.SENSORS -> sensorBytes += rawBytes.size.toLong()
                EntropySource.MICROPHONE -> micBytes += rawBytes.size.toLong()
                EntropySource.CAMERA -> cameraBytes += rawBytes.size.toLong()
                EntropySource.HARDWARE_OS -> Unit
            }

            val cfg = _config.value
            val processed = if (cfg.useVonNeumann) {
                vonNeumann.extractBytes(rawBytes)
            } else {
                rawBytes
            }
            val debiasedBits = processed.size.toLong() * 8L
            totalDebiasedBits += debiasedBits
            windowDebiasedBits += debiasedBits

            if (waveformSamples != null && waveformSamples.isNotEmpty()) {
                for (sample in waveformSamples) {
                    waveformRing[waveformCursor] = sample.coerceIn(-1f, 1f)
                    waveformCursor = (waveformCursor + 1) % waveformRing.size
                }
            }

            // Always mix even if Von Neumann produced 0 full bytes on a tiny batch,
            // using rawBytes + timestamp jitter so state advances, while keeping
            // debiased payload dominant whenever available.
            val payload = if (processed.isNotEmpty()) processed else rawBytes
            sha256.reset()
            sha256.update(state)
            sha256.update(source.ordinal.toByte())
            sha256.update(longToBytes(System.nanoTime()))
            sha256.update(longToBytes(counter++))
            sha256.update(payload)
            state = sha256.digest()

            val nowMs = System.currentTimeMillis()
            val elapsed = nowMs - windowStartMs
            if (elapsed >= 1000L) {
                currentRawBitsPerSec = ((windowRawBits * 1000L) / elapsed).toInt()
                currentDebiasedBitsPerSec = ((windowDebiasedBits * 1000L) / elapsed).toInt()
                windowRawBits = 0L
                windowDebiasedBits = 0L
                windowStartMs = nowMs
            }

            if (nowMs - lastPublishMs >= TELEMETRY_PUBLISH_INTERVAL_MS) {
                publishTelemetryLocked(nowMs)
            }
        }
    }

    fun nextBytes(count: Int): ByteArray {
        require(count >= 0) { "count must be non-negative" }
        if (count == 0) return ByteArray(0)

        synchronized(lock) {
            val result = ByteArray(count)
            var offset = 0
            val useHw = _config.value.useHardwareOsRng
            val hwChunk = if (useHw) ByteArray(32) else null

            while (offset < count) {
                if (hwChunk != null) {
                    secureRandom.nextBytes(hwChunk)
                }
                sha256.reset()
                sha256.update(state)
                sha256.update(longToBytes(counter++))
                sha256.update(longToBytes(System.nanoTime()))
                if (hwChunk != null) {
                    sha256.update(hwChunk)
                }
                val block = sha256.digest()

                val toCopy = minOf(block.size, count - offset)
                System.arraycopy(block, 0, result, offset, toCopy)
                offset += toCopy

                // Forward-secure ratchet
                sha256.reset()
                sha256.update(state)
                sha256.update(block)
                sha256.update(0x01.toByte())
                state = sha256.digest()
            }

            outputRing.append(result)
            publishTelemetryLocked()
            return result
        }
    }

    fun nextInt32(): Int {
        val b = nextBytes(4)
        return ((b[0].toInt() and 0xFF) shl 24) or
            ((b[1].toInt() and 0xFF) shl 16) or
            ((b[2].toInt() and 0xFF) shl 8) or
            (b[3].toInt() and 0xFF)
    }

    fun nextBoolean(): Boolean {
        return (nextBytes(1)[0].toInt() and 1) == 1
    }

    /**
     * Unbiased integer in [0, bound) via rejection sampling on unsigned 32-bit integers.
     */
    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound must be positive" }
        if (bound == 1) return 0
        val uBound = bound.toLong()
        val fullRange = 1L shl 32
        val limit = fullRange - (fullRange % uBound)
        while (true) {
            val r = nextInt32().toLong() and 0xFFFFFFFFL
            if (r < limit) {
                return (r % uBound).toInt()
            }
        }
    }

    /**
     * Unbiased integer in [min, maxInclusive]. Supports negative ranges and full 32-bit spans.
     */
    fun nextIntRange(min: Int, maxInclusive: Int): Int {
        require(min <= maxInclusive) { "min ($min) must be <= maxInclusive ($maxInclusive)" }
        if (min == maxInclusive) return min
        val span = maxInclusive.toLong() - min.toLong() + 1L
        if (span <= Int.MAX_VALUE.toLong()) {
            return (min.toLong() + nextInt(span.toInt()).toLong()).toInt()
        }
        val uSpan = span
        while (true) {
            val raw = nextLong64() ushr 1 // non-negative 63-bit
            val limit = Long.MAX_VALUE - (Long.MAX_VALUE % uSpan)
            if (raw < limit) {
                return (min.toLong() + (raw % uSpan)).toInt()
            }
        }
    }

    fun nextLong64(): Long {
        val b = nextBytes(8)
        var v = 0L
        for (i in 0 until 8) {
            v = (v shl 8) or (b[i].toLong() and 0xFFL)
        }
        return v
    }

    /**
     * Uniform double in [0.0, 1.0) with 53 bits of precision.
     */
    fun nextDouble(): Double {
        val v = nextLong64() ushr 11
        return v.toDouble() / (1L shl 53).toDouble()
    }

    /**
     * Uniform double in [min, max].
     */
    fun nextDoubleRange(min: Double, max: Double): Double {
        require(min <= max) { "min ($min) must be <= max ($max)" }
        if (min == max) return min
        return min + (max - min) * nextDouble()
    }

    /**
     * Normal (Gaussian) sample via Box-Muller transform.
     */
    fun nextGaussian(mean: Double = 0.0, stdDev: Double = 1.0): Double {
        require(stdDev >= 0.0) { "stdDev must be >= 0" }
        if (stdDev == 0.0) return mean
        var u1 = nextDouble()
        while (u1 <= 1e-12) {
            u1 = nextDouble()
        }
        val u2 = nextDouble()
        val z0 = kotlin.math.sqrt(-2.0 * kotlin.math.ln(u1)) * kotlin.math.cos(2.0 * Math.PI * u2)
        return mean + z0 * stdDev
    }

    /**
     * Unbiased integer in [min, maxInclusive] for full 64-bit spans (e.g. timestamps).
     */
    fun nextLongRange(min: Long, maxInclusive: Long): Long {
        require(min <= maxInclusive) { "min ($min) must be <= maxInclusive ($maxInclusive)" }
        if (min == maxInclusive) return min
        val span = maxInclusive - min + 1L
        if (span > 0L) {
            val limit = Long.MAX_VALUE - (Long.MAX_VALUE % span)
            while (true) {
                val raw = nextLong64() ushr 1
                if (raw < limit) {
                    return min + (raw % span)
                }
            }
        }
        // Span overflows signed Long (> Long.MAX_VALUE); reject outside range
        while (true) {
            val candidate = nextLong64()
            if (candidate in min..maxInclusive) return candidate
        }
    }

    /**
     * Picks an index proportional to positive integer [weights].
     */
    fun pickWeightedIndex(weights: List<Int>): Int {
        require(weights.isNotEmpty()) { "weights must not be empty" }
        val normalized = weights.map { it.coerceAtLeast(1).toLong() }
        val total = normalized.sum()
        val pick = nextLongRange(0L, total - 1L)
        var acc = 0L
        for (i in normalized.indices) {
            acc += normalized[i]
            if (pick < acc) return i
        }
        return normalized.lastIndex
    }

    fun <T> shuffle(list: MutableList<T>) {
        for (i in list.size - 1 downTo 1) {
            val j = nextInt(i + 1)
            val tmp = list[i]
            list[i] = list[j]
            list[j] = tmp
        }
    }

    /**
     * Floyd's algorithm for sampling [count] unique integers in [min, maxInclusive]
     * in O(count) time and memory even when the range is 1..1_000_000_000.
     */
    fun sampleUnique(min: Int, maxInclusive: Int, count: Int): List<Int> {
        require(count >= 0) { "count must be >= 0" }
        val span = maxInclusive.toLong() - min.toLong() + 1L
        require(count.toLong() <= span) { "count ($count) exceeds range size ($span)" }
        if (count == 0) return emptyList()

        val selected = LinkedHashSet<Int>(count * 2)
        var idx = span - count.toLong()
        while (idx < span) {
            val currentUpper = (min.toLong() + idx).toInt()
            val t = nextIntRange(min, currentUpper)
            if (!selected.add(t)) {
                selected.add(currentUpper)
            }
            idx++
        }
        val result = selected.toMutableList()
        shuffle(result)
        return result
    }

    fun snapshotRawBytes(): ByteArray = synchronized(lock) { rawRing.snapshot() }

    fun snapshotOutputBytes(): ByteArray = synchronized(lock) { outputRing.snapshot() }

    fun activeSourceLabel(): String {
        val cfg = _config.value
        val parts = mutableListOf<String>()
        if (cfg.useMicrophone) parts.add("Мікрофон")
        if (cfg.useCamera) parts.add("Камера")
        if (cfg.useSensors) parts.add("Датчики")
        if (cfg.useHardwareOsRng) parts.add("TRNG SoC")
        return if (parts.isEmpty()) "Пул стану" else parts.joinToString(" + ")
    }

    private fun publishTelemetryLocked(nowMs: Long = System.currentTimeMillis()) {
        lastPublishMs = nowMs
        val orderedWaveform = FloatArray(waveformRing.size)
        for (i in waveformRing.indices) {
            orderedWaveform[i] = waveformRing[(waveformCursor + i) % waveformRing.size]
        }
        // Skip cloning 4 KB ring buffers on every periodic UI tick; EntropyLab snapshots them on demand.
        _telemetry.value = EntropyTelemetry(
            totalRawBits = totalRawBits,
            totalDebiasedBits = totalDebiasedBits,
            bitsPerSecond = currentDebiasedBitsPerSec,
            rawBitsPerSecond = currentRawBitsPerSec,
            debiasedBitsPerSecond = currentDebiasedBitsPerSec,
            sensorBytes = sensorBytes,
            micBytes = micBytes,
            cameraBytes = cameraBytes,
            recentRawBytes = ByteArray(0),
            recentOutputBytes = ByteArray(0),
            recentWaveform = orderedWaveform,
            vonNeumannEfficiency = vonNeumann.efficiency
        )
    }

    companion object {
        private const val TELEMETRY_PUBLISH_INTERVAL_MS = 200L
    }

    private fun longToBytes(value: Long): ByteArray {
        val out = ByteArray(8)
        for (i in 7 downTo 0) {
            out[i] = ((value ushr ((7 - i) * 8)) and 0xFFL).toByte()
        }
        return out
    }

    private class RingByteBuffer(private val capacity: Int) {
        private val buffer = ByteArray(capacity)
        private var writeIndex = 0
        private var size = 0

        fun append(data: ByteArray) {
            for (b in data) {
                buffer[writeIndex] = b
                writeIndex = (writeIndex + 1) % capacity
                if (size < capacity) size++
            }
        }

        fun snapshot(): ByteArray {
            if (size == 0) return ByteArray(0)
            val out = ByteArray(size)
            val start = if (size < capacity) 0 else writeIndex
            for (i in 0 until size) {
                out[i] = buffer[(start + i) % capacity]
            }
            return out
        }
    }
}
