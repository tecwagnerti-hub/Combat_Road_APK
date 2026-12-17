package com.example.ui.hud

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.combatroad.game.SplitScreenHelper
import com.example.combatroad.model.*
import com.example.ui.theme.CombatColors
import kotlin.math.roundToInt

@Composable
fun SplitScreenHudOverlay(
    hud: HudSnapshot,
    builtTrack: BuiltTrack,
    trackSpec: TrackSpec,
    splitConfig: SplitScreenConfig,
    touchStates: Array<TouchControlState>,
    onTapBlurBag: (normX: Float, normY: Float, playerIndex: Int) -> Boolean,
    onCycleCamera: (playerIndex: Int) -> Unit,
    onTogglePause: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glVps = SplitScreenHelper.buildGlViewports(splitConfig)
    val uiVps = SplitScreenHelper.toComposeTopDown(glVps)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("split_screen_hud")
    ) {
        val totalW = maxWidth
        val totalH = maxHeight

        uiVps.forEach { vp ->
            val vpHud = hud.splitViewports.firstOrNull { it.playerIndex == vp.playerIndex }
            val playerCfg = splitConfig.players.getOrNull(vp.playerIndex)
            val useTouchForPane = hud.phase == GamePhase.PLAYING &&
                (playerCfg?.controlScheme == SplitControlScheme.TOUCH || splitConfig.mobileTabletopNoGamepad)

            Box(
                modifier = Modifier
                    .offset(x = totalW * vp.normLeft, y = totalH * vp.normTop)
                    .size(width = totalW * vp.normWidth, height = totalH * vp.normHeight)
                    .border(1.dp, Color(vpHud?.accentHex ?: 0xFF22D3EE.toInt()).copy(alpha = 0.55f))
                    .graphicsLayer {
                        if (vp.flipped180) rotationZ = 180f
                    }
                    .testTag("split_pane_${vp.playerIndex}")
            ) {
                if (useTouchForPane) {
                    val touchTarget = touchStates[vp.playerIndex.coerceIn(0, 3)]
                    ScreenTouchZonesOverlay(
                        flipped180 = vp.flipped180,
                        compact = true,
                        slots = vpHud?.slots ?: emptyList(),
                        touchState = touchTarget,
                        testTagPrefix = "split_touch_${vp.playerIndex}",
                        onTapNormalized = { nx, ny ->
                            val globalX = vp.normLeft + nx * vp.normWidth
                            val globalY = vp.normTop + ny * vp.normHeight
                            onTapBlurBag(globalX, globalY, vp.playerIndex)
                        }
                    )
                }

                if (vpHud != null) {
                    // Per-player compact HUD
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .background(CombatColors.DeepSpace.copy(alpha = 0.78f), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(vpHud.accentHex).copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "P${vpHud.playerIndex + 1}",
                            color = CombatColors.DeepSpace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier
                                .background(Color(vpHud.accentHex), RoundedCornerShape(4.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                        Text(
                            text = "${vpHud.rank}° · V${vpHud.lap}/${vpHud.totalLaps}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "${vpHud.speedKmh} km/h",
                            color = CombatColors.CyanNeon,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "HP ${vpHud.hp.roundToInt()}",
                            color = if (vpHud.hp < vpHud.maxHp * 0.35f) CombatColors.RoseAlert else CombatColors.EmeraldGo,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp
                        )
                    }

                    // Camera quick button for each player
                    IconButton(
                        onClick = { onCycleCamera(vpHud.playerIndex) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(48.dp)
                            .background(CombatColors.DeepSpace.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = "Câmera P${vpHud.playerIndex + 1}",
                            tint = Color(vpHud.accentHex),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Power-Up inventory badges inside pane
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        vpHud.slots.forEachIndexed { sIdx, slot ->
                            if (slot.type != null) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(CombatColors.DeepSpace.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                                        .border(
                                            width = if (sIdx == vpHud.activeSlot) 2.dp else 1.dp,
                                            color = if (sIdx == vpHud.activeSlot) CombatColors.AmberLight else Color.White.copy(alpha = 0.25f),
                                            shape = RoundedCornerShape(8.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    PowerUpGlyph(type = slot.type, size = 22.dp)
                                }
                            }
                        }
                    }

                    if (vpHud.wrongWay || vpHud.wrecked || vpHud.incomingThreat) {
                        Text(
                            text = when {
                                vpHud.wrecked -> "AVARIADO"
                                vpHud.wrongWay -> "SENTIDO INVERTIDO"
                                else -> "MÍSSIL!"
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .background(CombatColors.RoseAlert.copy(alpha = 0.88f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Center Shared Race Clock + Minimap + Pause Bar
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .background(CombatColors.DeepSpace.copy(alpha = 0.88f), RoundedCornerShape(14.dp))
                .border(1.5.dp, CombatColors.IndigoSplit.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TrackMinimapCanvas(
                track = builtTrack,
                racers = hud.minimapRacers,
                accentHex = trackSpec.accentLightHex,
                size = 44.dp
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (hud.countdownLabel.isNotEmpty()) hud.countdownLabel else formatRaceTime(hud.raceTime),
                    color = if (hud.countdownLabel.isNotEmpty()) CombatColors.AmberLight else Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                hud.splitTimeRemainingSec?.let { rem ->
                    Text(
                        text = "RESTA ${rem}s",
                        color = CombatColors.CyanNeon,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            IconButton(
                onClick = onTogglePause,
                modifier = Modifier
                    .size(48.dp)
                    .background(CombatColors.PanelCard, RoundedCornerShape(10.dp))
                    .testTag("split_pause_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Pause,
                    contentDescription = "Pausar",
                    tint = CombatColors.AmberLight
                )
            }
        }
    }
}
