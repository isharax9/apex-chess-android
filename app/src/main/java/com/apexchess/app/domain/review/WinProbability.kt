package com.apexchess.app.domain.review

import com.apexchess.app.core.engine.EngineScore
import com.apexchess.app.core.engine.WdlScore
import kotlin.math.exp

/**
 * Converts Official Stockfish WDL permille values and centipawn/mate scores into
 * smooth Expected Points (0.0..1.0) for accurate move classification, accuracy %,
 * and evaluation bar rendering.
 */
object WinProbability {

    private const val CP_LOGISTIC_K = 0.00368208

    /**
     * Expected Points from the **side-to-move** perspective (0.0 = lost, 0.5 = equal, 1.0 = won).
     */
    fun expectedPointsForMover(score: EngineScore, wdl: WdlScore?): Double {
        if (score.isMate) {
            return when {
                score.value > 0 -> 1.0
                score.value < 0 -> 0.0
                else -> 0.5
            }
        }
        if (wdl != null && wdl.isValid) {
            return wdl.expectedPoints().coerceIn(0.0, 1.0)
        }
        return expectedPointsFromCentipawns(score.value)
    }

    /**
     * Expected Points from **White's** perspective (0.0 = Black winning, 0.5 = equal, 1.0 = White winning).
     */
    fun expectedPointsForWhite(
        score: EngineScore,
        wdl: WdlScore?,
        isWhiteToMove: Boolean
    ): Double {
        val moverEp = expectedPointsForMover(score, wdl)
        return if (isWhiteToMove) moverEp else (1.0 - moverEp)
    }

    fun expectedPointsFromCentipawns(cp: Int): Double {
        val clamped = cp.coerceIn(-4000, 4000)
        return (1.0 / (1.0 + exp(-CP_LOGISTIC_K * clamped))).coerceIn(0.0, 1.0)
    }

    /**
     * Normalized 0.05..0.95 fill fraction for the visual vertical Eval Bar (1.0 = White winning).
     */
    fun evalBarWhiteFraction(
        score: EngineScore,
        wdl: WdlScore?,
        isWhiteToMove: Boolean
    ): Float {
        val whiteScore = score.toWhitePerspective(isWhiteToMove)
        if (whiteScore.isMate) {
            return if (whiteScore.value >= 0) 1.0f else 0.0f
        }
        val ep = expectedPointsForWhite(score, wdl, isWhiteToMove)
        return ep.toFloat().coerceIn(0.04f, 0.96f)
    }
}
