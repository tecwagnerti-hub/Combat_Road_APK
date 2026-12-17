package com.example.ui.menus

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.combatroad.game.Catalog
import com.example.combatroad.model.*
import com.example.ui.hud.PowerUpGlyph
import com.example.ui.hud.TrackMinimapCanvas
import com.example.ui.theme.CombatColors

@Composable
fun SplitSetupOverlay(
    config: SplitScreenConfig,
    builtTrack: BuiltTrack,
    onChangeConfig: (SplitScreenConfig) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val selectedTrack = Catalog.findTrackById(config.trackId)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CombatColors.DeepSpace.copy(alpha = 0.90f))
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("split_setup_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1060.dp)
                .align(Alignment.Center)
                .background(CombatColors.DeepSpace.copy(alpha = 0.96f), RoundedCornerShape(20.dp))
                .border(1.5.dp, CombatColors.IndigoSplit.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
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
                            .testTag("split_setup_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar ao Hub",
                            tint = CombatColors.IndigoSplit
                        )
                    }
                    Column {
                        Text(
                            text = "ETAPA 1 DE 2 · REGRAS LOCAIS",
                            color = CombatColors.IndigoSplit,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = "TELA DIVIDIDA · CONFIGURAR PARTIDA",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                }

                Button(
                    onClick = onNext,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CombatColors.CyanNeon,
                        contentColor = CombatColors.DeepSpace
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("split_setup_next_button")
                ) {
                    Text(
                        text = "ESCOLHER CARROS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }

            // Body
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
                    // Player Count + Tabletop
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(CombatColors.PanelDark, RoundedCornerShape(14.dp))
                            .border(1.dp, CombatColors.IndigoSplit.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("JOGADORES & MESA", color = CombatColors.IndigoSplit, style = MaterialTheme.typography.labelSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(2, 3, 4).forEach { count ->
                                val act = config.playerCount == count
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (act) CombatColors.IndigoSplit.copy(alpha = 0.3f) else CombatColors.PanelCard)
                                        .border(1.dp, if (act) CombatColors.IndigoSplit else Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                                        .clickable {
                                            onChangeConfig(
                                                config.copy(
                                                    playerCount = count,
                                                    mobileTabletopNoGamepad = if (count != 2) false else config.mobileTabletopNoGamepad
                                                )
                                            )
                                        }
                                        .testTag("split_players_$count"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${count}P", color = Color.White, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }

                        if (config.playerCount == 2) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 42.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (config.mobileTabletopNoGamepad) CombatColors.AmberGold.copy(alpha = 0.25f)
                                        else CombatColors.PanelCard
                                    )
                                    .border(
                                        1.dp,
                                        if (config.mobileTabletopNoGamepad) CombatColors.AmberGold else Color.White.copy(alpha = 0.14f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        onChangeConfig(config.copy(mobileTabletopNoGamepad = !config.mobileTabletopNoGamepad))
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = if (config.mobileTabletopNoGamepad) "Modo Mesa 180° (P2 Invertido): ATIVO" else "Modo Mesa 180° (Sem Controles): OFF",
                                    color = if (config.mobileTabletopNoGamepad) CombatColors.AmberLight else CombatColors.SlateMuted,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    // Class Lock & SubMode
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(CombatColors.PanelDark, RoundedCornerShape(14.dp))
                            .border(1.dp, CombatColors.AmberGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("CLASSE TRAVADA & ESTILO", color = CombatColors.AmberLight, style = MaterialTheme.typography.labelSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            CarCategoryId.entries.forEach { cat ->
                                val act = config.category == cat
                                val catCars = Catalog.getCarsByCategory(cat)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (act) Color(cat.accentHex) else CombatColors.PanelCard)
                                        .clickable {
                                            val updatedPlayers = config.players.mapIndexed { idx, p ->
                                                val newCar = catCars.getOrElse(idx % catCars.size) { catCars.first() }
                                                p.copy(carId = newCar.id, paletteId = null)
                                            }
                                            onChangeConfig(config.copy(category = cat, players = updatedPlayers))
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (cat == CarCategoryId.BRAZUKA) "BR" else cat.id,
                                        color = if (act) CombatColors.DeepSpace else Color.White,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SplitScreenSubMode.entries.forEach { sm ->
                                val act = config.subMode == sm
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 42.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (act) CombatColors.CyanNeon.copy(alpha = 0.25f) else CombatColors.PanelCard)
                                        .border(1.dp, if (act) CombatColors.CyanNeon else Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                        .clickable {
                                            onChangeConfig(
                                                config.copy(
                                                    subMode = sm,
                                                    powerUpsEnabled = sm != SplitScreenSubMode.PURE_RACE,
                                                    timeLimitSec = if (sm == SplitScreenSubMode.TIME_ATTACK && config.timeLimitSec <= 0) 120 else config.timeLimitSec
                                                )
                                            )
                                        }
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = sm.label.split(" ").first(),
                                        color = if (act) Color.White else CombatColors.SlateMuted,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 9.5.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Power-ups & Track row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Power-ups filter
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(CombatColors.PanelDark, RoundedCornerShape(14.dp))
                            .border(1.dp, CombatColors.PurpleCareer.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("POWER-UPS", color = CombatColors.PurpleCareer, style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = if (!config.powerUpsEnabled) "DESATIVADOS" else "${config.allowedPowerUps.size}/7 ATIVOS",
                                color = CombatColors.CyanNeon,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (config.powerUpsEnabled) CombatColors.EmeraldGo.copy(alpha = 0.24f) else CombatColors.RoseAlert.copy(alpha = 0.24f))
                                    .clickable {
                                        onChangeConfig(config.copy(powerUpsEnabled = !config.powerUpsEnabled))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (config.powerUpsEnabled) "Power-Ups: ATIVOS" else "Sem Power-Ups",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CombatColors.PanelCard)
                                    .clickable {
                                        onChangeConfig(config.copy(powerUpRespawnRandom = !config.powerUpRespawnRandom))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (config.powerUpRespawnRandom) "Spawn: Aleatório" else "Spawn: Fixo",
                                    color = CombatColors.CyanNeon,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        if (config.powerUpsEnabled) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PowerUpType.ALL_STANDARD.forEach { pup ->
                                    val allowed = config.allowedPowerUps.contains(pup)
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (allowed) CombatColors.EmeraldGo.copy(alpha = 0.16f)
                                                else CombatColors.RoseAlert.copy(alpha = 0.16f)
                                            )
                                            .border(
                                                1.dp,
                                                if (allowed) CombatColors.EmeraldGo else CombatColors.RoseAlert,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                val nextAllowed = if (allowed) {
                                                    (config.allowedPowerUps - pup).ifEmpty { listOf(pup) }
                                                } else {
                                                    config.allowedPowerUps + pup
                                                }
                                                onChangeConfig(config.copy(allowedPowerUps = nextAllowed))
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        PowerUpGlyph(type = pup, size = 24.dp)
                                    }
                                }
                            }
                        }
                    }

                    // Track & AI count
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(CombatColors.PanelDark, RoundedCornerShape(14.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackMinimapCanvas(
                                track = builtTrack,
                                racers = emptyList(),
                                accentHex = selectedTrack.accentLightHex,
                                size = 56.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("PISTA ATUAL", color = CombatColors.SlateMuted, style = MaterialTheme.typography.labelSmall)
                                Text(selectedTrack.name, color = Color.White, style = MaterialTheme.typography.titleMedium)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Catalog.TRACKS_CATALOG.forEach { t ->
                                        val act = t.id == config.trackId
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (act) CombatColors.AmberGold else CombatColors.PanelCard)
                                                .clickable {
                                                    onChangeConfig(
                                                        config.copy(
                                                            trackId = t.id,
                                                            laps = if (t.isPointToPoint) 1 else config.laps
                                                        )
                                                    )
                                                }
                                                .padding(horizontal = 7.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = t.name.split(" ").take(2).joinToString(" "),
                                                color = if (act) CombatColors.DeepSpace else CombatColors.SlateText,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 9.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // AI count + Traffic/Police/Animals
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("IA: ${config.aiCount}", color = Color.White, style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = config.aiCount.toFloat(),
                                onValueChange = { onChangeConfig(config.copy(aiCount = it.toInt())) },
                                valueRange = 0f..(12 - config.playerCount).toFloat(),
                                modifier = Modifier.weight(1f)
                            )
                            Text("V:${config.laps}", color = CombatColors.AmberLight, style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CombatColors.PanelCard)
                                    .clickable {
                                        val nextL = when (config.laps) {
                                            1 -> 2
                                            2 -> 3
                                            3 -> 5
                                            else -> 1
                                        }
                                        onChangeConfig(config.copy(laps = if (selectedTrack.isPointToPoint) 1 else nextL))
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
