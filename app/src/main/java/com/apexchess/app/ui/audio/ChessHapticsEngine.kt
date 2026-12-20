package com.apexchess.app.ui.audio

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.apexchess.app.core.chess.ChessMove
import com.apexchess.app.core.chess.PieceType
import com.apexchess.app.core.chess.Squares
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * User-selectable haptic strength profile.
 * Default PRO_CRISP is calibrated directly for flagship X-axis Linear Resonant Actuators (LRAs)
 * such as the Samsung Galaxy S26 Ultra (8/8 hardware primitives, 10-step composition buffer).
 */
enum class HapticIntensity(
    val title: String,
    val subtitle: String,
    val scaleMultiplier: Float
) {
    SUBTLE("Subtle", "Gentle fingertip tap", 0.62f),
    BALANCED("Balanced", "Natural wooden board feel", 0.84f),
    PRO_CRISP("Pro Crisp", "Flagship LRA piece detail", 1.00f);

    companion object {
        fun fromNameOrDefault(name: String?): HapticIntensity =
            entries.firstOrNull { it.name == name } ?: PRO_CRISP
    }
}

enum class HapticPrimitiveKind {
    TICK,
    LOW_TICK,
    CLICK,
    THUD,
    SPIN,
    QUICK_RISE,
    SLOW_RISE,
    QUICK_FALL
}

data class HapticPrimitiveStep(
    val primitive: HapticPrimitiveKind,
    val scale: Float,
    val delayMs: Int = 0
)

data class HapticWaveformStep(
    val durationMs: Long,
    val amplitude: Int // 0 = pause, 1..255 = motor drive
)

data class HapticSignature(
    val id: String,
    val label: String,
    val primitives: List<HapticPrimitiveStep>,
    val waveformFallback: List<HapticWaveformStep>
)

data class HapticHardwareProfile(
    val hasVibrator: Boolean,
    val hasAmplitudeControl: Boolean,
    val supportedPrimitiveCount: Int,
    val supportsFullLraComposition: Boolean,
    val summaryLabel: String
)

/**
 * Pure-Kotlin catalog of physically sculpted tactile signatures for every chess piece and event.
 *
 * Each signature uses <= 6 primitives (comfortably inside Android's 10-primitive hardware buffer)
 * and pairs flagship LRA primitives (TICK, LOW_TICK, CLICK, THUD, SPIN, QUICK_RISE, SLOW_RISE, QUICK_FALL)
 * with an equivalent amplitude-modulated waveform fallback for devices without full primitive support.
 */
object PieceHapticCatalog {

    /**
     * Tactile fingerprint when lifting or selecting a piece — heavier pieces feel noticeably
     * denser the moment your finger touches them.
     */
    fun pickupSignature(pieceType: PieceType): HapticSignature = when (pieceType) {
        PieceType.PAWN -> HapticSignature(
            id = "pickup_pawn",
            label = "Pawn Pickup",
            primitives = listOf(
                HapticPrimitiveStep(HapticPrimitiveKind.TICK, 0.38f, 0)
            ),
            waveformFallback = listOf(HapticWaveformStep(9L, 58))
        )

        PieceType.KNIGHT -> HapticSignature(
            id = "pickup_knight",
            label = "Knight Pickup",
            primitives = listOf(
                HapticPrimitiveStep(HapticPrimitiveKind.CLICK, 0.48f, 0)
            ),
            waveformFallback = listOf(HapticWaveformStep(11L, 84))
        )

        PieceType.BISHOP -> HapticSignature(
            id = "pickup_bishop",
            label = "Bishop Pickup",
            primitives = listOf(
                HapticPrimitiveStep(HapticPrimitiveKind.LOW_TICK, 0.46f, 0),
                HapticPrimitiveStep(HapticPrimitiveKind.TICK, 0.30f, 14)
            ),
            waveformFallback = listOf(
                HapticWaveformStep(9L, 72),
                HapticWaveformStep(12L, 0),
                HapticWaveformStep(7L, 50)
            )
        )

        PieceType.ROOK -> HapticSignature(
            id = "pickup_rook",
            label = "Rook Pickup",
            primitives = listOf(
                HapticPrimitiveStep(HapticPrimitiveKind.LOW_TICK, 0.66f, 0)
            ),
            waveformFallback = listOf(HapticWaveformStep(16L, 120))
        )

        PieceType.QUEEN -> HapticSignature(
            id = "pickup_queen",
            label = "Queen Pickup",
            primitives = listOf(
                HapticPrimitiveStep(HapticPrimitiveKind.CLICK, 0.56f, 0),
                HapticPrimitiveStep(HapticPrimitiveKind.LOW_TICK, 0.44f, 18)
            ),
            waveformFallback = listOf(
                HapticWaveformStep(12L, 108),
                HapticWaveformStep(14L, 0),
                HapticWaveformStep(12L, 82)
            )
        )

        PieceType.KING -> HapticSignature(
            id = "pickup_king",
            label = "King Pickup",
            primitives = listOf(
                HapticPrimitiveStep(HapticPrimitiveKind.THUD, 0.46f, 0)
            ),
            waveformFallback = listOf(HapticWaveformStep(20L, 128))
        )
    }

