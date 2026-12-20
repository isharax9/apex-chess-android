package com.apexchess.app.core.chess

data class ParsedPgn(
    val headers: Map<String, String>,
    val startFen: String,
    val moves: List<ChessMove>,
    val sanMoves: List<String>,
    val result: String
)

object PgnCodec {

    private val HEADER_REGEX = Regex("""\[(\w+)\s+"([^"]*)"\]""")

    fun export(
        moves: List<ChessMove>,
        startFen: String = BoardState.START_FEN,
        whiteName: String = "Player",
        blackName: String = "Stockfish",
        result: String = "*",
        event: String = "Apex Chess Game",
        date: String = "2026.12.20",
        eco: String? = null,
        opening: String? = null
    ): String = buildString {
        appendLine("""[Event "$event"]""")
        appendLine("""[Site "Apex Chess Android"]""")
        appendLine("""[Date "$date"]""")
        appendLine("""[White "$whiteName"]""")
        appendLine("""[Black "$blackName"]""")
        appendLine("""[Result "$result"]""")
        if (!eco.isNullOrBlank()) appendLine("""[ECO "$eco"]""")
        if (!opening.isNullOrBlank()) appendLine("""[Opening "$opening"]""")
        if (startFen != BoardState.START_FEN) {
            appendLine("""[SetUp "1"]""")
            appendLine("""[FEN "$startFen"]""")
        }
        appendLine()

        var state = FenCodec.parse(startFen)
        val tokens = mutableListOf<String>()
        for ((index, move) in moves.withIndex()) {
            if (state.sideToMove == PieceColor.WHITE) {
                tokens.add("${state.fullMoveNumber}.")
            } else if (index == 0) {
                tokens.add("${state.fullMoveNumber}...")
            }
            tokens.add(SanFormatter.toSan(state, move))
            state = MoveGenerator.applyMove(state, move)
        }
        tokens.add(result)
        append(tokens.joinToString(" "))
    }

    fun parse(pgnText: String): ParsedPgn {
        val headers = LinkedHashMap<String, String>()
        val bodyBuilder = StringBuilder()

        for (line in pgnText.lines()) {
            val trimmed = line.trim()
            val match = HEADER_REGEX.matchEntire(trimmed)
            if (match != null) {
                headers[match.groupValues[1]] = match.groupValues[2]
            } else if (!trimmed.startsWith("%")) {
                bodyBuilder.append(' ').append(trimmed)
            }
        }

        val cleanedBody = stripCommentsAndVariations(bodyBuilder.toString())
        val startFen = headers["FEN"] ?: BoardState.START_FEN
        var state = FenCodec.parse(startFen)

        val moves = mutableListOf<ChessMove>()
        val sanMoves = mutableListOf<String>()
        var result = headers["Result"] ?: "*"

        for (rawToken in cleanedBody.split(Regex("\\s+"))) {
            if (rawToken.isBlank()) continue
            if (rawToken in setOf("1-0", "0-1", "1/2-1/2", "*")) {
                result = rawToken
                break
            }
            if (rawToken.startsWith("$")) continue // NAG
            // Strip move number prefix like "1." or "12..."
            val token = rawToken.replace(Regex("""^\d+\.+"""), "")
            if (token.isBlank()) continue

            val move = SanFormatter.parseSan(state, token)
                ?: throw IllegalArgumentException("Illegal or unrecognized PGN move '$token' at ply ${moves.size + 1}")
            sanMoves.add(SanFormatter.toSan(state, move))
            moves.add(move)
            state = MoveGenerator.applyMove(state, move)
        }

        return ParsedPgn(
            headers = headers,
            startFen = startFen,
            moves = moves,
            sanMoves = sanMoves,
            result = result
        )
    }

    private fun stripCommentsAndVariations(text: String): String {
        val sb = StringBuilder(text.length)
        var inBrace = false
        var parenDepth = 0
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                inBrace -> if (c == '}') inBrace = false
                c == '{' -> inBrace = true
                c == '(' -> parenDepth++
                c == ')' -> if (parenDepth > 0) parenDepth--
                parenDepth == 0 -> sb.append(c)
            }
            i++
        }
        return sb.toString()
    }
}
