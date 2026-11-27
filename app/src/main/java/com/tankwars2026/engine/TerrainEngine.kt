package com.tankwars2026.engine

import com.tankwars2026.model.SkyTheme
import com.tankwars2026.model.TerrainShape
import com.tankwars2026.model.WorldConfig
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * High-resolution destructible 2D terrain engine supporting:
 * - Layered geological strata (top crust, subsoil, sedimentary rock, bedrock)
 * - Circular crater carving & scorched rims
 * - Dirt bomb earth mounds
 * - Classic Tank Wars cascading falling dirt physics
 * - Dirty-column pixel buffer baking for smooth 60fps Android Canvas rendering
 */
class TerrainEngine(
    val width: Int = WorldConfig.WIDTH,
    val height: Int = WorldConfig.HEIGHT
) {
    companion object {
        const val MAT_AIR: Byte = 0
        const val MAT_TOP: Byte = 1
        const val MAT_SUBSOIL: Byte = 2
        const val MAT_ROCK: Byte = 3
        const val MAT_BEDROCK: Byte = 4
        const val MAT_ADDED_DIRT: Byte = 5
        const val MAT_SCORCHED: Byte = 6
        const val MAT_ICE: Byte = 7
    }

    private val grid = ByteArray(width * height)
    val pixels = IntArray(width * height)
    private val initialSurfaceY = IntArray(width)
    private var currentTheme: SkyTheme = SkyTheme.DAYTIME

    /** Tracks columns that may still have unsupported dirt pixels suspended over air. */
    private val unstableColumns = BooleanArray(width)
    var hasUnstableTerrain: Boolean = false
        private set

    fun generate(shape: TerrainShape, theme: SkyTheme, seed: Long = System.nanoTime()) {
        currentTheme = theme
        val rng = Random(seed)
        val actualShape = if (shape == TerrainShape.RANDOM) {
            listOf(
                TerrainShape.ROLLING_HILLS,
                TerrainShape.ALPINE_PEAKS,
                TerrainShape.CANYON_VALLEY,
                TerrainShape.DESERT_DUNES
            )[rng.nextInt(4)]
        } else shape

        val p1 = rng.nextDouble(0.0, PI * 2)
        val p2 = rng.nextDouble(0.0, PI * 2)
        val p3 = rng.nextDouble(0.0, PI * 2)
        val p4 = rng.nextDouble(0.0, PI * 2)

        for (x in 0 until width) {
            val nx = x.toDouble() / width.toDouble()
            val hNormalized = when (actualShape) {
                TerrainShape.ROLLING_HILLS -> {
                    0.56 +
                        0.13 * sin(nx * PI * 2.4 + p1) +
                        0.07 * sin(nx * PI * 5.2 + p2) +
                        0.03 * sin(nx * PI * 11.0 + p3)
                }
                TerrainShape.ALPINE_PEAKS -> {
                    val ridge = 1.0 - kotlin.math.abs(sin(nx * PI * 3.0 + p1))
                    0.72 - 0.34 * ridge +
                        0.09 * sin(nx * PI * 6.5 + p2) +
                        0.035 * sin(nx * PI * 14.0 + p3)
                }
                TerrainShape.CANYON_VALLEY -> {
                    val valley = sin(nx * PI) // higher in middle or dipped
                    val dip = 0.24 * valley * valley
                    0.46 + dip +
                        0.08 * sin(nx * PI * 4.5 + p1) +
                        0.04 * sin(nx * PI * 10.0 + p4)
                }
                TerrainShape.DESERT_DUNES -> {
                    0.62 +
                        0.11 * sin(nx * PI * 3.5 + p1) +
                        0.05 * cos(nx * PI * 7.0 + p2) +
                        0.015 * sin(nx * PI * 15.0 + p3)
                }
                TerrainShape.RANDOM -> 0.58
            }

            val minSurfY = (height * 0.25f).roundToInt()
            val maxSurfY = (height * 0.86f).roundToInt().coerceAtLeast(minSurfY + 1)
            val surfY = (hNormalized * height).roundToInt().coerceIn(minSurfY, maxSurfY)
            initialSurfaceY[x] = surfY

            for (y in 0 until height) {
                val idx = y * width + x
                if (y < surfY) {
                    grid[idx] = MAT_AIR
                } else {
                    val depth = y - surfY
                    val strataWave = (sin(x * 0.025 + p2) * 8.0 + cos(x * 0.06) * 4.0).roundToInt()
                    grid[idx] = when {
                        depth < 14 -> MAT_TOP
                        depth < 52 + strataWave -> MAT_SUBSOIL
                        depth < 155 + strataWave * 2 -> MAT_ROCK
                        else -> MAT_BEDROCK
                    }
                }
            }
            unstableColumns[x] = false
        }
        hasUnstableTerrain = false
        rebakeColumns(0, width - 1)
    }

    /** Flattens a small landing pad so tanks spawn cleanly on level ground. */
    fun flattenPad(centerX: Int, halfWidth: Int = 20) {
        val cx = centerX.coerceIn(halfWidth, width - halfWidth - 1)
        val minPadY = (height * 0.22f).roundToInt()
        val maxPadY = (height * 0.88f).roundToInt().coerceAtLeast(minPadY + 1)
        val targetY = getSurfaceY(cx).coerceIn(minPadY, maxPadY)
        for (x in (cx - halfWidth)..(cx + halfWidth)) {
            for (y in 0 until height) {
                val idx = y * width + x
                if (y < targetY) {
                    grid[idx] = MAT_AIR
                } else if (grid[idx] == MAT_AIR) {
                    val depth = y - targetY
                    grid[idx] = if (depth < 12) MAT_TOP else MAT_SUBSOIL
                }
            }
            initialSurfaceY[x] = targetY
        }
        rebakeColumns((cx - halfWidth - 2).coerceAtLeast(0), (cx + halfWidth + 2).coerceAtMost(width - 1))
    }

    fun isSolid(x: Int, y: Int): Boolean {
        if (x < 0 || x >= width || y < 0) return false
        if (y >= height) return true
        return grid[y * width + x] != MAT_AIR
    }

    fun getSurfaceY(x: Int): Int {
        val cx = x.coerceIn(0, width - 1)
        for (y in 0 until height) {
            if (grid[y * width + cx] != MAT_AIR) return y
        }
        return height - 1
    }

    /** Returns local terrain slope in degrees for realistic tank hull tilting. */
    fun getSlopeDegrees(x: Float): Float {
        val xi = x.roundToInt().coerceIn(8, width - 9)
        val yLeft = getSurfaceY(xi - 8).toFloat()
        val yRight = getSurfaceY(xi + 8).toFloat()
        val deg = Math.toDegrees(atan2((yRight - yLeft).toDouble(), 16.0)).toFloat()
        return deg.coerceIn(-38f, 38f)
    }

    /** Carves a circular blast crater and scorches (or freezes) its rim, flagging columns for falling dirt. */
    fun carveCrater(cx: Float, cy: Float, radius: Float, rimMaterial: Byte = MAT_SCORCHED) {
        val r = radius.coerceAtLeast(4f)
        val rSq = r * r
        val rimOuter = (r + if (rimMaterial == MAT_ICE) 8f else 5f)
        val rimOuterSq = rimOuter * rimOuter

        val minX = (cx - rimOuter - 2f).toInt().coerceIn(0, width - 1)
        val maxX = (cx + rimOuter + 2f).toInt().coerceIn(0, width - 1)
        val minY = (cy - rimOuter - 2f).toInt().coerceIn(0, height - 1)
        val floorMargin = (height * 0.03f).roundToInt().coerceAtLeast(2)
        val maxY = (cy + rimOuter + 2f).toInt().coerceIn(0, height - floorMargin)

        for (y in minY..maxY) {
            val dy = y - cy
            val dySq = dy * dy
            val rowOffset = y * width
            for (x in minX..maxX) {
                val dx = x - cx
                val distSq = dx * dx + dySq
                val idx = rowOffset + x
                if (distSq <= rSq) {
                    grid[idx] = MAT_AIR
                } else if (distSq <= rimOuterSq && grid[idx] != MAT_AIR) {
                    grid[idx] = rimMaterial
                }
            }
        }

        for (x in minX..maxX) {
            unstableColumns[x] = true
        }
        hasUnstableTerrain = true
        rebakeColumns(minX, maxX)
    }

    /** Adds a mound of earth (Dirt Bomb) that will settle onto existing ground. */
    fun addDirtMound(cx: Float, cy: Float, radius: Float) {
        val r = radius.coerceAtLeast(8f)
        val rSq = r * r
        val minX = (cx - r).toInt().coerceIn(0, width - 1)
        val maxX = (cx + r).toInt().coerceIn(0, width - 1)
        val minY = (cy - r).toInt().coerceIn(40, height - 2)
        val maxY = (cy + r).toInt().coerceIn(40, height - 2)

        for (y in minY..maxY) {
            val dy = y - cy
            val dySq = dy * dy
            val rowOffset = y * width
            for (x in minX..maxX) {
                val dx = x - cx
                if (dx * dx + dySq <= rSq) {
                    val idx = rowOffset + x
                    if (grid[idx] == MAT_AIR) {
                        grid[idx] = MAT_ADDED_DIRT
                    }
                }
            }
        }

        for (x in minX..maxX) {
            unstableColumns[x] = true
        }
        hasUnstableTerrain = true
        rebakeColumns(minX, maxX)
    }

    /**
     * Advances falling-dirt settlement by up to [maxPixelsPerStep] pixels per unstable column.
     * Returns true if any dirt moved this frame.
     */
    fun settleStep(maxPixelsPerStep: Int = 5): Boolean {
        if (!hasUnstableTerrain) return false
        var anyMoved = false
        var dirtyMinX = width
        var dirtyMaxX = -1

        for (x in 0 until width) {
            if (!unstableColumns[x]) continue
            var colMoved = false

            // Drop floating solid segments down into air pockets below them
            repeat(maxPixelsPerStep) {
                var movedThisPass = false
                for (y in (height - 2) downTo 1) {
                    val belowIdx = y * width + x
                    val aboveIdx = (y - 1) * width + x
                    if (grid[belowIdx] == MAT_AIR && grid[aboveIdx] != MAT_AIR) {
                        grid[belowIdx] = grid[aboveIdx]
                        grid[aboveIdx] = MAT_AIR
                        movedThisPass = true
                        colMoved = true
                    }
                }
                if (!movedThisPass) return@repeat
            }

            if (colMoved) {
                anyMoved = true
                if (x < dirtyMinX) dirtyMinX = x
                if (x > dirtyMaxX) dirtyMaxX = x
            } else {
                unstableColumns[x] = false
            }
        }

        if (anyMoved && dirtyMinX <= dirtyMaxX) {
            rebakeColumns(dirtyMinX, dirtyMaxX)
        } else {
            hasUnstableTerrain = false
        }
        return anyMoved
    }

    /** Immediately settles all terrain without animation (useful for tests or instant snaps). */
    fun settleAllImmediate() {
        var safety = 0
        while (hasUnstableTerrain && safety < height) {
            settleStep(16)
            safety++
        }
    }

    private fun rebakeColumns(minX: Int, maxX: Int) {
        val x0 = minX.coerceIn(0, width - 1)
        val x1 = maxX.coerceIn(0, width - 1)
        val theme = currentTheme

        for (x in x0..x1) {
            var seenSolid = false
            var depthFromSurface = 0
            for (y in 0 until height) {
                val idx = y * width + x
                val mat = grid[idx]
                if (mat == MAT_AIR) {
                    pixels[idx] = 0x00000000
                    depthFromSurface = 0
                } else {
                    if (!seenSolid) {
                        seenSolid = true
                        depthFromSurface = 0
                    } else {
                        depthFromSurface++
                    }

                    val baseColor = when (mat) {
                        MAT_TOP -> theme.topCrustArgb
                        MAT_SUBSOIL -> theme.subSoilArgb
                        MAT_ROCK -> theme.rockLayerArgb
                        MAT_BEDROCK -> theme.bedrockArgb
                        MAT_ADDED_DIRT -> 0xFFB07D4F.toInt()
                        MAT_SCORCHED -> 0xFF1F1D24.toInt()
                        MAT_ICE -> 0xFF93C5FD.toInt()
                        else -> theme.rockLayerArgb
                    }

                    // Subtle geological strata bands & surface edge highlight for 2026 look
                    val band = ((y + (sin(x * 0.03) * 6.0).toInt()) % 18)
                    val strataShade = if (band < 3) 1.07f else if (band > 14) 0.93f else 1.0f
                    val surfaceHighlight = when {
                        depthFromSurface <= 2 -> 1.24f
                        depthFromSurface <= 5 -> 1.09f
                        else -> 1.0f - (y.toFloat() / height.toFloat()) * 0.22f
                    }
                    // Subtle deterministic grain
                    val hash = ((x * 73856093) xor (y * 19349663)) and 0xF
                    val grain = 0.96f + (hash / 15f) * 0.08f

                    pixels[idx] = shadeArgb(baseColor, strataShade * surfaceHighlight * grain)
                }
            }
        }
    }

    private fun shadeArgb(argb: Int, factor: Float): Int {
        val a = (argb ushr 24) and 0xFF
        val r = (((argb ushr 16) and 0xFF) * factor).roundToInt().coerceIn(0, 255)
        val g = (((argb ushr 8) and 0xFF) * factor).roundToInt().coerceIn(0, 255)
        val b = ((argb and 0xFF) * factor).roundToInt().coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
}