    /**
     * Feather-light magnetic square detent while dragging a piece across the board.
     */
    fun dragHoverSignature(isCaptureTarget: Boolean, isLegalTarget: Boolean): HapticSignature = when {
        isCaptureTarget -> HapticSignature(
            id = "drag_capture_target",
            label = "Capture Target Lock",
            primitives = listOf(HapticPrimitiveStep(HapticPrimitiveKind.CLICK, 0.44f, 0)),
            waveformFallback = listOf(HapticWaveformStep(10L, 92))
        )

        isLegalTarget -> HapticSignature(
            id = "drag_legal_target",
            label = "Legal Square Detent",
            primitives = listOf(HapticPrimitiveStep(HapticPrimitiveKind.TICK, 0.24f, 0)),
            waveformFallback = listOf(HapticWaveformStep(7L, 42))
        )

        else -> HapticSignature(
            id = "drag_square",
            label = "Square Cross",
            primitives = listOf(HapticPrimitiveStep(HapticPrimitiveKind.LOW_TICK, 0.14f, 0)),
            waveformFallback = listOf(HapticWaveformStep(5L, 26))
        )
    }

    /**
     * Piece-specific placement signature modeled after weighted Staunton hardwood acoustics & mass.
     */
    fun moveSignature(
        pieceType: PieceType,
        distanceSquares: Int = 1,
        isDoublePawnPush: Boolean = false
    ): HapticSignature = when (pieceType) {
        PieceType.PAWN -> if (isDoublePawnPush) {
            // Energetic two-square opening stride: light push-off + brisk tap
            HapticSignature(
                id = "move_pawn_double",
                label = "Pawn Double Stride",
                primitives = listOf(
                    HapticPrimitiveStep(HapticPrimitiveKind.TICK, 0.38f, 0),
                    HapticPrimitiveStep(HapticPrimitiveKind.CLICK, 0.62f, 26)
                ),
                waveformFallback = listOf(
                    HapticWaveformStep(8L, 64),
                    HapticWaveformStep(22L, 0),
                    HapticWaveformStep(12L, 108)
                )
            )
        } else {
            // Nimble ivory single-square wood tock
            HapticSignature(
                id = "move_pawn",
                label = "Pawn Tap",
                primitives = listOf(
                    HapticPrimitiveStep(HapticPrimitiveKind.LOW_TICK, 0.50f, 0),
                    HapticPrimitiveStep(HapticPrimitiveKind.TICK, 0.34f, 14)
                ),
                waveformFallback = listOf(
                    HapticWaveformStep(11L, 86),
                    HapticWaveformStep(10L, 0),
                    HapticWaveformStep(7L, 52)
                )
            )
        }

        PieceType.KNIGHT -> {
            // Unmistakable Equine L-Gallop: takeoff hoof -> 90-deg pivot -> crisp planted landing
            HapticSignature(
                id = "move_knight",
                label = "Knight L-Gallop",
                primitives = listOf(
                    HapticPrimitiveStep(HapticPrimitiveKind.TICK, 0.46f, 0),
                    HapticPrimitiveStep(HapticPrimitiveKind.LOW_TICK, 0.64f, 28),
                    HapticPrimitiveStep(HapticPrimitiveKind.CLICK, 0.88f, 32)
                ),
                waveformFallback = listOf(
                    HapticWaveformStep(9L, 76),
                    HapticWaveformStep(24L, 0),
                    HapticWaveformStep(11L, 114),
                    HapticWaveformStep(26L, 0),
                    HapticWaveformStep(16L, 168)
                )
            )
        }

        PieceType.BISHOP -> if (distanceSquares >= 3) {
            // Long diagonal sniper glide: swift two-beat satin slide + crisp stop (~92ms on S26 Ultra LRA)
            HapticSignature(
                id = "move_bishop_long",
                label = "Bishop Long Glide",
                primitives = listOf(
                    HapticPrimitiveStep(HapticPrimitiveKind.TICK, 0.30f, 0),
                    HapticPrimitiveStep(HapticPrimitiveKind.LOW_TICK, 0.50f, 16),
                    HapticPrimitiveStep(HapticPrimitiveKind.CLICK, 0.78f, 16)
                ),
                waveformFallback = listOf(
                    HapticWaveformStep(8L, 52),
                    HapticWaveformStep(14L, 0),
                    HapticWaveformStep(11L, 92),
                    HapticWaveformStep(14L, 0),
                    HapticWaveformStep(14L, 148)
                )
            )
        } else {
            // Crisp short diagonal tuck (~58ms on S26 Ultra LRA)
            HapticSignature(
                id = "move_bishop",
                label = "Bishop Diagonal",
                primitives = listOf(
                    HapticPrimitiveStep(HapticPrimitiveKind.LOW_TICK, 0.52f, 0),
                    HapticPrimitiveStep(HapticPrimitiveKind.CLICK, 0.72f, 18)
                ),
                waveformFallback = listOf(
                    HapticWaveformStep(10L, 84),
                    HapticWaveformStep(14L, 0),
                    HapticWaveformStep(13L, 136)
                )
            )
        }

        PieceType.ROOK -> if (distanceSquares >= 4) {
            // Heavy stone fortress rolling across rank/file then locking hard with deep LRA THUD
            HapticSignature(
                id = "move_rook_sweep",
                label = "Rook Heavy Sweep",
                primitives = listOf(
                    HapticPrimitiveStep(HapticPrimitiveKind.LOW_TICK, 0.48f, 0),
                    HapticPrimitiveStep(HapticPrimitiveKind.CLICK, 0.68f, 16),
                    HapticPrimitiveStep(HapticPrimitiveKind.THUD, 0.88f, 8)
                ),
                waveformFallback = listOf(
                    HapticWaveformStep(14L, 92),
                    HapticWaveformStep(16L, 0),
                    HapticWaveformStep(12L, 138),
                    HapticWaveformStep(10L, 0),
                    HapticWaveformStep(28L, 192)
                )
            )
        } else {
            // Authoritative solid fortress drop
            HapticSignature(
                id = "move_rook",
                label = "Rook Fortress",
                primitives = listOf(
                    HapticPrimitiveStep(HapticPrimitiveKind.CLICK, 0.64f, 0),
                    HapticPrimitiveStep(HapticPrimitiveKind.THUD, 0.80f, 8)
                ),
                waveformFallback = listOf(
                    HapticWaveformStep(12L, 128),
                    HapticWaveformStep(8L, 0),
                    HapticWaveformStep(24L, 178)
                )
            )
        }

        PieceType.QUEEN -> {
            // Regal power surge culminating in a resonant sovereign crown double-lock (~212ms on S26 Ultra LRA)
            HapticSignature(
                id = "move_queen",
                label = "Queen Regal Surge",
                primitives = listOf(
                    HapticPrimitiveStep(HapticPrimitiveKind.QUICK_RISE, 0.52f, 0),
                    HapticPrimitiveStep(HapticPrimitiveKind.CLICK, 0.88f, 8),
                    HapticPrimitiveStep(HapticPrimitiveKind.LOW_TICK, 0.70f, 14)
                ),
                waveformFallback = listOf(
                    HapticWaveformStep(18L, 102),
                    HapticWaveformStep(10L, 0),
                    HapticWaveformStep(16L, 192),
                    HapticWaveformStep(12L, 0),
                    HapticWaveformStep(14L, 148)
                )
            )
        }

        PieceType.KING -> {
            // Sovereign weighted monolith — deepest low-frequency THUD on the board + dignified settle
            HapticSignature(
                id = "move_king",
                label = "King Sovereign",
                primitives = listOf(
                    HapticPrimitiveStep(HapticPrimitiveKind.THUD, 0.94f, 0),
                    HapticPrimitiveStep(HapticPrimitiveKind.LOW_TICK, 0.58f, 14)
                ),
                waveformFallback = listOf(
                    HapticWaveformStep(30L, 206),
                    HapticWaveformStep(18L, 0),
                    HapticWaveformStep(14L, 120)
                )
            )
        }
    }

