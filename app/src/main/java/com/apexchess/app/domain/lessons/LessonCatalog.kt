package com.apexchess.app.domain.lessons

import com.apexchess.app.core.chess.PieceType
import com.apexchess.app.core.chess.Squares
import com.apexchess.app.core.engine.EngineScore
import com.apexchess.app.domain.coach.ArrowStyle
import com.apexchess.app.domain.coach.BoardArrow

enum class LessonTrack(val title: String, val subtitle: String) {
    FUNDAMENTALS("Playing The Game", "Essential rules, piece values & checkmates"),
    TACTICS("Tactical Weapons", "Forks, pins, skewers & discovered attacks"),
    STRATEGY("Strategy & Endgames", "Center control, development & winning endgames")
}

data class LessonStep(
    val title: String,
    val coachMessage: String,
    val fen: String,
    val acceptedMovesUci: List<String>,
    val hintArrowFrom: String? = null,
    val hintArrowTo: String? = null,
    val successMessage: String,
    val evalScoreBefore: EngineScore? = null,
    val evalScoreAfter: EngineScore? = null
) {
    val hintArrow: BoardArrow?
        get() = if (hintArrowFrom != null && hintArrowTo != null) {
            BoardArrow(Squares.fromAlgebraic(hintArrowFrom), Squares.fromAlgebraic(hintArrowTo), ArrowStyle.HINT)
        } else null
}

data class ChessLesson(
    val id: String,
    val number: Int,
    val track: LessonTrack,
    val title: String,
    val subtitle: String,
    val iconPiece: PieceType,
    val steps: List<LessonStep>
)

/**
 * 13 interactive offline guided chess lessons across 3 structured learning tracks,
 * starting with the hands-on "How the Eval Bar Works" tutorial.
 */
object LessonCatalog {

    const val EVAL_BAR_LESSON_ID = "lesson_00_eval_bar"

