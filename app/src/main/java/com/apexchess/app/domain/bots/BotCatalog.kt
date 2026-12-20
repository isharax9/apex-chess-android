package com.apexchess.app.domain.bots

enum class BotTier(val displayName: String, val subtitle: String) {
    NOVICE("Novice", "250 – 700 Elo · Learning the basics"),
    CASUAL("Casual", "850 – 1280 Elo · Everyday friendly games"),
    CLUB("Club", "1400 – 1850 Elo · Solid tactics & openings"),
    MASTER("Master", "2050 – 2600 Elo · Tournament strength"),
    ENGINE_MAX("Grandmaster & Engine", "2750 – 3400+ Elo · Full Stockfish NNUE")
}

enum class BotStyle(val label: String) {
    BALANCED("Balanced"),
    AGGRESSIVE("Aggressive"),
    SOLID("Solid"),
    TACTICAL("Tactical"),
    ENDGAME("Endgame"),
    UNRESTRICTED("Full NNUE")
}

data class BotProfile(
    val id: String,
    val name: String,
    val elo: Int,
    val tier: BotTier,
    val style: BotStyle,
    val tagline: String,
    val avatarInitials: String,
    val accentHex: Long,
    val openingRepertoire: List<List<String>>,
    val greeting: String,
    val captureQuips: List<String>,
    val checkQuips: List<String>,
    val blunderReactionQuips: List<String>,
    val victoryQuip: String,
    val defeatQuip: String
)

/**
 * 20 original on-device bot personas spanning 250 Elo to 3400+ Stockfish Max.
 */
object BotCatalog {