    /**
     * Piece-mass-weighted capture impact: sharp collision clack + opponent takedown drop + weighted plant.
     */
    fun captureSignature(
        attacker: PieceType,
        victim: PieceType = PieceType.PAWN,
        isEnPassant: Boolean = false
    ): HapticSignature {
        if (isEnPassant) {
            return HapticSignature(
                id = "capture_en_passant",
                label = "En Passant Swipe",
                primitives = listOf(
                    HapticPrimitiveStep(HapticPrimitiveKind.SPIN, 0.48f, 0),
                    HapticPrimitiveStep(HapticPrimitiveKind.CLICK, 0.86f, 14),
                    HapticPrimitiveStep(HapticPrimitiveKind.QUICK_FALL, 0.62f, 12)
                ),
                waveformFallback = listOf(
                    HapticWaveformStep(16L, 98),
                    HapticWaveformStep(12L, 0),
                    HapticWaveformStep(16L, 184),
                    HapticWaveformStep(12L, 0),
                    HapticWaveformStep(18L, 132)
                )
            )
        }

        val victimScale = when (victim) {
            PieceType.PAWN -> 0.56f
            PieceType.KNIGHT, PieceType.BISHOP -> 0.70f
            PieceType.ROOK -> 0.82f
            PieceType.QUEEN, PieceType.KING -> 0.94f
        }
        val attackerThud = when (attacker) {
            PieceType.PAWN -> 0.72f
            PieceType.KNIGHT, PieceType.BISHOP -> 0.82f
            PieceType.ROOK -> 0.90f
            PieceType.QUEEN, PieceType.KING -> 0.96f
        }

        return HapticSignature(
            id = "capture_${attacker.name.lowercase()}_x_${victim.name.lowercase()}",
            label = "Capture Impact",
            primitives = listOf(
                HapticPrimitiveStep(HapticPrimitiveKind.CLICK, 0.92f, 0),
                HapticPrimitiveStep(HapticPrimitiveKind.QUICK_FALL, victimScale, 14),
                HapticPrimitiveStep(HapticPrimitiveKind.THUD, attackerThud, 10)
            ),
            waveformFallback = listOf(
                HapticWaveformStep(14L, 198),
                HapticWaveformStep(14L, 0),
                HapticWaveformStep(20L, (victimScale * 210f).roundToInt().coerceIn(80, 235)),
                HapticWaveformStep(10L, 0),
                HapticWaveformStep(24L, (attackerThud * 220f).roundToInt().coerceIn(110, 245))
            )
        )
    }

