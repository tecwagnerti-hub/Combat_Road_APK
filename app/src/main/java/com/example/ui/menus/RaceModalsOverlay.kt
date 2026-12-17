package com.example.ui.menus

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.combatroad.game.CareerMissions
import com.example.combatroad.game.SplitScreenHelper
import com.example.combatroad.game.TournamentManager
import com.example.combatroad.model.*
import com.example.combatroad.viewmodel.CareerStageResultInfo
import com.example.ui.hud.CareerMedalBadge
import com.example.ui.hud.CountryFlagChip
import com.example.ui.hud.formatRaceTime
import com.example.ui.theme.CombatColors
import kotlin.math.max

@Composable
fun PauseModalOverlay(
    cameraMode: CameraMode,
    muted: Boolean,
    musicMuted: Boolean,
    touchMode: TouchControlMode,
    autoAccelerate: Boolean,
    rearviewEnabled: Boolean,
    isSplitScreen: Boolean,
    onCycleCamera: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleMusicMute: () -> Unit,
    onCycleTouchMode: () -> Unit,
    onToggleAutoAccelerate: () -> Unit,
    onToggleRearview: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onBackToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onResume)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xD8040814))
            .safeDrawingPadding()
            .padding(16.dp)
            .testTag("pause_modal_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .background(CombatColors.DeepSpace, RoundedCornerShape(20.dp))
                .border(2.dp, CombatColors.CyanNeon.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text("SISTEMA EM PAUSA", color = CombatColors.AmberGold, style = MaterialTheme.typography.labelSmall)
                Text("Corrida Pausada", color = Color.White, style = MaterialTheme.typography.headlineLarge)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PauseSettingTile(
                    icon = Icons.Filled.CameraAlt,
                    label = "Câmera",
                    value = cameraMode.label,
                    active = true,
                    accent = CombatColors.CyanNeon,
                    modifier = Modifier.weight(1f),
                    onClick = onCycleCamera
                )
                if (!isSplitScreen) {
                    PauseSettingTile(
                        icon = Icons.Filled.Visibility,
                        label = "Retrovisor",
                        value = if (rearviewEnabled) "Ativo" else "Oculto",
                        active = rearviewEnabled,
                        accent = CombatColors.CyanNeon,
                        modifier = Modifier.weight(1f),
                        onClick = onToggleRearview
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PauseSettingTile(
                    icon = if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    label = "Efeitos",
                    value = if (muted) "Mudo" else "Ativo",
                    active = !muted,
                    accent = CombatColors.EmeraldGo,
                    modifier = Modifier.weight(1f),
                    onClick = onToggleMute
                )
                PauseSettingTile(
                    icon = Icons.Filled.MusicNote,
                    label = "Música",
                    value = if (musicMuted) "Muda" else "Ativa",
                    active = !musicMuted,
                    accent = CombatColors.AmberLight,
                    modifier = Modifier.weight(1f),
                    onClick = onToggleMusicMute
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PauseSettingTile(
                    icon = if (touchMode == TouchControlMode.TOUCH) Icons.Filled.TouchApp else Icons.Filled.SportsEsports,
                    label = "Controle",
                    value = touchMode.label,
                    active = true,
                    accent = CombatColors.EmeraldGo,
                    modifier = Modifier.weight(1f),
                    onClick = onCycleTouchMode
                )
                PauseSettingTile(
                    icon = Icons.Filled.Speed,
                    label = "Auto-Acel",
                    value = if (autoAccelerate) "Ativa" else "Manual",
                    active = autoAccelerate,
                    accent = CombatColors.EmeraldGo,
                    modifier = Modifier.weight(1f),
                    onClick = onToggleAutoAccelerate
                )
            }

            Button(
                onClick = onResume,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CombatColors.AmberGold,
                    contentColor = CombatColors.DeepSpace
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("pause_resume_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("CONTINUAR CORRIDA", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onRestart,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pause_restart_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = CombatColors.CyanNeon)
                    Spacer(Modifier.width(6.dp))
                    Text("REINICIAR", color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
                OutlinedButton(
                    onClick = onBackToHub,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pause_hub_button")
                ) {
                    Icon(Icons.Filled.GridView, contentDescription = null, tint = CombatColors.SlateMuted)
                    Spacer(Modifier.width(6.dp))
                    Text("HUB DE MODOS", color = CombatColors.SlateText, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun PauseSettingTile(
    icon: ImageVector,
    label: String,
    value: String,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) accent.copy(alpha = 0.14f) else CombatColors.PanelCard)
            .border(1.dp, if (active) accent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = label, tint = if (active) accent else CombatColors.SlateMuted, modifier = Modifier.size(18.dp))
            Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
        Text(value, color = if (active) accent else CombatColors.SlateMuted, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun FinishCelebrationOverlay(
    hud: HudSnapshot,
    trackName: String,
    onSkipToResults: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isVictory = hud.rank == 1
    val isPodium = hud.rank <= 3

    Box(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(20.dp)
            .testTag("finish_celebration_overlay")
    ) {
        Column(
            modifier = Modifier.align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(
                        if (isVictory) CombatColors.AmberGold else if (isPodium) CombatColors.CyanNeon else CombatColors.DeepSpace,
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$trackName · BANDEIRA QUADRICULADA",
                    color = if (isVictory || isPodium) CombatColors.DeepSpace else Color.White,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Text(
                text = when {
                    hud.isSplitScreen -> "TELA DIVIDIDA FINALIZADA!"
                    isVictory -> "1° LUGAR · VITÓRIA!"
                    isPodium -> "PÓDIO · ${hud.rank}° LUGAR!"
                    else -> "FINALIZOU EM ${hud.rank}°"
                },
                color = Color.White,
                style = MaterialTheme.typography.displayMedium
            )
            Text(
                text = "TEMPO: ${formatRaceTime(hud.raceTime)} · FÃS: +${hud.fanScore}",
                color = CombatColors.CyanNeon,
                style = MaterialTheme.typography.titleMedium
            )
        }

        Button(
            onClick = onSkipToResults,
            colors = ButtonDefaults.buttonColors(
                containerColor = CombatColors.AmberGold,
                contentColor = CombatColors.DeepSpace
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .height(48.dp)
                .testTag("skip_celebration_button")
        ) {
            Text(
                text = "VER PLACAR AGORA (${max(1, hud.finishCountdown)}s)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
fun ResultsModalOverlay(
    hud: HudSnapshot,
    trackName: String,
    raceMode: RaceMode,
    earnedCareerPoints: Int,
    newlyUnlockedCarNames: List<String>,
    careerStageResult: CareerStageResultInfo?,
    nextCareerTrackName: String?,
    tournament: TournamentState?,
    onNextCupStage: () -> Unit,
    onNextCareerStage: () -> Unit,
    onRestart: () -> Unit,
    onBackToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToHub)

    val isSplit = hud.isSplitScreen || raceMode == RaceMode.SPLIT
    val playerCupRank = tournament?.standings?.indexOfFirst { it.isPlayer }?.plus(1) ?: 0
    val stageNum = tournament?.let { if (it.completed) it.trackIds.size else it.stageIndex } ?: 0

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xE0040814))
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("results_modal_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = if (tournament != null) 1040.dp else 820.dp)
                .fillMaxSize()
                .background(CombatColors.DeepSpace, RoundedCornerShape(20.dp))
                .border(2.dp, CombatColors.CyanNeon.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                if (hud.rank <= 3) CombatColors.AmberGold else CombatColors.PanelCard,
                                RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = "Resultado",
                            tint = if (hud.rank <= 3) CombatColors.DeepSpace else CombatColors.CyanNeon
                        )
                    }
                    Column {
                        if (tournament != null) {
                            Text(
                                text = "${tournament.cupName} · ETAPA $stageNum/${tournament.trackIds.size}",
                                color = CombatColors.CyanNeon,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Text(
                            text = when {
                                tournament?.completed == true -> if (playerCupRank == 1) "CAMPEÃO DA COPA!" else "COPA ENCERRADA · ${playerCupRank}°"
                                isSplit -> "TELA DIVIDIDA FINALIZADA!"
                                hud.rank == 1 -> "VITÓRIA ABSOLUTA!"
                                hud.rank <= 3 -> "PÓDIO CONQUISTADO (${hud.rank}°)"
                                else -> "FIM DE CORRIDA · ${hud.rank}° LUGAR"
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "$trackName · ${hud.totalRacers} Pilotos",
                            color = CombatColors.SlateMuted,
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 11.sp
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    ResultStatCol("TEMPO", formatRaceTime(hud.raceTime), Color.White)
                    ResultStatCol("MELHOR VOLTA", if (hud.bestLapTime > 0f) formatRaceTime(hud.bestLapTime) else "--:--.-", CombatColors.CyanNeon)
                    ResultStatCol("CARREIRA", "+$earnedCareerPoints PTS", CombatColors.AmberGold)
                }
            }

            // Career Medal / Car Unlock Banner
            if (earnedCareerPoints > 0 || newlyUnlockedCarNames.isNotEmpty() || careerStageResult != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CombatColors.PurpleCareer.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                        .border(1.dp, CombatColors.PurpleCareer.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (careerStageResult != null && careerStageResult.earnedMedal != CareerMedal.NONE) {
                            CareerMedalBadge(medal = careerStageResult.earnedMedal)
                        }
                        if (careerStageResult?.missionResult != null) {
                            Text(
                                text = "${careerStageResult.missionResult.spec.title}: ${if (careerStageResult.missionResult.completed) "CONCLUÍDA" else "PENDENTE"}",
                                color = if (careerStageResult.missionResult.completed) CombatColors.EmeraldGo else CombatColors.SlateText,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    if (newlyUnlockedCarNames.isNotEmpty()) {
                        Text(
                            text = "DESBLOQUEADO: ${newlyUnlockedCarNames.joinToString()}",
                            color = CombatColors.DeepSpace,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier
                                .background(CombatColors.AmberGold, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Standings Tables
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Stage Standings
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(CombatColors.PanelDark, RoundedCornerShape(12.dp))
                        .border(1.dp, CombatColors.AmberGold.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(8.dp)
                ) {
                    Text("RESULTADO DA CORRIDA", color = CombatColors.AmberLight, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        itemsIndexed(hud.results) { _, r ->
                            val pAccent = Color(SplitScreenHelper.SPLIT_PLAYER_ACCENTS.getOrElse(r.playerIndex) { 0xFF22D3EE.toInt() })
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (r.isPlayer) pAccent.copy(alpha = 0.18f) else Color.Transparent,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("${r.rank}°", color = Color.White, style = MaterialTheme.typography.titleMedium, fontSize = 13.sp, modifier = Modifier.width(28.dp))
                                CountryFlagChip(r.countryCode)
                                Text(r.name, color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(r.carName, color = CombatColors.SlateMuted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.9f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = if (tournament != null) "+${TournamentManager.getPointsForRank(r.rank)}" else formatRaceTime(r.finishTime),
                                    color = CombatColors.AmberLight,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                // Cup Standings (when tournament active)
                if (tournament != null) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(CombatColors.PanelDark, RoundedCornerShape(12.dp))
                            .border(1.dp, CombatColors.CyanNeon.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(8.dp)
                    ) {
                        Text("CLASSIFICAÇÃO DA COPA", color = CombatColors.CyanNeon, style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(6.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            itemsIndexed(tournament.standings) { idx, d ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (d.isPlayer) CombatColors.CyanNeon.copy(alpha = 0.16f) else Color.Transparent,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("${idx + 1}°", color = Color.White, style = MaterialTheme.typography.titleMedium, fontSize = 13.sp, modifier = Modifier.width(28.dp))
                                    CountryFlagChip(d.countryCode)
                                    Text(d.name, color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("+${d.lastStagePoints}", color = CombatColors.EmeraldGo, style = MaterialTheme.typography.labelSmall)
                                    Text("${d.points} pts", color = CombatColors.AmberGold, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            // Footer Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onBackToHub,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp).testTag("results_hub_button")
                ) {
                    Text("HUB DE MODOS", color = CombatColors.SlateText, style = MaterialTheme.typography.titleMedium)
                }

                if (tournament != null && !tournament.completed) {
                    Button(
                        onClick = onNextCupStage,
                        colors = ButtonDefaults.buttonColors(containerColor = CombatColors.CyanNeon, contentColor = CombatColors.DeepSpace),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("results_next_cup_button")
                    ) {
                        Text("PRÓXIMA ETAPA (${tournament.stageIndex + 1}/${tournament.trackIds.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                } else if (raceMode == RaceMode.CAREER && careerStageResult != null && CareerMissions.medalPassesTrack(careerStageResult.earnedMedal) && nextCareerTrackName != null) {
                    OutlinedButton(
                        onClick = onRestart,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("REPETIR PISTA", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                    Button(
                        onClick = onNextCareerStage,
                        colors = ButtonDefaults.buttonColors(containerColor = CombatColors.AmberGold, contentColor = CombatColors.DeepSpace),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("results_next_career_button")
                    ) {
                        Text("PRÓXIMA: ${nextCareerTrackName.uppercase()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                } else {
                    Button(
                        onClick = onRestart,
                        colors = ButtonDefaults.buttonColors(containerColor = CombatColors.AmberGold, contentColor = CombatColors.DeepSpace),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("results_restart_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (tournament != null) "NOVA COPA" else "CORRER NOVAMENTE", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultStatCol(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.End) {
        Text(label, color = CombatColors.SlateMuted, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp)
        Text(value, color = valueColor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
    }
}
