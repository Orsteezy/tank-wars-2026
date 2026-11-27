package com.tankwars2026.ui.screens

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tankwars2026.engine.PhysicsEngine
import com.tankwars2026.engine.TerrainEngine
import com.tankwars2026.model.*
import com.tankwars2026.ui.theme.TacticalColors
import kotlin.math.*
import kotlin.random.Random

@Composable
fun BattleScreen(
    state: GameUiState,
    terrain: TerrainEngine,
    onAdjustAngle: (Float) -> Unit,
    onSetAngle: (Float) -> Unit,
    onAdjustPower: (Int) -> Unit,
    onSetPower: (Int) -> Unit,
    onAimWorldPoint: (Float, Float) -> Unit,
    onFire: () -> Unit,
    onMoveTank: (Int) -> Unit,
    onOpenWeaponSheet: (Boolean) -> Unit,
    onSelectWeapon: (WeaponType) -> Unit,
    onOpenSandbox: () -> Unit,
    onSetFastForward: (Boolean) -> Unit,
    onToggleSound: () -> Unit,
    onExitToMenu: () -> Unit
) {
    // Reusable offscreen Android Bitmap synced with TerrainEngine only when terrain changes
    val terrainBitmap = remember {
        Bitmap.createBitmap(terrain.width, terrain.height, Bitmap.Config.ARGB_8888)
    }
    val terrainImageBitmap = remember(state.terrainRevision) {
        terrainBitmap.setPixels(terrain.pixels, 0, terrain.width, 0, 0, terrain.width, terrain.height)
        terrainBitmap.asImageBitmap()
    }

    val textPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.BLACK)
        }
    }

    val activeTank = state.activeTank
    val canControl = state.turnPhase == TurnPhase.AIMING && activeTank?.isHuman == true

    Box(modifier = Modifier.fillMaxSize().background(TacticalColors.BgDeep)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // --- Unobstructed Battlefield Viewport (100% visible above the bottom control deck!) ---
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(canControl) {
                            if (!canControl) return@pointerInput
                            detectTapGestures { offset ->
                                val wx = (offset.x / size.width) * WorldConfig.WIDTH
                                val wy = (offset.y / size.height) * WorldConfig.HEIGHT
                                onAimWorldPoint(wx, wy)
                            }
                        }
                        .pointerInput(canControl) {
                            if (!canControl) return@pointerInput
                            detectDragGestures { change, _ ->
                                change.consume()
                                val wx = (change.position.x / size.width) * WorldConfig.WIDTH
                                val wy = (change.position.y / size.height) * WorldConfig.HEIGHT
                                onAimWorldPoint(wx, wy)
                            }
                        }
                ) {
                    val scaleX = size.width / WorldConfig.WIDTH
                    val scaleY = size.height / WorldConfig.HEIGHT

                    val shakeX = if (state.screenShake > 0.2f) (Random.nextFloat() * 2f - 1f) * state.screenShake else 0f
                    val shakeY = if (state.screenShake > 0.2f) (Random.nextFloat() * 2f - 1f) * state.screenShake else 0f

                    // 1. Atmospheric Sky & Parallax Backdrop
                    drawAtmosphericBackdrop(state.skyTheme, state.clouds, state.lightningAlpha, scaleX, scaleY)

                    withTransform({
                        translate(left = shakeX, top = shakeY)
                    }) {
                        // 2. Layered Destructible Terrain Bitmap
                        drawImage(
                            image = terrainImageBitmap,
                            srcOffset = IntOffset.Zero,
                            srcSize = IntSize(terrain.width, terrain.height),
                            dstOffset = IntOffset.Zero,
                            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                        )

                        // 3. Subtle Tactical Aiming Guide (near barrel only, preserves classic skill!)
                        if (canControl && activeTank != null) {
                            drawAimGuide(activeTank, scaleX, scaleY)
                        }

                        // 4. Tanks (with treads, turret, recoil, shields, parachutes, health bars)
                        state.tanks.forEachIndexed { idx, tank ->
                            if (tank.alive) {
                                drawModernTank(
                                    tank = tank,
                                    isActive = idx == state.activeTankIndex,
                                    scaleX = scaleX,
                                    scaleY = scaleY,
                                    textPaint = textPaint
                                )
                            }
                        }

                        // 5. Projectiles & Glowing Trails
                        for (proj in state.projectiles) {
                            drawProjectile(proj, scaleX, scaleY)
                        }

                        // 6. Volumetric Particles
                        for (p in state.particles) {
                            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                            val px = p.x * scaleX
                            val py = p.y * scaleY
                            val rad = p.size * ((scaleX + scaleY) * 0.5f) *
                                if (p.kind == ParticleKind.SMOKE) (1.6f - alpha * 0.6f) else alpha.coerceAtLeast(0.35f)
                            drawCircle(
                                color = Color(p.colorHex).copy(alpha = alpha * if (p.kind == ParticleKind.SMOKE) 0.55f else 0.92f),
                                radius = rad.coerceAtLeast(1.5f),
                                center = Offset(px, py)
                            )
                        }

                        // 7. Expanding Shockwaves
                        for (sw in state.shockwaves) {
                            val r = sw.maxRadius * sw.progress * ((scaleX + scaleY) * 0.5f)
                            val alpha = (1f - sw.progress).coerceIn(0f, 1f)
                            drawCircle(
                                color = Color(sw.colorHex).copy(alpha = alpha * 0.7f),
                                radius = r,
                                center = Offset(sw.x * scaleX, sw.y * scaleY),
                                style = Stroke(width = (1f - sw.progress) * 8f + 1.5f)
                            )
                        }

                        // 8. Dynamic Weather Overlay (Rain, Snow, Hail, Fog, Sandstorm)
                        drawWeatherOverlay(state.weather, state.weatherDrops, state.wind, scaleX, scaleY)

                        // 9. Floating Combat Callouts
                        for (ft in state.floatingTexts) {
                            val alpha = ((ft.life / ft.maxLife) * 255).toInt().coerceIn(0, 255)
                            textPaint.color = Color(ft.colorHex).toArgb()
                            textPaint.alpha = alpha
                            textPaint.textSize = 15f * ((scaleX + scaleY) * 0.5f)
                            drawContext.canvas.nativeCanvas.drawText(
                                ft.text,
                                ft.x * scaleX,
                                ft.y * scaleY,
                                textPaint
                            )
                        }
                    }
                }

                // --- Top Glassmorphic Tactical HUD ---
                TopTacticalHud(
                    state = state,
                    onSetFastForward = onSetFastForward,
                    onOpenSandbox = onOpenSandbox,
                    onToggleSound = onToggleSound,
                    onExitToMenu = onExitToMenu,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            // --- Dedicated Bottom Control Dock (never covers any tank or crater!) ---
            if (activeTank != null) {
                BottomControlDeck(
                    tank = activeTank,
                    enabled = canControl,
                    onAdjustAngle = onAdjustAngle,
                    onSetAngle = onSetAngle,
                    onAdjustPower = onAdjustPower,
                    onSetPower = onSetPower,
                    onMoveTank = onMoveTank,
                    onOpenWeapons = { onOpenWeaponSheet(true) },
                    onFire = onFire,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // --- Weapon Selector Overlay ---
        if (state.showWeaponSheet && activeTank != null) {
            WeaponSelectorOverlay(
                tank = activeTank,
                onSelect = onSelectWeapon,
                onDismiss = { onOpenWeaponSheet(false) }
            )
        }
    }
}

private fun DrawScope.drawAtmosphericBackdrop(
    theme: SkyTheme,
    clouds: List<Cloud>,
    lightningAlpha: Float,
    scaleX: Float,
    scaleY: Float
) {
    val w = size.width
    val h = size.height

    // Sky gradient
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(theme.skyTop), Color(theme.skyMid), Color(theme.skyHorizon))
        )
    )

    if (lightningAlpha > 0.01f) {
        drawRect(color = Color.White.copy(alpha = lightningAlpha.coerceIn(0f, 0.6f)))
    }

    // Night stars or Sun/Moon orb
    if (theme.isNight) {
        for (i in 0 until 45) {
            val sx = ((i * 197 + 41) % 1000) / 1000f * w
            val sy = ((i * 313 + 19) % 500) / 1000f * h
            drawCircle(
                color = Color.White.copy(alpha = if (i % 3 == 0) 0.75f else 0.35f),
                radius = if (i % 5 == 0) 2.2f else 1.3f,
                center = Offset(sx, sy)
            )
        }
    } else {
        val sunCenter = Offset(w * 0.78f, h * 0.22f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x88FDE68A), Color(0x22F59E0B), Color.Transparent),
                center = sunCenter,
                radius = h * 0.26f
            ),
            radius = h * 0.26f,
            center = sunCenter
        )
    }

    // Parallax far mountains
    val farPath = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.62f)
        lineTo(w * 0.14f, h * 0.45f)
        lineTo(w * 0.30f, h * 0.56f)
        lineTo(w * 0.50f, h * 0.38f)
        lineTo(w * 0.71f, h * 0.54f)
        lineTo(w * 0.88f, h * 0.42f)
        lineTo(w, h * 0.55f)
        lineTo(w, h)
        close()
    }
    drawPath(farPath, Color(theme.mountainFar).copy(alpha = 0.65f))

    // Parallax near ridge
    val nearPath = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.70f)
        lineTo(w * 0.20f, h * 0.58f)
        lineTo(w * 0.42f, h * 0.67f)
        lineTo(w * 0.66f, h * 0.55f)
        lineTo(w * 0.85f, h * 0.66f)
        lineTo(w, h * 0.60f)
        lineTo(w, h)
        close()
    }
    drawPath(nearPath, Color(theme.mountainNear).copy(alpha = 0.72f))

    // Wind-drifting soft clouds
    for (c in clouds) {
        val cx = c.x * scaleX
        val cy = c.y * scaleY
        val cw = c.width * scaleX
        val ch = c.height * scaleY
        drawOval(
            color = Color.White.copy(alpha = c.alpha),
            topLeft = Offset(cx - cw * 0.5f, cy - ch * 0.5f),
            size = Size(cw, ch)
        )
        drawOval(
            color = Color.White.copy(alpha = c.alpha * 0.85f),
            topLeft = Offset(cx - cw * 0.3f, cy - ch * 0.85f),
            size = Size(cw * 0.6f, ch * 0.9f)
        )
    }
}