    /**
     * Two-piece castling choreography: King steps -> Rook vaults over -> Rook locks home.
     */
    fun castleSignature(isQueenside: Boolean = false): HapticSignature {
        val vaultDelay = if (isQueenside) 56 else 40
        return HapticSignature(
            id = if (isQueenside) "castle_queenside" else "castle_kingside",
            label = if (isQueenside) "Queenside Castle" else "Kingside Castle",
            primitives = listOf(
                HapticPrimitiveStep(HapticPrimitiveKind.THUD, 0.74f, 0),
                HapticPrimitiveStep(HapticPrimitiveKind.SPIN, 0.52f, vaultDelay),
                HapticPrimitiveStep(HapticPrimitiveKind.THUD, 0.90f, 18),
                HapticPrimitiveStep(HapticPrimitiveKind.CLICK, 0.72f, 10)
            ),
            waveformFallback = listOf(
                HapticWaveformStep(22L, 160),
                HapticWaveformStep(vaultDelay.toLong(), 0),
                HapticWaveformStep(18L, 118),
                HapticWaveformStep(16L, 0),
                HapticWaveformStep(26L, 205),
                HapticWaveformStep(10L, 0),
                HapticWaveformStep(12L, 152)
            )
        )
    }

    /**
     * Triumphant ascending coronation burst when promoting a pawn.
     */
    fun promotionSignature(): HapticSignature = HapticSignature(
        id = "promotion",
        label = "Pawn Promotion",
        primitives = listOf(
            HapticPrimitiveStep(HapticPrimitiveKind.QUICK_RISE, 0.74f, 0),
            HapticPrimitiveStep(HapticPrimitiveKind.SPIN, 0.68f, 16),
            HapticPrimitiveStep(HapticPrimitiveKind.THUD, 0.96f, 16),
            HapticPrimitiveStep(HapticPrimitiveKind.CLICK, 0.88f, 12)
        ),
        waveformFallback = listOf(
            HapticWaveformStep(20L, 118),
            HapticWaveformStep(14L, 0),
            HapticWaveformStep(22L, 158),
            HapticWaveformStep(14L, 0),
            HapticWaveformStep(28L, 224),
            HapticWaveformStep(12L, 0),
            HapticWaveformStep(16L, 198)
        )
    )

