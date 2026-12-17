package com.example.ui.menus

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.combatroad.game.CareerMissions
import com.example.combatroad.game.Catalog
import com.example.combatroad.game.TournamentManager
import com.example.combatroad.model.*
import com.example.ui.hud.CareerMedalBadge
import com.example.ui.hud.TrackMinimapCanvas
import com.example.ui.theme.CombatColors

@Composable
fun TrackSelectOverlay(
    raceMode: RaceMode,
    selectedCar: CarSpec,
    selectedTrack: TrackSpec,
    builtTrack: BuiltTrack,
    laps: Int,
    difficulty: DifficultyLevel,
    selectedWeather: WeatherType?,
    trafficEnabled: Boolean,
    policeEnabled: Boolean,
    animalsEnabled: Boolean,
    career: CareerRecords,
    onSelectTrack: (String) -> Unit,
    onSetLaps: (Int) -> Unit,
    onSetDifficulty: (DifficultyLevel) -> Unit,
    onSetWeather: (WeatherType?) -> Unit,
    onToggleTraffic: () -> Unit,
    onTogglePolice: () -> Unit,
    onToggleAnimals: () -> Unit,
    onBack: () -> Unit,
    onStartRace: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val tracks = when (raceMode) {
        RaceMode.CAREER -> CareerMissions.getCareerTrackSpecs()
        RaceMode.STREET -> Catalog.TRACKS_CATALOG.filter { TournamentManager.STREET_TRACK_CATALOG_IDS.contains(it.id) }
        else -> Catalog.TRACKS_CATALOG
    }
    val activeMission = if (raceMode == RaceMode.CAREER) {
        CareerMissions.getActiveCareerMissionForTrack(career, selectedTrack.id)
    } else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CombatColors.DeepSpace.copy(alpha = 0.88f))
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("track_select_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1060.dp)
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
                            .testTag("track_select_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar aos Carros",
                            tint = CombatColors.CyanNeon
                        )
                    }
                    Column {
                        Text(
                            text = when (raceMode) {
                                RaceMode.CAREER -> "TRILHA DA CARREIRA"
                                RaceMode.TOURNAMENT -> "COPA HORIZON · 4 ETAPAS"
                                RaceMode.STREET -> "COPA RACHA DE RUA"
                                else -> "CONFIGURAR CORRIDA"
                            },
                            color = CombatColors.CyanNeon,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = "${selectedCar.name} · PISTA E CLIMA",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = onStartRace,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CombatColors.AmberGold,
                        contentColor = CombatColors.DeepSpace
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("track_start_race_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (raceMode == RaceMode.TOURNAMENT || raceMode == RaceMode.STREET) "INICIAR COPA" else "INICIAR CORRIDA",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Two-Pane Body: Track List (left) + Track Preview & Rules (right)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left: Track list
                LazyColumn(
                    modifier = Modifier.weight(0.46f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(tracks, key = { it.id }) { trk ->
                        val selected = trk.id == selectedTrack.id
                        val accessible = raceMode != RaceMode.CAREER || CareerMissions.isCareerTrackAccessible(trk.id, career)
                        val medal = career.careerMedalsByTrack[trk.id] ?: CareerMedal.NONE
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) CombatColors.CockpitBg
                                    else CombatColors.PanelDark
                                )
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) CombatColors.CyanNeon else Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable(enabled = accessible) { onSelectTrack(trk.id) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("track_item_${trk.id}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = trk.name,
                                    color = if (accessible) Color.White else CombatColors.SlateMuted,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${trk.location} · ${if (trk.isPointToPoint) "Ponto a Ponto" else "Circuito"}",
                                    color = CombatColors.SlateMuted,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!accessible) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Pista Bloqueada",
                                    tint = CombatColors.RoseAlert,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else if (medal != CareerMedal.NONE) {
                                CareerMedalBadge(medal = medal, compact = true)
                            }
                        }
                    }
                }

                // Right: Preview + Settings
                Column(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .background(CombatColors.PanelDark, RoundedCornerShape(14.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackMinimapCanvas(
                            track = builtTrack,
                            racers = emptyList(),
                            accentHex = selectedTrack.accentLightHex,
                            size = 86.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = selectedTrack.name,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = selectedTrack.description,
                                color = CombatColors.SlateMuted,
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 11.sp,
                                maxLines = 3
                            )
                        }
                    }

                    if (activeMission != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CombatColors.PurpleCareer.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                                .border(1.dp, CombatColors.PurpleCareer.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Flag, contentDescription = null, tint = CombatColors.PurpleCareer, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "MISSÃO SECUNDÁRIA (+${CareerMissions.getScaledMissionPoints(activeMission, difficulty)} PTS)",
                                    color = CombatColors.PurpleCareer,
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    text = "${activeMission.title}: ${activeMission.description}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    // Difficulty + Laps
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("DIFICULDADE DA IA", color = CombatColors.SlateMuted, style = MaterialTheme.typography.labelSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DifficultyLevel.entries.forEach { d ->
                                    val act = d == difficulty
                                    SelectableChip(
                                        label = d.label,
                                        selected = act,
                                        accent = CombatColors.EmeraldGo,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onSetDifficulty(d) }
                                    )
                                }
                            }
                        }

                        if (!selectedTrack.isPointToPoint && raceMode != RaceMode.CAREER && raceMode != RaceMode.STREET) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("VOLTAS", color = CombatColors.SlateMuted, style = MaterialTheme.typography.labelSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(1, 2, 3, 5).forEach { l ->
                                        SelectableChip(
                                            label = "$l",
                                            selected = laps == l,
                                            accent = CombatColors.AmberGold,
                                            onClick = { onSetLaps(l) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Weather selector
                    if (raceMode != RaceMode.CAREER) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("CLIMA", color = CombatColors.SlateMuted, style = MaterialTheme.typography.labelSmall)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SelectableChip(
                                    label = "Padrão",
                                    selected = selectedWeather == null,
                                    accent = CombatColors.CyanNeon,
                                    onClick = { onSetWeather(null) }
                                )
                                WeatherType.entries.forEach { w ->
                                    SelectableChip(
                                        label = w.shortLabel,
                                        selected = selectedWeather == w,
                                        accent = CombatColors.CyanNeon,
                                        onClick = { onSetWeather(w) }
                                    )
                                }
                            }
                        }
                    }

                    // Traffic / Police / Animals toggles
                    if (raceMode == RaceMode.QUICK) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SelectableChip(
                                label = "Trânsito: ${if (trafficEnabled) "SIM" else "NÃO"}",
                                selected = trafficEnabled,
                                accent = CombatColors.AmberGold,
                                modifier = Modifier.weight(1f),
                                onClick = onToggleTraffic
                            )
                            SelectableChip(
                                label = "Polícia: ${if (policeEnabled) "SIM" else "NÃO"}",
                                selected = policeEnabled,
                                accent = CombatColors.RoseAlert,
                                modifier = Modifier.weight(1f),
                                onClick = onTogglePolice
                            )
                            SelectableChip(
                                label = "Animais: ${if (animalsEnabled) "SIM" else "NÃO"}",
                                selected = animalsEnabled,
                                accent = CombatColors.EmeraldGo,
                                modifier = Modifier.weight(1f),
                                onClick = onToggleAnimals
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectableChip(
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) accent.copy(alpha = 0.25f) else CombatColors.PanelCard)
            .border(
                width = 1.dp,
                color = if (selected) accent else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else CombatColors.SlateMuted,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}
