package com.tankwars2026.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tankwars2026.model.*
import com.tankwars2026.ui.theme.TacticalColors

@Composable
fun MatchSetupScreen(
    settings: MatchSettings,
    onBack: () -> Unit,
    onAddPlayer: () -> Unit,
    onRemovePlayer: (Int) -> Unit,
    onUpdatePlayer: (Int, (PlayerConfig) -> PlayerConfig) -> Unit,
    onUpdateSettings: ((MatchSettings) -> MatchSettings) -> Unit,
    onOpenSandbox: () -> Unit,
    onStartMatch: () -> Unit
) {
    var editingPlayer by remember { mutableStateOf<PlayerConfig?>(null) }
    var draftName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalColors.BgDeep)
            .padding(16.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TacticalColors.TextPrimary
                    )
                }
                Text(
                    text = "MISSION BRIEFING & ROSTER",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TacticalColors.TextPrimary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onOpenSandbox,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.5.dp,
                        if (settings.sandboxLoadout.enabled) TacticalColors.AccentEmerald else TacticalColors.AccentCyan
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (settings.sandboxLoadout.enabled) Color(0x2222C55E) else Color.Transparent
                    )
                ) {
                    Text(
                        text = if (settings.sandboxLoadout.enabled) "ARSENAL: CUSTOM ON" else "CUSTOM ARSENAL / MAX",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (settings.sandboxLoadout.enabled) TacticalColors.AccentEmerald else TacticalColors.AccentCyan
                    )
                }

                Button(
                    onClick = onStartMatch,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TacticalColors.AccentAmber,
                        contentColor = Color(0xFF1A0F02)
                    )
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("DEPLOY", fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Two-column landscape setup
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left: Players Roster (tap any name to rename!)
            Surface(
                modifier = Modifier.weight(1.05f).fillMaxHeight(),
                color = TacticalColors.SurfaceDark,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, TacticalColors.GlassBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "COMMANDERS (${settings.players.size}/6)",
                                style = MaterialTheme.typography.labelLarge,
                                color = TacticalColors.AccentCyan
                            )
                            Text(
                                text = "Tap a name to customize it",
                                fontSize = 10.sp,
                                color = TacticalColors.TextMuted
                            )
                        }
                        if (settings.players.size < 6) {
                            FilledTonalButton(
                                onClick = onAddPlayer,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add", fontSize = 12.sp)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(settings.players, key = { it.id }) { player ->
                            PlayerConfigRow(
                                player = player,
                                canRemove = settings.players.size > 2,
                                onEditName = {
                                    editingPlayer = player
                                    draftName = player.name
                                },
                                onToggleHuman = {
                                    onUpdatePlayer(player.id) { it.copy(isHuman = !it.isHuman) }
                                },
                                onCycleAi = {
                                    val all = AiDifficulty.entries
                                    val next = all[(all.indexOf(player.aiDifficulty) + 1) % all.size]
                                    onUpdatePlayer(player.id) { it.copy(aiDifficulty = next) }
                                },
                                onRemove = { onRemovePlayer(player.id) }
                            )
                        }
                    }
                }
            }

            // Right: Battlefield, Time of Day & Weather Rules
            Surface(
                modifier = Modifier.weight(1.1f).fillMaxHeight(),
                color = TacticalColors.SurfaceDark,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, TacticalColors.GlassBorder)
            ) {
                Column(
                    modifier = Modifier
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "BATTLEFIELD, TIME & WEATHER",
                        style = MaterialTheme.typography.labelLarge,
                        color = TacticalColors.AccentAmber
                    )

                    OptionRow(
                        label = "Rounds",
                        options = listOf(3, 5, 10),
                        selected = settings.totalRounds,
                        optionLabel = { "$it Rounds" },
                        onSelect = { r -> onUpdateSettings { it.copy(totalRounds = r) } }
                    )

                    // Time of Day + Stay Same / Switch Per Round
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TIME OF DAY",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = TacticalColors.TextMuted
                            )
                            FilterChip(
                                selected = settings.switchTimeEachRound,
                                onClick = {
                                    onUpdateSettings { it.copy(switchTimeEachRound = !it.switchTimeEachRound) }
                                },
                                label = {
                                    Text(
                                        text = if (settings.switchTimeEachRound) "Switch Each Round" else "Stay Same",
                                        fontSize = 10.sp
                                    )
                                }
                            )
                        }
                        OptionChipsOnly(
                            options = TimeOfDayOption.entries,
                            selected = settings.timeOfDayOption,
                            optionLabel = { it.label },
                            onSelect = { tod -> onUpdateSettings { it.copy(timeOfDayOption = tod) } }
                        )
                    }

                    // Weather + Stay Same / Switch Per Round
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "WEATHER",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = TacticalColors.TextMuted
                            )
                            FilterChip(
                                selected = settings.switchWeatherEachRound,
                                onClick = {
                                    onUpdateSettings { it.copy(switchWeatherEachRound = !it.switchWeatherEachRound) }
                                },
                                label = {
                                    Text(
                                        text = if (settings.switchWeatherEachRound) "Switch Each Round" else "Stay Same",
                                        fontSize = 10.sp
                                    )
                                }
                            )
                        }
                        OptionChipsOnly(
                            options = WeatherOption.entries,
                            selected = settings.weatherOption,
                            optionLabel = { it.label },
                            onSelect = { w -> onUpdateSettings { it.copy(weatherOption = w) } }
                        )
                    }

                    OptionRow(
                        label = "Terrain",
                        options = TerrainShape.entries,
                        selected = settings.terrainShape,
                        optionLabel = { it.label },
                        onSelect = { t -> onUpdateSettings { it.copy(terrainShape = t) } }
                    )

                    OptionRow(
                        label = "Wind",
                        options = WindMode.entries,
                        selected = settings.windMode,
                        optionLabel = { it.label },
                        onSelect = { w -> onUpdateSettings { it.copy(windMode = w) } }
                    )

                    OptionRow(
                        label = "Screen Edges",
                        options = WallMode.entries,
                        selected = settings.wallMode,
                        optionLabel = { it.label },
                        onSelect = { w -> onUpdateSettings { it.copy(wallMode = w) } }
                    )

                    OptionRow(
                        label = "Gravity",
                        options = GravityMode.entries,
                        selected = settings.gravityMode,
                        optionLabel = { it.label },
                        onSelect = { g -> onUpdateSettings { it.copy(gravityMode = g) } }
                    )
                }
            }
        }
    }

    // Rename Commander Dialog
    val target = editingPlayer
    if (target != null) {
        AlertDialog(
            onDismissRequest = { editingPlayer = null },
            containerColor = TacticalColors.SurfaceDark,
            title = {
                Text(
                    text = "RENAME COMMANDER",
                    style = MaterialTheme.typography.titleMedium,
                    color = TacticalColors.AccentCyan
                )
            },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { if (it.length <= 16) draftName = it },
                    singleLine = true,
                    label = { Text("Commander Name") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = draftName.trim().ifEmpty { target.name }
                        onUpdatePlayer(target.id) { it.copy(name = cleaned) }
                        editingPlayer = null
                    }
                ) {
                    Text("SAVE")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPlayer = null }) {
                    Text("CANCEL", color = TacticalColors.TextMuted)
                }
            }
        )
    }
}