private fun DrawScope.drawAimGuide(tank: Tank, scaleX: Float, scaleY: Float) {
    val (mx, my) = PhysicsEngine.getMuzzlePosition(tank)
    val rad = Math.toRadians(tank.turretAngleDeg.toDouble())
    val powerFrac = (tank.power.toFloat() / WorldConfig.MAX_POWER).coerceIn(0.15f, 1f)
    val guideLength = 32f + powerFrac * 68f
    val dotCount = 6

    for (i in 1..dotCount) {
        val frac = i.toFloat() / dotCount
        val gx = (mx + cos(rad).toFloat() * guideLength * frac) * scaleX
        val gy = (my - sin(rad).toFloat() * guideLength * frac) * scaleY
        drawCircle(
            color = Color(tank.colorHex).copy(alpha = (1f - frac * 0.75f) * 0.85f),
            radius = (4.5f - frac * 2f),
            center = Offset(gx, gy)
        )
    }
}

private fun DrawScope.drawModernTank(
    tank: Tank,
    isActive: Boolean,
    scaleX: Float,
    scaleY: Float,
    textPaint: Paint
) {
    val cx = tank.x * scaleX
    val cy = tank.y * scaleY
    val s = (scaleX + scaleY) * 0.5f
    val teamColor = Color(tank.colorHex)

    // Parachute canopy if deployed
    if (tank.parachuteDeployed) {
        val canopyY = cy - 38f * s
        drawLine(Color(0xFFCBD5E1), Offset(cx - 14f * s, canopyY + 6f * s), Offset(cx - 6f * s, cy - 10f * s), 1.5f * s)
        drawLine(Color(0xFFCBD5E1), Offset(cx + 14f * s, canopyY + 6f * s), Offset(cx + 6f * s, cy - 10f * s), 1.5f * s)
        drawArc(
            color = Color(0xFF34D399),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(cx - 18f * s, canopyY - 10f * s),
            size = Size(36f * s, 26f * s)
        )
    }

    // Active turn indicator ring beneath tank
    if (isActive) {
        drawOval(
            color = teamColor.copy(alpha = 0.25f),
            topLeft = Offset(cx - 24f * s, cy - 6f * s),
            size = Size(48f * s, 12f * s)
        )
    }

    // Barrel (rotates in world angle independent of hull tilt)
    val pivotX = cx
    val pivotY = cy - WorldConfig.TANK_HEIGHT * 0.65f * scaleY
    val rad = Math.toRadians(tank.turretAngleDeg.toDouble())
    val effLen = (WorldConfig.BARREL_LENGTH - tank.recoilOffset) * s
    val tipX = pivotX + cos(rad).toFloat() * effLen
    val tipY = pivotY - sin(rad).toFloat() * effLen

    drawLine(
        color = Color(0xFF1E293B),
        start = Offset(pivotX, pivotY),
        end = Offset(tipX, tipY),
        strokeWidth = 6.2f * s,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFFCBD5E1),
        start = Offset(pivotX, pivotY),
        end = Offset(tipX, tipY),
        strokeWidth = 3.2f * s,
        cap = StrokeCap.Round
    )

    // Tilted Hull & Treads
    rotate(degrees = tank.slopeAngleDeg, pivot = Offset(cx, cy - 5f * s)) {
        val hullW = WorldConfig.TANK_WIDTH * s
        val hullH = WorldConfig.TANK_HEIGHT * s

        // Treads
        drawRoundRect(
            color = Color(0xFF1E293B),
            topLeft = Offset(cx - hullW * 0.52f, cy - hullH * 0.42f),
            size = Size(hullW * 1.04f, hullH * 0.46f),
            cornerRadius = CornerRadius(4f * s, 4f * s)
        )
        // Armor Hull
        drawRoundRect(
            color = Color(0xFF334155),
            topLeft = Offset(cx - hullW * 0.46f, cy - hullH * 0.78f),
            size = Size(hullW * 0.92f, hullH * 0.48f),
            cornerRadius = CornerRadius(4f * s, 4f * s)
        )
        // Team Tactical Accent Stripe
        drawRect(
            color = teamColor,
            topLeft = Offset(cx - hullW * 0.40f, cy - hullH * 0.60f),
            size = Size(hullW * 0.80f, hullH * 0.14f)
        )
        // Turret Dome
        drawArc(
            color = teamColor.copy(alpha = 0.92f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(cx - hullW * 0.28f, cy - hullH * 1.15f),
            size = Size(hullW * 0.56f, hullH * 0.76f)
        )
    }

    // Translucent Energy Shield Dome
    if (tank.shield > 0f) {
        val shieldAlpha = (tank.shield / 100f).coerceIn(0.25f, 0.75f)
        drawCircle(
            color = Color(0xFF38BDF8).copy(alpha = shieldAlpha * 0.28f),
            radius = 25f * s,
            center = Offset(cx, cy - 8f * s)
        )
        drawCircle(
            color = Color(0xFF38BDF8).copy(alpha = shieldAlpha),
            radius = 25f * s,
            center = Offset(cx, cy - 8f * s),
            style = Stroke(width = 2.2f * s)
        )
    }

    // Minimalist Floating Health + Shield Bar & Name Tag
    val barW = 36f * s
    val barH = 4.5f * s
    val barX = cx - barW * 0.5f
    val barY = cy - 34f * s

    drawRoundRect(
        color = Color(0xAA0F172A),
        topLeft = Offset(barX - 1f, barY - 1f),
        size = Size(barW + 2f, barH + 2f),
        cornerRadius = CornerRadius(2f, 2f)
    )
    val hpFrac = (tank.health / tank.maxHealth).coerceIn(0f, 1f)
    val hpColor = when {
        hpFrac > 0.55f -> TacticalColors.AccentEmerald
        hpFrac > 0.28f -> TacticalColors.AccentAmber
        else -> TacticalColors.AccentCrimson
    }
    drawRoundRect(
        color = hpColor,
        topLeft = Offset(barX, barY),
        size = Size(barW * hpFrac, barH),
        cornerRadius = CornerRadius(2f, 2f)
    )
    if (tank.shield > 0f) {
        val shFrac = (tank.shield / 100f).coerceIn(0f, 1f)
        drawRect(
            color = TacticalColors.AccentCyan,
            topLeft = Offset(barX, barY - 3.5f * s),
            size = Size(barW * shFrac, 2.2f * s)
        )
    }

    textPaint.color = if (isActive) Color(0xFFFDE047).toArgb() else Color(0xFFE2E8F0).toArgb()
    textPaint.alpha = 235
    textPaint.textSize = 10.5f * s
    drawContext.canvas.nativeCanvas.drawText(tank.name, cx, barY - 6f * s, textPaint)
}

