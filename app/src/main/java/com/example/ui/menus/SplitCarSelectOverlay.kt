package com.example.ui.menus

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.combatroad.game.Catalog
import com.example.combatroad.game.SplitScreenHelper
import com.example.combatroad.model.*
import com.example.ui.theme.CombatColors

@Composable
fun SplitCarSelectOverlay(
    config: SplitScreenConfig,
    onChangeConfig: (SplitScreenConfig) -> Unit,
    onBackToSetup: () -> Unit,
    onStartSplitRace: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToSetup)

    val classCars = remember(config.category) { Catalog.getCarsByCategory(config.category) }
    val glVps = remember(config.playerCount, config.mobileTabletopNoGamepad) {
        SplitScreenHelper.buildGlViewports(config.copy(mobileTabletopNoGamepad = false))
    }
    val uiVps = remember(glVps) { SplitScreenHelper.toComposeTopDown(glVps) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("split_car_select_overlay")
    ) {
        val totalW = maxWidth
        val totalH = maxHeight

        uiVps.forEach { vp ->
            val idx = vp.playerIndex
            val pCfg = config.players.getOrNull(idx) ?: return@forEach
            val rawCar = classCars.firstOrNull { it.id == pCfg.carId } ?: classCars.first()
            val painted = Catalog.applyCarColorPalette(rawCar, pCfg.paletteId)
            val palettes = Catalog.getCarColorPalettes(rawCar)
            val accent = Color(SplitScreenHelper.SPLIT_PLAYER_ACCENTS.getOrElse(idx) { 0xFF22D3EE.toInt() })
            val isFlipped = config.playerCount == 2 && idx == 1 && config.mobileTabletopNoGamepad

            Box(
                modifier = Modifier
                    .offset(x = totalW * vp.normLeft, y = totalH * vp.normTop)
                    .size(width = totalW * vp.normWidth, height = totalH * vp.normHeight)
                    .border(1.5.dp, accent.copy(alpha = 0.65f))
                    .graphicsLayer { if (isFlipped) rotationZ = 180f }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                // Top Player Badge + Control Scheme cycler
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(top = if (vp.normTop == 0f && !isFlipped) 44.dp else 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "P${idx + 1}",
                            color = CombatColors.DeepSpace,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .background(accent, RoundedCornerShape(5.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                        Text(
                            text = pCfg.name,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = 13.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(CombatColors.DeepSpace.copy(alpha = 0.88f))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                            .clickable {
                                val schemes = SplitControlScheme.entries
                                val nextSch = schemes[(schemes.indexOf(pCfg.controlScheme) + 1) % schemes.size]
                                val updated = config.players.mapIndexed { pIdx, item ->
                                    if (pIdx == idx) item.copy(controlScheme = nextSch) else item
                                }
                                onChangeConfig(config.copy(players = updated))
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = pCfg.controlScheme.label,
                            color = CombatColors.CyanNeon,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                // Bottom Car Stepper & Paint Swatches
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = if (isFlipped) 44.dp else 4.dp)
                        .background(CombatColors.DeepSpace.copy(alpha = 0.88f), RoundedCornerShape(12.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                val cur = classCars.indexOfFirst { it.id == rawCar.id }.coerceAtLeast(0)
                                val next = classCars[(cur - 1 + classCars.size) % classCars.size]
                                val updated = config.players.mapIndexed { pIdx, item ->
                                    if (pIdx == idx) item.copy(carId = next.id, paletteId = null) else item
                                }
                                onChangeConfig(config.copy(players = updated))
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .background(CombatColors.PanelCard, RoundedCornerShape(8.dp))
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Anterior", tint = Color.White)
                        }

                        Column(
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = rawCar.name,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "VEL ${rawCar.stats.speed} · ACE ${rawCar.stats.acceleration} · BLI ${rawCar.stats.armor}",
                                color = CombatColors.SlateMuted,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp
                            )
                        }

                        IconButton(
                            onClick = {
                                val cur = classCars.indexOfFirst { it.id == rawCar.id }.coerceAtLeast(0)
                                val next = classCars[(cur + 1) % classCars.size]
                                val updated = config.players.mapIndexed { pIdx, item ->
                                    if (pIdx == idx) item.copy(carId = next.id, paletteId = null) else item
                                }
                                onChangeConfig(config.copy(players = updated))
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .background(CombatColors.PanelCard, RoundedCornerShape(8.dp))
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Próximo", tint = Color.White)
                        }
                    }

                    if (palettes.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            palettes.take(6).forEach { pal ->
                                val sel = painted.paletteId == pal.id
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(pal.primaryHex))
                                        .border(
                                            width = if (sel) 2.dp else 1.dp,
                                            color = if (sel) Color.White else Color.White.copy(alpha = 0.35f),
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            val updated = config.players.mapIndexed { pIdx, item ->
                                                if (pIdx == idx) item.copy(paletteId = pal.id) else item
                                            }
                                            onChangeConfig(config.copy(players = updated))
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Floating Action Bar across panes
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 6.dp)
                .background(CombatColors.DeepSpace.copy(alpha = 0.94f), RoundedCornerShape(14.dp))
                .border(1.5.dp, CombatColors.IndigoSplit.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(
                onClick = onBackToSetup,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = CombatColors.CyanNeon)
                Spacer(Modifier.width(4.dp))
                Text("REGRAS", color = Color.White, style = MaterialTheme.typography.labelMedium)
            }

            Text(
                text = "${config.playerCount}P · ${if (config.category == CarCategoryId.BRAZUKA) "BRAZUKA" else "CLASSE ${config.category.id}"}",
                color = Color(config.category.accentHex),
                style = MaterialTheme.typography.labelMedium
            )

            Button(
                onClick = onStartSplitRace,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CombatColors.AmberGold,
                    contentColor = CombatColors.DeepSpace
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(42.dp)
                    .testTag("split_start_race_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("INICIAR", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
