package com.alea.trng.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrngEngineTest {

    @Test
    fun nextIntStaysWithinBounds() {
        val engine = TrngEngine(EntropyConfig(useHardwareOsRng = true))
        repeat(1000) {
            val v = engine.nextInt(7)
            assertTrue("Value $v out of [0, 7)", v in 0 until 7)
        }
    }

    @Test
    fun nextIntRangeHandlesNegativeAndSingleValueRanges() {
        val engine = TrngEngine()
        assertEquals(-5, engine.nextIntRange(-5, -5))
        repeat(500) {
            val v = engine.nextIntRange(-12, 8)
            assertTrue("Value $v out of [-12, 8]", v in -12..8)
        }
    }

    @Test
    fun sampleUniqueReturnsUniqueItemsEvenOnBillionRange() {
        val engine = TrngEngine()
        val sample = engine.sampleUnique(1, 1_000_000_000, 25)
        assertEquals(25, sample.size)
        assertEquals(25, sample.toSet().size)
        assertTrue(sample.all { it in 1..1_000_000_000 })
    }

    @Test
    fun shufflePreservesAllElements() {
        val engine = TrngEngine()
        val original = (1..30).toList()
        val copy = original.toMutableList()
        engine.shuffle(copy)
        assertEquals(original.size, copy.size)
        assertEquals(original.toSet(), copy.toSet())
        assertTrue(copy != original)
    }

    @Test
    fun physicalFeedAndWhitenedOutputHaveHighEntropy() {
        val engine = TrngEngine(
            EntropyConfig(
                useSensors = true,
                useHardwareOsRng = false,
                useVonNeumann = true
            )
        )
        val raw = ByteArray(1024) { ((it * 73 + 19) and 0xFF).toByte() }
        engine.feedPhysicalEntropy(EntropySource.SENSORS, raw, floatArrayOf(0.2f, -0.5f))

        val out = engine.nextBytes(4096)
        val stats = EntropyStatistics.analyze(out)
        assertTrue("Expected Shannon > 7.5, got ${stats.shannonEntropyBitsPerByte}", stats.shannonEntropyBitsPerByte > 7.5)
        assertTrue("Expected onesRatio in 0.45..0.55, got ${stats.onesRatio}", stats.onesRatio in 0.45..0.55)
    }
}
