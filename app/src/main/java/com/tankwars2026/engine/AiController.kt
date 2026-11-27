package com.tankwars2026.engine

import com.tankwars2026.model.*
import kotlin.math.*
import kotlin.random.Random

data class AiDecision(
    val targetId: Int,
    val angleDeg: Float,
    val power: Int,
    val weapon: WeaponType
)

/**
 * Tactical AI artillery solver inspired by classic 1986 Tank Wars personalities.
 * Simulates candidate trajectories accounting for wind, gravity, terrain clearance, and walls,
 * then applies difficulty-appropriate human-like scatter.
 */
object AiController {

    fun chooseShot(
        shooter: Tank,
        tanks: List<Tank>,
        terrain: TerrainEngine,
        wind: Float,
        gravity: Float,
        wallMode: WallMode
    ): AiDecision {
        val enemies = tanks.filter { it.alive && it.playerId != shooter.playerId }
        if (enemies.isEmpty()) {
            return AiDecision(-1, 60f, 400, WeaponType.STANDARD)
        }

        // Prefer weakest or closest enemy, or keep targeting previous target if still alive
        val target = enemies.firstOrNull { it.playerId == shooter.aiLastTargetId }
            ?: enemies.minByOrNull { abs(it.x - shooter.x) * 0.6f + it.health * 3f }
            ?: enemies.first()

        val weapon = chooseWeapon(shooter, target)
        val shootingRight = target.x >= shooter.x

        val candidateAngles = if (shootingRight) {
            listOf(28f, 38f, 48f, 58f, 68f, 76f)
        } else {
            listOf(152f, 142f, 132f, 122f, 112f, 104f)
        }

        var bestAngle = if (shootingRight) 48f else 132f
        var bestPower = (shooter.maxAllowedPower * 0.65f).roundToInt()
        var bestError = Float.MAX_VALUE

        val maxPow = shooter.maxAllowedPower

        // Coarse search over angles and power
        for (angle in candidateAngles) {
            var p = 220
            while (p <= maxPow) {
                val err = simulateLandingError(
                    shooter = shooter,
                    target = target,
                    angleDeg = angle,
                    power = p,
                    weapon = weapon,
                    terrain = terrain,
                    wind = wind,
                    gravity = gravity,
                    wallMode = wallMode
                )
                if (err < bestError) {
                    bestError = err
                    bestAngle = angle
                    bestPower = p
                }
                p += 55
            }
        }

        // Fine refinement around the best solution
        for (da in -6..6 step 2) {
            for (dp in -45..45 step 15) {
                val a = (bestAngle + da).coerceIn(5f, 175f)
                val p = (bestPower + dp).coerceIn(100, maxPow)
                val err = simulateLandingError(
                    shooter, target, a, p, weapon, terrain, wind, gravity, wallMode
                )
                if (err < bestError) {
                    bestError = err
                    bestAngle = a
                    bestPower = p
                }
            }
        }

        // Apply difficulty jitter so Rookie/Marksman feel fair and Ace feels sharp
        val diff = shooter.aiDifficulty
        val finalAngle = (bestAngle + (Random.nextFloat() * 2f - 1f) * diff.angleJitter).coerceIn(5f, 175f)
        val finalPower = (bestPower + ((Random.nextFloat() * 2f - 1f) * diff.powerJitter).roundToInt())
            .coerceIn(100, maxPow)

        return AiDecision(
            targetId = target.playerId,
            angleDeg = finalAngle,
            power = finalPower,
            weapon = weapon
        )
    }

    private fun chooseWeapon(shooter: Tank, target: Tank): WeaponType {
        val dist = abs(target.x - shooter.x)
        val available = WeaponType.entries.filter { !it.isUnlimited && shooter.ammoCount(it) > 0 }
        if (available.isEmpty()) return WeaponType.STANDARD

        // Use Nuke or Heavy if enemy is far enough to avoid self-blast
        if (WeaponType.BABY_NUKE in available && dist > 160f && Random.nextFloat() < 0.65f) {
            return WeaponType.BABY_NUKE
        }
        if (WeaponType.RAILGUN in available && Random.nextFloat() < 0.55f) {
            return WeaponType.RAILGUN
        }
        if (WeaponType.MIRV in available && dist > 140f && Random.nextFloat() < 0.55f) {
            return WeaponType.MIRV
        }
        if (WeaponType.HEAVY_MISSILE in available && dist > 95f && Random.nextFloat() < 0.6f) {
            return WeaponType.HEAVY_MISSILE
        }
        return if (Random.nextFloat() < 0.45f) available.random() else WeaponType.STANDARD
    }

