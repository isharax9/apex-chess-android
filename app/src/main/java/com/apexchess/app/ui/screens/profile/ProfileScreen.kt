package com.apexchess.app.ui.screens.profile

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.apexchess.app.data.local.GameEntity
import com.apexchess.app.data.local.UserProfileEntity
import com.apexchess.app.domain.progression.AwardCatalog
import com.apexchess.app.domain.progression.AwardDefinition
import com.apexchess.app.domain.progression.ProgressionEngine
import com.apexchess.app.domain.progression.RatingCategory
import com.apexchess.app.ui.components.AwardMedalIllustration
import com.apexchess.app.ui.components.DepthCard
import com.apexchess.app.ui.components.LiquidGlassTopBar
import com.apexchess.app.ui.components.PuzzleRankEmblemIllustration
import com.apexchess.app.ui.components.RatingDetailBottomSheet
import com.apexchess.app.ui.components.StreakFlameIllustration
import com.apexchess.app.ui.components.Tactile3DButton
import com.apexchess.app.ui.screens.home.GameHistoryRow
import com.apexchess.app.ui.screens.home.RatingMiniCard
import com.apexchess.app.ui.theme.ApexColors
import com.apexchess.app.ui.theme.ApexTextStyles
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileScreen(
    profile: UserProfileEntity,
    unlockedAwardIds: Set<String>,
    allGames: List<GameEntity>,
    recentGames: List<GameEntity>,
    onUpdateDisplayName: (String) -> Unit,
    onPlayRatingCategory: (RatingCategory) -> Unit,
    onReviewGame: (Long) -> Unit,
    onViewAllGames: () -> Unit,
    onBack: () -> Unit
) {
    var showEditNameDialog by remember { mutableStateOf(false) }
    var inspectingRating by remember { mutableStateOf<RatingCategory?>(null) }
    var inspectingAward by remember { mutableStateOf<AwardDefinition?>(null) }

    val puzzleRank = remember(profile.puzzleElo) { ProgressionEngine.puzzleRankFor(profile.puzzleElo) }
    val joinedStr = remember(profile.joinedEpochMs) {
        SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date(profile.joinedEpochMs))
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF282623), Color(0xFF201E1C)))
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = statusBarTop + 68.dp,
                bottom = navBarBottom + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Profile Hero Card with Depth of Field
            item {
                DepthCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    cornerRadius = 18.dp,
                    accentGlow = ApexColors.EmeraldPrimary
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.verticalGradient(listOf(Color(0xFF91C752), Color(0xFF5A882A)))
                                    )
                                    .border(1.5.dp, Color.White.copy(alpha = 0.40f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = profile.avatarInitials,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    IconButton(onClick = { showEditNameDialog = true }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.Edit, "Rename", tint = ApexColors.TextSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(
                                    text = "Joined $joinedStr · Apex Chess Profile",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexColors.TextSecondary
                                )
                            }
                        }

                        // 3 Uniform Depth Highlight Tiles (Streak | Puzzle Rank | Awards)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProfileStatCard(
                                value = "${profile.currentStreakDays}d",
                                label = "Best ${profile.longestStreakDays}d",
                                accent = ApexColors.GoldAccent,
                                modifier = Modifier.weight(1f)
                            ) {
                                StreakFlameIllustration(active = profile.currentStreakDays > 0, size = 28.dp)
                            }
                            ProfileStatCard(
                                value = puzzleRank.label,
                                label = "${profile.puzzlesSolvedCount} solved",
                                accent = Color(puzzleRank.accentHex),
                                modifier = Modifier.weight(1f)
                            ) {
                                PuzzleRankEmblemIllustration(accentColor = Color(puzzleRank.accentHex), size = 28.dp)
                            }
                            ProfileStatCard(
                                value = "${unlockedAwardIds.size}/${AwardCatalog.allAwards.size}",
                                label = "Awards",
                                accent = ApexColors.EmeraldPrimary,
                                modifier = Modifier.weight(1f)
                            ) {
                                AwardMedalIllustration(accentColor = ApexColors.EmeraldPrimary, unlocked = true, size = 30.dp)
                            }
                        }
                    }
                }
            }

            // Interactive Ratings Row (tapping opens RatingDetailBottomSheet!)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Ratings",
                        style = MaterialTheme.typography.titleMedium,
                        color = ApexColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RatingMiniCard(RatingCategory.RAPID, profile.rapidElo, profile.rapidGames, ApexColors.EmeraldPrimary) {
                            inspectingRating = RatingCategory.RAPID
                        }
                        RatingMiniCard(RatingCategory.BLITZ, profile.blitzElo, profile.blitzGames, ApexColors.GoldAccent) {
                            inspectingRating = RatingCategory.BLITZ
                        }
                        RatingMiniCard(RatingCategory.BULLET, profile.bulletElo, profile.bulletGames, Color(0xFFE58F2A)) {
                            inspectingRating = RatingCategory.BULLET
                        }
                        RatingMiniCard(RatingCategory.PUZZLES, profile.puzzleElo, profile.puzzlesSolvedCount, Color(puzzleRank.accentHex)) {
                            inspectingRating = RatingCategory.PUZZLES
                        }
                    }
                }
            }

            // Lively 3D Depth-of-Field Awards Gallery (Exact 132 x 166 dp uniform cards)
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
                            text = "Awards",
                            style = MaterialTheme.typography.titleMedium,
                            color = ApexColors.TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${unlockedAwardIds.size} of ${AwardCatalog.allAwards.size} Unlocked",
                            style = MaterialTheme.typography.labelLarge,
                            color = ApexColors.EmeraldPrimary
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (award in AwardCatalog.allAwards) {
                            val unlocked = award.id in unlockedAwardIds
                            val accent = Color(award.accentHex)
                            DepthCard(
                                modifier = Modifier
                                    .width(132.dp)
                                    .height(166.dp)
                                    .alpha(if (unlocked) 1f else 0.62f),
                                cornerRadius = 15.dp,
                                accentGlow = if (unlocked) accent else null,
                                highlightedBorder = if (unlocked) accent else null,
                                onClick = { inspectingAward = award }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    AwardMedalIllustration(
                                        accentColor = accent,
                                        unlocked = unlocked,
                                        size = 64.dp
                                    )
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = award.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (unlocked) Color.White else ApexColors.TextSecondary,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = award.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ApexColors.TextMuted,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Games
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Game History", style = MaterialTheme.typography.titleMedium, color = ApexColors.TextPrimary, fontWeight = FontWeight.Bold)
                    Text(
                        text = "View All",
                        style = MaterialTheme.typography.labelLarge,
                        color = ApexColors.EmeraldPrimary,
                        modifier = Modifier.clickable(onClick = onViewAllGames)
                    )
                }
            }

            items(recentGames, key = { it.id }) { game ->
                GameHistoryRow(
                    game = game,
                    onReviewClick = { onReviewGame(game.id) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Translucent Apple Liquid Glass Top Bar
        LiquidGlassTopBar(modifier = Modifier.align(Alignment.TopCenter)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                }
                Text("Profile & Stats", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }

    // Interactive Rating Detail Sheet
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

    // Award Detail Inspection Dialog
    val activeAward = inspectingAward
    if (activeAward != null) {
        val unlocked = activeAward.id in unlockedAwardIds
        val accent = Color(activeAward.accentHex)
        Dialog(onDismissRequest = { inspectingAward = null }) {
            DepthCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                accentGlow = if (unlocked) accent else null,
                highlightedBorder = if (unlocked) accent else null
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AwardMedalIllustration(accentColor = accent, unlocked = unlocked, size = 88.dp)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (unlocked) accent.copy(alpha = 0.20f) else ApexColors.SurfaceBright
                    ) {
                        Text(
                            text = if (unlocked) "UNLOCKED" else "LOCKED",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (unlocked) accent else ApexColors.TextSecondary,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(activeAward.title, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = activeAward.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ApexColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Tactile3DButton(
                        onClick = { inspectingAward = null },
                        modifier = Modifier.fillMaxWidth(),
                        height = 46.dp
                    ) {
                        Text("Close", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Rename Dialog
    if (showEditNameDialog) {
        var nameInput by remember { mutableStateOf(profile.displayName) }
        Dialog(onDismissRequest = { showEditNameDialog = false }) {
            DepthCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Edit Display Name", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        singleLine = true,
                        label = { Text("Display Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { showEditNameDialog = false }, modifier = Modifier.weight(1f)) {
                            Text("Cancel")
                        }
                        Tactile3DButton(
                            onClick = {
                                onUpdateDisplayName(nameInput)
                                showEditNameDialog = false
                            },
                            height = 44.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStatCard(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    DepthCard(
        modifier = modifier.height(94.dp),
        cornerRadius = 12.dp,
        accentGlow = accent
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            icon()
            Text(value, style = ApexTextStyles.TabularMove, color = Color.White, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = ApexColors.TextMuted, maxLines = 1)
        }
    }
}
