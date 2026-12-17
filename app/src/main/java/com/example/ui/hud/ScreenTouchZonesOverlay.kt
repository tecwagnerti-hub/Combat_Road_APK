package com.example.ui.hud

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.combatroad.model.PowerUpSlotUi
import com.example.combatroad.model.TouchControlState
import com.example.ui.theme.CombatColors
import kotlin.math.hypot

private enum class TouchZoneKind { LEFT, RIGHT, BRAKE, DRIFT }

private fun classifyTouchZone(u: Float, v: Float): TouchZoneKind {
    if (u < 0.34f) return TouchZoneKind.LEFT
    if (u > 0.66f) return TouchZoneKind.RIGHT
    return if (v < 0.48f) TouchZoneKind.BRAKE else TouchZoneKind.DRIFT
}

@Composable
fun ScreenTouchZonesOverlay(
    flipped180: Boolean = false,
    compact: Boolean = false,
    slots: List<PowerUpSlotUi> = emptyList(),
    touchState: TouchControlState,
    testTagPrefix: String = "touch_zones",
    onTapNormalized: ((normX: Float, normY: Float) -> Boolean)? = null,
    modifier: Modifier = Modifier
) {
    var boxSize by remember { mutableStateOf(IntSize(1, 1)) }
    val activePointers = remember { mutableStateMapOf<PointerId, TouchZoneKind>() }

    var leftOn by remember { mutableStateOf(false) }
    var rightOn by remember { mutableStateOf(false) }
    var brakeOn by remember { mutableStateOf(false) }
    var driftOn by remember { mutableStateOf(false) }

    fun syncState() {
        var l = false
        var r = false
        var b = false
        var d = false
        for (kind in activePointers.values) {
            when (kind) {
                TouchZoneKind.LEFT -> l = true
                TouchZoneKind.RIGHT -> r = true
                TouchZoneKind.BRAKE -> b = true
                TouchZoneKind.DRIFT -> d = true
            }
        }
        leftOn = l
        rightOn = r
        brakeOn = b
        driftOn = d
        touchState.steer = (if (l) 1f else 0f) + (if (r) -1f else 0f)
        touchState.brake = b
        touchState.drift = d
    }

    DisposableEffect(touchState) {
        onDispose {
            activePointers.clear()
            touchState.steer = 0f
            touchState.brake = false
            touchState.drift = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag(testTagPrefix)
            .onSizeChanged { boxSize = it }
            .pointerInput(flipped180, boxSize, slots) {
                awaitPointerEventScope {
                    val bagCapturedIds = mutableSetOf<PointerId>()
                    while (true) {
                        val event = awaitPointerEvent()
                        val w = boxSize.width.coerceAtLeast(1).toFloat()
                        val h = boxSize.height.coerceAtLeast(1).toFloat()
                        for (change in event.changes) {
                            if (change.pressed && !change.previousPressed) {
                                val nx = (change.position.x / w).coerceIn(0f, 1f)
                                val ny = (change.position.y / h).coerceIn(0f, 1f)
                                // If flipped180 by parent graphicsLayer, event.position is already in local layout coordinates
                                val tappedBag = slots.any { s ->
                                    if (!s.visible || s.type == null) false
                                    else {
                                        val sx = if (flipped180) 1f - s.normX else s.normX
                                        val sy = if (flipped180) 1f - s.normY else s.normY
                                        hypot((nx - sx) * w, (ny - sy) * h) <= 84f
                                    }
                                }
                                if (tappedBag && onTapNormalized?.invoke(nx, ny) == true) {
                                    bagCapturedIds.add(change.id)
                                    change.consume()
                                    continue
                                }
                                activePointers[change.id] = classifyTouchZone(nx, ny)
                                change.consume()
                            } else if (change.pressed) {
                                if (!bagCapturedIds.contains(change.id)) {
                                    val nx = (change.position.x / w).coerceIn(0f, 1f)
                                    val ny = (change.position.y / h).coerceIn(0f, 1f)
                                    activePointers[change.id] = classifyTouchZone(nx, ny)
                                    change.consume()
                                }
                            } else {
                                bagCapturedIds.remove(change.id)
                                activePointers.remove(change.id)
                            }
                        }
                        syncState()
                    }
                }
            }
    ) {
        val circleSize = if (compact) 28.dp else 40.dp
        // Left Steer indicator
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = if (compact) 6.dp else 14.dp)
                .size(circleSize)
                .background(
                    CombatColors.DeepSpace.copy(alpha = if (leftOn) 0.50f else 0.25f),
                    CircleShape
                )
                .border(
                    1.dp,
                    Color.White.copy(alpha = if (leftOn) 0.65f else 0.18f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Virar à Esquerda",
                tint = Color.White.copy(alpha = if (leftOn) 1f else 0.45f),
                modifier = Modifier.size(if (compact) 18.dp else 24.dp)
            )
        }

        // Right Steer indicator
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = if (compact) 6.dp else 14.dp)
                .size(circleSize)
                .background(
                    CombatColors.DeepSpace.copy(alpha = if (rightOn) 0.50f else 0.25f),
                    CircleShape
                )
                .border(
                    1.dp,
                    Color.White.copy(alpha = if (rightOn) 0.65f else 0.18f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Virar à Direita",
                tint = Color.White.copy(alpha = if (rightOn) 1f else 0.45f),
                modifier = Modifier.size(if (compact) 18.dp else 24.dp)
            )
        }

        // Top Center Brake chip
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (compact) 28.dp else 54.dp)
                .background(
                    CombatColors.DeepSpace.copy(alpha = if (brakeOn) 0.58f else 0.26f),
                    RoundedCornerShape(6.dp)
                )
                .border(
                    1.dp,
                    Color.White.copy(alpha = if (brakeOn) 0.65f else 0.14f),
                    RoundedCornerShape(6.dp)
                )
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = "FREAR",
                color = Color.White.copy(alpha = if (brakeOn) 1f else 0.45f),
                fontSize = if (compact) 8.sp else 10.sp,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelSmall
            )
        }

        // Bottom Center Drift chip
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (compact) 6.dp else 14.dp)
                .background(
                    CombatColors.DeepSpace.copy(alpha = if (driftOn) 0.58f else 0.26f),
                    RoundedCornerShape(6.dp)
                )
                .border(
                    1.dp,
                    Color.White.copy(alpha = if (driftOn) 0.65f else 0.14f),
                    RoundedCornerShape(6.dp)
                )
                .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            Text(
                text = "DRIFT",
                color = Color.White.copy(alpha = if (driftOn) 1f else 0.45f),
                fontSize = if (compact) 8.sp else 10.sp,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}
