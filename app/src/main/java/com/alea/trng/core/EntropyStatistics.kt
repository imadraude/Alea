package com.alea.trng.core

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.sqrt

object EntropyStatistics {

    fun analyze(
        bytes: ByteArray,
        vonNeumannEfficiency: Double = 0.0
    ): EntropyStats {
        if (bytes.isEmpty()) {
            return EntropyStats(
                sampleCount = 0,
                shannonEntropyBitsPerByte = 0.0,
                onesRatio = 0.5,
                monobitZScore = 0.0,
                monobitPassed = false,
                chiSquared = 0.0,
                chiSquaredPassed = false,
                chiSquaredApplicable = false,
                lag1Autocorrelation = 0.0,
                runsCount = 0,
                expectedRuns = 0.0,
                runsZScore = 0.0,
                runsPassed = false,
                vonNeumannEfficiency = vonNeumannEfficiency
            )
        }

        val freq = IntArray(256)
        var ones = 0L
        var totalBits = 0L
        var runs = 1
        var prevBit = -1
        var sameAdjPairs = 0L
        var adjPairs = 0L

        for (b in bytes) {
            val u = b.toInt() and 0xFF
            freq[u]++
            var shift = 7
            while (shift >= 0) {
                val bit = (u ushr shift) and 1
                if (bit == 1) ones++
                totalBits++
                if (prevBit != -1) {
                    adjPairs++
                    if (bit == prevBit) {
                        sameAdjPairs++
                    } else {
                        runs++
                    }
                }
                prevBit = bit
                shift--
            }
        }

        val nBytes = bytes.size.toDouble()
        val ln2 = ln(2.0)
        var shannon = 0.0
        for (c in freq) {
            if (c > 0) {
                val p = c.toDouble() / nBytes
                shannon -= p * (ln(p) / ln2)
            }
        }

        val onesRatio = ones.toDouble() / totalBits.toDouble()
        val monobitZ = abs(2.0 * ones - totalBits.toDouble()) / sqrt(totalBits.toDouble())
        val monobitPassed = totalBits >= 64L && monobitZ < 2.576

        val expectedPerBucket = nBytes / 256.0
        var chi2 = 0.0
        if (expectedPerBucket > 0.0) {
            for (c in freq) {
                val diff = c.toDouble() - expectedPerBucket
                chi2 += (diff * diff) / expectedPerBucket
            }
        }
        // For df = 255, 99% two-sided interval is roughly [193, 326]; allow [185, 335].
        val chi2Applicable = bytes.size >= 256
        val chi2Passed = chi2Applicable && chi2 in 185.0..335.0

        val zeros = totalBits - ones
        val expectedRuns = if (totalBits > 0L) {
            1.0 + (2.0 * ones.toDouble() * zeros.toDouble()) / totalBits.toDouble()
        } else {
            0.0
        }
        val runsZ = if (totalBits >= 64L && ones > 0L && zeros > 0L) {
            val n = totalBits.toDouble()
            val twoN1N0 = 2.0 * ones.toDouble() * zeros.toDouble()
            val variance = (twoN1N0 * (twoN1N0 - n)) / (n * n * (n - 1.0))
            if (variance > 1e-12) abs(runs.toDouble() - expectedRuns) / sqrt(variance) else 99.0
        } else {
            if (totalBits >= 64L) 99.0 else 0.0
        }
        val runsPassed = totalBits >= 64L && runsZ < 2.576

        val lag1 = computeLag1Autocorrelation(bytes, onesRatio, adjPairs, sameAdjPairs)

        return EntropyStats(
            sampleCount = bytes.size,
            shannonEntropyBitsPerByte = shannon,
            onesRatio = onesRatio,
            monobitZScore = monobitZ,
            monobitPassed = monobitPassed,
            chiSquared = chi2,
            chiSquaredPassed = chi2Passed,
            chiSquaredApplicable = chi2Applicable,
            lag1Autocorrelation = lag1,
            runsCount = runs,
            expectedRuns = expectedRuns,
            runsZScore = runsZ,
            runsPassed = runsPassed,
            vonNeumannEfficiency = vonNeumannEfficiency
        )
    }

    private fun computeLag1Autocorrelation(
        bytes: ByteArray,
        mean: Double,
        adjPairs: Long,
        sameAdjPairs: Long
    ): Double {
        if (adjPairs <= 1L) return 0.0
        val variance = mean * (1.0 - mean)
        if (variance <= 1e-9) return 1.0
        // Using exact covariance over adjacent bits mapped to {0, 1}:
        // E[X_t * X_{t+1}] can be computed directly via transitions or simple loop.
        var sumProd = 0.0
        var sumA = 0.0
        var sumB = 0.0
        var prev = -1
        for (b in bytes) {
            val u = b.toInt() and 0xFF
            var shift = 7
            while (shift >= 0) {
                val bit = (u ushr shift) and 1
                if (prev != -1) {
                    sumA += prev
                    sumB += bit
                    sumProd += prev * bit
                }
                prev = bit
                shift--
            }
        }
        val n = adjPairs.toDouble()
        val cov = (sumProd / n) - ((sumA / n) * (sumB / n))
        return (cov / variance).coerceIn(-1.0, 1.0)
    }
}
