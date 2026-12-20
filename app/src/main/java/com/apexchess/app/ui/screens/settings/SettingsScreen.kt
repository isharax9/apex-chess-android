package com.apexchess.app.ui.screens.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.apexchess.app.ApexChessApplication
import com.apexchess.app.BuildConfig
import com.apexchess.app.core.chess.PieceType
import com.apexchess.app.data.preferences.ApexAiProfile
import com.apexchess.app.data.preferences.AppSettings
import com.apexchess.app.ui.audio.ChessSound
import com.apexchess.app.ui.audio.CoachVoiceOption
import com.apexchess.app.ui.audio.HapticHardwareProfile
import com.apexchess.app.ui.audio.HapticIntensity
import com.apexchess.app.ui.audio.HapticSignature
import com.apexchess.app.ui.audio.PieceHapticCatalog
import com.apexchess.app.ui.audio.TtsEngineOption
import com.apexchess.app.ui.components.CoachVoiceControls
import com.apexchess.app.ui.components.DepthCard
import com.apexchess.app.ui.components.LiquidGlassTopBar
import com.apexchess.app.ui.components.Tactile3DButton
import com.apexchess.app.ui.theme.ApexColors

/**
 * Apex AI Engine, Coach Voice Customization, Audio/Haptics, and App Settings.
 * Board Themes, Coordinates, and Figurine Notation live on the dedicated BoardAppearanceScreen.
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    engineVersion: String,
    availableEngines: List<TtsEngineOption> = emptyList(),
    activeEngineLabel: String = "Phone Built-in TTS",
    availableVoices: List<CoachVoiceOption> = emptyList(),
    hapticHardwareProfile: HapticHardwareProfile? = null,
    onTestVoice: (enginePackage: String, voiceName: String, rate: Float, pitch: Float) -> Unit = { _, _, _, _ -> },
    onPreviewPieceHaptic: (PieceType) -> Unit = {},
    onPreviewEventHaptic: (HapticSignature, ChessSound) -> Unit = { _, _ -> },
    onBackupJsonToUri: (Uri, (String) -> Unit) -> Unit = { _, _ -> },
    onRestoreJsonFromUri: (Uri, (String) -> Unit) -> Unit = { _, _ -> },
    onExportPgnToUri: (Uri, (String) -> Unit) -> Unit = { _, _ -> },
    onOpenBoardAppearance: () -> Unit = {},
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        onDispose { (context.applicationContext as? ApexChessApplication)?.coachVoiceSpeaker?.stop() }
    }
    var inspectingProfile by remember { mutableStateOf<ApexAiProfile?>(null) }
    var showEngineOverviewInfo by remember { mutableStateOf(false) }
    var backupStatusText by remember { mutableStateOf<String?>(null) }

    val dateStamp = remember { SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date()) }

    val backupJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onBackupJsonToUri(uri) { msg ->
                backupStatusText = msg
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onRestoreJsonFromUri(uri) { msg ->
                backupStatusText = msg
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    val exportPgnLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-chess-pgn")
    ) { uri ->
        if (uri != null) {
            onExportPgnToUri(uri) { msg ->
                backupStatusText = msg
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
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
                bottom = navBarBottom + 28.dp,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Apex AI Engine — 4 Consumer-Friendly Performance Profiles + (i) Info Icons
            item {
                DepthCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    accentGlow = Color(settings.aiProfile.accentHex)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Apex AI Engine",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Choose how hard Apex AI thinks — tap (i) to learn more",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexColors.TextSecondary
                                )
                            }
                            IconButton(
                                onClick = { showEngineOverviewInfo = true },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = "About Apex AI Engine",
                                    tint = ApexColors.EmeraldPrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        // 2 x 2 Grid of Uniform Depth-of-Field Profile Cards
                        val rows = ApexAiProfile.entries.chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (rowProfiles in rows) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    for (profile in rowProfiles) {
                                        AiProfileCard(
                                            profile = profile,
                                            selected = settings.aiProfile == profile,
                                            onSelect = { onUpdateSettings { it.withAiProfile(profile) } },
                                            onInfoClick = { inspectingProfile = profile },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Coach Voice Customization
            item {
                DepthCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    accentGlow = ApexColors.SkyGreat
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ApexColors.SkyGreat.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = ApexColors.SkyGreat,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Inbuilt Phone Voice (TTS)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Use your phone's natural voice for Coach & move announcements",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexColors.TextSecondary
                                )
                            }
                        }

                        ToggleRow("Spoken Coach & Lesson Tips", settings.coachVoiceEnabled) { v ->
                            onUpdateSettings { it.copy(coachVoiceEnabled = v) }
                        }
                        ToggleRow("Announce Moves & Checkmates", settings.announceMovesEnabled) { v ->
                            onUpdateSettings { it.copy(announceMovesEnabled = v) }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                        CoachVoiceControls(
                            selectedEngine = settings.coachVoiceEngine,
                            activeEngineLabel = activeEngineLabel,
                            availableEngines = availableEngines,
                            selectedPreset = settings.coachVoicePreset,
                            selectedVoiceName = settings.coachVoiceName,
                            speechRate = settings.coachVoiceRate,
                            speechPitch = settings.coachVoicePitch,
                            availableVoices = availableVoices,
                            onSelectEngine = { enginePkg ->
                                onUpdateSettings { it.copy(coachVoiceEngine = enginePkg, coachVoiceName = "") }
                            },
                            onSelectPreset = { preset ->
                                onUpdateSettings { it.withVoicePreset(preset) }
                            },
                            onSelectVoiceName = { voiceId ->
                                onUpdateSettings { it.copy(coachVoiceName = voiceId) }
                            },
                            onRateChange = { rate ->
                                onUpdateSettings { it.copy(coachVoiceRate = rate) }
                            },
                            onPitchChange = { pitch ->
                                onUpdateSettings { it.copy(coachVoicePitch = pitch) }
                            },
                            onTestVoice = {
                                onTestVoice(
                                    settings.coachVoiceEngine,
                                    settings.coachVoiceName,
                                    settings.coachVoiceRate,
                                    settings.coachVoicePitch
                                )
                            }
                        )
                    }
                }
            }

            // 3. Sound & Piece-Signature Haptics Studio (Flagship LRA Hardware Tuning)
            item {
                DepthCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    accentGlow = ApexColors.GoldAccent
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ApexColors.GoldAccent.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Vibration,
                                    contentDescription = null,
                                    tint = ApexColors.GoldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sound & Piece Haptics Studio",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = hapticHardwareProfile?.summaryLabel
                                        ?: "Unique tactile weight & 44.1 kHz wood acoustics per piece",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexColors.GoldAccent
                                )
                            }
                        }

                        ToggleRow("44.1 kHz Staunton Wood Sound", settings.soundEnabled) { v ->
                            onUpdateSettings { it.copy(soundEnabled = v) }
                        }
                        ToggleRow("Piece-Signature Haptic Feedback", settings.hapticsEnabled) { v ->
                            onUpdateSettings { it.copy(hapticsEnabled = v) }
                        }

                        if (settings.hapticsEnabled) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                            Text(
                                text = "Haptic Motor Strength",
                                style = MaterialTheme.typography.labelLarge,
                                color = ApexColors.TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (level in HapticIntensity.entries) {
                                    val selected = settings.hapticIntensity == level
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(
                                                if (selected) ApexColors.GoldAccent.copy(alpha = 0.18f)
                                                else Color(0xFF1D1B19)
                                            )
                                            .border(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) ApexColors.GoldAccent else Color.White.copy(alpha = 0.08f),
                                                shape = RoundedCornerShape(11.dp)
                                            )
                                            .clickable {
                                                onUpdateSettings { it.copy(hapticIntensity = level) }
                                                onPreviewPieceHaptic(PieceType.KNIGHT)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = level.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) Color.White else ApexColors.TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "Tap Any Piece or Event to Feel Its Signature",
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexColors.TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )

                            // Row 1: All 6 Chess Pieces (Pawn -> King progressive tactile mass & rhythm)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val pieceChips = listOf(
                                    PieceType.PAWN to "♙ Pawn",
                                    PieceType.KNIGHT to "♘ Knight",
                                    PieceType.BISHOP to "♗ Bishop",
                                    PieceType.ROOK to "♖ Rook",
                                    PieceType.QUEEN to "♕ Queen",
                                    PieceType.KING to "♔ King"
                                )
                                for ((type, label) in pieceChips) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFF1D1B19),
                                        border = BorderStroke(1.dp, ApexColors.GoldAccent.copy(alpha = 0.38f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onPreviewPieceHaptic(type) }
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            // Row 2: Tactical Events (Capture, Castle, Promote, Check, Checkmate)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val eventChips = listOf(
                                    Triple("⚔ Capture", PieceHapticCatalog.captureSignature(PieceType.QUEEN, PieceType.ROOK), ChessSound.CAPTURE),
                                    Triple("♜ Castle", PieceHapticCatalog.castleSignature(false), ChessSound.CASTLE),
                                    Triple("★ Promote", PieceHapticCatalog.promotionSignature(), ChessSound.PROMOTE),
                                    Triple("⚡ Check", PieceHapticCatalog.checkSignature(), ChessSound.CHECK),
                                    Triple("♛ Checkmate", PieceHapticCatalog.checkmateVictorySignature(), ChessSound.GAME_END)
                                )
                                for ((label, sig, snd) in eventChips) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ApexColors.EmeraldPrimary.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, ApexColors.EmeraldPrimary.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onPreviewEventHaptic(sig, snd) }
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Quick Link to Board Appearance (clean separation from Engine/App Settings)
            item {
                DepthCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 15.dp,
                    onClick = onOpenBoardAppearance
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ApexColors.EmeraldPrimary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Palette, null, tint = ApexColors.EmeraldPrimary, modifier = Modifier.size(21.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Board Themes & Notation", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${settings.boardPalette.displayName} · ${if (settings.useFigurineNotation) "Figurine SAN" else "Classic SAN"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexColors.TextSecondary
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = ApexColors.TextMuted)
                    }
                }
            }

            // 4.5. One-Tap Backup & Restore (JSON Full Archive + PGN Games Export)
            item {
                DepthCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    accentGlow = ApexColors.EmeraldPrimary
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ApexColors.EmeraldPrimary.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Backup,
                                    contentDescription = null,
                                    tint = ApexColors.EmeraldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Backup & Restore Data",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Save or restore profile, Elo ratings, awards, games & settings",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexColors.TextSecondary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ApexColors.EmeraldPrimary.copy(alpha = 0.20f),
                                border = BorderStroke(1.dp, ApexColors.EmeraldPrimary.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { backupJsonLauncher.launch("ApexChess_Backup_$dateStamp.json") }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.Backup, null, tint = ApexColors.EmeraldPrimary, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Backup JSON", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ApexColors.SkyGreat.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, ApexColors.SkyGreat.copy(alpha = 0.50f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { restoreJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.Restore, null, tint = ApexColors.SkyGreat, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Restore JSON", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1D1B19),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { exportPgnLauncher.launch("ApexChess_Games_$dateStamp.pgn") }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.Description, null, tint = ApexColors.GoldAccent, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.size(8.dp))
                                Text("Export All Games as PGN Archive", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        val status = backupStatusText
                        if (!status.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ApexColors.EmeraldPrimary.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = status,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexColors.EmeraldPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 5. About & Open-Source Attribution
            item {
                SectionCard(title = "About Apex Chess") {
                    Text("Apex Chess v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Active Profile: ${settings.aiProfile.title} (${settings.aiProfile.strengthLabel})", style = MaterialTheme.typography.labelSmall, color = ApexColors.EmeraldPrimary)
                    Text("Neural Network: ${BuildConfig.STOCKFISH_NNUE_NAME}", style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary)
                    Text(
                        text = "All games, opponents, puzzles, coaching, voice feedback, and reviews run 100% offline on your device. Local engine core licensed under GNU GPLv3.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ApexColors.TextMuted
                    )
                }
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
                Text("Apex AI & Settings", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
            }
        }
    }

    // Profile Detail Info Dialog
    val activeInfoProfile = inspectingProfile
    if (activeInfoProfile != null) {
        ApexAiProfileInfoDialog(
            profile = activeInfoProfile,
            isSelected = settings.aiProfile == activeInfoProfile,
            onSelect = {
                onUpdateSettings { it.withAiProfile(activeInfoProfile) }
                inspectingProfile = null
            },
            onDismiss = { inspectingProfile = null }
        )
    }

    // General "What is Apex AI?" Info Dialog
    if (showEngineOverviewInfo) {
        Dialog(onDismissRequest = { showEngineOverviewInfo = false }) {
            DepthCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                accentGlow = ApexColors.EmeraldPrimary
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ApexColors.EmeraldPrimary.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = ApexColors.EmeraldPrimary, modifier = Modifier.size(22.dp))
                        }
                        Text("What is Apex AI?", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                    Text(
                        text = "Apex AI is the built-in neural chess brain running 100% locally on your phone—no internet or subscription required.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ApexColors.TextPrimary
                    )
                    Text(
                        text = "It powers all 20 adaptive opponents, live Coach hints & move explanations, post-game Accuracy reviews, and alternate-win checking in Puzzles.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ApexColors.TextSecondary
                    )
                    Text(
                        text = "Pick any of the 4 profiles to control how deeply Apex AI thinks versus how much battery it uses. Tap the (i) icon on any profile card for details.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexColors.EmeraldPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Tactile3DButton(
                        onClick = { showEngineOverviewInfo = false },
                        modifier = Modifier.fillMaxWidth(),
                        height = 46.dp
                    ) {
                        Text("Got It", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AiProfileCard(
    profile: ApexAiProfile,
    selected: Boolean,
    onSelect: () -> Unit,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(profile.accentHex)
    val icon: ImageVector = when (profile) {
        ApexAiProfile.BATTERY_SAVER -> Icons.Rounded.BatteryChargingFull
        ApexAiProfile.BALANCED -> Icons.Rounded.Tune
        ApexAiProfile.TOURNAMENT_PRO -> Icons.Rounded.EmojiEvents
        ApexAiProfile.GRANDMASTER_MAX -> Icons.Rounded.Bolt
    }

    DepthCard(
        modifier = modifier.height(126.dp),
        cornerRadius = 14.dp,
        accentGlow = if (selected) accent else null,
        highlightedBorder = if (selected) accent else null,
        onClick = onSelect
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(accent.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Check, "Selected", tint = Color.White, modifier = Modifier.size(13.dp))
                        }
                    }
                    IconButton(
                        onClick = onInfoClick,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Info about ${profile.title}",
                            tint = ApexColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = profile.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = profile.tagline,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) accent else ApexColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ApexAiProfileInfoDialog(
    profile: ApexAiProfile,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = Color(profile.accentHex)
    Dialog(onDismissRequest = onDismiss) {
        DepthCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            accentGlow = accent,
            highlightedBorder = accent.copy(alpha = 0.7f)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = profile.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = profile.tagline,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )

                // Plain-English Strength & Battery Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = 0.16f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Thinking Depth", style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary)
                            Text(profile.strengthLabel, style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.06f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Battery Use", style = MaterialTheme.typography.labelSmall, color = ApexColors.TextSecondary)
                            Text(profile.batteryLabel, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                Text(
                    text = profile.detailedDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ApexColors.TextPrimary
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1F1D1A)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("Best For", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                        Text(profile.bestFor, style = MaterialTheme.typography.bodyMedium, color = ApexColors.TextSecondary)
                    }
                }

                Tactile3DButton(
                    onClick = if (isSelected) onDismiss else onSelect,
                    modifier = Modifier.fillMaxWidth(),
                    height = 48.dp
                ) {
                    Text(
                        text = if (isSelected) "Currently Active" else "Use ${profile.title}",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    DepthCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = ApexColors.EmeraldPrimary, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = ApexColors.TextPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ApexColors.EmeraldPrimary,
                uncheckedThumbColor = Color(0xFFB5B2AC),
                uncheckedTrackColor = Color(0xFF3E3B37)
            )
        )
    }
}
