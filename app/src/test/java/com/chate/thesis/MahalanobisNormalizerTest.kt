package com.chate.thesis

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MahalanobisNormalizerTest {
    private fun buildCorrelatedProfileVectors(count: Int): List<DoubleArray> {
        return List(count) { i ->
            // Natural micro-variation along a correlated axis (z in [-1.5, +1.5])
            val z = -1.5 + (3.0 * i) / (count - 1).coerceAtLeast(1)
            val dwellMean = 90.0 + 6.0 * z
            val dwellStd = 14.0 + 1.5 * z
            val flightMean = 120.0 + 12.0 * z
            val flightStd = 24.0 + 2.5 * z
            val ikiMean = dwellMean + flightMean // Nearly collinear with dwell + flight
            val ikiStd = 28.0 + 3.0 * z
            doubleArrayOf(dwellMean, dwellStd, flightMean, flightStd, ikiMean, ikiStd)
        }
    }

    @Test
    fun fullCovarianceActivatesForThreeRoundSampleSize() {
        val vectors = buildCorrelatedProfileVectors(24)
        val normalizer = MahalanobisNormalizer().fit(vectors)

        assertTrue("Normalizer should be fitted", normalizer.isFitted)
        assertFalse(
            "24 vectors (~3 rounds) must use regularized full covariance instead of diagonal cold-start",
            normalizer.coldStart,
        )
    }

    @Test
    fun regularizedFullCovarianceCatchesCorrelationBreakingImpostorWithoutHurtingOwner() {
        val vectors = buildCorrelatedProfileVectors(24)
        val normalizer = MahalanobisNormalizer().fit(vectors)

        // Legitimate owner typing slightly faster along their own correlation axis (z = -1.0)
        val legit = doubleArrayOf(84.0, 12.5, 108.0, 21.5, 192.0, 25.0)
        val legitScore = normalizer.normalizedScore(legit)
        assertTrue("Legitimate sample should stay finite and low-risk (got $legitScore)", legitScore.isFinite() && legitScore < 0.35)

        // Impostor within the same marginal speed range, but opposite dwell/flight ratio
        val impostor = doubleArrayOf(102.0, 17.0, 96.0, 19.0, 198.0, 22.0)
        val impostorScore = normalizer.normalizedScore(impostor)
        assertTrue(
            "Correlation-breaking impostor should score high under regularized full covariance (got $impostorScore)",
            impostorScore.isFinite() && impostorScore > 0.60,
        )
    }
}