private fun DrawScope.drawProjectile(proj: Projectile, scaleX: Float, scaleY: Float) {
    val accent = Color(proj.weapon.accentColorHex)
    // Glowing Trail
    if (proj.trail.size >= 2) {
        for (i in 1 until proj.trail.size) {
            val frac = i.toFloat() / proj.trail.size
            val p0 = proj.trail[i - 1]
            val p1 = proj.trail[i]
            drawLine(
                color = accent.copy(alpha = frac * 0.85f),
                start = Offset(p0.first * scaleX, p0.second * scaleY),
                end = Offset(p1.first * scaleX, p1.second * scaleY),
                strokeWidth = (frac * 5f + 1.2f),
                cap = StrokeCap.Round
            )
        }
    }

    val px = proj.x * scaleX
    val py = proj.y * scaleY
    val r = if (proj.weapon == WeaponType.BABY_NUKE) 6.5f else 4.2f
    drawCircle(accent.copy(alpha = 0.35f), radius = r * 2.4f, center = Offset(px, py))
    drawCircle(Color.White, radius = r, center = Offset(px, py))
}

private fun DrawScope.drawWeatherOverlay(
    weather: WeatherType,
    drops: List<WeatherDrop>,
    wind: Float,
    scaleX: Float,
    scaleY: Float
) {
    val w = size.width
    val h = size.height
    when (weather) {
        WeatherType.RAIN, WeatherType.THUNDERSTORM -> {
            val slant = wind * 0.16f * scaleX
            val color = if (weather == WeatherType.THUNDERSTORM) Color(0x99BAE6FD) else Color(0x80CBD5E1)
            for (d in drops) {
                val x = d.x * scaleX
                val y = d.y * scaleY
                val len = d.size * scaleY
                drawLine(
                    color = color,
                    start = Offset(x, y),
                    end = Offset(x + slant, y + len),
                    strokeWidth = 1.6f
                )
            }
        }
        WeatherType.SNOW -> {
            for (d in drops) {
                drawCircle(
                    color = Color(0xCCFFFFFF),
                    radius = d.size * ((scaleX + scaleY) * 0.5f),
                    center = Offset(d.x * scaleX, d.y * scaleY)
                )
            }
        }
        WeatherType.HAIL -> {
            for (d in drops) {
                drawCircle(
                    color = Color(0xDDE0F2FE),
                    radius = d.size * ((scaleX + scaleY) * 0.5f),
                    center = Offset(d.x * scaleX, d.y * scaleY)
                )
            }
        }
        WeatherType.FOG -> {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0x33CBD5E1), Color(0x66E2E8F0)),
                    startY = h * 0.30f,
                    endY = h
                )
            )
        }
        WeatherType.SANDSTORM -> {
            drawRect(color = Color(0x28D97706))
            for (d in drops) {
                val x = d.x * scaleX
                val y = d.y * scaleY
                drawLine(
                    color = Color(0x88F59E0B),
                    start = Offset(x, y),
                    end = Offset(x + 14f * scaleX, y + 2f * scaleY),
                    strokeWidth = d.size
                )
            }
        }
        else -> Unit
    }
}

