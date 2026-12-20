package com.apexchess.app.domain.review

import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class PhaseBreakdown(
    val openingAccuracy: Double?,
    val middlegameAccuracy: Double?,
    val endgameAccuracy: Double?
)

/**
 * Smooth per-move and per-game accuracy formulas based on Expected Points loss.
 */
object AccuracyCalculator {

    /**
     * Converts single-ply Expected Points loss (0.0..1.0) into a 0..100 accuracy score.
     */
    fun moveAccuracy(epLoss: Double): Double {
        if (epLoss <= 1e-9) return 100.0
        val deltaPct = (epLoss.coerceIn(0.0, 1.0)) * 100.0
        val raw = 103.1668 * exp(-0.04354 * deltaPct) - 3.1668
        return raw.coerceIn(0.0, 100.0)
    }

    /**
     * Computes volatility-weighted + harmonic-blended game accuracy (0..100).
     * Rewards consistent accuracy across critical, high-volatility turns rather than only trivial moves.
     */
    fun gameAccuracy(moveEpLosses: List<Double>, epValuesBefore: List<Double>): Double {
        if (moveEpLosses.isEmpty()) return 100.0

        val accuracies = moveEpLosses.map { moveAccuracy(it) }
        val windowSize = (accuracies.size / 6).coerceIn(2, 8)

        var weightedSum = 0.0
        var totalWeight = 0.0
        for (i in accuracies.indices) {
            val start = (i - windowSize / 2).coerceAtLeast(0)
            val end = (start + windowSize).coerceAtMost(epValuesBefore.size)
            val slice = if (start < end) epValuesBefore.subList(start, end) else listOf(0.5)
            val mean = slice.average()
            val variance = slice.map { (it - mean).pow(2) }.average()
            val volatility = sqrt(variance).coerceIn(0.05, 0.35)
            weightedSum += accuracies[i] * volatility
            totalWeight += volatility
        }

        val weightedMean = if (totalWeight > 0) weightedSum / totalWeight else accuracies.average()
        val harmonicMean = accuracies.size / accuracies.sumOf { 1.0 / it.coerceAtLeast(1.0) }
        return ((weightedMean + harmonicMean) / 2.0).coerceIn(0.0, 100.0)
    }

    /**
     * Estimates an intuitive single-game performance Elo (400..2900) from accuracy % and result.
     */
    fun estimatePerformanceRating(accuracy: Double, didWin: Boolean, didDraw: Boolean): Int {
        val base = when {
            accuracy >= 96.0 -> 2650 + ((accuracy - 96.0) * 75).roundToInt()
            accuracy >= 90.0 -> 2200 + ((accuracy - 90.0) * 75).roundToInt()
            accuracy >= 80.0 -> 1650 + ((accuracy - 80.0) * 55).roundToInt()
            accuracy >= 65.0 -> 1050 + ((accuracy - 65.0) * 40).roundToInt()
            else -> 400 + (accuracy * 10).roundToInt()
        }
        val resultBonus = when {
            didWin -> 100
            didDraw -> 0
            else -> -80
        }
        return (base + resultBonus).coerceIn(300, 3000)
    }
}
