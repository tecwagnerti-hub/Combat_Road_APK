package com.example.ui.menus

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.combatroad.game.Catalog
import com.example.combatroad.game.TournamentManager
import com.example.combatroad.game.VehiclePhysics
import com.example.combatroad.model.*
import com.example.ui.theme.CombatColors
import kotlin.math.roundToInt

@Composable
fun CarSelectOverlay(
    raceMode: RaceMode,
    selectedCategory: CarCategoryId,
    selectedCar: CarSpec,
    careerPoints: Int,
    unlockedCheck: (String) -> Boolean,
    onOrbitShowcase: (dx: Float, dy: Float) -> Unit,
    onSelectCategory: (CarCategoryId) -> Unit,
    onSelectCar: (String) -> Unit,
    onSelectPalette: (carId: String, paletteId: String) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val categories = if (raceMode == RaceMode.STREET) {
        listOf(CarCategoryId.BRAZUKA)
    } else {
        Catalog.ALL_CAR_CATEGORIES
    }
    val categoryCars = remember(selectedCategory) { Catalog.getCarsByCategory(selectedCategory) }
    val palettes = remember(selectedCar.id) { Catalog.getCarColorPalettes(selectedCar) }
    val metrics = remember(selectedCar) {
        VehiclePhysics.computeVehicleMetrics(selectedCar.stats, selectedCar.bodyStyle, selectedCar.engineTorqueMult)
    }
    val unlocked = unlockedCheck(selectedCar.id)
    val unlockCost = TournamentManager.getUnlockPointsForCar(selectedCar.id)

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("car_select_overlay")
    ) {
        // Center/Right showcase orbit drag area
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onOrbitShowcase(dragAmount.x, dragAmount.y)
                    }
                }
        )

        // Top Bar: Back + Category Tabs + Advance Button
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .background(CombatColors.DeepSpace.copy(alpha = 0.88f), RoundedCornerShape(12.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                        .testTag("car_select_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar",
                        tint = CombatColors.CyanNeon
                    )
                }

                // Category tabs
                Row(
                    modifier = Modifier
                        .background(CombatColors.DeepSpace.copy(alpha = 0.86f), RoundedCornerShape(12.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    categories.forEach { cat ->
                        val active = cat == selectedCategory
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (active) Color(cat.accentHex) else Color.Transparent
                                )
                                .clickable { onSelectCategory(cat) }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (cat == CarCategoryId.BRAZUKA) "BR" else cat.id,
                                color = if (active) CombatColors.DeepSpace else Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onNext,
                enabled = unlocked,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CombatColors.AmberGold,
                    contentColor = CombatColors.DeepSpace,
                    disabledContainerColor = CombatColors.PanelCard,
                    disabledContentColor = CombatColors.SlateMuted
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("car_select_next_button")
            ) {
                if (!unlocked) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("REQUER $unlockCost PTS", style = MaterialTheme.typography.labelMedium)
                } else {
                    Text(
                        text = "ESCOLHER PISTA",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Left Vehicle Specs Card (translucent leaving center 3D car visible)
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 14.dp, bottom = 72.dp, top = 56.dp)
                .width(280.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            CombatColors.DeepSpace.copy(alpha = 0.88f),
                            CombatColors.PanelDark.copy(alpha = 0.84f)
                        )
                    ),
                    RoundedCornerShape(16.dp)
                )
                .border(1.dp, Color(selectedCar.category.accentHex).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedCar.categoryLabel.uppercase(),
                    color = Color(selectedCar.category.accentHex),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                if (!unlocked) {
                    Text(
                        text = "$careerPoints / $unlockCost PTS",
                        color = CombatColors.RoseAlert,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            Text(
                text = selectedCar.name,
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = selectedCar.tagline,
                color = CombatColors.SlateMuted,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Telemetry rows
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniStatTile("0–100", "${"%.1f".format(metrics.zeroToHundredSec)}s")
                MiniStatTile("TORQUE", "${metrics.peakTorqueNm.roundToInt()} Nm")
                MiniStatTile("PESO", "${metrics.massKg.roundToInt()} kg")
            }

            // Stat Bars
            StatProgressRow("VELOCIDADE", selectedCar.stats.speed, CombatColors.CyanNeon)
            StatProgressRow("DIRIGIBILIDADE", selectedCar.stats.handling, CombatColors.EmeraldGo)
            StatProgressRow("BLINDAGEM", selectedCar.stats.armor, CombatColors.AmberGold)

            // Paint Swatches
            if (palettes.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    palettes.take(6).forEach { pal ->
                        val active = selectedCar.paletteId == pal.id
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(pal.primaryHex))
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) Color.White else Color.White.copy(alpha = 0.35f),
                                    shape = CircleShape
                                )
                                .clickable { onSelectPalette(selectedCar.id, pal.id) }
                        )
                    }
                }
            }
        }

        // Bottom Horizontal Car Carousel
        LazyRow(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categoryCars, key = { it.id }) { car ->
                val selected = car.id == selectedCar.id
                val isOpen = unlockedCheck(car.id)
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 52.dp)
                        .width(178.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) CombatColors.CockpitBg.copy(alpha = 0.96f)
                            else CombatColors.DeepSpace.copy(alpha = 0.85f)
                        )
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) CombatColors.AmberGold else Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectCar(car.id) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("car_card_${car.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .background(Color(car.primaryHex), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = car.name,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "VEL ${car.stats.speed} · BLI ${car.stats.armor}",
                            color = CombatColors.SlateMuted,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp
                        )
                    }
                    if (!isOpen) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Bloqueado",
                            tint = CombatColors.RoseAlert,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatTile(label: String, value: String) {
    Column(
        modifier = Modifier
            .background(CombatColors.DeepSpace.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text = label, color = CombatColors.SlateMuted, style = MaterialTheme.typography.labelSmall, fontSize = 8.sp)
        Text(text = value, color = Color.White, style = MaterialTheme.typography.labelMedium, fontSize = 11.sp)
    }
}

@Composable
private fun StatProgressRow(label: String, value: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = label, color = CombatColors.SlateMuted, style = MaterialTheme.typography.labelSmall, fontSize = 8.5.sp)
            Text(text = "$value", color = Color.White, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth((value / 100f).coerceIn(0.05f, 1f))
                    .background(color)
            )
        }
    }
}