@Composable
private fun TopTacticalHud(
    state: GameUiState,
    onSetFastForward: (Boolean) -> Unit,
    onOpenSandbox: () -> Unit,
    onToggleSound: () -> Unit,
    onExitToMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Round & Active Player Status
        Surface(
            color = TacticalColors.GlassPanel,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TacticalColors.GlassBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "R${state.currentRound}/${state.settings.totalRounds}",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    color = TacticalColors.AccentAmber
                )
                val active = state.activeTank
                if (active != null) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color(active.colorHex))
                    )
                    Text(
                        text = state.statusBanner.ifEmpty { active.name.uppercase() },
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = TacticalColors.TextPrimary
                    )
                }
            }
        }

        // Center: Wind & Weather Telemetry Badge
        Surface(
            color = TacticalColors.GlassPanel,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, TacticalColors.GlassBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Air,
                    contentDescription = "Wind",
                    tint = TacticalColors.AccentCyan,
                    modifier = Modifier.size(15.dp)
                )
                val windVal = state.wind.roundToInt()
                val dirSymbol = when {
                    windVal > 3 -> "→"
                    windVal < -3 -> "←"
                    else -> "•"
                }
                Text(
                    text = "WIND ${abs(windVal)} $dirSymbol",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = TacticalColors.TextPrimary
                )
                Text(
                    text = "• ${state.weather.label.uppercase()}",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = TacticalColors.AccentAmber
                )
            }
        }

        // Right: 2x Fast-Forward (Hold Clock), Arsenal Settings, Sound & Menu Buttons
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                color = if (state.isFastForward) TacticalColors.AccentCyan else TacticalColors.GlassPanel,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (state.isFastForward) Color.White else TacticalColors.AccentCyan.copy(alpha = 0.7f)
                ),
                modifier = Modifier
                    .height(34.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                onSetFastForward(true)
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    onSetFastForward(false)
                                }
                            }
                        )
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = "Hold for 2x Speed",
                        tint = if (state.isFastForward) Color(0xFF04111F) else TacticalColors.AccentCyan,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "2x",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        color = if (state.isFastForward) Color(0xFF04111F) else TacticalColors.AccentCyan
                    )
                }
            }

            Surface(
                color = TacticalColors.GlassPanel,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, TacticalColors.AccentAmber.copy(alpha = 0.6f))
            ) {
                IconButton(onClick = onOpenSandbox, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Custom Arsenal & Armor",
                        tint = TacticalColors.AccentAmber,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Surface(
                color = TacticalColors.GlassPanel,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, TacticalColors.GlassBorder)
            ) {
                IconButton(onClick = onToggleSound, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (state.soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        contentDescription = "Sound",
                        tint = TacticalColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Surface(
                color = TacticalColors.GlassPanel,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, TacticalColors.GlassBorder)
            ) {
                IconButton(onClick = onExitToMenu, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = "Menu",
                        tint = TacticalColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomControlDeck(
    tank: Tank,
    enabled: Boolean,
    onAdjustAngle: (Float) -> Unit,
    onSetAngle: (Float) -> Unit,
    onAdjustPower: (Int) -> Unit,
    onSetPower: (Int) -> Unit,
    onMoveTank: (Int) -> Unit,
    onOpenWeapons: () -> Unit,
    onFire: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = TacticalColors.GlassPanel,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, TacticalColors.GlassBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Weapon Selector Pill
            Surface(
                color = Color(tank.selectedWeapon.accentColorHex).copy(alpha = 0.2f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(tank.selectedWeapon.accentColorHex)),
                modifier = Modifier
                    .clickable(enabled = enabled) { onOpenWeapons() }
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = tank.selectedWeapon.shortName,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = Color(tank.selectedWeapon.accentColorHex)
                    )
                    val ammoStr = if (tank.selectedWeapon.isUnlimited) "∞" else "x${tank.ammoCount(tank.selectedWeapon)}"
                    Text(
                        text = ammoStr,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = TacticalColors.TextPrimary
                    )
                }
            }

            // Angle Slider + Fine Stepper
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ANGLE ${tank.turretAngleDeg.roundToInt()}°",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = TacticalColors.AccentCyan
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MiniStepBtn("-", enabled) { onAdjustAngle(-1f) }
                        MiniStepBtn("+", enabled) { onAdjustAngle(1f) }
                    }
                }
                Slider(
                    value = tank.turretAngleDeg,
                    onValueChange = onSetAngle,
                    valueRange = 0f..180f,
                    enabled = enabled,
                    modifier = Modifier.height(24.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = TacticalColors.AccentCyan,
                        activeTrackColor = TacticalColors.AccentCyan
                    )
                )
            }

            // Power Slider + Fine Stepper
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PWR ${tank.power}/${tank.maxAllowedPower}",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = TacticalColors.AccentAmber
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MiniStepBtn("-", enabled) { onAdjustPower(-10) }
                        MiniStepBtn("+", enabled) { onAdjustPower(10) }
                    }
                }
                Slider(
                    value = tank.power.toFloat(),
                    onValueChange = { onSetPower(it.roundToInt()) },
                    valueRange = 50f..tank.maxAllowedPower.toFloat().coerceAtLeast(100f),
                    enabled = enabled,
                    modifier = Modifier.height(24.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = TacticalColors.AccentAmber,
                        activeTrackColor = TacticalColors.AccentAmber
                    )
                )
            }

            // Optional Fuel Movement Controls
            if (tank.fuel > 0f) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = { onMoveTank(-1) },
                        enabled = enabled,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Drive Left", tint = TacticalColors.AccentAmber, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = "${tank.fuel.roundToInt()}F",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = TacticalColors.TextMuted
                    )
                    IconButton(
                        onClick = { onMoveTank(1) },
                        enabled = enabled,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Drive Right", tint = TacticalColors.AccentAmber, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Prominent FIRE Button
            Button(
                onClick = onFire,
                enabled = enabled,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TacticalColors.AccentCrimson,
                    contentColor = Color.White,
                    disabledContainerColor = Color(0x44EF4444)
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "FIRE",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    letterSpacing = 1.5.sp
                )
            }
        }
    }
}