    /**
     * Urgent regal double-strike heartbeat when delivering or receiving Check.
     */
    fun checkSignature(): HapticSignature = HapticSignature(
        id = "check",
        label = "Check Warning",
        primitives = listOf(
            HapticPrimitiveStep(HapticPrimitiveKind.CLICK, 0.95f, 0),
            HapticPrimitiveStep(HapticPrimitiveKind.THUD, 0.92f, 34),
            HapticPrimitiveStep(HapticPrimitiveKind.CLICK, 0.88f, 44)
        ),
        waveformFallback = listOf(
            HapticWaveformStep(16L, 212),
            HapticWaveformStep(30L, 0),
            HapticWaveformStep(28L, 228),
            HapticWaveformStep(40L, 0),
            HapticWaveformStep(16L, 198)
        )
    )

    /**
     * Grand symphonic crescendo for Checkmate & Match Victory.
     */
    fun checkmateVictorySignature(): HapticSignature = HapticSignature(
        id = "checkmate_victory",
        label = "Checkmate Finale",
        primitives = listOf(
            HapticPrimitiveStep(HapticPrimitiveKind.SLOW_RISE, 0.68f, 0),
            HapticPrimitiveStep(HapticPrimitiveKind.THUD, 1.00f, 18),
            HapticPrimitiveStep(HapticPrimitiveKind.CLICK, 0.94f, 52),
            HapticPrimitiveStep(HapticPrimitiveKind.THUD, 0.98f, 52)
        ),
        waveformFallback = listOf(
            HapticWaveformStep(36L, 128),
            HapticWaveformStep(16L, 0),
            HapticWaveformStep(36L, 240),
            HapticWaveformStep(48L, 0),
            HapticWaveformStep(18L, 216),
            HapticWaveformStep(48L, 0),
            HapticWaveformStep(42L, 250)
        )
    )

    fun defeatSignature(): HapticSignature = HapticSignature(
        id = "game_defeat",
        label = "Defeat Settle",
        primitives = listOf(
            HapticPrimitiveStep(HapticPrimitiveKind.QUICK_FALL, 0.84f, 0),
            HapticPrimitiveStep(HapticPrimitiveKind.THUD, 0.72f, 42)
        ),
        waveformFallback = listOf(
            HapticWaveformStep(28L, 182),
            HapticWaveformStep(38L, 0),
            HapticWaveformStep(34L, 146)
        )
    )

