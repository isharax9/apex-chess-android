package com.apexchess.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexchess.app.core.engine.EngineState
import com.apexchess.app.data.local.GameEntity
import com.apexchess.app.data.local.UserProfileEntity
import com.apexchess.app.data.preferences.ActiveGameSnapshot
import com.apexchess.app.domain.bots.BotCatalog
import com.apexchess.app.domain.progression.ProgressionEngine
import com.apexchess.app.domain.progression.RatingCategory
import com.apexchess.app.domain.puzzles.ChessPuzzle
import com.apexchess.app.ui.components.ApexBrandMark
import com.apexchess.app.ui.components.BlitzLightningIllustration
import com.apexchess.app.ui.components.BotPortraitAvatar
import com.apexchess.app.ui.components.BulletShellIllustration
import com.apexchess.app.ui.components.CoachAvatarIllustration
import com.apexchess.app.ui.components.DailyPuzzleCalendarIllustration
import com.apexchess.app.ui.components.DepthCard
import com.apexchess.app.ui.components.LearnCapIllustration
import com.apexchess.app.ui.components.LiquidGlassCtaBackdrop
import com.apexchess.app.ui.components.LiquidGlassTopBar
import com.apexchess.app.ui.components.PlayBotMascotIllustration
import com.apexchess.app.ui.components.PuzzleRankEmblemIllustration
import com.apexchess.app.ui.components.RapidStopwatchIllustration
import com.apexchess.app.ui.components.RatingDetailBottomSheet
import com.apexchess.app.ui.components.ReviewStarIllustration
import com.apexchess.app.ui.components.StreakFlameIllustration
import com.apexchess.app.ui.components.Tactile3DButton
import com.apexchess.app.ui.components.TactileSecondaryButton
import com.apexchess.app.ui.components.TactileSquareIconButton
import com.apexchess.app.ui.components.UserAvatarView
import com.apexchess.app.ui.theme.ApexColors
import com.apexchess.app.ui.theme.ApexTextStyles

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    profile: UserProfileEntity,
    avatarPath: String = "",
    engineState: EngineState,
    activeGame: ActiveGameSnapshot?,
    dailyPuzzle: ChessPuzzle?,
    allGames: List<GameEntity>,
    recentGames: List<GameEntity>,
    onResumeActiveGame: () -> Unit,
    onDiscardActiveGame: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenDailyPuzzle: () -> Unit,
    onOpenPuzzles: () -> Unit,
    onOpenBots: () -> Unit,
    onStartQuickCoach: () -> Unit,
    onStartQuickRematch: (botId: String) -> Unit,
    onPlayRatingCategory: (RatingCategory) -> Unit,
    onStartPassAndPlay: () -> Unit,
    onOpenAnalysis: () -> Unit,
    onOpenReviewHub: () -> Unit,
    onReviewGame: (Long) -> Unit
) {
    var showPlayPickerSheet by remember { mutableStateOf(false) }
    var inspectingRating by remember { mutableStateOf<RatingCategory?>(null) }

    val puzzleRank = remember(profile.puzzleElo) { ProgressionEngine.puzzleRankFor(profile.puzzleElo) }
    val recommendedBot = remember(recentGames) {
        val lastBotId = recentGames.firstOrNull { !it.botId.isNullOrBlank() }?.botId
        if (lastBotId != null) BotCatalog.findById(lastBotId) else BotCatalog.findById("bot_nadia")
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF282623), Color(0xFF22201D), Color(0xFF1E1C1A))
                )
            )
    ) {
        // Scrollable Home Feed passing smoothly beneath upper & lower Liquid Glass chrome
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = statusBarTop + 68.dp,
                bottom = navBarBottom + 158.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (engineState is EngineState.ExtractingNnue) {
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "Warming up Apex AI (${(engineState.progress * 100).toInt()}%)...",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApexColors.EmeraldPrimary
                        )
                        LinearProgressIndicator(
                            progress = { engineState.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = ApexColors.EmeraldPrimary,
                            trackColor = ApexColors.SurfaceBright
                        )
                    }
                }
            }

            // 1. Uniform Depth-of-Field Hero Carousel (148 x 146 dp exact tiles)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HeroFeatureCard(
                        title = "Daily Puzzle",
                        subtitle = dailyPuzzle?.theme ?: "Tactics",
                        accentGlow = ApexColors.EmeraldPrimary,
                        onClick = onOpenDailyPuzzle
                    ) {
                        DailyPuzzleCalendarIllustration(size = 62.dp)
                    }
                    HeroFeatureCard(
                        title = "Play Bots",
                        subtitle = recommendedBot.name,
                        accentGlow = Color(recommendedBot.accentHex),
                        onClick = onOpenBots
                    ) {
                        BotPortraitAvatar(
                            botId = recommendedBot.id,
                            size = 62.dp,
                            cornerRadius = 15.dp,
                            borderColor = Color(recommendedBot.accentHex).copy(alpha = 0.75f)
                        )
                    }
                    HeroFeatureCard(
                        title = "Puzzles",
                        subtitle = "${puzzleRank.label} · ${profile.puzzleElo}",
                        accentGlow = Color(puzzleRank.accentHex),
                        onClick = onOpenPuzzles
                    ) {
                        PuzzleRankEmblemIllustration(accentColor = Color(puzzleRank.accentHex), size = 56.dp)
                    }
                    HeroFeatureCard(
                        title = "Play Coach",
                        subtitle = "Apex AI Hints",
                        accentGlow = ApexColors.SkyGreat,
                        onClick = onStartQuickCoach
                    ) {
                        CoachAvatarIllustration(size = 60.dp)
                    }
                }
            }

            // 1.5. Continue Previous Game Card (appears automatically when an unfinished game exists!)
            if (activeGame != null && activeGame.moveCount > 0) {
                item {
                    val bot = remember(activeGame.botId) { BotCatalog.findById(activeGame.botId) }
                    val opponentLabel = if (activeGame.modeName == "OTB") "Pass & Play" else "${bot.name} (${bot.elo})"
                    val turnLabel = if (activeGame.moveCount % 2 == 0) "White to move" else "Black to move"

                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Continue Previous Game",
                                style = MaterialTheme.typography.titleMedium,
                                color = ApexColors.GoldAccent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Move ${activeGame.fullMoveNumber} · $turnLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexColors.TextSecondary
                            )
                        }

                        DepthCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(88.dp),
                            cornerRadius = 15.dp,
                            accentGlow = ApexColors.GoldAccent,
                            highlightedBorder = ApexColors.GoldAccent.copy(alpha = 0.72f),
                            onClick = onResumeActiveGame
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (activeGame.modeName == "COACH") {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(ApexColors.GoldAccent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CoachAvatarIllustration(size = 44.dp)
                                    }
                                } else {
                                    BotPortraitAvatar(
                                        botId = bot.id,
                                        size = 54.dp,
                                        cornerRadius = 13.dp,
                                        borderColor = ApexColors.GoldAccent.copy(alpha = 0.7f)
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = opponentLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = activeGame.openingName ?: "${activeGame.moveCount} plies played · Saved automatically",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ApexColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                TactileSquareIconButton(
                                    onClick = onDiscardActiveGame,
                                    size = 34.dp,
                                    cornerRadius = 8.dp,
                                    faceTop = Color(0xFF474440),
                                    faceBottom = Color(0xFF353330),
                                    ledgeColor = Color(0xFF211F1D)
                                ) {
                                    Icon(Icons.Rounded.Close, "Discard", tint = ApexColors.TextSecondary, modifier = Modifier.size(16.dp))
                                }

                                Tactile3DButton(
                                    onClick = onResumeActiveGame,
                                    height = 42.dp,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.width(96.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Text("Resume", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Recommended Match Card (Exact 86dp height with 3D green + quick-start button)
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Recommended Match",
                        style = MaterialTheme.typography.titleMedium,
                        color = ApexColors.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    DepthCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(86.dp),
                        cornerRadius = 14.dp,
                        accentGlow = ApexColors.EmeraldPrimary,
                        onClick = { onStartQuickRematch(recommendedBot.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left checkered board tile with bot emblem
                            Box(
                                modifier = Modifier
                                    .width(82.dp)
                                    .height(86.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(Modifier.fillMaxSize()) {
                                    Row(Modifier.weight(1f)) {
                                        Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFFEEEED2)))
                                        Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFF769656)))
                                        Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFFEEEED2)))
                                    }
                                    Row(Modifier.weight(1f)) {
                                        Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFF769656)))
                                        Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFFEEEED2)))
                                        Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFF769656)))
                                    }
                                    Row(Modifier.weight(1f)) {
                                        Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFFEEEED2)))
                                        Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFF769656)))
                                        Box(Modifier.weight(1f).fillMaxSize().background(Color(0xFFEEEED2)))
                                    }
                                }
                                BotPortraitAvatar(
                                    botId = recommendedBot.id,
                                    size = 54.dp,
                                    cornerRadius = 12.dp,
                                    borderColor = Color.White.copy(alpha = 0.85f)
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${recommendedBot.name} (${recommendedBot.elo})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ApexColors.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ApexColors.EmeraldPrimary.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "RECENT OPPONENT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ApexColors.EmeraldPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Box(modifier = Modifier.padding(end = 14.dp)) {
                                TactileSquareIconButton(
                                    onClick = { onStartQuickRematch(recommendedBot.id) },
                                    size = 46.dp,
                                    cornerRadius = 11.dp
                                ) {
                                    Icon(Icons.Rounded.Add, "Quick Rematch", tint = Color.White, modifier = Modifier.size(26.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 3. Working Interactive Ratings Strip (112 x 126 dp uniform depth cards)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ratings",
                            style = MaterialTheme.typography.titleMedium,
                            color = ApexColors.TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "View All",
                            style = MaterialTheme.typography.labelLarge,
                            color = ApexColors.TextSecondary,
                            modifier = Modifier.clickable(onClick = onOpenProfile)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RatingMiniCard(
                            category = RatingCategory.RAPID,
                            elo = profile.rapidElo,
                            gamesCount = profile.rapidGames,
                            accent = ApexColors.EmeraldPrimary,
                            onClick = { inspectingRating = RatingCategory.RAPID }
                        )
                        RatingMiniCard(
                            category = RatingCategory.BLITZ,
                            elo = profile.blitzElo,
                            gamesCount = profile.blitzGames,
                            accent = ApexColors.GoldAccent,
                            onClick = { inspectingRating = RatingCategory.BLITZ }
                        )
                        RatingMiniCard(
                            category = RatingCategory.BULLET,
                            elo = profile.bulletElo,
                            gamesCount = profile.bulletGames,
                            accent = Color(0xFFE58F2A),
                            onClick = { inspectingRating = RatingCategory.BULLET }
                        )
                        RatingMiniCard(
                            category = RatingCategory.PUZZLES,
                            elo = profile.puzzleElo,
                            gamesCount = profile.puzzlesSolvedCount,
                            accent = Color(puzzleRank.accentHex),
                            onClick = { inspectingRating = RatingCategory.PUZZLES }
                        )
                    }
                }
            }

            // 4. Game History Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Game History",
                            style = MaterialTheme.typography.titleMedium,
                            color = ApexColors.TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF3A3733)
                        ) {
                            Text(
                                text = "${allGames.size}",
                                style = ApexTextStyles.TabularMove,
                                color = ApexColors.TextSecondary,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "Accuracy",
                        style = MaterialTheme.typography.labelLarge,
                        color = ApexColors.TextSecondary
                    )
                }
            }

            if (recentGames.isEmpty()) {
                item {
                    DepthCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        cornerRadius = 14.dp
                    ) {
                        Text(
                            text = "Tap Play below to start your first match against Apex AI!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ApexColors.TextSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(recentGames, key = { it.id }) { game ->
                    GameHistoryRow(
                        game = game,
                        onReviewClick = { onReviewGame(game.id) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                item {
                    TactileSecondaryButton(
                        onClick = onOpenReviewHub,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        height = 46.dp
                    ) {
                        Text("View All Games", color = ApexColors.TextPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Upper Apple / macOS Liquid Glass Header Bar
        LiquidGlassTopBar(
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.clickable(onClick = onOpenProfile)
                ) {
                    UserAvatarView(
                        avatarPath = avatarPath,
                        initials = profile.avatarInitials,
                        size = 36.dp,
                        cornerRadius = 10.dp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        StreakFlameIllustration(
                            active = profile.currentStreakDays > 0,
                            size = 24.dp
                        )
                        Text(
                            text = "${profile.currentStreakDays}",
                            style = ApexTextStyles.TabularMove,
                            color = ApexColors.TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Centered Apex Chess Brand Wordmark
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    ApexBrandMark(modifier = Modifier.size(22.dp))
                    Text(
                        text = "Apex Chess",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.4).sp
                    )
                }

                ApexAiStatusPill(engineState)
            }
        }

        // Floating Liquid Glass Bottom CTA Backdrop + Tactile 3D Green "Play" Button
        LiquidGlassCtaBackdrop(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBarBottom + 72.dp)
        ) {
            Tactile3DButton(
                onClick = { showPlayPickerSheet = true },
                modifier = Modifier.fillMaxWidth(),
                height = 54.dp,
                cornerRadius = 12.dp
            ) {
                Text(
                    text = "Play",
                    fontSize = 20.sp,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }

    // Interactive Rating Detail Modal Sheet
    val activeCategory = inspectingRating
    if (activeCategory != null) {
        RatingDetailBottomSheet(
            category = activeCategory,
            profile = profile,
            allGames = allGames,
            onPlayCategory = onPlayRatingCategory,
            onDismiss = { inspectingRating = null }
        )
    }

    // Play Mode Selector Sheet
    if (showPlayPickerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPlayPickerSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xFF23211E),
            contentColor = ApexColors.TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("New Game", style = MaterialTheme.typography.titleLarge, color = ApexColors.TextPrimary, fontWeight = FontWeight.ExtraBold)
                if (activeGame != null && activeGame.moveCount > 0) {
                    val savedBot = BotCatalog.findById(activeGame.botId)
                    PlaySheetOptionCard(
                        title = "Continue Previous Game",
                        subtitle = "${if (activeGame.modeName == "OTB") "Pass & Play" else savedBot.name} · Move ${activeGame.fullMoveNumber}",
                        onClick = { showPlayPickerSheet = false; onResumeActiveGame() }
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = ApexColors.GoldAccent, modifier = Modifier.size(34.dp))
                    }
                }
                PlaySheetOptionCard(
                    title = "Play Bots",
                    subtitle = "20 Apex AI opponents from 250 to 3400+ Elo",
                    onClick = { showPlayPickerSheet = false; onOpenBots() }
                ) {
                    PlayBotMascotIllustration(size = 38.dp)
                }
                PlaySheetOptionCard(
                    title = "Play Coach",
                    subtitle = "Unlimited Apex AI hints, move badges & explanations",
                    onClick = { showPlayPickerSheet = false; onStartQuickCoach() }
                ) {
                    CoachAvatarIllustration(size = 38.dp)
                }
                PlaySheetOptionCard(
                    title = "Quick Rated Blitz (3 | 2)",
                    subtitle = "Fast tactical match matched to your Blitz rating",
                    onClick = { showPlayPickerSheet = false; onPlayRatingCategory(RatingCategory.BLITZ) }
                ) {
                    BlitzLightningIllustration(size = 36.dp)
                }
                PlaySheetOptionCard(
                    title = "Pass & Play (2 Players)",
                    subtitle = "Over-the-board match with Bullet, Blitz & Rapid clocks",
                    onClick = { showPlayPickerSheet = false; onStartPassAndPlay() }
                ) {
                    Icon(Icons.Rounded.Groups, null, tint = ApexColors.SkyGreat, modifier = Modifier.size(30.dp))
                }
                PlaySheetOptionCard(
                    title = "Apex AI Analysis Lab",
                    subtitle = "Live multi-line evaluation, FEN & PGN explorer",
                    onClick = { showPlayPickerSheet = false; onOpenAnalysis() }
                ) {
                    Icon(Icons.Rounded.Psychology, null, tint = ApexColors.TealBrilliant, modifier = Modifier.size(30.dp))
                }
            }
        }
    }
}

@Composable
private fun ApexAiStatusPill(state: EngineState) {
    val color = when (state) {
        is EngineState.Ready -> ApexColors.EmeraldPrimary
        is EngineState.ExtractingNnue -> ApexColors.GoldAccent
        is EngineState.Error -> ApexColors.CrimsonBlunder
        is EngineState.Uninitialized -> ApexColors.TextMuted
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.08f),
        modifier = Modifier.border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(color))
            Text("Apex AI", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.90f), fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Exact 148 x 146 dp Depth-of-Field Hero Card for the Home screen top showcase row.
 */
@Composable
private fun HeroFeatureCard(
    title: String,
    subtitle: String,
    accentGlow: Color,
    onClick: () -> Unit,
    illustration: @Composable () -> Unit
) {
    DepthCard(
        modifier = Modifier
            .width(148.dp)
            .height(146.dp),
        cornerRadius = 15.dp,
        accentGlow = accentGlow,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier.height(66.dp),
                contentAlignment = Alignment.Center
            ) {
                illustration()
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = ApexColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Exact 112 x 126 dp Depth-of-Field Interactive Rating Card with glossy custom illustration.
 */
@Composable
fun RatingMiniCard(
    category: RatingCategory,
    elo: Int,
    gamesCount: Int,
    accent: Color,
    onClick: () -> Unit
) {
    DepthCard(
        modifier = Modifier
            .width(112.dp)
            .height(126.dp),
        cornerRadius = 14.dp,
        accentGlow = accent,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            when (category) {
                RatingCategory.RAPID -> RapidStopwatchIllustration(size = 44.dp)
                RatingCategory.BLITZ -> BlitzLightningIllustration(size = 44.dp)
                RatingCategory.BULLET -> BulletShellIllustration(size = 44.dp)
                RatingCategory.PUZZLES -> PuzzleRankEmblemIllustration(accentColor = accent, size = 42.dp)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = "$elo",
                    style = ApexTextStyles.TabularStat,
                    fontSize = 19.sp,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = category.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = ApexColors.TextSecondary,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (category == RatingCategory.PUZZLES) "$gamesCount solved" else if (gamesCount == 0) "Play" else "$gamesCount game${if (gamesCount == 1) "" else "s"}",
                    fontSize = 10.sp,
                    color = accent.copy(alpha = 0.85f),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * Crisp 64dp uniform Game History row with lively custom mode illustration,
 * opponent avatar, win/loss/draw badge, and 3D beveled green ★ Review button.
 */
@Composable
fun GameHistoryRow(
    game: GameEntity,
    onReviewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playerIsBlack = game.playerColor == "BLACK"
    val opponentName = if (playerIsBlack) game.whiteName else game.blackName
    val opponentElo = if (playerIsBlack) game.whiteElo else game.blackElo
    val playerAccuracy = if (playerIsBlack) game.blackAccuracy else game.whiteAccuracy

    val playerWon = (game.result == "1-0" && !playerIsBlack) || (game.result == "0-1" && playerIsBlack)
    val isDraw = game.result == "1/2-1/2" || game.result == "*"

    DepthCard(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp),
        cornerRadius = 12.dp,
        onClick = onReviewClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Custom illustrated mode badge
            Box(modifier = Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                when {
                    game.mode == "COACH" -> LearnCapIllustration(size = 24.dp)
                    game.timeControlLabel.contains("1 min") || game.timeControlLabel.contains("2 | 1") ->
                        BulletShellIllustration(size = 24.dp, animated = false)
                    game.timeControlLabel.contains("3 | 2") || game.timeControlLabel.contains("5 min") ->
                        BlitzLightningIllustration(size = 24.dp, animated = false)
                    game.mode == "BOT" -> PlayBotMascotIllustration(size = 24.dp)
                    else -> RapidStopwatchIllustration(size = 24.dp, animated = false)
                }
            }

            // Rounded opponent avatar tile (lifelike portrait for bots)
            val rowBotId = game.botId
            if (!rowBotId.isNullOrBlank()) {
                BotPortraitAvatar(
                    botId = rowBotId,
                    size = 38.dp,
                    cornerRadius = 9.dp
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF474440), Color(0xFF33302C))))
                        .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = opponentName.take(2).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = opponentName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "($opponentElo)",
                        style = ApexTextStyles.TabularMove,
                        color = ApexColors.TextSecondary
                    )
                }
                if (!game.openingName.isNullOrBlank()) {
                    Text(
                        text = game.openingName,
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Win (+) / Loss (-) / Draw (=) pill
            val outcomeBg = when {
                playerWon -> ApexColors.EmeraldPrimary
                isDraw -> ApexColors.TextMuted
                else -> ApexColors.CrimsonBlunder
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(outcomeBg),
                contentAlignment = Alignment.Center
            ) {
                if (playerWon) {
                    Icon(Icons.Rounded.Add, "Win", tint = Color.White, modifier = Modifier.size(15.dp))
                } else if (!isDraw) {
                    Icon(Icons.Rounded.Remove, "Loss", tint = Color.White, modifier = Modifier.size(15.dp))
                } else {
                    Text("=", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                }
            }

            // Right-aligned Accuracy % OR Tactile 3D Green ★ Review Button
            if (game.isReviewed && playerAccuracy != null) {
                Text(
                    text = String.format("%.1f", playerAccuracy),
                    style = ApexTextStyles.TabularMove,
                    color = if (playerAccuracy >= 80.0) ApexColors.EmeraldPrimary else Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.width(40.dp)
                )
            } else {
                TactileSquareIconButton(
                    onClick = onReviewClick,
                    size = 38.dp,
                    cornerRadius = 9.dp
                ) {
                    Icon(Icons.Rounded.Star, "Review", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun PlaySheetOptionCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    leading: @Composable () -> Unit
) {
    DepthCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp),
        cornerRadius = 13.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(modifier = Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                leading()
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
