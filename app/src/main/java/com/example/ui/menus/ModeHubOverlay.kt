package com.example.ui.menus

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.combatroad.game.CareerMissions
import com.example.combatroad.game.TournamentManager
import com.example.combatroad.model.CareerRecords
import com.example.combatroad.model.RaceMode
import com.example.ui.theme.CombatColors

@Composable
fun ModeHubOverlay(
    career: CareerRecords,
    onSelectMode: (RaceMode) -> Unit,
    onOpenRecords: () -> Unit,
    onBackToTitle: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToTitle)

    val passedCount = CareerMissions.getCareerPassedCount(career)
    val unlockedCount = TournamentManager.getUnlockedCareerCars(career.careerPoints).size
    val totalLadder = TournamentManager.getCareerLadder().size

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CombatColors.DeepSpace.copy(alpha = 0.88f))
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("mode_hub_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1020.dp)
                .align(Alignment.Center)
                .background(CombatColors.DeepSpace.copy(alpha = 0.96f), RoundedCornerShape(20.dp))
                .border(1.5.dp, CombatColors.CyanNeon.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        onClick = onBackToTitle,
                        modifier = Modifier
                            .size(48.dp)
                            .background(CombatColors.PanelCard, RoundedCornerShape(12.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                            .testTag("hub_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar ao Título",
                            tint = CombatColors.CyanNeon
                        )
                    }
                    Column {
                        Text(
                            text = "CENTRAL DE MODOS",
                            color = CombatColors.CyanNeon,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = "ESCOLHA SUA COMPETIÇÃO",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineLarge
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBadgePill(
                        label = "$passedCount/${CareerMissions.CAREER_TRACK_ORDER.size} PISTAS",
                        accent = CombatColors.PurpleCareer
                    )
                    StatBadgePill(
                        label = "${career.careerPoints} PTS · $unlockedCount/$totalLadder CARROS",
                        accent = CombatColors.AmberGold
                    )
                }
            }

            // 3x2 Mode Cards Grid
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeCard(
                        title = "MODO CARREIRA",
                        badge = "PROGRESSÃO",
                        description = "8 circuitos em sequência, medalhas e missões táticas.",
                        icon = Icons.Filled.MilitaryTech,
                        accent = CombatColors.PurpleCareer,
                        tag = "hub_mode_career",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectMode(RaceMode.CAREER) }
                    )
                    ModeCard(
                        title = "COPA RACHA DE RUA",
                        badge = "BRAZUKA",
                        description = "Clássicos nacionais, trânsito real e viaturas policiais.",
                        icon = Icons.Filled.LocalPolice,
                        accent = CombatColors.EmeraldGo,
                        tag = "hub_mode_street",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectMode(RaceMode.STREET) }
                    )
                    ModeCard(
                        title = "CORRIDA RÁPIDA",
                        badge = "ARCADE",
                        description = "Qualquer pista, clima, voltas e grid livre instantâneo.",
                        icon = Icons.Filled.Flag,
                        accent = CombatColors.AmberGold,
                        tag = "hub_mode_quick",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectMode(RaceMode.QUICK) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeCard(
                        title = "COPA HORIZON",
                        badge = "CAMPEONATO",
                        description = "4 etapas oficiais por pontos corridos na sua classe.",
                        icon = Icons.Filled.EmojiEvents,
                        accent = CombatColors.CyanNeon,
                        tag = "hub_mode_tournament",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectMode(RaceMode.TOURNAMENT) }
                    )
                    ModeCard(
                        title = "TELA DIVIDIDA",
                        badge = "2–4 LOCAL",
                        description = "Multiplayer local em modo mesa ou controles conectados.",
                        icon = Icons.Filled.ViewAgenda,
                        accent = CombatColors.IndigoSplit,
                        tag = "hub_mode_split",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectMode(RaceMode.SPLIT) }
                    )
                    ModeCard(
                        title = "RECORDES & CÓDIGOS",
                        badge = "HISTÓRICO",
                        description = "Melhores voltas, troféus da Copa e códigos secretos.",
                        icon = Icons.Filled.Leaderboard,
                        accent = CombatColors.RoseAlert,
                        tag = "hub_mode_records",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenRecords
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeCard(
    title: String,
    badge: String,
    description: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 112.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CombatColors.PanelDark)
            .border(1.5.dp, accent.copy(alpha = 0.48f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag(tag),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .background(accent.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                    .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badge,
                    color = accent,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontSize = 15.sp
        )
        Text(
            text = description,
            color = CombatColors.SlateMuted,
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 11.sp,
            maxLines = 2
        )
    }
}

@Composable
private fun StatBadgePill(label: String, accent: Color) {
    Box(
        modifier = Modifier
            .background(accent.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}