@Composable
private fun PlayerConfigRow(
    player: PlayerConfig,
    canRemove: Boolean,
    onEditName: () -> Unit,
    onToggleHuman: () -> Unit,
    onCycleAi: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        color = Color(0xFF1A2438),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0x3394A3B8))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onEditName)
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(Color(player.colorHex))
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = player.name,
                    color = TacticalColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Rename",
                    tint = TacticalColors.TextMuted,
                    modifier = Modifier.size(14.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = player.isHuman,
                    onClick = onToggleHuman,
                    label = {
                        Text(
                            text = if (player.isHuman) "HUMAN" else "AI BOT",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                )
                if (!player.isHuman) {
                    AssistChip(
                        onClick = onCycleAi,
                        label = {
                            Text(
                                text = player.aiDifficulty.label,
                                fontSize = 11.sp,
                                color = TacticalColors.AccentAmber
                            )
                        }
                    )
                }
                if (canRemove) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Remove",
                            tint = TacticalColors.TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> OptionRow(
    label: String,
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label.uppercase(),
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = TacticalColors.TextMuted
        )
        OptionChipsOnly(options, selected, optionLabel, onSelect)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> OptionChipsOnly(
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { opt ->
            val isSel = opt == selected
            FilterChip(
                selected = isSel,
                onClick = { onSelect(opt) },
                label = { Text(optionLabel(opt), fontSize = 11.sp) }
            )
        }
    }
}
