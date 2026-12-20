package com.apexchess.app.core.chess

import kotlin.math.abs

/**
 * Pure-Kotlin FIDE legal move generator, attack map engine, and game termination evaluator.
 */
object MoveGenerator {

    private val KNIGHT_OFFSETS = arrayOf(
        intArrayOf(-2, -1), intArrayOf(-2, 1), intArrayOf(-1, -2), intArrayOf(-1, 2),
        intArrayOf(1, -2), intArrayOf(1, 2), intArrayOf(2, -1), intArrayOf(2, 1)
    )

    private val KING_OFFSETS = arrayOf(
        intArrayOf(-1, -1), intArrayOf(-1, 0), intArrayOf(-1, 1), intArrayOf(0, -1),
        intArrayOf(0, 1), intArrayOf(1, -1), intArrayOf(1, 0), intArrayOf(1, 1)
    )

    private val BISHOP_DIRS = arrayOf(
        intArrayOf(-1, -1), intArrayOf(-1, 1), intArrayOf(1, -1), intArrayOf(1, 1)
    )

    private val ROOK_DIRS = arrayOf(
        intArrayOf(-1, 0), intArrayOf(1, 0), intArrayOf(0, -1), intArrayOf(0, 1)
    )

    private val QUEEN_DIRS = BISHOP_DIRS + ROOK_DIRS

    fun isInCheck(state: BoardState, color: PieceColor = state.sideToMove): Boolean {
        val kingSq = state.kingSquare(color)
        if (kingSq < 0) return false
        return isSquareAttacked(state.squares, kingSq, color.opposite)
    }

    fun isSquareAttacked(squares: Array<Piece?>, targetSq: Int, byColor: PieceColor): Boolean {
        val tf = Squares.fileOf(targetSq)
        val tr = Squares.rankOf(targetSq)

        // Pawn attacks
        val pawnSourceRank = if (byColor == PieceColor.WHITE) tr - 1 else tr + 1
        if (pawnSourceRank in 0..7) {
            for (df in intArrayOf(-1, 1)) {
                val pf = tf + df
                if (pf in 0..7) {
                    val p = squares[Squares.of(pf, pawnSourceRank)]
                    if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
                }
            }
        }

        // Knight attacks
        for (o in KNIGHT_OFFSETS) {
            val nf = tf + o[0]
            val nr = tr + o[1]
            if (nf in 0..7 && nr in 0..7) {
                val p = squares[Squares.of(nf, nr)]
                if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
            }
        }

        // King attacks
        for (o in KING_OFFSETS) {
            val kf = tf + o[0]
            val kr = tr + o[1]
            if (kf in 0..7 && kr in 0..7) {
                val p = squares[Squares.of(kf, kr)]
                if (p != null && p.color == byColor && p.type == PieceType.KING) return true
            }
        }

        // Diagonal sliders (Bishop / Queen)
        for (d in BISHOP_DIRS) {
            var f = tf + d[0]
            var r = tr + d[1]
            while (f in 0..7 && r in 0..7) {
                val p = squares[Squares.of(f, r)]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                f += d[0]
                r += d[1]
            }
        }

        // Orthogonal sliders (Rook / Queen)
        for (d in ROOK_DIRS) {
            var f = tf + d[0]
            var r = tr + d[1]
            while (f in 0..7 && r in 0..7) {
                val p = squares[Squares.of(f, r)]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                f += d[0]
                r += d[1]
            }
        }

        return false
    }

    /**
     * Returns all squares containing pieces of [byColor] that directly attack [targetSq].
     */
    fun attackersOf(squares: Array<Piece?>, targetSq: Int, byColor: PieceColor): List<Int> {
        val result = mutableListOf<Int>()
        val tf = Squares.fileOf(targetSq)
        val tr = Squares.rankOf(targetSq)

        val pawnSourceRank = if (byColor == PieceColor.WHITE) tr - 1 else tr + 1
        if (pawnSourceRank in 0..7) {
            for (df in intArrayOf(-1, 1)) {
                val pf = tf + df
                if (pf in 0..7) {
                    val sq = Squares.of(pf, pawnSourceRank)
                    val p = squares[sq]
                    if (p != null && p.color == byColor && p.type == PieceType.PAWN) result.add(sq)
                }
            }
        }

        for (o in KNIGHT_OFFSETS) {
            val nf = tf + o[0]
            val nr = tr + o[1]
            if (nf in 0..7 && nr in 0..7) {
                val sq = Squares.of(nf, nr)
                val p = squares[sq]
                if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) result.add(sq)
            }
        }

