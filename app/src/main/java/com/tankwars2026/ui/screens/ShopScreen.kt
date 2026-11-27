package com.tankwars2026.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tankwars2026.model.DefenseItem
import com.tankwars2026.model.Tank
import com.tankwars2026.model.WeaponType
import com.tankwars2026.ui.theme.TacticalColors
import kotlin.math.roundToInt

@Composable
fun ShopScreen(
    tank: Tank,
    nextRoundNumber: Int,
    onBuyWeapon: (WeaponType) -> Unit,
    onBuyDefense: (DefenseItem) -> Unit,
    onDoneShopping: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalColors.BgDeep)
            .padding(16.dp)
    ) {
        // Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(tank.colorHex))
                )
                Text(
                    text = "${tank.name.uppercase()} • TACTICAL ARMORY",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TacticalColors.TextPrimary
                )
                Surface(
                    color = Color(0x3322C55E),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TacticalColors.AccentEmerald)
                ) {
                    Text(
                        text = "$${tank.cash}",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = TacticalColors.AccentEmerald,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            Button(
                onClick = onDoneShopping,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TacticalColors.AccentAmber,
                    contentColor = Color(0xFF1A0F02)
                )
            ) {
                Text("READY FOR ROUND $nextRoundNumber", fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }

        Spacer(Modifier.height(10.dp))

        // Active Loadout Status Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatPill("MAX HP", "${tank.maxHealth.roundToInt()}", TacticalColors.AccentEmerald)
            StatPill("SHIELD", "${tank.shield.roundToInt()}", TacticalColors.AccentCyan)
            StatPill("CHUTES", "${tank.parachutes}", Color(0xFF34D399))
            StatPill("FUEL", "${tank.fuel.roundToInt()}", TacticalColors.AccentAmber)
        }

        Spacer(Modifier.height(12.dp))

        // Two columns: Weapons (left) & Defense/Utility (right)
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Weapons Grid
            Surface(
                modifier = Modifier.weight(1.55f).fillMaxHeight(),
                color = TacticalColors.SurfaceDark,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, TacticalColors.GlassBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "ORDNANCE & MUNITIONS",
                        style = MaterialTheme.typography.labelLarge,
                        color = TacticalColors.AccentAmber
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(WeaponType.entries.filterNot { it.isUnlimited }) { weapon ->
                            val owned = tank.ammoCount(weapon)
                            val canAfford = tank.cash >= weapon.price
                            val accent = Color(weapon.accentColorHex)

                            Surface(
                                color = Color(0xFF1A2438),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (canAfford) accent.copy(alpha = 0.55f) else Color(0x2294A3B8))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${weapon.displayName} (+${weapon.packSize})",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = accent
                                        )
                                        Text(
                                            text = "Owned: $owned",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp,
                                            color = TacticalColors.TextPrimary
                                        )
                                        Text(
                                            text = weapon.description,
                                            fontSize = 10.sp,
                                            lineHeight = 12.sp,
                                            color = TacticalColors.TextMuted,
                                            maxLines = 2
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = { onBuyWeapon(weapon) },
                                        enabled = canAfford,
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text(
                                            text = "$${weapon.price}",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Defenses & Upgrades (Scrollable LazyColumn!)
            Surface(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                color = TacticalColors.SurfaceDark,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, TacticalColors.GlassBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "DEFENSE & MOBILITY",
                        style = MaterialTheme.typography.labelLarge,
                        color = TacticalColors.AccentCyan
                    )
                    Spacer(Modifier.height(8.dp))
                    androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(DefenseItem.entries.size) { idx ->
                            val item = DefenseItem.entries[idx]
                            val canAfford = tank.cash >= item.price
                            val accent = Color(item.accentColorHex)
                            Surface(
                                color = Color(0xFF1A2438),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (canAfford) accent.copy(alpha = 0.5f) else Color(0x2294A3B8))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.displayName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = accent
                                        )
                                        Text(
                                            text = item.description,
                                            fontSize = 10.sp,
                                            lineHeight = 12.sp,
                                            color = TacticalColors.TextMuted
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = { onBuyDefense(item) },
                                        enabled = canAfford,
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text(
                                            text = "$${item.price}",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String, color: Color) {
    Surface(
        color = Color(0xFF162033),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, TacticalColors.GlassBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = TacticalColors.TextMuted)
            Text(value, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = color)
        }
    }
}