    /** Fast lightweight trajectory probe returning distance from impact point to target tank. */
    private fun simulateLandingError(
        shooter: Tank,
        target: Tank,
        angleDeg: Float,
        power: Int,
        weapon: WeaponType,
        terrain: TerrainEngine,
        wind: Float,
        gravity: Float,
        wallMode: WallMode
    ): Float {
        val probeTank = shooter.copy(turretAngleDeg = angleDeg, power = power, selectedWeapon = weapon)
        val (startX, startY) = PhysicsEngine.getMuzzlePosition(probeTank)
        val speed = power * 0.72f * weapon.speedScale
        val rad = Math.toRadians(angleDeg.toDouble())
        var x = startX
        var y = startY
        var vx = (cos(rad) * speed).toFloat()
        var vy = -(sin(rad) * speed).toFloat()

        val windAccel = if (weapon == WeaponType.RAILGUN) 0f else wind * 1.65f
        val effGravity = if (weapon == WeaponType.RAILGUN) gravity * 0.25f else gravity
        val dt = 0.045f

        var minDistToTarget = Float.MAX_VALUE

        for (i in 0 until 220) {
            vx += windAccel * dt
            vy += effGravity * dt
            x += vx * dt
            y += vy * dt

            when (wallMode) {
                WallMode.OPEN -> if (x < 0f || x >= terrain.width || y >= terrain.height) break
                WallMode.BOUNCE -> {
                    if (x < 2f) { x = 2f; vx = abs(vx) * 0.85f }
                    else if (x > terrain.width - 3f) { x = terrain.width - 3f; vx = -abs(vx) * 0.85f }
                    if (y >= terrain.height) break
                }
                WallMode.WRAP -> {
                    if (x < 0f) x += terrain.width
                    else if (x >= terrain.width) x -= terrain.width
                    if (y >= terrain.height) break
                }
            }

            val dist = hypot((x - target.x).toDouble(), (y - (target.y - 8f)).toDouble()).toFloat()
            if (dist < minDistToTarget) minDistToTarget = dist
            if (dist < 18f) return dist

            val xi = x.roundToInt()
            val yi = y.roundToInt()
            if (yi >= 0 && xi in 0 until terrain.width && terrain.isSolid(xi, yi)) {
                // Penalize hitting right next to shooter
                val selfDist = hypot((x - shooter.x).toDouble(), (y - shooter.y).toDouble()).toFloat()
                return if (selfDist < 48f) 5000f else dist
            }
        }
        return minDistToTarget + 120f
    }

    /** Automatic between-round shopping for AI commanders. */
    fun performAiShopping(tank: Tank): Tank {
        var t = tank
        // Buy a parachute if missing
        if (t.parachutes == 0 && t.cash >= DefenseItem.PARACHUTE.price) {
            t = t.copy(cash = t.cash - DefenseItem.PARACHUTE.price, parachutes = t.parachutes + 1)
        }
        // Buy shield if affordable
        if (t.shield < 40f && t.cash >= DefenseItem.SHIELD.price && Random.nextFloat() < 0.7f) {
            t = t.copy(cash = t.cash - DefenseItem.SHIELD.price, shield = (t.shield + 60f).coerceAtMost(120f))
        }
        // Buy weapons with remaining budget
        val priorities = listOf(
            WeaponType.BABY_NUKE,
            WeaponType.METEOR_SHOWER,
            WeaponType.MIRV,
            WeaponType.RAILGUN,
            WeaponType.BUNKER_BUSTER,
            WeaponType.EMP_PULSE,
            WeaponType.PLASMA_SKIPPER,
            WeaponType.CRYO_SHELL,
            WeaponType.HEAVY_MISSILE,
            WeaponType.NAPALM,
            WeaponType.ROLLER
        )
        var attempts = 0
        while (attempts < 4) {
            val pick = priorities.filter { it.price <= t.cash }.randomOrNull() ?: break
            val currentQty = t.inventory[pick] ?: 0
            t = t.copy(
                cash = t.cash - pick.price,
                inventory = t.inventory + (pick to (currentQty + pick.packSize))
            )
            attempts++
        }
        return t
    }
}
