package com.example.ui.menus

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
import com.example.combatroad.model.CarSpec
import com.example.combatroad.model.TouchControlMode
import com.example.ui.theme.CombatColors

@Composable
fun TitleMenuOverlay(
    selectedCar: CarSpec,
    touchMode: TouchControlMode,
    muted: Boolean,
    musicMuted: Boolean,
    careerPoints: Int,
    cheatNotice: String?,
    onOrbitShowcase: (dx: Float, dy: Float) -> Unit,
    onQuickRace: () -> Unit,
    onOpenHub: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenRecords: () -> Unit,
    onCycleTouchMode: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleMusicMute: () -> Unit,
    onDismissCheat: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("title_menu_overlay")
    ) {
        // Right/Center invisible drag target to orbit showcase 3D car freely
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

        // Left gradient backdrop preserving 3D car showcase visibility
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(min = 270.dp, max = 380.dp)
                .fillMaxWidth(0.42f)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            CombatColors.DeepSpace.copy(alpha = 0.94f),
                            CombatColors.DeepSpace.copy(alpha = 0.78f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Top-Right Quick Audio & Touch Toggles (>= 48dp targets)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 12.dp, end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CombatColors.DeepSpace.copy(alpha = 0.85f))
                    .border(1.dp, CombatColors.CyanNeon.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onCycleTouchMode)
                    .padding(horizontal = 12.dp)
                    .testTag("title_touch_mode_toggle"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (touchMode == TouchControlMode.TOUCH) Icons.Filled.TouchApp else Icons.Filled.SportsEsports,
                        contentDescription = touchMode.label,
                        tint = CombatColors.CyanNeon,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = touchMode.label,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 11.sp
                    )
                }
            }

            IconButton(
                onClick = onToggleMusicMute,
                modifier = Modifier
                    .size(48.dp)
                    .background(CombatColors.DeepSpace.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                    .testTag("title_music_toggle")
            ) {
                Icon(
                    imageVector = if (musicMuted) Icons.Filled.MusicOff else Icons.Filled.MusicNote,
                    contentDescription = "Alternar Música",
                    tint = if (musicMuted) CombatColors.SlateMuted else CombatColors.AmberLight
                )
            }

            IconButton(
                onClick = onToggleMute,
                modifier = Modifier
                    .size(48.dp)
                    .background(CombatColors.DeepSpace.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                    .testTag("title_sfx_toggle")
            ) {
                Icon(
                    imageVector = if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Alternar Efeitos",
                    tint = if (muted) CombatColors.RoseAlert else CombatColors.EmeraldGo
                )
            }
        }

        // Bottom-Right Car Name & Orbit Hint
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 16.dp)
                .background(CombatColors.DeepSpace.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
                .border(1.dp, Color(selectedCar.category.accentHex).copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = selectedCar.name,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "${selectedCar.categoryLabel} · Arraste para girar 3D",
                color = CombatColors.SlateMuted,
                style = MaterialTheme.typography.labelSmall
            )
        }

        // Left Console Menu
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 24.dp, top = 12.dp, bottom = 12.dp)
                .widthIn(min = 250.dp, max = 330.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Emblem
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(CombatColors.AmberGold, RoundedCornerShape(5.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "ED. TURBO",
                            color = CombatColors.DeepSpace,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = "$careerPoints PTS CARREIRA",
                        color = CombatColors.CyanNeon,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Text(
                    text = "COMBAT ROAD",
                    color = Color.White,
                    style = MaterialTheme.typography.displayMedium,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Corrida Arcade de Combate & Velocidade",
                    color = CombatColors.SlateMuted,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onQuickRace,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CombatColors.AmberGold,
                    contentColor = CombatColors.DeepSpace
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("title_quick_race_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "CORRIDA RÁPIDA",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            MenuActionButton(
                label = "MODOS DE JOGO",
                subtitle = "Carreira, Copas & Tela Dividida",
                icon = Icons.Filled.GridView,
                accent = CombatColors.CyanNeon,
                tag = "title_modes_button",
                onClick = onOpenHub
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    MenuActionButton(
                        label = "GARAGEM 3D",
                        subtitle = null,
                        icon = Icons.Filled.DirectionsCar,
                        accent = CombatColors.EmeraldGo,
                        tag = "title_garage_button",
                        onClick = onOpenGarage
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    MenuActionButton(
                        label = "RECORDES",
                        subtitle = null,
                        icon = Icons.Filled.EmojiEvents,
                        accent = CombatColors.PurpleCareer,
                        tag = "title_records_button",
                        onClick = onOpenRecords
                    )
                }
            }

            cheatNotice?.let { notice ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CombatColors.EmeraldGo.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
                        .border(1.dp, CombatColors.EmeraldGo, RoundedCornerShape(10.dp))
                        .clickable(onClick = onDismissCheat)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = CombatColors.EmeraldGo,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = notice,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuActionButton(
    label: String,
    subtitle: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(CombatColors.PanelDark.copy(alpha = 0.92f))
            .border(1.dp, accent.copy(alpha = 0.48f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = CombatColors.SlateMuted,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
