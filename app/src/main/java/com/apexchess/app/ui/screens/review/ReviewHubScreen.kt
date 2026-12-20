package com.apexchess.app.ui.screens.review

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.apexchess.app.data.local.GameEntity
import com.apexchess.app.ui.screens.home.GameHistoryRow
import com.apexchess.app.ui.theme.ApexColors

private val SAMPLE_OPERA_GAME_PGN = """
[Event "Paris Opera"]
[White "Paul Morphy"]
[Black "Duke Karl & Count Isouard"]
[Result "1-0"]

1. e4 e5 2. Nf3 d6 3. d4 Bg4 4. dxe5 Bxf3 5. Qxf3 dxe5
6. Bc4 Nf6 7. Qb3 Qe7 8. Nc3 c6 9. Bg5 b5 10. Nxb5 cxb5 11. Bxb5+ Nbd7
12. O-O-O Rd8 13. Rxd7 Rxd7 14. Rd1 Qe6 15. Bxd7+ Nxd7 16. Qb8+ Nxb8 17. Rd8# 1-0
""".trimIndent()

@Composable
fun ReviewHubScreen(
    games: List<GameEntity>,
    onReviewGame: (Long) -> Unit,
    onDeleteGame: (Long) -> Unit,
    onImportPgn: (String, onError: (String) -> Unit) -> Unit
) {
    var showImportDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredGames = remember(games, searchQuery) {
        if (searchQuery.isBlank()) games
        else {
            val q = searchQuery.trim().lowercase()
            games.filter {
                it.whiteName.lowercase().contains(q) ||
                    it.blackName.lowercase().contains(q) ||
                    (it.openingName?.lowercase()?.contains(q) == true) ||
                    (it.ecoCode?.lowercase()?.contains(q) == true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ApexColors.Background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Game History & Review", style = MaterialTheme.typography.titleLarge, color = ApexColors.TextPrimary)
                Text(
                    text = "Unlimited local Stockfish WDL reviews & mistake drills",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApexColors.TextSecondary
                )
            }
            Button(
                onClick = { showImportDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = ApexColors.EmeraldPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Rounded.UploadFile, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        if (games.isNotEmpty()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search opponent or opening...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = ApexColors.TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        if (games.isEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .border(1.dp, ApexColors.Border, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Review Any Game Offline", style = MaterialTheme.typography.titleLarge, color = ApexColors.TextPrimary)
                    Text(
                        text = "Finished matches appear here automatically. You can also import any PGN or test right away with Paul Morphy's Opera Game.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ApexColors.TextSecondary
                    )
                    Button(
                        onClick = { onImportPgn(SAMPLE_OPERA_GAME_PGN) {} },
                        colors = ButtonDefaults.buttonColors(containerColor = ApexColors.EmeraldPrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Load & Review Sample Opera Game", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredGames, key = { it.id }) { game ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            GameHistoryRow(game = game, onReviewClick = { onReviewGame(game.id) })
                        }
                        IconButton(onClick = { onDeleteGame(game.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = ApexColors.TextMuted)
                        }
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        var pgnText by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { showImportDialog = false }) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ApexColors.Surface),
                modifier = Modifier.border(1.dp, ApexColors.Border, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Import PGN for Review", style = MaterialTheme.typography.titleLarge, color = ApexColors.TextPrimary)
                    OutlinedTextField(
                        value = pgnText,
                        onValueChange = { pgnText = it; error = null },
                        label = { Text("Paste PGN moves") },
                        minLines = 5,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(error!!, style = MaterialTheme.typography.labelSmall, color = ApexColors.CrimsonBlunder)
                    }
                    OutlinedButton(
                        onClick = { pgnText = SAMPLE_OPERA_GAME_PGN; error = null },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Fill Sample: Morphy's Opera Game")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(onClick = { showImportDialog = false }, modifier = Modifier.weight(1f)) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                onImportPgn(pgnText) { err -> error = err }
                                if (error == null && pgnText.isNotBlank()) showImportDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ApexColors.EmeraldPrimary),
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Text("Review", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
