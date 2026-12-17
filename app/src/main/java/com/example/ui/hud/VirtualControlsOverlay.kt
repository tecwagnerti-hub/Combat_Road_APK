package com.example.ui.hud

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.combatroad.game.Catalog
import com.example.combatroad.model.PowerUpSlotUi
import com.example.combatroad.model.PowerUpType
import com.example.combatroad.model.TouchControlState
import com.example.ui.theme.CombatColors
import kotlin.math.abs
import kotlin.math.ceil

@Composable
fun VirtualControlsOverlay(
    slots: List<PowerUpSlotUi>,
    activeSlot: Int,
    autoAccelerate: Boolean,
    controlsLocked: Boolean,
    touchState: TouchControlState,
    onFirePowerUp: (backward: Boolean) -> Unit,
    onCycleSlot: () -> Unit,
    modifier: Modifier = Modifier
) {
    var steerPadSize by remember { mutableStateOf(IntSize(1, 1)) }
    var steerVal by remember { mutableFloatStateOf(0f) }
    var gasPressed by remember { mutableStateOf(false) }
    var brakePressed by remember { mutableStateOf(false) }
    var driftPressed by remember { mutableStateOf(false) }

    val activeSlotUi = slots.getOrNull(activeSlot)
    val activePowerUp = activeSlotUi?.type
    val activeMeta = activePowerUp?.let { Catalog.POWERUP_META[it] }
    val hasAnyPowerUp = slots.any { it.type != null }

    DisposableEffect(touchState) {
        onDispose {
            touchState.steer = 0f
            touchState.throttle = false
            touchState.brake = false
            touchState.drift = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("virtual_controls")
    ) {
        // Left: Slide Steering Pad
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .width(168.dp)
                .height(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(CombatColors.DeepSpace.copy(alpha = 0.88f))
                .border(1.5.dp, CombatColors.CyanNeon.copy(alpha = 0.40f), RoundedCornerShape(16.dp))
                .onSizeChanged { steerPadSize = it }
                .testTag("virtual_steer_pad")
                .pointerInput(steerPadSize) {
                    awaitPointerEventScope {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val active = ev.changes.firstOrNull { it.pressed }
                            if (active != null) {
                                val w = steerPadSize.width.coerceAtLeast(1).toFloat()
                                val norm = ((active.position.x / w) * 2f - 1f).coerceIn(-1f, 1f)
                                val next = if (abs(norm) < 0.12f) 0f else -norm
                                steerVal = next
                                touchState.steer = next
                                active.consume()
                            } else {
                                steerVal = 0f
                                touchState.steer = 0f
                            }
                        }
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(
                        if (steerVal > 0.12f) CombatColors.CyanNeon.copy(alpha = 0.32f)
                        else Color.Transparent
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Virar à Esquerda",
                    tint = if (steerVal > 0.12f) Color.White else CombatColors.SlateMuted,
                    modifier = Modifier.size(30.dp)
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = 0.14f))
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(
                        if (steerVal < -0.12f) CombatColors.CyanNeon.copy(alpha = 0.32f)
                        else Color.Transparent
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Virar à Direita",
                    tint = if (steerVal < -0.12f) Color.White else CombatColors.SlateMuted,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        // Right: Power-Up + Drift + Brake + Accel
        Column(
            modifier = Modifier.align(Alignment.BottomEnd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasAnyPowerUp) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CombatColors.DeepSpace.copy(alpha = 0.90f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                            .testTag("virtual_swap_slot")
                            .pointerInput(controlsLocked) {
                                detectTapGestures { if (!controlsLocked) onCycleSlot() }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Repeat,
                            contentDescription = "Trocar Slot",
                            tint = CombatColors.SlateText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Fire Power-Up
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 54.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (activePowerUp != null) Color(0xFF162447)
                            else CombatColors.DeepSpace.copy(alpha = 0.80f)
                        )
                        .border(
                            width = if (activePowerUp != null) 2.dp else 1.dp,
                            color = activeMeta?.let { Color(it.colorHex) } ?: Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 8.dp)
                        .testTag("virtual_fire")
                        .pointerInput(controlsLocked) {
                            detectTapGestures { if (!controlsLocked) onFirePowerUp(false) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (activePowerUp != null) {
                        PowerUpGlyph(type = activePowerUp, size = 28.dp)
                        val charges = activeSlotUi.charges
                        if (charges > 1 || activePowerUp == PowerUpType.BOLT) {
                            Text(
                                text = "x$charges",
                                color = CombatColors.DeepSpace,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .background(CombatColors.AmberLight, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 3.dp)
                            )
                        }
                        if (activeSlotUi.expireTimer > 0f) {
                            Text(
                                text = "${ceil(activeSlotUi.expireTimer).toInt()}s",
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .background(CombatColors.CyanNeon, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 3.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = "Power-Up",
                            tint = CombatColors.SlateMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Drift Hold
                HoldControlButton(
                    label = "DRIFT",
                    active = driftPressed,
                    activeBg = CombatColors.AmberGold,
                    activeText = CombatColors.DeepSpace,
                    idleBorder = CombatColors.AmberGold.copy(alpha = 0.45f),
                    idleText = CombatColors.AmberLight,
                    widthDp = 64,
                    heightDp = 48,
                    tag = "virtual_drift",
                    onPressedChange = { p ->
                        driftPressed = p
                        touchState.drift = p
                    }
                )
            }

            // Brake + Accel row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HoldControlButton(
                    label = "FREIO",
                    active = brakePressed,
                    activeBg = CombatColors.RoseAlert,
                    activeText = Color.White,
                    idleBorder = CombatColors.RoseAlert.copy(alpha = 0.5f),
                    idleText = Color(0xFFFDA4AF),
                    widthDp = 74,
                    heightDp = 58,
                    tag = "virtual_brake",
                    onPressedChange = { p ->
                        brakePressed = p
                        touchState.brake = p
                    }
                )
                HoldControlButton(
                    label = "ACEL",
                    active = gasPressed || autoAccelerate,
                    activeBg = CombatColors.EmeraldGo,
                    activeText = CombatColors.DeepSpace,
                    idleBorder = CombatColors.EmeraldGo.copy(alpha = 0.55f),
                    idleText = Color(0xFF6EE7B7),
                    widthDp = 86,
                    heightDp = 64,
                    tag = "virtual_gas",
                    onPressedChange = { p ->
                        gasPressed = p
                        touchState.throttle = p
                    }
                )
            }
        }
    }
}

@Composable
private fun HoldControlButton(
    label: String,
    active: Boolean,
    activeBg: Color,
    activeText: Color,
    idleBorder: Color,
    idleText: Color,
    widthDp: Int,
    heightDp: Int,
    tag: String,
    onPressedChange: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = widthDp.dp, height = heightDp.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) activeBg else CombatColors.DeepSpace.copy(alpha = 0.88f))
            .border(
                width = 1.5.dp,
                color = if (active) Color.White.copy(alpha = 0.85f) else idleBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .testTag(tag)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        val down = ev.changes.any { it.pressed }
                        onPressedChange(down)
                        ev.changes.forEach { it.consume() }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) activeText else idleText,
            style = MaterialTheme.typography.titleMedium,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}