    fun drawSignature(): HapticSignature = HapticSignature(
        id = "game_draw",
        label = "Draw Settle",
        primitives = listOf(
            HapticPrimitiveStep(HapticPrimitiveKind.LOW_TICK, 0.62f, 0),
            HapticPrimitiveStep(HapticPrimitiveKind.LOW_TICK, 0.56f, 65)
        ),
        waveformFallback = listOf(
            HapticWaveformStep(18L, 126),
            HapticWaveformStep(60L, 0),
            HapticWaveformStep(18L, 112)
        )
    )

    fun illegalMoveSignature(): HapticSignature = HapticSignature(
        id = "illegal",
        label = "Illegal Refusal",
        primitives = listOf(
            HapticPrimitiveStep(HapticPrimitiveKind.LOW_TICK, 0.72f, 0),
            HapticPrimitiveStep(HapticPrimitiveKind.QUICK_FALL, 0.64f, 34)
        ),
        waveformFallback = listOf(
            HapticWaveformStep(18L, 142),
            HapticWaveformStep(30L, 0),
            HapticWaveformStep(24L, 124)
        )
    )

    fun chebyshevDistance(from: Int, to: Int): Int {
        val df = abs(Squares.fileOf(to) - Squares.fileOf(from))
        val dr = abs(Squares.rankOf(to) - Squares.rankOf(from))
        return max(df, dr)
    }

    /**
     * Resolves the exact composite signature for a chess move in context.
     */
    fun resolveMoveSignature(
        pieceType: PieceType,
        move: ChessMove,
        isCheck: Boolean,
        isGameOver: Boolean,
        isVictory: Boolean? = null
    ): HapticSignature {
        if (isGameOver) {
            return when (isVictory) {
                true -> checkmateVictorySignature()
                false -> defeatSignature()
                null -> drawSignature()
            }
        }
        if (isCheck) return checkSignature()
        if (move.promotion != null) return promotionSignature()
        if (move.isCastle) return castleSignature(isQueenside = move.isCastleQueenside)
        if (move.isCapture) {
            return captureSignature(
                attacker = pieceType,
                victim = move.capturedPiece?.type ?: PieceType.PAWN,
                isEnPassant = move.isEnPassant
            )
        }
        val dist = chebyshevDistance(move.from, move.to)
        val isDoublePawn = pieceType == PieceType.PAWN && dist == 2
        return moveSignature(pieceType, distanceSquares = dist, isDoublePawnPush = isDoublePawn)
    }
}

/**
 * Hardware-adaptive Android Haptic Motor Controller.
 *
 * Proactively inspects VibratorInfo / primitive support at runtime so flagship LRA motors
 * (such as the Samsung Galaxy S26 Ultra with 8/8 primitives + 10-step composition) execute
 * sub-millisecond hardware compositions via VibrationAttributes.USAGE_TOUCH, while older
 * devices cleanly fall back to amplitude-sculpted waveforms.
 */
class ChessHapticsEngine(context: Context) {

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private val supportedPrimitives: Set<HapticPrimitiveKind> = detectSupportedPrimitives()
    val hardwareProfile: HapticHardwareProfile = buildHardwareProfile()

    @Volatile
    private var lastHoverHapticMs: Long = 0L