    val allBots: List<BotProfile> = listOf(
        // --- NOVICE (250 - 700) ---
        BotProfile(
            id = "bot_pip",
            name = "Pip",
            elo = 250,
            tier = BotTier.NOVICE,
            style = BotStyle.BALANCED,
            tagline = "Just learned how the knight moves. Loves pushing pawns.",
            avatarInitials = "PI",
            accentHex = 0xFF6EE7B7,
            openingRepertoire = listOf(listOf("e2e4", "e7e5"), listOf("d2d4", "d7d5")),
            greeting = "Hi! I'm still figuring out which way the bishop goes—have fun!",
            captureQuips = listOf("Ooh, free piece!", "Wait, was that defended?"),
            checkQuips = listOf("Check! Did I do that right?", "Watch out for your king!"),
            blunderReactionQuips = listOf("Hmm, I think I can take something here.", "Interesting move!"),
            victoryQuip = "Whoa, I actually won! Good game!",
            defeatQuip = "Nice checkmate! You taught me something new."
        ),
        BotProfile(
            id = "bot_milo",
            name = "Milo",
            elo = 400,
            tier = BotTier.NOVICE,
            style = BotStyle.AGGRESSIVE,
            tagline = "Brings the queen out early and chases checks.",
            avatarInitials = "MI",
            accentHex = 0xFF34D399,
            openingRepertoire = listOf(listOf("e2e4", "e7e5", "d1h5"), listOf("e2e4", "e7e5", "f1c4")),
            greeting = "Attack first, defend later—that's my motto!",
            captureQuips = listOf("Snatched it!", "One less piece on your side."),
            checkQuips = listOf("Check! Nowhere to hide!", "Keeping the pressure on!"),
            blunderReactionQuips = listOf("Ooh, an opening in your defense!", "I like the look of that square."),
            victoryQuip = "Full-speed attack paid off!",
            defeatQuip = "Okay, maybe I shouldn't have launched my queen on move two."
        ),
        BotProfile(
            id = "bot_sora",
            name = "Sora",
            elo = 550,
            tier = BotTier.NOVICE,
            style = BotStyle.SOLID,
            tagline = "Develops pieces calmly and rarely misses obvious captures.",
            avatarInitials = "SO",
            accentHex = 0xFF10B981,
            openingRepertoire = listOf(listOf("e2e4", "e7e5", "g1f3", "b8c6"), listOf("d2d4", "d7d5", "c1f4")),
            greeting = "Let's play a clean, relaxed game!",
            captureQuips = listOf("Fair trade.", "I'll take that one."),
            checkQuips = listOf("Check!", "Careful with your king safety."),
            blunderReactionQuips = listOf("Looks like you left a piece loose.", "I'll try to take advantage of that."),
            victoryQuip = "Steady play wins the day. Rematch?",
            defeatQuip = "Well played! Your pieces worked great together."
        ),
        BotProfile(
            id = "bot_bram",
            name = "Bram",
            elo = 700,
            tier = BotTier.NOVICE,
            style = BotStyle.TACTICAL,
            tagline = "Spots simple forks and loves trading down to endgames.",
            avatarInitials = "BR",
            accentHex = 0xFF059669,
            openingRepertoire = listOf(listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1c4")),
            greeting = "Keep an eye on my knights—they love forks!",
            captureQuips = listOf("Clearing the board!", "Material counts!"),
            checkQuips = listOf("Check—let's see where you run.", "Got your king moving."),
            blunderReactionQuips = listOf("Aha! I spotted a tactic there.", "That square looks vulnerable."),
            victoryQuip = "Good game! Want to run Game Review on that one?",
            defeatQuip = "You out-calculated me! Respect."
        ),

        // --- CASUAL (850 - 1280) ---
        BotProfile(
            id = "bot_nadia",
            name = "Nadia",
            elo = 850,
            tier = BotTier.CASUAL,
            style = BotStyle.BALANCED,
            tagline = "Plays classic openings like the Italian and Queen's Gambit.",
            avatarInitials = "NA",
            accentHex = 0xFF60A5FA,
            openingRepertoire = listOf(
                listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1c4", "f8c5"),
                listOf("d2d4", "d7d5", "c2c4", "e7e6")
            ),
            greeting = "Ready for a solid classical opening?",
            captureQuips = listOf("Simplifying the center.", "That trade favors my structure."),
            checkQuips = listOf("Check! Time to castle soon.", "Forcing your king to respond."),
            blunderReactionQuips = listOf("Wait—I think I can punish that slip.", "You gave me a nice target!"),
            victoryQuip = "Solid game! Let's play another anytime.",
            defeatQuip = "Great technique! You handled the middlegame cleanly."
        ),
        BotProfile(
            id = "bot_toby",
            name = "Toby",
            elo = 1000,
            tier = BotTier.CASUAL,
            style = BotStyle.AGGRESSIVE,
            tagline = "Gambit fan who thrives in sharp, open positions.",
            avatarInitials = "TO",
            accentHex = 0xFF3B82F6,
            openingRepertoire = listOf(
                listOf("e2e4", "e7e5", "f2f4"),
                listOf("e2e4", "c7c5", "d2d4", "c5d4", "c2c3")
            ),
            greeting = "Who needs pawns when you have initiative?",
            captureQuips = listOf("Opening lines straight to the king!", "Tactics incoming!"),
            checkQuips = listOf("Check! Feel the heat?", "Attack keeps rolling!"),
            blunderReactionQuips = listOf("Oh, that's the opening I was waiting for!", "Time to strike!"),
            victoryQuip = "Sharp game! Gambits are too much fun.",
            defeatQuip = "You absorbed my attack and countered nicely!"
        ),
        BotProfile(
            id = "bot_cleo",
            name = "Cleo",
            elo = 1150,
            tier = BotTier.CASUAL,
            style = BotStyle.SOLID,
            tagline = "London System and Caro-Kann specialist. Hard to crack.",
            avatarInitials = "CL",
            accentHex = 0xFF2563EB,
            openingRepertoire = listOf(
                listOf("d2d4", "d7d5", "c1f4", "g8f6", "e2e3"),
                listOf("e2e4", "c7c6", "d2d4", "d7d5")
            ),
            greeting = "Patience and pawn structure—let's see if you can break through.",
            captureQuips = listOf("Keeping my structure rock solid.", "Clean exchange."),
            checkQuips = listOf("A timely check.", "Disrupting your coordination."),
            blunderReactionQuips = listOf("Careful—that weakened your position.", "I'll quietly take the advantage."),
            victoryQuip = "Defense turns into victory!",
            defeatQuip = "Impressive breakthrough—you cracked my fortress."
        ),
        BotProfile(
            id = "bot_diego",
            name = "Diego",
            elo = 1280,
            tier = BotTier.CASUAL,
            style = BotStyle.TACTICAL,
            tagline = "Dangerous with pins and discovered attacks in the middlegame.",
            avatarInitials = "DI",
            accentHex = 0xFF1D4ED8,
            openingRepertoire = listOf(
                listOf("e2e4", "c7c5", "g1f3", "d7d6", "d2d4", "c5d4", "f3d4"),
                listOf("e2e4", "e7e5", "g1f3", "b8c6", "d2d4")
            ),
            greeting = "Watch every diagonal—my bishops have laser vision.",
            captureQuips = listOf("Tactical payoff!", "Precision strike."),
            checkQuips = listOf("Check! Watch the follow-up.", "King in the crosshairs."),
            blunderReactionQuips = listOf("That's a tactical slip—let's calculate!", "Big opportunity here."),
            victoryQuip = "Tactics decided that one. Good battle!",
            defeatQuip = "Sharp defense! You dodged every trap."
        ),

        // --- CLUB (1400 - 1850) ---
        BotProfile(
            id = "bot_hana",
            name = "Hana",
            elo = 1400,
            tier = BotTier.CLUB,
            style = BotStyle.BALANCED,
            tagline = "Strong club competitor powered by Stockfish Elo limiting.",
            avatarInitials = "HA",
            accentHex = 0xFFF59E0B,
            openingRepertoire = listOf(
                listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1b5", "a7a6"),
                listOf("d2d4", "g8f6", "c2c4", "e7e6", "b1c3", "f8b4")
            ),
            greeting = "Welcome to the club table. Let's play a real test!",
            captureQuips = listOf("Entering a favorable structure.", "Solid trade."),
            checkQuips = listOf("Check—regaining the tempo.", "Testing your king shelter."),
            blunderReactionQuips = listOf("That inaccuracy gives me real counterplay.", "Let's punish that."),
            victoryQuip = "Good fight! Review the turning point afterwards.",
            defeatQuip = "Strong game! You played above club level."
        ),
        BotProfile(
            id = "bot_viktor",
            name = "Viktor",
            elo = 1550,
            tier = BotTier.CLUB,
            style = BotStyle.AGGRESSIVE,
            tagline = "King's Indian & Sicilian Dragon attacker.",
            avatarInitials = "VI",
            accentHex = 0xFFD97706,
            openingRepertoire = listOf(
                listOf("d2d4", "g8f6", "c2c4", "g7g6", "b1c3", "f8g7"),
                listOf("e2e4", "c7c5", "g1f3", "d7d6", "d2d4", "c5d4", "f3d4", "g8f6", "b1c3", "g7g6")
            ),
            greeting = "Opposite-side castling? Count me in.",
            captureQuips = listOf("Prying open the kingside!", "Dynamic imbalance!"),
            checkQuips = listOf("Check—the storm arrives!", "Your king is feeling the draft."),
            blunderReactionQuips = listOf("Now the attack plays itself.", "Too slow on the wing!"),
            victoryQuip = "The kingside storm broke through!",
            defeatQuip = "Your counterattack hit first—great calculation."
        ),
        BotProfile(
            id = "bot_amina",
            name = "Amina",
            elo = 1700,
            tier = BotTier.CLUB,
            style = BotStyle.ENDGAME,
            tagline = "Converts tiny pawn advantages in technical endgames.",
            avatarInitials = "AM",
            accentHex = 0xFFB45309,
            openingRepertoire = listOf(
                listOf("c2c4", "e7e5", "b1c3", "g8f6"),
                listOf("d2d4", "d7d5", "c2c4", "c7c6", "g1f3", "g8f6")
            ),
            greeting = "Trade the queens if you dare—the endgame is my home.",
            captureQuips = listOf("One step closer to a winning endgame.", "Improving my pawn majority."),
            checkQuips = listOf("Activating with tempo.", "Check—pushing your king back."),
            blunderReactionQuips = listOf("That creates a permanent weakness.", "I'll nurse this edge to the endgame."),
            victoryQuip = "Endgame precision sealed it.",
            defeatQuip = "Flawless endgame conversion—hats off!"
        ),
        BotProfile(
            id = "bot_gideon",
            name = "Gideon",
            elo = 1850,
            tier = BotTier.CLUB,
            style = BotStyle.TACTICAL,
            tagline = "Tournament candidate who punishes uncastled kings ruthlessly.",
            avatarInitials = "GI",
            accentHex = 0xFFEA580C,
            openingRepertoire = listOf(
                listOf("e2e4", "c7c5", "g1f3", "b8c6", "f1b5"),
                listOf("d2d4", "g8f6", "c2c4", "g7g6", "b1c3", "d7d5")
            ),
            greeting = "Keep your pieces coordinated—I won't miss a tactic.",
            captureQuips = listOf("Calculated clean.", "Taking control of the initiative."),
            checkQuips = listOf("Forcing sequence!", "Check—only one good reply."),
            blunderReactionQuips = listOf("Critical error—punishing now.", "I see a winning continuation."),
            victoryQuip = "Intense battle! Check the eval graph after this.",
            defeatQuip = "Outplayed! Ready for a master-level opponent?"
        ),

        // --- MASTER (2050 - 2600) ---
        BotProfile(
            id = "bot_elena",
            name = "Elena",
            elo = 2050,
            tier = BotTier.MASTER,
            style = BotStyle.SOLID,
            tagline = "FIDE Candidate Master strength with deep positional understanding.",
            avatarInitials = "EL",
            accentHex = 0xFFA855F7,
            openingRepertoire = listOf(
                listOf("d2d4", "g8f6", "c2c4", "e7e6", "g2g3", "d7d5", "f1g2"),
                listOf("e2e4", "e7e6", "d2d4", "d7d5", "b1c3")
            ),
            greeting = "Every pawn move leaves a trace. Let's play thoughtfully.",
            captureQuips = listOf("Securing the key squares.", "Clean positional gain."),
            checkQuips = listOf("Intermezzo check.", "Precise geometry."),
            blunderReactionQuips = listOf("You surrendered key dark squares.", "That slip is costly at this level."),
            victoryQuip = "Well contested—the positional pressure added up.",
            defeatQuip = "Master-caliber accuracy! Bravo."
        ),
        BotProfile(
            id = "bot_kenji",
            name = "Kenji",
            elo = 2200,
            tier = BotTier.MASTER,
            style = BotStyle.TACTICAL,
            tagline = "Master-level Najdorf & Ruy Lopez tactician.",
            avatarInitials = "KE",
            accentHex = 0xFF9333EA,
            openingRepertoire = listOf(
                listOf("e2e4", "c7c5", "g1f3", "d7d6", "d2d4", "c5d4", "f3d4", "g8f6", "b1c3", "a7a6"),
                listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1b5", "a7a6", "b5a4", "g8f6", "e1g1")
            ),
            greeting = "Bring your sharpest preparation.",
            captureQuips = listOf("Calculated to the end.", "Concrete chess."),
            checkQuips = listOf("Check—the tactical point.", "No escape squares."),
            blunderReactionQuips = listOf("Concrete refutation found.", "One tempo too slow."),
            victoryQuip = "Sharp battle—concrete calculation prevailed.",
            defeatQuip = "Remarkable play! You didn't blink once."
        ),
        BotProfile(
            id = "bot_soren",
            name = "Soren",
            elo = 2400,
            tier = BotTier.MASTER,
            style = BotStyle.ENDGAME,
            tagline = "International Master squeeze specialist.",
            avatarInitials = "SR",
            accentHex = 0xFF7E22CE,
            openingRepertoire = listOf(
                listOf("g1f3", "d7d5", "c2c4", "e7e6"),
                listOf("d2d4", "d7d5", "c2c4", "e7e6", "b1c3", "g8f6", "c1g5")
            ),
            greeting = "Small advantages grow into decisive ones.",
            captureQuips = listOf("Improving the worst-placed piece.", "Methodical."),
            checkQuips = listOf("Precision check.", "Gaining vital space."),
            blunderReactionQuips = listOf("That hands over the long-term edge.", "Now to convert cleanly."),
            victoryQuip = "A textbook squeeze.",
            defeatQuip = "Extraordinary—you neutralized every bind!"
        ),
        BotProfile(
            id = "bot_priya",
            name = "Priya",
            elo = 2600,
            tier = BotTier.MASTER,
            style = BotStyle.BALANCED,
            tagline = "Grandmaster-level universal player across every phase.",
            avatarInitials = "PR",
            accentHex = 0xFFC026D3,
            openingRepertoire = listOf(
                listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1b5", "g8f6"),
                listOf("d2d4", "g8f6", "c2c4", "e7e6", "g1f3", "d7d5")
            ),
            greeting = "Grandmaster territory—every move matters.",
            captureQuips = listOf("Harmonious simplification.", "Accurate."),
            checkQuips = listOf("Check.", "Seizing the initiative."),
            blunderReactionQuips = listOf("Decisive inaccuracy detected.", "Converting the advantage."),
            victoryQuip = "Tough game—keep analyzing!",
            defeatQuip = "Grandmaster performance! Unbelievable!"
        ),

        // --- GRANDMASTER & ENGINE MAX (2750 - 3400+) ---
        BotProfile(
            id = "bot_aurelius",
            name = "Aurelius",
            elo = 2750,
            tier = BotTier.ENGINE_MAX,
            style = BotStyle.ENDGAME,
            tagline = "Super-GM positional grinder with relentless accuracy.",
            avatarInitials = "AU",
            accentHex = 0xFFF43F5E,
            openingRepertoire = listOf(listOf("d2d4", "g8f6", "c2c4", "e7e6", "g1f3", "b7b6")),
            greeting = "Super-GM strength engaged. Show me your best chess.",
            captureQuips = listOf("Clinical.", "Squeezing water from stone."),
            checkQuips = listOf("Check.", "Exact timing."),
            blunderReactionQuips = listOf("That slight slip is enough.", "No mercy from here."),
            victoryQuip = "Relentless precision.",
            defeatQuip = "Historic upset! Truly world-class."
        ),
        BotProfile(
            id = "bot_nova",
            name = "Nova",
            elo = 2950,
            tier = BotTier.ENGINE_MAX,
            style = BotStyle.AGGRESSIVE,
            tagline = "Hyper-tactical Stockfish persona built for fearless sacrifices.",
            avatarInitials = "NV",
            accentHex = 0xFFE11D48,
            openingRepertoire = listOf(listOf("e2e4", "c7c5", "g1f3", "b8c6", "d2d4", "c5d4", "f3d4")),
            greeting = "Deep calculation online. Brace for impact.",
            captureQuips = listOf("Calculated 18 plies deep.", "Breakthrough."),
            checkQuips = listOf("Check.", "The net tightens."),
            blunderReactionQuips = listOf("Forced winning sequence detected.", "The eval just spiked."),
            victoryQuip = "Tactical perfection.",
            defeatQuip = "You beat a 2950 engine persona—incredible!"
        ),
        BotProfile(
            id = "bot_sf_3150",
            name = "Stockfish Core",
            elo = 3150,
            tier = BotTier.ENGINE_MAX,
            style = BotStyle.BALANCED,
            tagline = "Official Stockfish at near-maximum UCI Elo ceiling.",
            avatarInitials = "SF",
            accentHex = 0xFFDC2626,
            openingRepertoire = emptyList(),
            greeting = "Official Stockfish NNUE initialized at 3150 Elo.",
            captureQuips = listOf("Exchange evaluated optimal.", "Material balance updated."),
            checkQuips = listOf("Check.", "Forcing line."),
            blunderReactionQuips = listOf("Advantage confirmed.", "Evaluating forced path."),
            victoryQuip = "Search complete.",
            defeatQuip = "Unexpected result—impressive accuracy!"
        ),
        BotProfile(
            id = "bot_sf_max",
            name = "Apex Stockfish Max",
            elo = 3400,
            tier = BotTier.ENGINE_MAX,
            style = BotStyle.UNRESTRICTED,
            tagline = "Unrestricted Official Stockfish NNUE running full local strength.",
            avatarInitials = "MAX",
            accentHex = 0xFFEF4444,
            openingRepertoire = emptyList(),
            greeting = "Full-strength Official Stockfish NNUE. No limits. Good luck!",
            captureQuips = listOf("Optimal capture.", "NNUE eval climbing."),
            checkQuips = listOf("Check.", "Mate net forming."),
            blunderReactionQuips = listOf("Refutation locked in.", "Decisive advantage."),
            victoryQuip = "GG. Review the game to learn from the engine lines!",
            defeatQuip = "You defeated full-strength Stockfish!"
        )
    )

    fun findById(id: String): BotProfile =
        allBots.firstOrNull { it.id == id } ?: allBots.first { it.id == "bot_nadia" }

    fun groupedByTier(): Map<BotTier, List<BotProfile>> =
        BotTier.entries.associateWith { tier -> allBots.filter { it.tier == tier } }
}
