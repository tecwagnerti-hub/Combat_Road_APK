package com.example.ui.hud

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.combatroad.game.Catalog
import com.example.combatroad.model.PowerUpSlotUi
import com.example.combatroad.model.PowerUpType
import com.example.ui.theme.CombatColors
import kotlin.math.ceil

fun powerUpVector(type: PowerUpType): ImageVector = when (type) {
    PowerUpType.NITRO -> Icons.Filled.Bolt
    PowerUpType.SHUNT -> Icons.Filled.RocketLaunch
    PowerUpType.BARGE -> Icons.Filled.Sensors
    PowerUpType.SHIELD -> Icons.Filled.Shield
    PowerUpType.BOLT -> Icons.Filled.FlashOn
    PowerUpType.MINE -> Icons.Filled.Dangerous
    PowerUpType.REPAIR -> Icons.Filled.Build
    PowerUpType.SNOWBALL -> Icons.Filled.AcUnit
}

@Composable
fun PowerUpGlyph(
    type: PowerUpType,
    size: Dp = 24.dp,
    tintOverride: Color? = null,
    modifier: Modifier = Modifier
) {
    val meta = Catalog.POWERUP_META[type]
    val tint = tintOverride ?: Color(meta?.colorHex ?: 0xFF22D3EE.toInt())
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = tint.copy(alpha = 0.22f),
                radius = this.size.minDimension * 0.48f
            )
            drawCircle(
                color = tint.copy(alpha = 0.78f),
                radius = this.size.minDimension * 0.46f,
                style = Stroke(width = 2.2f)
            )
        }
        Icon(
            imageVector = powerUpVector(type),
            contentDescription = meta?.name ?: type.name,
            tint = tint,
            modifier = Modifier.size(size * 0.62f)
        )
    }
}

@Composable
fun BlurBagOverlayTargets(
    slots: List<PowerUpSlotUi>,
    activeSlot: Int,
    onSelectSlot: (Int) -> Unit,
    onFireActive: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val w = maxWidth
        val h = maxHeight
        slots.forEachIndexed { idx, slot ->
            val type = slot.type ?: return@forEachIndexed
            if (!slot.visible) return@forEachIndexed
            val meta = Catalog.POWERUP_META[type]
            val accent = Color(meta?.colorHex ?: 0xFF22D3EE.toInt())
            val isActive = idx == activeSlot
            val cx = w * slot.normX.coerceIn(0.06f, 0.94f)
            val cy = h * slot.normY.coerceIn(0.14f, 0.88f)
            val boxSize = 52.dp

            Box(
                modifier = Modifier
                    .offset(x = cx - boxSize / 2, y = cy - boxSize / 2)
                    .size(boxSize)
                    .background(
                        CombatColors.DeepSpace.copy(alpha = if (isActive) 0.52f else 0.28f),
                        CircleShape
                    )
                    .border(
                        width = if (isActive) 2.dp else 1.dp,
                        color = if (isActive) accent else Color.White.copy(alpha = 0.35f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                PowerUpGlyph(type = type, size = 30.dp)
                if (slot.charges > 1 || type == PowerUpType.BOLT) {
                    Text(
                        text = "x${slot.charges}",
                        color = CombatColors.DeepSpace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .background(CombatColors.AmberLight, RoundedCornerShape(4.dp))
                            .padding(horizontal = 3.dp, vertical = 1.dp)
                    )
                }
                if (slot.expireTimer > 0f) {
                    Text(
                        text = "${ceil(slot.expireTimer).toInt()}s",
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .background(
                                if (slot.expireTimer <= 4f) CombatColors.RoseAlert else CombatColors.CyanNeon,
                                RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 3.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}
