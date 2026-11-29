package com.alea.trng.core

/**
 * John von Neumann's transition-mapping debiasing extractor.
 * Reads non-overlapping bit pairs:
 *  - 01 -> 0
 *  - 10 -> 1
 *  - 00 / 11 -> discarded
 * Eliminates static 0/1 bias provided consecutive bits are independent.
 */
class VonNeumannExtractor {
    private val lock = Any()
    private var bitAccumulator = 0
    private var bitCount = 0

    @Volatile
    var totalRawBits: Long = 0L
        private set

    @Volatile
    var totalExtractedBits: Long = 0L
        private set

    val efficiency: Double
        get() {
            val raw = totalRawBits
            return if (raw <= 0L) 0.0 else totalExtractedBits.toDouble() / raw.toDouble()
        }

    fun extractBytes(input: ByteArray): ByteArray {
        if (input.isEmpty()) return ByteArray(0)
        synchronized(lock) {
            val out = ArrayList<Byte>((input.size / 4).coerceAtLeast(1))
            for (b in input) {
                val unsigned = b.toInt() and 0xFF
                totalRawBits += 8L
                var shift = 6
                while (shift >= 0) {
                    val pair = (unsigned ushr shift) and 0b11
                    when (pair) {
                        0b01 -> appendBit(0, out)
                        0b10 -> appendBit(1, out)
                    }
                    shift -= 2
                }
            }
            val result = ByteArray(out.size)
            for (i in out.indices) {
                result[i] = out[i]
            }
            return result
        }
    }

    fun resetStats() {
        synchronized(lock) {
            bitAccumulator = 0
            bitCount = 0
            totalRawBits = 0L
            totalExtractedBits = 0L
        }
    }

    private fun appendBit(bit: Int, out: MutableList<Byte>) {
        bitAccumulator = (bitAccumulator shl 1) or (bit and 1)
        bitCount++
        totalExtractedBits++
        if (bitCount == 8) {
            out.add((bitAccumulator and 0xFF).toByte())
            bitAccumulator = 0
            bitCount = 0
        }
    }
}
