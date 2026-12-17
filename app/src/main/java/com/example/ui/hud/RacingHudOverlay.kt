package com.example.ui.hud

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.combatroad.game.Catalog
import com.example.combatroad.model.*
import com.example.ui.theme.CombatColors
import kotlin.math.roundToInt

@Composable
fun RacingHudOverlay(
    hud: HudSnapshot,
    builtTrack: BuiltTrack,
    trackSpec: TrackSpec,
    touchMode: TouchControlMode,
    autoAccelerate: Boolean,
    rearviewEnabled: Boolean,
    touchState: TouchControlState,
    onUpdateMirrorRect: (ScreenRectPx) -> Unit,
    onTapBlurBag: (normX: Float, normY: Float) -> Boolean,
    onSelectPowerUpSlot: (Int) -> Unit,
    onFirePowerUp: (backward: Boolean) -> Unit,
    onCycleSlot: () -> Unit,
    onCycleCamera: () -> Unit,
    onTogglePause: () -> Unit,
    modifier: Modifier = Modifier
) {
    DisposableEffect(rearviewEnabled) {
        if (!rearviewEnabled) {
            onUpdateMirrorRect(ScreenRectPx())
        }
        onDispose {
            onUpdateMirrorRect(ScreenRectPx())
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("racing_hud")
    ) {
        // 1. Touch / Virtual Controls Layer
        if (hud.phase == GamePhase.PLAYING) {
            if (touchMode == TouchControlMode.TOUCH) {
                ScreenTouchZonesOverlay(
                    compact = false,
                    slots = hud.slots,
                    touchState = touchState,
                    testTagPrefix = "racing_touch_zones",
                    onTapNormalized = onTapBlurBag
                )
            } else {
                VirtualControlsOverlay(
                    slots = hud.slots,
                    activeSlot = hud.activeSlot,
                    autoAccelerate = autoAccelerate,
                    controlsLocked = hud.countdown > 0,
                    touchState = touchState,
                    onFirePowerUp = onFirePowerUp,
                    onCycleSlot = onCycleSlot
                )
            }
        }

        // 2. Projected 3D Blur Bag Badges (in Touch mode, mirrors 3D capsule world projection)
        if (touchMode == TouchControlMode.TOUCH && hud.phase == GamePhase.PLAYING) {
            BlurBagOverlayTargets(
                slots = hud.slots,
                activeSlot = hud.activeSlot,
                onSelectSlot = onSelectPowerUpSlot,
                onFireActive = { onFirePowerUp(false) }
            )
        }

        // 3. Top-Left: Top Gear Tachometer, Speed, Gear & Blindagem HP
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 12.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TopGearClusterCard(hud = hud)

            hud.careerMission?.let { mission ->
                CareerMissionChip(mission = mission)
            }

            if (hud.policeActive && hud.policeAlertInfo != null) {
                PolicePursuitChip(alert = hud.policeAlertInfo)
            }
        }

        // 4. Top-Center: Rearview Mirror Frame (Cutout populated directly by GLES FBO!)
        if (rearviewEnabled && hud.phase == GamePhase.PLAYING) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 6.dp)
                    .width(214.dp)
                    .height(68.dp)
                    .testTag("rearview_mirror_frame")
            ) {
                // Top rearview stem bracket
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .width(34.dp)
                        .height(6.dp)
                        .background(Color(0xFF334155), RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                )
                // Main automotive mirror housing (exact cutout measured by GLES mirror blit)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(64.dp)
                        .border(
                            width = 2.5.dp,
                            brush = Brush.verticalGradient(
                                if (hud.incomingThreat) {
                                    listOf(CombatColors.RoseAlert, Color(0xFF991B1B), CombatColors.RoseAlert)
                                } else {
                                    listOf(Color(0xFF94A3B8), Color(0xFF334155), CombatColors.CyanNeon.copy(alpha = 0.72f))
                                }
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(2.dp)
                        .onGloballyPositioned { coords ->
                            val b = coords.boundsInRoot()
                            onUpdateMirrorRect(
                                ScreenRectPx(b.left, b.top, b.width, b.height)
                            )
                        }
                ) {
                    Text(
                        text = if (hud.incomingThreat) "PERIGO ATRÁS" else "RETROVISOR",
                        color = if (hud.incomingThreat) Color.White else CombatColors.CyanNeon,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp)
                            .background(
                                if (hud.incomingThreat) CombatColors.RoseAlert.copy(alpha = 0.88f)
                                else CombatColors.DeepSpace.copy(alpha = 0.78f),
                                RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }

        // 5. Top-Right: Rank, Lap/Progress, Timer, Pause, Minimap
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(end = 12.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Camera quick switch (>= 48dp touch target)
                    IconButton(
                        onClick = onCycleCamera,
                        modifier = Modifier
                            .size(48.dp)
                            .background(CombatColors.DeepSpace.copy(alpha = 0.78f), RoundedCornerShape(12.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                            .testTag("hud_camera_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = "Mudar Câmera",
                            tint = CombatColors.CyanNeon,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Pause button (>= 48dp touch target)
                    IconButton(
                        onClick = onTogglePause,
                        modifier = Modifier
                            .size(48.dp)
                            .background(CombatColors.DeepSpace.copy(alpha = 0.82f), RoundedCornerShape(12.dp))
                            .border(1.dp, CombatColors.AmberGold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .testTag("hud_pause_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = "Pausar Corrida",
                            tint = CombatColors.AmberLight,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Rank / Lap / Time Pill
                Column(
                    modifier = Modifier
                        .background(CombatColors.DeepSpace.copy(alpha = 0.82f), RoundedCornerShape(12.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${hud.rank}°/${hud.totalRacers}",
                            color = if (hud.rank <= 3) CombatColors.AmberLight else Color.White,
                            style = MaterialTheme.typography.headlineLarge,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (hud.isPointToPoint) "${hud.routeProgressPct}%" else "V ${hud.lap}/${hud.totalLaps}",
                            color = CombatColors.CyanNeon,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = formatRaceTime(hud.raceTime),
                        color = CombatColors.SlateText,
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 12.sp
                    )
                }
            }

            TrackMinimapCanvas(
                track = builtTrack,
                racers = hud.minimapRacers,
                accentHex = trackSpec.accentLightHex,
                size = 86.dp
            )
        }

        // 6. Center Alerts (Countdown, Wrong Way, Missile Warning, Locked Target, Popups, PowerUp Banner)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (hud.countdownLabel.isNotEmpty() && hud.phase == GamePhase.PLAYING) {
                Box(
                    modifier = Modifier
                        .background(CombatColors.DeepSpace.copy(alpha = 0.72f), RoundedCornerShape(16.dp))
                        .border(2.dp, CombatColors.AmberGold, RoundedCornerShape(16.dp))
                        .padding(horizontal = 24.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = hud.countdownLabel,
                        color = if (hud.countdownLabel == "JÁ!" || hud.countdownLabel == "VALENDO!") CombatColors.EmeraldGo else CombatColors.AmberLight,
                        style = MaterialTheme.typography.displayLarge,
                        fontSize = 44.sp
                    )
                }
            }

            if (hud.wrongWay) {
                AlertBannerPill(
                    text = "SENTIDO INVERTIDO!",
                    bg = CombatColors.RoseAlert.copy(alpha = 0.92f),
                    fg = Color.White
                )
            }

            if (hud.wrecked) {
                AlertBannerPill(
                    text = "AVARIADO — REPOSICIONANDO",
                    bg = CombatColors.RoseAlert.copy(alpha = 0.92f),
                    fg = Color.White
                )
            }

            hud.missileWarning?.let { mw ->
                AlertBannerPill(
                    text = "ALERTA DE MÍSSIL! ${mw.distance.roundToInt()}m",
                    bg = CombatColors.CrimsonRed.copy(alpha = 0.92f),
                    fg = Color.White
                )
            }

            hud.lockedTarget?.let { tgt ->
                if (tgt.visible) {
                    AlertBannerPill(
                        text = "TRAVADO: ${tgt.name.uppercase()} (${tgt.distM.roundToInt()}m)",
                        bg = CombatColors.DeepSpace.copy(alpha = 0.85f),
                        fg = CombatColors.AmberLight
                    )
                }
            }

            hud.popup?.let { pop ->
                val popColor = when (pop.tone) {
                    "amber" -> CombatColors.AmberLight
                    "rose" -> CombatColors.RoseAlert
                    "emerald" -> CombatColors.EmeraldGo
                    else -> CombatColors.CyanNeon
                }
                Box(
                    modifier = Modifier
                        .background(CombatColors.DeepSpace.copy(alpha = 0.82f), RoundedCornerShape(10.dp))
                        .border(1.dp, popColor, RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (pop.points > 0) "${pop.label} +${pop.points}" else pop.label,
                        color = popColor,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // 7. Combat Feed (Bottom-Left above controls when idle, or Mid-Left)
        if (hud.combatFeed.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 12.dp, top = 70.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                hud.combatFeed.take(3).forEach { entry ->
                    val accent = when (entry.tone) {
                        "wreck" -> CombatColors.RoseAlert
                        "shield" -> CombatColors.EmeraldGo
                        "taken" -> CombatColors.AmberLight
                        else -> CombatColors.CyanNeon
                    }
                    Row(
                        modifier = Modifier
                            .background(CombatColors.DeepSpace.copy(alpha = 0.78f), RoundedCornerShape(8.dp))
                            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        entry.badge?.let { badge ->
                            Text(
                                text = badge,
                                color = CombatColors.DeepSpace,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier
                                    .background(accent, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                        Text(
                            text = entry.text,
                            color = Color.White,
                            fontSize = 10.sp,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 8. Active Power-Up HoN Banner (Bottom-Center)
        hud.activePowerUpBanner?.let { banner ->
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (touchMode == TouchControlMode.JOYSTICK) 92.dp else 54.dp)
                    .background(CombatColors.DeepSpace.copy(alpha = 0.88f), RoundedCornerShape(12.dp))
                    .border(1.5.dp, Color(banner.colorHex), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PowerUpGlyph(type = banner.type, size = 24.dp)
                Column {
                    Text(
                        text = banner.title.uppercase(),
                        color = Color(banner.colorHex),
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 12.sp
                    )
                    Text(
                        text = banner.subtitle,
                        color = CombatColors.SlateText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // 9. Power-Up Inventory Rack (Bottom-Center in Joystick Mode or when touch slots clicked)
        if (touchMode == TouchControlMode.JOYSTICK && hud.phase == GamePhase.PLAYING) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp)
                    .background(CombatColors.DeepSpace.copy(alpha = 0.86f), RoundedCornerShape(14.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                hud.slots.forEachIndexed { idx, slot ->
                    val active = idx == hud.activeSlot
                    val meta = slot.type?.let { Catalog.POWERUP_META[it] }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (active) CombatColors.PanelCard else CombatColors.PanelDark
                            )
                            .border(
                                width = if (active) 2.dp else 1.dp,
                                color = meta?.let { Color(it.colorHex) }
                                    ?: if (active) CombatColors.CyanNeon else Color.White.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                if (active && slot.type != null) onFirePowerUp(false)
                                else onSelectPowerUpSlot(idx)
                            }
                            .testTag("hud_powerup_slot_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (slot.type != null) {
                            PowerUpGlyph(type = slot.type, size = 28.dp)
                        } else {
                            Text(
                                text = "${idx + 1}",
                                color = CombatColors.SlateMuted.copy(alpha = 0.45f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopGearClusterCard(hud: HudSnapshot) {
    Column(
        modifier = Modifier
            .background(CombatColors.DeepSpace.copy(alpha = 0.82f), RoundedCornerShape(12.dp))
            .border(1.dp, CombatColors.CyanNeon.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "${hud.speedKmh}",
                color = if (hud.boostActive) CombatColors.CyanNeon else Color.White,
                style = MaterialTheme.typography.displayMedium,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "KM/H",
                color = CombatColors.SlateMuted,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(bottom = 3.dp)
            )
            Box(
                modifier = Modifier
                    .background(CombatColors.AmberGold, RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "M${hud.gear}",
                    color = CombatColors.DeepSpace,
                    style = MaterialTheme.typography.labelMedium,
                    fontSize = 11.sp
                )
            }
            if (hud.boostActive) {
                Text(
                    text = "NITRO",
                    color = CombatColors.DeepSpace,
                    fontSize = 9.sp,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .background(CombatColors.CyanNeon, RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
            if (hud.shieldActive) {
                Text(
                    text = "ESCUDO",
                    color = CombatColors.DeepSpace,
                    fontSize = 9.sp,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .background(CombatColors.EmeraldGo, RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }

        // 16-segment RPM Tachometer Bar
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            val activeSegs = (hud.rpmRatio * 16f).roundToInt().coerceIn(0, 16)
            for (s in 0 until 16) {
                val segColor = when {
                    s >= activeSegs -> Color.White.copy(alpha = 0.14f)
                    s >= 13 -> CombatColors.RoseAlert
                    s >= 9 -> CombatColors.AmberGold
                    else -> CombatColors.EmeraldGo
                }
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .height(6.dp)
                        .background(segColor, RoundedCornerShape(2.dp))
                )
            }
        }

        // Blindagem HP Bar + Ghost HP
        val hpFrac = (hud.hp / hud.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val ghostFrac = (hud.ghostHp / hud.maxHp.coerceAtLeast(1f)).coerceIn(hpFrac, 1f)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "BLIND",
                color = CombatColors.SlateMuted,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 8.5.sp
            )
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(ghostFrac)
                        .background(CombatColors.AmberLight.copy(alpha = 0.5f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(hpFrac)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    if (hpFrac < 0.35f) CombatColors.RoseAlert else CombatColors.EmeraldGo,
                                    if (hpFrac < 0.35f) CombatColors.AmberGold else CombatColors.CyanNeon
                                )
                            )
                        )
                )
            }
            Text(
                text = "${hud.hp.roundToInt()}",
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp
            )
        }
    }
}

@Composable
private fun CareerMissionChip(mission: CareerMissionSnapshot) {
    val border = if (mission.completed) CombatColors.EmeraldGo
    else if (mission.failed) CombatColors.RoseAlert
    else CombatColors.PurpleCareer
    Row(
        modifier = Modifier
            .background(CombatColors.DeepSpace.copy(alpha = 0.82f), RoundedCornerShape(8.dp))
            .border(1.dp, border.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = if (mission.completed) Icons.Filled.CheckCircle else Icons.Filled.Flag,
            contentDescription = mission.spec.title,
            tint = border,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = mission.statusText,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun PolicePursuitChip(alert: PoliceAlertInfo) {
    Row(
        modifier = Modifier
            .background(Color(0xFF2B0A12).copy(alpha = 0.90f), RoundedCornerShape(8.dp))
            .border(1.dp, CombatColors.RoseAlert, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.LocalPolice,
            contentDescription = "Alerta Policial",
            tint = CombatColors.RoseAlert,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = if (alert.chasingPlayer) "PERSEGUIÇÃO! ${alert.distM.roundToInt()}m" else "${alert.name} (${alert.distM.roundToInt()}m)",
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun AlertBannerPill(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .background(bg, RoundedCornerShape(10.dp))
            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.titleMedium,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}