@Composable
private fun MiniStepBtn(label: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        color = Color(0xFF1E293B),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, TacticalColors.GlassBorder),
        modifier = Modifier
            .size(width = 24.dp, height = 20.dp)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = if (enabled) TacticalColors.TextPrimary else TacticalColors.TextMuted
            )
        }
    }
}

@Composable
private fun WeaponSelectorOverlay(
    tank: Tank,
    onSelect: (WeaponType) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA04070F))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .fillMaxHeight(0.78f)
                .clickable(enabled = false) {},
            color = TacticalColors.SurfaceDark,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, TacticalColors.AccentCyan)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${tank.name.uppercase()} • ORDNANCE BAY",
                        style = MaterialTheme.typography.titleMedium,
                        color = TacticalColors.AccentCyan
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TacticalColors.TextPrimary)
                    }
                }
                Spacer(Modifier.height(10.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(WeaponType.entries) { weapon ->
                        val ammo = tank.ammoCount(weapon)
                        val available = ammo > 0
                        val selected = tank.selectedWeapon == weapon
                        val accent = Color(weapon.accentColorHex)

                        Surface(
                            color = if (selected) accent.copy(alpha = 0.22f) else Color(0xFF1A2438),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) accent else Color(0x3394A3B8)
                            ),
                            modifier = Modifier.clickable(enabled = available) { onSelect(weapon) }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = weapon.displayName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (available) accent else TacticalColors.TextMuted
                                    )
                                    Text(
                                        text = if (weapon.isUnlimited) "∞" else "x$ammo",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.sp,
                                        color = if (available) TacticalColors.TextPrimary else TacticalColors.TextMuted
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = weapon.description,
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                    color = TacticalColors.TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
