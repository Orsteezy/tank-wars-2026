package com.tankwars2026.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tankwars2026.model.SandboxLoadout
import com.tankwars2026.model.WeaponType
import com.tankwars2026.ui.theme.TacticalColors
import kotlin.math.roundToInt

@Composable
fun SandboxLoadoutDialog(
    loadout: SandboxLoadout,
    onMaxAll: () -> Unit,
    onResetClassic: () -> Unit,
    onToggleHumanOnly: () -> Unit,
    onAdjustWeapon: (WeaponType, Int) -> Unit,
    onToggleWeaponMax: (WeaponType) -> Unit,
    onUpdateArmor: (shield: Float?, parachutes: Int?, fuel: Float?, maxHealth: Float?) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBB04070F))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .fillMaxHeight(0.88f)
                .clickable(enabled = false) {},
            color = TacticalColors.SurfaceDark,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, TacticalColors.AccentAmber)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "CUSTOM ARSENAL & ARMOR SETTINGS",
                            style = MaterialTheme.typography.titleMedium,
                            color = TacticalColors.AccentAmber
                        )
                        Text(
                            text = "Max out everything or hand-pick any weapons and armor you want.",
                            fontSize = 11.sp,
                            color = TacticalColors.TextMuted
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TacticalColors.TextPrimary)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Quick Preset Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onMaxAll,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TacticalColors.AccentAmber,
                            contentColor = Color(0xFF1A0F02)
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("MAX ALL WEAPONS & ARMOR", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                    }

                    OutlinedButton(
                        onClick = onResetClassic,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TacticalColors.GlassBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp), tint = TacticalColors.TextPrimary)
                        Spacer(Modifier.width(4.dp))
                        Text("CLASSIC DEFAULT", fontSize = 11.sp, color = TacticalColors.TextPrimary)
                    }

                    Spacer(Modifier.weight(1f))

                    FilterChip(
                        selected = loadout.applyToHumanOnly,
                        onClick = onToggleHumanOnly,
                        label = {
                            Text(
                                text = if (loadout.applyToHumanOnly) "APPLY TO: MY TANKS" else "APPLY TO: ALL TANKS",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Two-column editor: Armor/Defenses (Left) & Weapons (Right)
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left: Armor & Mobility
                    Surface(
                        modifier = Modifier.weight(0.95f).fillMaxHeight(),
                        color = Color(0xFF151F33),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TacticalColors.GlassBorder)
                    ) {
                        LazyColumn(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                Text(
                                    text = "ARMOR & MOBILITY",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TacticalColors.AccentCyan
                                )
                            }
                            item {
                                ArmorStepperRow(
                                    name = "Energy Shield",
                                    valueText = "${loadout.startingShield.roundToInt()} / ${SandboxLoadout.MAX_SHIELD.roundToInt()}",
                                    accent = TacticalColors.AccentCyan,
                                    onDec = { onUpdateArmor(loadout.startingShield - 30f, null, null, null) },
                                    onInc = { onUpdateArmor(loadout.startingShield + 30f, null, null, null) },
                                    onMax = {
                                        val target = if (loadout.startingShield >= SandboxLoadout.MAX_SHIELD) 0f else SandboxLoadout.MAX_SHIELD
                                        onUpdateArmor(target, null, null, null)
                                    },
                                    isMaxed = loadout.startingShield >= SandboxLoadout.MAX_SHIELD
                                )
                            }
                            item {
                                ArmorStepperRow(
                                    name = "Max Hull Armor",
                                    valueText = "${loadout.startingMaxHealth.roundToInt()} / ${SandboxLoadout.MAX_HULL.roundToInt()}",
                                    accent = TacticalColors.AccentEmerald,
                                    onDec = { onUpdateArmor(null, null, null, loadout.startingMaxHealth - 15f) },
                                    onInc = { onUpdateArmor(null, null, null, loadout.startingMaxHealth + 15f) },
                                    onMax = {
                                        val target = if (loadout.startingMaxHealth >= SandboxLoadout.MAX_HULL) 100f else SandboxLoadout.MAX_HULL
                                        onUpdateArmor(null, null, null, target)
                                    },
                                    isMaxed = loadout.startingMaxHealth >= SandboxLoadout.MAX_HULL
                                )
                            }
                            item {
                                ArmorStepperRow(
                                    name = "Auto-Parachutes",
                                    valueText = "${loadout.startingParachutes} / ${SandboxLoadout.MAX_PARACHUTES}",
                                    accent = Color(0xFF34D399),
                                    onDec = { onUpdateArmor(null, loadout.startingParachutes - 1, null, null) },
                                    onInc = { onUpdateArmor(null, loadout.startingParachutes + 1, null, null) },
                                    onMax = {
                                        val target = if (loadout.startingParachutes >= SandboxLoadout.MAX_PARACHUTES) 0 else SandboxLoadout.MAX_PARACHUTES
                                        onUpdateArmor(null, target, null, null)
                                    },
                                    isMaxed = loadout.startingParachutes >= SandboxLoadout.MAX_PARACHUTES
                                )
                            }
                            item {
                                ArmorStepperRow(
                                    name = "Fuel Cells",
                                    valueText = "${loadout.startingFuel.roundToInt()} / ${SandboxLoadout.MAX_FUEL.roundToInt()}",
                                    accent = TacticalColors.AccentAmber,
                                    onDec = { onUpdateArmor(null, null, loadout.startingFuel - 40f, null) },
                                    onInc = { onUpdateArmor(null, null, loadout.startingFuel + 40f, null) },
                                    onMax = {
                                        val target = if (loadout.startingFuel >= SandboxLoadout.MAX_FUEL) 0f else SandboxLoadout.MAX_FUEL
                                        onUpdateArmor(null, null, target, null)
                                    },
                                    isMaxed = loadout.startingFuel >= SandboxLoadout.MAX_FUEL
                                )
                            }
                        }
                    }

                    // Right: Individual Weapons
                    Surface(
                        modifier = Modifier.weight(1.25f).fillMaxHeight(),
                        color = Color(0xFF151F33),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TacticalColors.GlassBorder)
                    ) {
                        LazyColumn(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item {
                                Text(
                                    text = "WEAPONS ARSENAL (PICK ANY)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TacticalColors.AccentAmber
                                )
                            }
                            items(WeaponType.entries.filterNot { it.isUnlimited }) { weapon ->
                                val qty = loadout.weaponAmmo[weapon] ?: 0
                                val isMax = qty >= SandboxLoadout.MAX_AMMO
                                ArmorStepperRow(
                                    name = weapon.displayName,
                                    valueText = "x$qty",
                                    accent = Color(weapon.accentColorHex),
                                    onDec = { onAdjustWeapon(weapon, -5) },
                                    onInc = { onAdjustWeapon(weapon, 5) },
                                    onMax = { onToggleWeaponMax(weapon) },
                                    isMaxed = isMax
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArmorStepperRow(
    name: String,
    valueText: String,
    accent: Color,
    onDec: () -> Unit,
    onInc: () -> Unit,
    onMax: () -> Unit,
    isMaxed: Boolean
) {
    Surface(
        color = Color(0xFF1D2940),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isMaxed) accent.copy(alpha = 0.7f) else Color(0x2294A3B8))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(name, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = accent)
                Text(valueText, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TacticalColors.TextPrimary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                SmallStepButton("-", onDec)
                SmallStepButton("+", onInc)
                Surface(
                    color = if (isMaxed) accent else Color(0xFF0F172A),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, accent),
                    modifier = Modifier.clickable(onClick = onMax)
                ) {
                    Text(
                        text = if (isMaxed) "MAXED" else "MAX",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = if (isMaxed) Color(0xFF090D16) else accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallStepButton(label: String, onClick: () -> Unit) {
    Surface(
        color = Color(0xFF0F172A),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, TacticalColors.GlassBorder),
        modifier = Modifier
            .size(width = 26.dp, height = 24.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = TacticalColors.TextPrimary
            )
        }
    }
}
