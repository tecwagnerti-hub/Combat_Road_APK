package com.example.ui.menus

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.combatroad.game.CareerMissions
import com.example.combatroad.game.Catalog
import com.example.combatroad.game.TournamentManager
import com.example.combatroad.model.CareerMedal
import com.example.combatroad.model.CareerRecords
import com.example.ui.hud.CareerMedalBadge
import com.example.ui.hud.formatRaceTime
import com.example.ui.theme.CombatColors

@Composable
fun RecordsOverlay(
    career: CareerRecords,
    cheatNotice: String?,
    onApplyCheatCode: (String) -> Boolean,
    onBack: () -> Unit,
    onQuickStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var cheatInput by remember { mutableStateOf("") }
    var cheatFeedback by remember { mutableStateOf<String?>(null) }

    val passedCount = CareerMissions.getCareerPassedCount(career)
    val unlockedCount = TournamentManager.getUnlockedCareerCars(career.careerPoints).size
    val totalCars = TournamentManager.getCareerLadder().size

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CombatColors.DeepSpace.copy(alpha = 0.88f))
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("records_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1020.dp)
                .align(Alignment.Center)
                .background(CombatColors.DeepSpace.copy(alpha = 0.96f), RoundedCornerShape(20.dp))
                .border(1.5.dp, CombatColors.CyanNeon.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .background(CombatColors.PanelCard, RoundedCornerShape(12.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                            .testTag("records_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar ao Hub",
                            tint = CombatColors.CyanNeon
                        )
                    }
                    Column {
                        Text("HISTÓRICO DO PILOTO", color = CombatColors.EmeraldGo, style = MaterialTheme.typography.labelSmall)
                        Text("RECORDES, TROFÉUS & CÓDIGOS", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    InfoBadge("${career.careerPoints} PTS ($unlockedCount/$totalCars CARROS)", CombatColors.PurpleCareer)
                    InfoBadge("PISTAS $passedCount/${CareerMissions.CAREER_TRACK_ORDER.size}", CombatColors.CyanNeon)
                    InfoBadge("VITÓRIAS ${career.totalWins}/${career.totalRaces}", CombatColors.AmberGold)
                }
            }

            // Two Columns: Track Records + Trophies & Cheats
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left: Track Best Laps & Medals
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("CIRCUITOS, MEDALHAS & RECORDES", color = CombatColors.CyanNeon, style = MaterialTheme.typography.labelMedium)
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(Catalog.TRACKS_CATALOG, key = { it.id }) { trk ->
                            val rec = career.bestLapsByTrack[trk.id]
                            val medal = career.careerMedalsByTrack[trk.id] ?: CareerMedal.NONE
                            val missionDone = career.careerMissionCompletedByTrack[trk.id] == true
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(CombatColors.PanelDark, RoundedCornerShape(10.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(trk.name, color = Color.White, style = MaterialTheme.typography.titleMedium, fontSize = 13.sp)
                                        if (medal != CareerMedal.NONE) {
                                            CareerMedalBadge(medal = medal, compact = true)
                                        }
                                    }
                                    Text(
                                        text = (rec?.let { "Carro: ${it.carName}" } ?: trk.location) +
                                            if (missionDone) " · Missão ✓" else "",
                                        color = CombatColors.SlateMuted,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontSize = 10.sp
                                    )
                                }
                                Text(
                                    text = rec?.let { formatRaceTime(it.timeSec) } ?: "--:--.-",
                                    color = if (rec != null) CombatColors.AmberLight else CombatColors.SlateMuted,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                // Right: Cup Trophies + Cheat Bar
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("TROFÉUS DA COPA HORIZON", color = CombatColors.AmberLight, style = MaterialTheme.typography.labelMedium)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        if (career.trophies.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(CombatColors.PanelDark, RoundedCornerShape(12.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = CombatColors.SlateMuted, modifier = Modifier.size(34.dp))
                                Spacer(Modifier.height(6.dp))
                                Text("Nenhum troféu conquistado ainda", color = Color.White, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Conclua uma Copa entre os 3 primeiros para eternizar seu pódio.",
                                    color = CombatColors.SlateMuted,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(career.trophies) { t ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(CombatColors.PanelDark, RoundedCornerShape(10.dp))
                                            .border(1.dp, CombatColors.AmberGold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .background(
                                                        when (t.rank) {
                                                            1 -> CombatColors.AmberGold
                                                            2 -> Color(0xFFCBD5E1)
                                                            else -> Color(0xFFD97706)
                                                        },
                                                        RoundedCornerShape(8.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("${t.rank}°", color = CombatColors.DeepSpace, fontWeight = FontWeight.ExtraBold)
                                            }
                                            Column {
                                                Text("${t.cupName} (${t.category.id})", color = Color.White, style = MaterialTheme.typography.titleMedium, fontSize = 13.sp)
                                                Text("${t.carName} · ${t.dateIso}", color = CombatColors.SlateMuted, style = MaterialTheme.typography.bodyMedium, fontSize = 10.sp)
                                            }
                                        }
                                        Text("${t.points} pts", color = CombatColors.CyanNeon, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }

                    // Secret Cheat Code Input
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CombatColors.PanelDark, RoundedCornerShape(12.dp))
                            .border(1.dp, CombatColors.PurpleCareer.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("CÓDIGO SECRETO (UNLEASH / BLINDADO / NITROMAX)", color = CombatColors.PurpleCareer, style = MaterialTheme.typography.labelSmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = cheatInput,
                                onValueChange = { cheatInput = it },
                                placeholder = { Text("Digite o código...", fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("records_cheat_input")
                            )
                            Button(
                                onClick = {
                                    val ok = onApplyCheatCode(cheatInput)
                                    cheatFeedback = if (ok) "Código ativado com sucesso!" else "Código inválido."
                                    if (ok) cheatInput = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CombatColors.PurpleCareer),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("ATIVAR", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        val statusMsg = cheatFeedback ?: cheatNotice
                        if (statusMsg != null) {
                            Text(statusMsg, color = CombatColors.EmeraldGo, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onQuickStart,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CombatColors.AmberGold,
                        contentColor = CombatColors.DeepSpace
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("records_quick_start")
                ) {
                    Icon(Icons.Filled.Flag, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("CORRER AGORA", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun InfoBadge(text: String, accent: Color) {
    Box(
        modifier = Modifier
            .background(accent.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Text(text = text, color = Color.White, style = MaterialTheme.typography.labelSmall)
    }
}