        for (o in KING_OFFSETS) {
            val kf = tf + o[0]
            val kr = tr + o[1]
            if (kf in 0..7 && kr in 0..7) {
                val sq = Squares.of(kf, kr)
                val p = squares[sq]
                if (p != null && p.color == byColor && p.type == PieceType.KING) result.add(sq)
            }
        }

        for (d in BISHOP_DIRS) {
            var f = tf + d[0]
            var r = tr + d[1]
            while (f in 0..7 && r in 0..7) {
                val sq = Squares.of(f, r)
                val p = squares[sq]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        result.add(sq)
                    }
                    break
                }
                f += d[0]
                r += d[1]
            }
        }

        for (d in ROOK_DIRS) {
            var f = tf + d[0]
            var r = tr + d[1]
            while (f in 0..7 && r in 0..7) {
                val sq = Squares.of(f, r)
                val p = squares[sq]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        result.add(sq)
                    }
                    break
                }
                f += d[0]
                r += d[1]
            }
        }

        return result
    }

    /**
     * Generates all strictly legal moves for [state.sideToMove].
     */
    fun generateLegalMoves(state: BoardState): List<ChessMove> {
        val pseudo = generatePseudoLegalMoves(state)
        val mover = state.sideToMove
        val legal = ArrayList<ChessMove>(pseudo.size)
        for (move in pseudo) {
            val nextSquares = applyMoveToArray(state.squares, move)
            val kingSq = findKing(nextSquares, mover)
            if (kingSq >= 0 && !isSquareAttacked(nextSquares, kingSq, mover.opposite)) {
                legal.add(move)
            }
        }
        return legal
    }

    fun generateLegalMovesFrom(state: BoardState, fromSquare: Int): List<ChessMove> =
        generateLegalMoves(state).filter { it.from == fromSquare }

    fun findMoveByUci(state: BoardState, uci: String): ChessMove? {
        val normalized = uci.trim().lowercase()
        return generateLegalMoves(state).firstOrNull { it.toUci() == normalized }
    }

    fun applyMove(state: BoardState, move: ChessMove): BoardState {
        val mover = state.sideToMove
        val movingPiece = state.squares[move.from]
            ?: error("No piece at source square ${Squares.toAlgebraic(move.from)}")
        val nextSquares = applyMoveToArray(state.squares, move)

        // Update castling rights
        var wk = state.castlingRights.whiteKingside
        var wq = state.castlingRights.whiteQueenside
        var bk = state.castlingRights.blackKingside
        var bq = state.castlingRights.blackQueenside

        if (move.from == Squares.E1 || move.to == Squares.E1) { wk = false; wq = false }
        if (move.from == Squares.H1 || move.to == Squares.H1) wk = false
        if (move.from == Squares.A1 || move.to == Squares.A1) wq = false
        if (move.from == Squares.E8 || move.to == Squares.E8) { bk = false; bq = false }
        if (move.from == Squares.H8 || move.to == Squares.H8) bk = false
        if (move.from == Squares.A8 || move.to == Squares.A8) bq = false

        val nextCastling = CastlingRights(wk, wq, bk, bq)

        // Update en passant square (only on double pawn push)
        val nextEp = if (movingPiece.type == PieceType.PAWN && abs(Squares.rankOf(move.to) - Squares.rankOf(move.from)) == 2) {
            Squares.of(Squares.fileOf(move.from), (Squares.rankOf(move.from) + Squares.rankOf(move.to)) / 2)
        } else {
            null
        }

        val nextHalfMove = if (movingPiece.type == PieceType.PAWN || move.isCapture) 0 else state.halfMoveClock + 1
        val nextFullMove = if (mover == PieceColor.BLACK) state.fullMoveNumber + 1 else state.fullMoveNumber
        val nextSide = mover.opposite
        val nextHash = Zobrist.compute(nextSquares, nextSide, nextCastling, nextEp)

        val nextCounts = if (nextHalfMove == 0) {
            mapOf(nextHash to 1)
        } else {
            val mutable = state.positionCounts.toMutableMap()
            mutable[nextHash] = (mutable[nextHash] ?: 0) + 1
            mutable
        }

        return BoardState(
            squares = nextSquares,
            sideToMove = nextSide,
            castlingRights = nextCastling,
            enPassantSquare = nextEp,
            halfMoveClock = nextHalfMove,
            fullMoveNumber = nextFullMove,
            zobristHash = nextHash,
            positionCounts = nextCounts
        )
    }

    fun evaluateOutcome(state: BoardState): GameOutcome {
        val legalMoves = generateLegalMoves(state)
        if (legalMoves.isEmpty()) {
            return if (isInCheck(state)) {
                GameOutcome(GameTermination.CHECKMATE, winner = state.sideToMove.opposite)
            } else {
                GameOutcome(GameTermination.STALEMATE, winner = null)
            }
        }
        if (state.halfMoveClock >= 100) {
            return GameOutcome(GameTermination.DRAW_FIFTY_MOVE, winner = null)
        }
        if ((state.positionCounts[state.zobristHash] ?: 0) >= 3) {
            return GameOutcome(GameTermination.DRAW_THREEFOLD, winner = null)
        }
        if (isInsufficientMaterial(state.squares)) {
            return GameOutcome(GameTermination.DRAW_INSUFFICIENT_MATERIAL, winner = null)
        }
        return GameOutcome(GameTermination.IN_PROGRESS, winner = null)
    }

    fun isInsufficientMaterial(squares: Array<Piece?>): Boolean {
        val whiteMinors = mutableListOf<Pair<PieceType, Int>>()
        val blackMinors = mutableListOf<Pair<PieceType, Int>>()
        for (sq in 0 until 64) {
            val p = squares[sq] ?: continue
            when (p.type) {
                PieceType.PAWN, PieceType.ROOK, PieceType.QUEEN -> return false
                PieceType.KNIGHT, PieceType.BISHOP -> {
                    if (p.color == PieceColor.WHITE) whiteMinors.add(p.type to sq)
                    else blackMinors.add(p.type to sq)
                }
                PieceType.KING -> Unit
            }
        }
        val totalMinors = whiteMinors.size + blackMinors.size
        if (totalMinors <= 1) return true
        if (whiteMinors.size == 1 && blackMinors.size == 1 &&
            whiteMinors[0].first == PieceType.BISHOP &&
            blackMinors[0].first == PieceType.BISHOP &&
            Squares.isLightSquare(whiteMinors[0].second) == Squares.isLightSquare(blackMinors[0].second)
        ) {
            return true
        }
        return false
    }

    /**
     * Fast Static Exchange Evaluation (SEE) on [move.to] in pawn units.
     * Negative values indicate the move gives away material on the destination square
     * (useful for Brilliant sacrifice detection and hanging-piece warnings).
     */
    fun staticExchangeEval(state: BoardState, move: ChessMove): Int {
        val movingPiece = state.pieceAt(move.from) ?: return 0
        val gain = IntArray(32)
        val simSquares = state.squares.copyOf()

        var d = 0
        val initialCapturedValue = when {
            move.isEnPassant -> PieceType.PAWN.materialValue
            move.capturedPiece != null -> move.capturedPiece.type.materialValue
            else -> 0
        }
        val promotedBonus = if (move.promotion != null) {
            move.promotion.materialValue - PieceType.PAWN.materialValue
        } else 0

        gain[0] = initialCapturedValue + promotedBonus

        // Execute initial move on simSquares
        val placedType = move.promotion ?: movingPiece.type
        simSquares[move.from] = null
        if (move.isEnPassant) {
            val capSq = Squares.of(Squares.fileOf(move.to), Squares.rankOf(move.from))
            simSquares[capSq] = null
        }
        simSquares[move.to] = Piece(placedType, movingPiece.color)

        var currentOccupantVal = if (placedType == PieceType.KING) 100 else placedType.materialValue
        var side = movingPiece.color.opposite

        while (d < 30) {
            val attackers = attackersOf(simSquares, move.to, side)
            if (attackers.isEmpty()) break
            // Pick least valuable attacker
            val lvaSq = attackers.minByOrNull { sq ->
                val t = simSquares[sq]!!.type
                if (t == PieceType.KING) 100 else t.materialValue
            } ?: break
            val lva = simSquares[lvaSq]!!

            d++
            gain[d] = currentOccupantVal - gain[d - 1]
            if (maxOf(-gain[d - 1], gain[d]) < 0) break

            simSquares[lvaSq] = null
            simSquares[move.to] = lva
            currentOccupantVal = if (lva.type == PieceType.KING) 100 else lva.type.materialValue
            side = side.opposite
        }

        while (--d >= 0) {
            gain[d] = -maxOf(-gain[d], gain[d + 1])
        }
        return gain[0]
    }

    /** Perft node counter for exact FIDE move-generation verification. */
    fun perft(state: BoardState, depth: Int): Long {
        if (depth == 0) return 1L
        val moves = generateLegalMoves(state)
        if (depth == 1) return moves.size.toLong()
        var nodes = 0L
        for (move in moves) {
            nodes += perft(applyMove(state, move), depth - 1)
        }
        return nodes
    }

    private fun generatePseudoLegalMoves(state: BoardState): List<ChessMove> {
        val moves = ArrayList<ChessMove>(48)
        val color = state.sideToMove
        val enemy = color.opposite
        val squares = state.squares

        for (sq in 0 until 64) {
            val piece = squares[sq] ?: continue
            if (piece.color != color) continue
            val f = Squares.fileOf(sq)
            val r = Squares.rankOf(sq)

            when (piece.type) {
                PieceType.PAWN -> {
                    val dir = if (color == PieceColor.WHITE) 1 else -1
                    val startRank = if (color == PieceColor.WHITE) 1 else 6
                    val promoRank = if (color == PieceColor.WHITE) 7 else 0
                    val nextR = r + dir

                    if (nextR in 0..7) {
                        val oneStep = Squares.of(f, nextR)
                        if (squares[oneStep] == null) {
                            if (nextR == promoRank) {
                                for (promo in PieceType.PROMOTIONS) {
                                    moves.add(ChessMove(sq, oneStep, promotion = promo))
                                }
                            } else {
                                moves.add(ChessMove(sq, oneStep))
                                if (r == startRank) {
                                    val twoStep = Squares.of(f, r + 2 * dir)
                                    if (squares[twoStep] == null) {
                                        moves.add(ChessMove(sq, twoStep))
                                    }
                                }
                            }
                        }

                        // Diagonal captures & en passant
                        for (df in intArrayOf(-1, 1)) {
                            val cf = f + df
                            if (cf !in 0..7) continue
                            val capSq = Squares.of(cf, nextR)
                            val target = squares[capSq]
                            if (target != null && target.color == enemy) {
                                if (nextR == promoRank) {
                                    for (promo in PieceType.PROMOTIONS) {
                                        moves.add(ChessMove(sq, capSq, promotion = promo, capturedPiece = target))
                                    }
                                } else {
                                    moves.add(ChessMove(sq, capSq, capturedPiece = target))
                                }
                            } else if (state.enPassantSquare != null && capSq == state.enPassantSquare) {
                                val epVictimSq = Squares.of(cf, r)
                                val epVictim = squares[epVictimSq]
                                moves.add(
                                    ChessMove(
                                        from = sq,
                                        to = capSq,
                                        isEnPassant = true,
                                        capturedPiece = epVictim
                                    )
                                )
                            }
                        }
                    }
                }

                PieceType.KNIGHT -> {
                    for (o in KNIGHT_OFFSETS) {
                        val nf = f + o[0]
                        val nr = r + o[1]
                        if (nf in 0..7 && nr in 0..7) {
                            val to = Squares.of(nf, nr)
                            val target = squares[to]
                            if (target == null || target.color == enemy) {
                                moves.add(ChessMove(sq, to, capturedPiece = target))
                            }
                        }
                    }
                }

                PieceType.BISHOP -> addSliderMoves(squares, sq, f, r, enemy, BISHOP_DIRS, moves)
                PieceType.ROOK -> addSliderMoves(squares, sq, f, r, enemy, ROOK_DIRS, moves)
                PieceType.QUEEN -> addSliderMoves(squares, sq, f, r, enemy, QUEEN_DIRS, moves)

                PieceType.KING -> {
                    for (o in KING_OFFSETS) {
                        val kf = f + o[0]
                        val kr = r + o[1]
                        if (kf in 0..7 && kr in 0..7) {
                            val to = Squares.of(kf, kr)
                            val target = squares[to]
                            if (target == null || target.color == enemy) {
                                moves.add(ChessMove(sq, to, capturedPiece = target))
                            }
                        }
                    }
                    addCastlingMoves(state, sq, color, moves)
                }
            }
        }
        return moves
    }

    private fun addSliderMoves(
        squares: Array<Piece?>,
        fromSq: Int,
        fromFile: Int,
        fromRank: Int,
        enemy: PieceColor,
        dirs: Array<IntArray>,
        out: MutableList<ChessMove>
    ) {
        for (d in dirs) {
            var f = fromFile + d[0]
            var r = fromRank + d[1]
            while (f in 0..7 && r in 0..7) {
                val to = Squares.of(f, r)
                val target = squares[to]
                if (target == null) {
                    out.add(ChessMove(fromSq, to))
                } else {
                    if (target.color == enemy) {
                        out.add(ChessMove(fromSq, to, capturedPiece = target))
                    }
                    break
                }
                f += d[0]
                r += d[1]
            }
        }
    }

    private fun addCastlingMoves(
        state: BoardState,
        kingSq: Int,
        color: PieceColor,
        out: MutableList<ChessMove>
    ) {
        val enemy = color.opposite
        val squares = state.squares
        if (isSquareAttacked(squares, kingSq, enemy)) return

        if (color == PieceColor.WHITE && kingSq == Squares.E1) {
            if (state.castlingRights.whiteKingside &&
                squares[Squares.F1] == null &&
                squares[Squares.G1] == null &&
                squares[Squares.H1] == Piece(PieceType.ROOK, PieceColor.WHITE) &&
                !isSquareAttacked(squares, Squares.F1, enemy) &&
                !isSquareAttacked(squares, Squares.G1, enemy)
            ) {
                out.add(ChessMove(Squares.E1, Squares.G1, isCastleKingside = true))
            }
            if (state.castlingRights.whiteQueenside &&
                squares[Squares.D1] == null &&
                squares[Squares.C1] == null &&
                squares[Squares.B1] == null &&
                squares[Squares.A1] == Piece(PieceType.ROOK, PieceColor.WHITE) &&
                !isSquareAttacked(squares, Squares.D1, enemy) &&
                !isSquareAttacked(squares, Squares.C1, enemy)
            ) {
                out.add(ChessMove(Squares.E1, Squares.C1, isCastleQueenside = true))
            }
        } else if (color == PieceColor.BLACK && kingSq == Squares.E8) {
            if (state.castlingRights.blackKingside &&
                squares[Squares.F8] == null &&
                squares[Squares.G8] == null &&
                squares[Squares.H8] == Piece(PieceType.ROOK, PieceColor.BLACK) &&
                !isSquareAttacked(squares, Squares.F8, enemy) &&
                !isSquareAttacked(squares, Squares.G8, enemy)
            ) {
                out.add(ChessMove(Squares.E8, Squares.G8, isCastleKingside = true))
            }
            if (state.castlingRights.blackQueenside &&
                squares[Squares.D8] == null &&
                squares[Squares.C8] == null &&
                squares[Squares.B8] == null &&
                squares[Squares.A8] == Piece(PieceType.ROOK, PieceColor.BLACK) &&
                !isSquareAttacked(squares, Squares.D8, enemy) &&
                !isSquareAttacked(squares, Squares.C8, enemy)
            ) {
                out.add(ChessMove(Squares.E8, Squares.C8, isCastleQueenside = true))
            }
        }
    }

    private fun applyMoveToArray(squares: Array<Piece?>, move: ChessMove): Array<Piece?> {
        val copy = squares.copyOf()
        val piece = copy[move.from]!!
        copy[move.from] = null

        if (move.isEnPassant) {
            val capturedPawnSq = Squares.of(Squares.fileOf(move.to), Squares.rankOf(move.from))
            copy[capturedPawnSq] = null
        }

        if (move.isCastleKingside) {
            val rank = Squares.rankOf(move.from)
            copy[Squares.of(7, rank)] = null
            copy[Squares.of(5, rank)] = Piece(PieceType.ROOK, piece.color)
        } else if (move.isCastleQueenside) {
            val rank = Squares.rankOf(move.from)
            copy[Squares.of(0, rank)] = null
            copy[Squares.of(3, rank)] = Piece(PieceType.ROOK, piece.color)
        }

        copy[move.to] = if (move.promotion != null) Piece(move.promotion, piece.color) else piece
        return copy
    }

    private fun findKing(squares: Array<Piece?>, color: PieceColor): Int {
        for (sq in 0 until 64) {
            val p = squares[sq]
            if (p != null && p.type == PieceType.KING && p.color == color) return sq
        }
        return -1
    }
}
