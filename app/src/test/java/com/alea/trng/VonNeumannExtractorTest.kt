package com.alea.trng.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class VonNeumannExtractorTest {

    @Test
    fun extractsExactBitTransitionsAndDiscardsIdenticalPairs() {
        val extractor = VonNeumannExtractor()
        // Pairs in 0b01_10_00_11 = 0x63 -> 01->0, 10->1, 00->drop, 11->drop => bits 0, 1
        // Repeat 4 times (4 bytes of 0x63) => 8 bits: 01010101 = 0x55
        val input = byteArrayOf(0x63, 0x63, 0x63, 0x63)
        val out = extractor.extractBytes(input)
        assertArrayEquals(byteArrayOf(0x55), out)
        assertEquals(32L, extractor.totalRawBits)
        assertEquals(8L, extractor.totalExtractedBits)
        assertEquals(0.25, extractor.efficiency, 1e-6)
    }

    @Test
    fun debiasesHeavilySkewedStreamToNearFiftyPercent() {
        val extractor = VonNeumannExtractor()
        val prng = Random(42L)
        val raw = ByteArray(16384)
        for (i in raw.indices) {
            var b = 0
            for (bit in 0 until 8) {
                val one = if (prng.nextDouble() < 0.80) 1 else 0
                b = (b shl 1) or one
            }
            raw[i] = b.toByte()
        }

        val debiased = extractor.extractBytes(raw)
        assertTrue("Expected non-empty debiased output", debiased.size > 1000)

        var ones = 0
        val totalBits = debiased.size * 8
        for (byte in debiased) {
            val u = byte.toInt() and 0xFF
            ones += Integer.bitCount(u)
        }
        val ratio = ones.toDouble() / totalBits.toDouble()
        assertTrue("Expected ratio near 0.50, got $ratio", ratio in 0.47..0.53)
    }
}
