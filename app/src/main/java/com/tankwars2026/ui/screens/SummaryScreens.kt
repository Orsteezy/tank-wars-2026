package com.tankwars2026.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingCart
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
import com.tankwars2026.model.RoundStatEntry
import com.tankwars2026.ui.theme.TacticalColors

@Composable
fun RoundSummaryScreen(
    roundNumber: Int,
    totalRounds: Int,
    stats: List<RoundStatEntry>,
    onContinueToShop: () -> Unit
) {
    SummaryLayout(
        title = "ROUND $roundNumber OF $totalRounds COMPLETE",
        subtitle = "STANDINGS & BOUNTY PAYOUTS",
        stats = stats,
        isFinal = false,
        primaryLabel = "ENTER ARMORY SHOP",
        onPrimaryAction = onContinueToShop,
        onSecondaryAction = null
    )
}

@Composable
fun MatchOverScreen(
    stats: List<RoundStatEntry>,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit
) {
    val champion = stats.firstOrNull()
    SummaryLayout(
        title = if (champion != null) "${champion.name.uppercase()} IS CHAMPION!" else "MATCH COMPLETE",
        subtitle = "FINAL CAMPAIGN STANDINGS",
        stats = stats,
        isFinal = true,
        primaryLabel = "REMATCH",
        onPrimaryAction = onPlayAgain,
        onSecondaryAction = onMainMenu
    )
}

@Composable
private fun SummaryLayout(
    title: String,
    subtitle: String,
    stats: List<RoundStatEntry>,
    isFinal: Boolean,
    primaryLabel: String,
    onPrimaryAction: () -> Unit,
    onSecondaryAction: (() -> Unit)?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalColors.BgDeep)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (isFinal) {
                Icon(
                    Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = TacticalColors.AccentAmber,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = if (isFinal) TacticalColors.AccentAmber else TacticalColors.TextPrimary
            )
        }
        Text(
            text = subtitle,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = TacticalColors.AccentCyan
        )

        Spacer(Modifier.height(14.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .weight(1f),
            color = TacticalColors.SurfaceDark,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, TacticalColors.GlassBorder)
        ) {
            LazyColumn(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(stats) { index, entry ->
                    Surface(
                        color = if (index == 0) Color(0x22F59E0B) else Color(0xFF1A2438),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (index == 0) TacticalColors.AccentAmber else Color(0x2294A3B8)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "#${index + 1}",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Black,
                                    color = if (index == 0) TacticalColors.AccentAmber else TacticalColors.TextMuted
                                )
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(entry.colorHex))
                                )
                                Text(
                                    text = entry.name,
                                    fontWeight = FontWeight.Bold,
                                    color = TacticalColors.TextPrimary
                                )
                                if (entry.survived) {
                                    Text(
                                        text = "SURVIVED",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = TacticalColors.AccentEmerald
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                MetricCol("KILLS", "+${entry.killsThisRound}", TacticalColors.AccentCrimson)
                                MetricCol("EARNED", "+$${entry.cashEarned}", TacticalColors.AccentEmerald)
                                MetricCol("WINS", "${entry.totalWins}", TacticalColors.AccentCyan)
                                MetricCol("SCORE", "${entry.totalScore}", TacticalColors.AccentAmber)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (onSecondaryAction != null) {
                OutlinedButton(
                    onClick = onSecondaryAction,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TacticalColors.GlassBorder)
                ) {
                    Text("MAIN MENU", color = TacticalColors.TextPrimary)
                }
            }
            Button(
                onClick = onPrimaryAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TacticalColors.AccentAmber,
                    contentColor = Color(0xFF1A0F02)
                )
            ) {
                Icon(
                    imageVector = if (isFinal) Icons.Default.Refresh else Icons.Default.ShoppingCart,
                    contentDescription = null
                )
                Spacer(Modifier.width(8.dp))
                Text(primaryLabel, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun MetricCol(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.End) {
        Text(label, fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = TacticalColors.TextMuted)
        Text(value, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = color)
    }
}