    val allLessons: List<ChessLesson> = listOf(
        // --- FEATURED HANDS-ON EVAL BAR TUTORIAL ---
        ChessLesson(
            id = EVAL_BAR_LESSON_ID,
            number = 0,
            track = LessonTrack.FUNDAMENTALS,
            title = "How the Eval Bar Works",
            subtitle = "Watch +1.0, -3.0 & M1 move live as you play",
            iconPiece = PieceType.QUEEN,
            steps = listOf(
                LessonStep(
                    title = "0.00 Means Dead Even",
                    coachMessage = "The bar starts 50/50 at 0.00—White fill favors White, dark fill favors Black. Push your e2 pawn to e4 to claim the center!",
                    fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
                    acceptedMovesUci = listOf("e2e4", "d2d4"),
                    hintArrowFrom = "e2",
                    hintArrowTo = "e4",
                    successMessage = "Nice! The bar nudged to +0.30—a tiny edge for White because you grabbed center space.",
                    evalScoreBefore = EngineScore(isMate = false, value = 0),
                    evalScoreAfter = EngineScore(isMate = false, value = 30)
                ),
                LessonStep(
                    title = "Every +1.0 Equals One Pawn",
                    coachMessage = "A Bishop is worth 3 Pawns (+3.0). Capture Black's undefended Bishop on e5 with your Knight and watch White's bar surge!",
                    fen = "6k1/5ppp/8/4b3/8/5N2/5PPP/6K1 w - - 0 1",
                    acceptedMovesUci = listOf("f3e5"),
                    hintArrowFrom = "f3",
                    hintArrowTo = "e5",
                    successMessage = "Boom! The bar jumped to +3.20—roughly 3 pawns (a full Bishop) ahead for White!",
                    evalScoreBefore = EngineScore(isMate = false, value = 10),
                    evalScoreAfter = EngineScore(isMate = false, value = 320)
                ),
                LessonStep(
                    title = "Big Material Swings (+9.0)",
                    coachMessage = "A Queen is worth 9 points! Capture Black's undefended Queen on d4 with your Rook to see a decisive bar swing.",
                    fen = "6k1/5ppp/8/8/3q4/8/5PPP/3R2K1 w - - 0 1",
                    acceptedMovesUci = listOf("d1d4"),
                    hintArrowFrom = "d1",
                    hintArrowTo = "d4",
                    successMessage = "Huge swing! +9.00 means White is overwhelmingly winning—if Black won your Queen instead, it would show -9.00 in dark fill.",
                    evalScoreBefore = EngineScore(isMate = false, value = 20),
                    evalScoreAfter = EngineScore(isMate = false, value = 900)
                ),
                LessonStep(
                    title = "What M1 / M2 Means (Forced Mate!)",
                    coachMessage = "When the bar says M1 or M2, it fills 100%—meaning forced Checkmate! Slide your Queen to g7 to lock the bar at Checkmate.",
                    fen = "6k1/8/6K1/8/8/8/1Q6/8 w - - 0 1",
                    acceptedMovesUci = listOf("b2g7", "b2b8"),
                    hintArrowFrom = "b2",
                    hintArrowTo = "g7",
                    successMessage = "Checkmate! Now you can read the Eval Bar like a pro during games and reviews.",
                    evalScoreBefore = EngineScore(isMate = true, value = 1),
                    evalScoreAfter = EngineScore(isMate = true, value = 1)
                )
            )
        ),

        // --- TRACK 1: PLAYING THE GAME (FUNDAMENTALS) ---
        ChessLesson(
            id = "lesson_01_piece_values",
            number = 1,
            track = LessonTrack.FUNDAMENTALS,
            title = "Piece Values & Captures",
            subtitle = "Learn which captures gain material",
            iconPiece = PieceType.PAWN,
            steps = listOf(
                LessonStep(
                    title = "Take the Most Valuable Piece",
                    coachMessage = "A Queen is worth 9 points and a Rook is worth 5. Capture Black's undefended Queen with your Rook!",
                    fen = "6k1/5ppp/8/8/3q4/8/5PPP/3R2K1 w - - 0 1",
                    acceptedMovesUci = listOf("d1d4"),
                    hintArrowFrom = "d1",
                    hintArrowTo = "d4",
                    successMessage = "Great! Winning a 9-point Queen with your Rook decides the game immediately."
                ),
                LessonStep(
                    title = "Winning Trade: Minor for Rook",
                    coachMessage = "A Bishop (3 pts) capturing a Rook (5 pts) is called winning the exchange (+2). Capture the Rook on e5!",
                    fen = "6k1/5ppp/8/4r3/8/2B5/5PPP/6K1 w - - 0 1",
                    acceptedMovesUci = listOf("c3e5"),
                    hintArrowFrom = "c3",
                    hintArrowTo = "e5",
                    successMessage = "Excellent! Trading up in value builds a decisive material advantage."
                )
            )
        ),
        ChessLesson(
            id = "lesson_02_checkmate_basics",
            number = 2,
            track = LessonTrack.FUNDAMENTALS,
            title = "Delivering Checkmate",
            subtitle = "Trap the enemy king with zero escape squares",
            iconPiece = PieceType.QUEEN,
            steps = listOf(
                LessonStep(
                    title = "Queen Kiss of Death",
                    coachMessage = "Your King supports the g7 square. Slide your Queen along the diagonal to g7 for checkmate!",
                    fen = "6k1/8/6K1/8/8/8/1Q6/8 w - - 0 1",
                    acceptedMovesUci = listOf("b2g7", "b2b8"),
                    hintArrowFrom = "b2",
                    hintArrowTo = "g7",
                    successMessage = "Checkmate! The enemy King cannot capture your Queen because your King defends it."
                ),
                LessonStep(
                    title = "Edge-of-Board Rook Mate",
                    coachMessage = "Your King on f6 takes away all escape squares on the 7th rank. Swing your Rook to the 8th rank for checkmate!",
                    fen = "5k2/8/5K2/8/8/8/8/R7 w - - 0 1",
                    acceptedMovesUci = listOf("a1a8"),
                    hintArrowFrom = "a1",
                    hintArrowTo = "a8",
                    successMessage = "Checkmate! King and Rook working together trap the enemy King on the edge."
                )
            )
        ),
        ChessLesson(
            id = "lesson_03_castling_safety",
            number = 3,
            track = LessonTrack.FUNDAMENTALS,
            title = "Castling & King Safety",
            subtitle = "Tuck your king behind a pawn shield and activate the rook",
            iconPiece = PieceType.KING,
            steps = listOf(
                LessonStep(
                    title = "Castle Kingside (O-O)",
                    coachMessage = "Your Bishop and Knight have cleared the back rank. Castle kingside (move King e1 to g1) to protect your king!",
                    fen = "r1bqk2r/pppp1ppp/2n2n2/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4",
                    acceptedMovesUci = listOf("e1g1"),
                    hintArrowFrom = "e1",
                    hintArrowTo = "g1",
                    successMessage = "Perfect! Your King is safe on g1 and your Rook is ready to join the center."
                ),
                LessonStep(
                    title = "Castle Queenside (O-O-O)",
                    coachMessage = "When the queenside is clear, castling long (e1 to c1) immediately activates the Rook onto the central d-file!",
                    fen = "r3k2r/ppp2ppp/2n1bn2/3qp3/8/2NPBP2/PPP1Q1PP/R3K2R w KQkq - 2 9",
                    acceptedMovesUci = listOf("e1c1"),
                    hintArrowFrom = "e1",
                    hintArrowTo = "c1",
                    successMessage = "Nice! Queenside castling brings your Rook straight to d1."
                )
            )
        ),
        ChessLesson(
            id = "lesson_04_promotion_ep",
            number = 4,
            track = LessonTrack.FUNDAMENTALS,
            title = "Promotion & En Passant",
            subtitle = "Master the two special pawn rules",
            iconPiece = PieceType.PAWN,
            steps = listOf(
                LessonStep(
                    title = "Crown a New Queen",
                    coachMessage = "Push your pawn to the 8th rank to promote it into a Queen and deliver checkmate!",
                    fen = "6k1/4Pppp/8/8/8/8/6PP/6K1 w - - 0 1",
                    acceptedMovesUci = listOf("e7e8q", "e7e8r"),
                    hintArrowFrom = "e7",
                    hintArrowTo = "e8",
                    successMessage = "Boom! Promoting to a Queen or Rook delivers instant back-rank checkmate."
                ),
                LessonStep(
                    title = "Capture En Passant",
                    coachMessage = "Black just pushed f7-f5 past your e5 pawn. Capture en passant on f6 before the chance disappears!",
                    fen = "4k3/8/8/4Pp2/8/8/8/4K3 w - f6 0 1",
                    acceptedMovesUci = listOf("e5f6"),
                    hintArrowFrom = "e5",
                    hintArrowTo = "f6",
                    successMessage = "Well done! En passant must be played immediately on the very next turn."
                )
            )
        ),

        // --- TRACK 2: TACTICAL WEAPONS ---
        ChessLesson(
            id = "lesson_05_royal_fork",
            number = 5,
            track = LessonTrack.TACTICS,
            title = "The Royal Fork",
            subtitle = "Attack two valuable pieces at the same time",
            iconPiece = PieceType.KNIGHT,
            steps = listOf(
                LessonStep(
                    title = "Knight Fork on King & Queen",
                    coachMessage = "Knights are the ultimate forking pieces. Jump your Knight to attack Black's King and Queen simultaneously!",
                    fen = "4k3/8/4q3/8/2N5/8/8/6K1 w - - 0 1",
                    acceptedMovesUci = listOf("c4d6"),
                    hintArrowFrom = "c4",
                    hintArrowTo = "d6",
                    successMessage = "Royal fork! The King must move out of check, leaving the Queen for the taking."
                ),
                LessonStep(
                    title = "Forking King & Rook on c7",
                    coachMessage = "Look at the weak c7 square. Jump your Knight there to fork the King on e8 and Rook on a8!",
                    fen = "r3k3/pp3ppp/8/1N6/8/8/PPP2PPP/4K3 w - - 0 1",
                    acceptedMovesUci = listOf("b5c7"),
                    hintArrowFrom = "b5",
                    hintArrowTo = "c7",
                    successMessage = "Classic c7 fork—winning a full Rook cleanly!"
                )
            )
        ),
        ChessLesson(
            id = "lesson_06_pins",
            number = 6,
            track = LessonTrack.TACTICS,
            title = "Absolute & Relative Pins",
            subtitle = "Immobilize an enemy piece against their King or Queen",
            iconPiece = PieceType.BISHOP,
            steps = listOf(
                LessonStep(
                    title = "Pin the Queen to the King",
                    coachMessage = "Use your Rook on the open e-file to pin Black's Queen directly to the Black King!",
                    fen = "4k3/8/4q3/8/8/8/8/R5K1 w - - 0 1",
                    acceptedMovesUci = listOf("a1e1"),
                    hintArrowFrom = "a1",
                    hintArrowTo = "e1",
                    successMessage = "Pinned! The Black Queen cannot step off the e-file without exposing the King."
                ),
                LessonStep(
                    title = "Diagonal Bishop Pin",
                    coachMessage = "Move your Bishop to pin Black's Rook on f6 directly to the King on h8!",
                    fen = "7k/6pp/5r2/8/8/8/1B4PP/6K1 w - - 0 1",
                    acceptedMovesUci = listOf("b2f6"),
                    hintArrowFrom = "b2",
                    hintArrowTo = "f6",
                    successMessage = "Clean win! Even better than pinning—capturing the pinned Rook wins material on the spot."
                )
            )
        ),
        ChessLesson(
            id = "lesson_07_skewers",
            number = 7,
            track = LessonTrack.TACTICS,
            title = "Skewers & X-Rays",
            subtitle = "Force a high-value piece to move and win what stands behind it",
            iconPiece = PieceType.ROOK,
            steps = listOf(
                LessonStep(
                    title = "Rook Skewer Along the 8th Rank",
                    coachMessage = "Check Black's King from the side so it must step aside and leave the Rook on h8 undefended!",
                    fen = "4k2r/8/8/8/8/8/8/R5K1 w - - 0 1",
                    acceptedMovesUci = listOf("a1a8"),
                    hintArrowFrom = "a1",
                    hintArrowTo = "a8",
                    successMessage = "Skewer! Once the King moves, Rxh8 wins the Rook."
                ),
                LessonStep(
                    title = "Bishop Skewer on the Long Diagonal",
                    coachMessage = "Check Black's King along the diagonal so the Queen sitting behind it falls!",
                    fen = "q7/1k6/8/8/8/8/8/3B2K1 w - - 0 1",
                    acceptedMovesUci = listOf("d1f3"),
                    hintArrowFrom = "d1",
                    hintArrowTo = "f3",
                    successMessage = "Clean skewer! Your bishop on f3 checks the king and wins the queen behind it."
                )
            )
        ),
        ChessLesson(
            id = "lesson_08_back_rank",
            number = 8,
            track = LessonTrack.TACTICS,
            title = "Back-Rank Checkmates",
            subtitle = "Punish a king trapped behind its own pawns",
            iconPiece = PieceType.ROOK,
            steps = listOf(
                LessonStep(
                    title = "Classic Back-Rank Mate",
                    coachMessage = "Black's pawns on f7, g7, h7 box in the King. Invade the 8th rank with your Rook for checkmate!",
                    fen = "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1",
                    acceptedMovesUci = listOf("d1d8"),
                    hintArrowFrom = "d1",
                    hintArrowTo = "d8",
                    successMessage = "Checkmate! Always watch for back-rank weakness—and give your own king luft (h3/h6)!"
                ),
                LessonStep(
                    title = "Deflect the Back-Rank Defender",
                    coachMessage = "Black's Rook on e8 guards d8. Sacrifice your Queen on d8 or take on e8 to break through!",
                    fen = "4r1k1/5ppp/8/8/8/8/3Q1PPP/3R2K1 w - - 0 1",
                    acceptedMovesUci = listOf("d2d8", "d2e1"),
                    hintArrowFrom = "d2",
                    hintArrowTo = "d8",
                    successMessage = "Brilliant deflection! After Rxd8, Rxd8# finishes the game."
                )
            )
        ),

        // --- TRACK 3: STRATEGY & ENDGAMES ---
        ChessLesson(
            id = "lesson_09_center_control",
            number = 9,
            track = LessonTrack.STRATEGY,
            title = "Controlling the Center",
            subtitle = "Claim d4, d5, e4, and e5 from move one",
            iconPiece = PieceType.PAWN,
            steps = listOf(
                LessonStep(
                    title = "Stake a Full Pawn Center",
                    coachMessage = "Black played passively with 1...a6. Claim the entire center by advancing your d-pawn two squares!",
                    fen = "rnbqkbnr/1ppppppp/p7/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2",
                    acceptedMovesUci = listOf("d2d4"),
                    hintArrowFrom = "d2",
                    hintArrowTo = "d4",
                    successMessage = "Textbook! Pawns on e4 and d4 control huge space and open diagonals for both Bishops."
                )
            )
        ),
        ChessLesson(
            id = "lesson_10_development",
            number = 10,
            track = LessonTrack.STRATEGY,
            title = "Developing With Tempo",
            subtitle = "Bring pieces out while creating immediate threats",
            iconPiece = PieceType.KNIGHT,
            steps = listOf(
                LessonStep(
                    title = "Develop and Attack the e5 Pawn",
                    coachMessage = "Develop your kingside Knight toward the center so it immediately attacks Black's undefended e5 pawn!",
                    fen = "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2",
                    acceptedMovesUci = listOf("g1f3"),
                    hintArrowFrom = "g1",
                    hintArrowTo = "f3",
                    successMessage = "2. Nf3 develops a piece, prepares castling, and forces Black to defend e5!"
                ),
                LessonStep(
                    title = "Punish an Early Queen Sortie",
                    coachMessage = "Black brought the Queen out early to d5. Develop your Knight to c3 to gain time by attacking it!",
                    fen = "rnb1kbnr/ppp1pppp/8/3q4/8/8/PPPP1PPP/RNBQKBNR w KQkq - 0 3",
                    acceptedMovesUci = listOf("b1c3"),
                    hintArrowFrom = "b1",
                    hintArrowTo = "c3",
                    successMessage = "Nc3 develops with tempo—Black must waste another turn moving the Queen again!"
                )
            )
        ),
        ChessLesson(
            id = "lesson_11_opposition",
            number = 11,
            track = LessonTrack.STRATEGY,
            title = "King & Pawn Opposition",
            subtitle = "Lead with your king to escort a passed pawn to promotion",
            iconPiece = PieceType.KING,
            steps = listOf(
                LessonStep(
                    title = "Take Direct Opposition",
                    coachMessage = "In king-and-pawn endgames, put your King directly in front of your pawn and face the enemy King. Step to e6!",
                    fen = "4k3/8/8/4K3/4P3/8/8/8 w - - 0 1",
                    acceptedMovesUci = listOf("e5e6", "e5d6", "e5f6"),
                    hintArrowFrom = "e5",
                    hintArrowTo = "d6",
                    successMessage = "Strong endgame technique! Advancing your King ahead of the pawn secures the promotion square."
                )
            )
        ),
        ChessLesson(
            id = "lesson_12_ladder_mate",
            number = 12,
            track = LessonTrack.STRATEGY,
            title = "Ladder Mate Finish",
            subtitle = "Use two heavy pieces to push the enemy king to the edge",
            iconPiece = PieceType.ROOK,
            steps = listOf(
                LessonStep(
                    title = "Deliver the Final Ladder Checkmate",
                    coachMessage = "Your Rook on b7 cuts off the 7th rank. Swing your other Rook up to the 8th rank for checkmate!",
                    fen = "4k3/1R6/8/8/8/8/8/R5K1 w - - 0 1",
                    acceptedMovesUci = listOf("a1a8"),
                    hintArrowFrom = "a1",
                    hintArrowTo = "a8",
                    successMessage = "Checkmate! The two-rook ladder is the cleanest forced checkmate pattern to master."
                )
            )
        )
    )

    fun findById(id: String): ChessLesson =
        allLessons.firstOrNull { it.id == id } ?: allLessons.first()

    fun nextUncompleted(completedIds: Set<String>): ChessLesson =
        allLessons.firstOrNull { it.id !in completedIds } ?: allLessons.last()
}
