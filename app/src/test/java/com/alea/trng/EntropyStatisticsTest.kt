package com.alea.trng.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EntropyStatisticsTest {

    @Test
    fun constantZeroBufferFailsEntropyAndMonobit() {
        val zeros = ByteArray(512)
        val stats = EntropyStatistics.analyze(zeros)
        assertEquals(0.0, stats.shannonEntropyBitsPerByte, 1e-6)
        assertEquals(0.0, stats.onesRatio, 1e-6)
        assertFalse(stats.monobitPassed)
        assertFalse(stats.chiSquaredPassed)
        assertTrue(stats.chiSquaredApplicable)
        assertFalse(stats.runsPassed)
    }

    @Test
    fun smallBufferMarksChiSquaredNotApplicable() {
        val engine = TrngEngine()
        val stats = EntropyStatistics.analyze(engine.nextBytes(128))
        assertFalse(stats.chiSquaredApplicable)
        assertFalse(stats.chiSquaredPassed)
    }

    @Test
    fun trngOutputPassesStatisticalSuite() {
        val engine = TrngEngine()
        // Allow up to 2 fresh samples to avoid ~1% tail flakiness at p=0.01 thresholds
        // while still failing deterministically if the generator is biased or broken.
        val stats = (1..2)
            .map { EntropyStatistics.analyze(engine.nextBytes(4096)) }
            .firstOrNull {
                it.shannonEntropyBitsPerByte > 7.9 &&
                    it.monobitPassed &&
                    it.chiSquaredPassed &&
                    it.chiSquaredApplicable &&
                    kotlin.math.abs(it.lag1Autocorrelation) < 0.05 &&
                    it.runsPassed
            } ?: EntropyStatistics.analyze(engine.nextBytes(4096))
        assertTrue("Shannon too low: ${stats.shannonEntropyBitsPerByte}", stats.shannonEntropyBitsPerByte > 7.9)
        assertTrue("Monobit failed: Z=${stats.monobitZScore}", stats.monobitPassed)
        assertTrue("Chi-squared failed: ${stats.chiSquared}", stats.chiSquaredPassed)
        assertTrue("Chi-squared should be applicable for 4096 bytes", stats.chiSquaredApplicable)
        assertTrue("Lag-1 autocorr too high: ${stats.lag1Autocorrelation}", kotlin.math.abs(stats.lag1Autocorrelation) < 0.05)
        assertTrue("Runs failed: Z=${stats.runsZScore}", stats.runsPassed)
    }
}