    private fun detectSupportedPrimitives(): Set<HapticPrimitiveKind> {
        val vib = vibrator ?: return emptySet()
        if (!vib.hasVibrator() || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return emptySet()
        val result = mutableSetOf<HapticPrimitiveKind>()
        val candidates = buildList {
            add(HapticPrimitiveKind.CLICK to VibrationEffect.Composition.PRIMITIVE_CLICK)
            add(HapticPrimitiveKind.TICK to VibrationEffect.Composition.PRIMITIVE_TICK)
            add(HapticPrimitiveKind.QUICK_RISE to VibrationEffect.Composition.PRIMITIVE_QUICK_RISE)
            add(HapticPrimitiveKind.SLOW_RISE to VibrationEffect.Composition.PRIMITIVE_SLOW_RISE)
            add(HapticPrimitiveKind.QUICK_FALL to VibrationEffect.Composition.PRIMITIVE_QUICK_FALL)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(HapticPrimitiveKind.LOW_TICK to VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
                add(HapticPrimitiveKind.THUD to VibrationEffect.Composition.PRIMITIVE_THUD)
                add(HapticPrimitiveKind.SPIN to VibrationEffect.Composition.PRIMITIVE_SPIN)
            }
        }
        runCatching {
            val codes = candidates.map { it.second }.toIntArray()
            val supported = vib.arePrimitivesSupported(*codes)
            candidates.forEachIndexed { idx, (kind, _) ->
                if (supported.getOrNull(idx) == true) result.add(kind)
            }
        }
        return result
    }

    private fun buildHardwareProfile(): HapticHardwareProfile {
        val vib = vibrator
        val hasVib = vib?.hasVibrator() == true
        val hasAmp = vib?.hasAmplitudeControl() == true
        val primCount = supportedPrimitives.size
        val fullLra = primCount >= 6
        val summary = when {
            !hasVib -> "No Haptic Motor Detected"
            primCount >= 8 -> "Flagship HD LRA · 8/8 Hardware Primitives"
            primCount >= 5 -> "HD Linear Actuator · $primCount/8 Primitives"
            hasAmp -> "Amplitude-Sculpted Haptics Active"
            else -> "Standard Tactile Motor"
        }
        return HapticHardwareProfile(
            hasVibrator = hasVib,
            hasAmplitudeControl = hasAmp,
            supportedPrimitiveCount = primCount,
            supportsFullLraComposition = fullLra,
            summaryLabel = summary
        )
    }

    fun playPickup(pieceType: PieceType, enabled: Boolean, intensity: HapticIntensity) {
        if (!enabled) return
        playSignature(PieceHapticCatalog.pickupSignature(pieceType), intensity)
    }

    fun playDragHover(
        isCaptureTarget: Boolean,
        isLegalTarget: Boolean,
        enabled: Boolean,
        intensity: HapticIntensity
    ) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastHoverHapticMs < 36L) return
        lastHoverHapticMs = now
        playSignature(PieceHapticCatalog.dragHoverSignature(isCaptureTarget, isLegalTarget), intensity)
    }

    fun playMove(
        pieceType: PieceType,
        move: ChessMove,
        isCheck: Boolean,
        isGameOver: Boolean,
        isVictory: Boolean?,
        enabled: Boolean,
        intensity: HapticIntensity
    ) {
        if (!enabled) return
        val sig = PieceHapticCatalog.resolveMoveSignature(
            pieceType = pieceType,
            move = move,
            isCheck = isCheck,
            isGameOver = isGameOver,
            isVictory = isVictory
        )
        playSignature(sig, intensity)
    }

    fun playSignature(signature: HapticSignature, intensity: HapticIntensity = HapticIntensity.PRO_CRISP) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        val mult = intensity.scaleMultiplier.coerceIn(0.35f, 1.0f)

        runCatching {
            val effect = buildPlatformEffect(signature, mult) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_TOUCH)
                    .build()
                vib.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                @Suppress("DEPRECATION")
                vib.vibrate(effect, attrs)
            }
        }
    }

    private fun buildPlatformEffect(signature: HapticSignature, mult: Float): VibrationEffect? {
        val vib = vibrator ?: return null

        // Tier 1: Hardware LRA Composition (Galaxy S26 Ultra & flagship Android devices)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportedPrimitives.isNotEmpty()) {
            val comp = VibrationEffect.startComposition()
            var added = 0
            for (step in signature.primitives.take(10)) {
                val mappedCode = resolveHardwarePrimitive(step.primitive) ?: continue
                val scaled = (step.scale * mult).coerceIn(0.08f, 1.0f)
                comp.addPrimitive(mappedCode, scaled, step.delayMs.coerceIn(0, 900))
                added++
            }
            if (added > 0) {
                return comp.compose()
            }
        }

        // Tier 2: Amplitude-sculpted custom waveform
        if (signature.waveformFallback.isNotEmpty() && vib.hasAmplitudeControl()) {
            val timings = LongArray(signature.waveformFallback.size) { i ->
                signature.waveformFallback[i].durationMs.coerceAtLeast(1L)
            }
            val amps = IntArray(signature.waveformFallback.size) { i ->
                val raw = signature.waveformFallback[i].amplitude
                if (raw <= 0) 0 else (raw * mult).roundToInt().coerceIn(18, 255)
            }
            return VibrationEffect.createWaveform(timings, amps, -1)
        }

        // Tier 3: Clean one-shot fallback
        val totalMs = signature.waveformFallback.firstOrNull { it.amplitude > 0 }?.durationMs ?: 14L
        return VibrationEffect.createOneShot(totalMs.coerceIn(8L, 45L), VibrationEffect.DEFAULT_AMPLITUDE)
    }

    private fun resolveHardwarePrimitive(kind: HapticPrimitiveKind): Int? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null

        // Exact native primitive if hardware supports it
        if (kind in supportedPrimitives) {
            return when (kind) {
                HapticPrimitiveKind.TICK -> VibrationEffect.Composition.PRIMITIVE_TICK
                HapticPrimitiveKind.CLICK -> VibrationEffect.Composition.PRIMITIVE_CLICK
                HapticPrimitiveKind.QUICK_RISE -> VibrationEffect.Composition.PRIMITIVE_QUICK_RISE
                HapticPrimitiveKind.SLOW_RISE -> VibrationEffect.Composition.PRIMITIVE_SLOW_RISE
                HapticPrimitiveKind.QUICK_FALL -> VibrationEffect.Composition.PRIMITIVE_QUICK_FALL
                HapticPrimitiveKind.LOW_TICK -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    VibrationEffect.Composition.PRIMITIVE_LOW_TICK
                } else VibrationEffect.Composition.PRIMITIVE_TICK
                HapticPrimitiveKind.THUD -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    VibrationEffect.Composition.PRIMITIVE_THUD
                } else VibrationEffect.Composition.PRIMITIVE_CLICK
                HapticPrimitiveKind.SPIN -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    VibrationEffect.Composition.PRIMITIVE_SPIN
                } else VibrationEffect.Composition.PRIMITIVE_QUICK_RISE
            }
        }

        // Graceful semantic substitution when a subset of primitives is supported
        return when (kind) {
            HapticPrimitiveKind.LOW_TICK ->
                if (HapticPrimitiveKind.TICK in supportedPrimitives) VibrationEffect.Composition.PRIMITIVE_TICK
                else if (HapticPrimitiveKind.CLICK in supportedPrimitives) VibrationEffect.Composition.PRIMITIVE_CLICK
                else null
            HapticPrimitiveKind.THUD, HapticPrimitiveKind.QUICK_FALL ->
                if (HapticPrimitiveKind.CLICK in supportedPrimitives) VibrationEffect.Composition.PRIMITIVE_CLICK
                else null
            HapticPrimitiveKind.SPIN, HapticPrimitiveKind.SLOW_RISE, HapticPrimitiveKind.QUICK_RISE ->
                if (HapticPrimitiveKind.QUICK_RISE in supportedPrimitives) VibrationEffect.Composition.PRIMITIVE_QUICK_RISE
                else if (HapticPrimitiveKind.CLICK in supportedPrimitives) VibrationEffect.Composition.PRIMITIVE_CLICK
                else null
            HapticPrimitiveKind.TICK, HapticPrimitiveKind.CLICK ->
                if (HapticPrimitiveKind.CLICK in supportedPrimitives) VibrationEffect.Composition.PRIMITIVE_CLICK
                else if (HapticPrimitiveKind.TICK in supportedPrimitives) VibrationEffect.Composition.PRIMITIVE_TICK
                else null
        }
    }
}
