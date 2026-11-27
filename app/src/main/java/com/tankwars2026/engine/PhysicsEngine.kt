package com.tankwars2026.engine

import com.tankwars2026.model.*
import kotlin.math.*
import kotlin.random.Random

data class ImpactEvent(
    val x: Float,
    val y: Float,
    val weapon: WeaponType,
    val ownerId: Int,
    val isSubMunition: Boolean = false
)

data class DamageEvent(
    val targetId: Int,
    val attackerId: Int,
    val shieldAbsorbed: Float,
    val hullDamage: Float,
    val killed: Boolean,
    val x: Float,
    val y: Float,
    val label: String
)

data class ProjectileStepResult(
    val activeProjectiles: List<Projectile>,
    val impacts: List<ImpactEvent>,
    val spawnedParticles: List<Particle>
)

data class TankFallResult(
    val updatedTanks: List<Tank>,
    val anyFalling: Boolean,
    val fallDamages: List<DamageEvent>
)

object PhysicsEngine {

    private const val POWER_TO_SPEED = 0.72f
    private const val WIND_ACCEL_SCALE = 1.65f
    private var nextProjectileId = 1L

    fun nextId(): Long = nextProjectileId++

    /** Computes turret muzzle world coordinates for a tank. */
    fun getMuzzlePosition(tank: Tank): Pair<Float, Float> {
        val pivotX = tank.x
        val pivotY = tank.y - WorldConfig.TANK_HEIGHT * 0.65f
        val rad = Math.toRadians(tank.turretAngleDeg.toDouble())
        val mx = pivotX + (cos(rad) * WorldConfig.BARREL_LENGTH).toFloat()
        val my = pivotY - (sin(rad) * WorldConfig.BARREL_LENGTH).toFloat()
        return mx to my
    }

    /** Creates the fired projectile for the active tank. */
    fun createShot(tank: Tank): Projectile {
        val (mx, my) = getMuzzlePosition(tank)
        val clampedPower = tank.power.coerceIn(50, tank.maxAllowedPower)
        val speed = clampedPower * POWER_TO_SPEED * tank.selectedWeapon.speedScale
        val rad = Math.toRadians(tank.turretAngleDeg.toDouble())
        val vx = (cos(rad) * speed).toFloat()
        val vy = -(sin(rad) * speed).toFloat()
        return Projectile(
            id = nextId(),
            ownerId = tank.playerId,
            weapon = tank.selectedWeapon,
            x = mx,
            y = my,
            vx = vx,
            vy = vy,
            digRemaining = when (tank.selectedWeapon) {
                WeaponType.DIGGER -> 54f
                WeaponType.BUNKER_BUSTER -> 96f
                else -> 0f
            },
            bouncesRemaining = if (tank.selectedWeapon == WeaponType.PLASMA_SKIPPER) 2 else 0,
            trail = listOf(mx to my)
        )
    }

    /** Steps all active projectiles by [dt] seconds using sub-steps to prevent tunneling. */
    fun stepProjectiles(
        projectiles: List<Projectile>,
        tanks: List<Tank>,
        terrain: TerrainEngine,
        wind: Float,
        gravity: Float,
        wallMode: WallMode,
        dt: Float
    ): ProjectileStepResult {
        val surviving = mutableListOf<Projectile>()
        val impacts = mutableListOf<ImpactEvent>()
        val particles = mutableListOf<Particle>()

        val subSteps = 4
        val subDt = dt / subSteps

        for (initial in projectiles) {
            var p = initial
            var destroyed = false

            for (step in 0 until subSteps) {
                if (destroyed) break

                // MIRV split at apex
                if (p.weapon == WeaponType.MIRV && !p.isSubMunition && !p.hasSplit && p.vy >= 0f) {
                    val offsets = listOf(-75f, -38f, 0f, 38f, 75f)
                    for (dvx in offsets) {
                        surviving.add(
                            Projectile(
                                id = nextId(),
                                ownerId = p.ownerId,
                                weapon = WeaponType.MIRV,
                                x = p.x,
                                y = p.y,
                                vx = p.vx + dvx,
                                vy = p.vy - 18f,
                                isSubMunition = true,
                                hasSplit = true,
                                trail = listOf(p.x to p.y)
                            )
                        )
                    }
                    particles.add(
                        Particle(
                            x = p.x, y = p.y, vx = 0f, vy = 0f,
                            size = 16f, colorHex = 0xFFE879F9,
                            life = 0.25f, maxLife = 0.25f, kind = ParticleKind.FIRE
                        )
                    )
                    destroyed = true
                    break
                }

                // Rolling physics for Valley Roller
                if (p.isRolling) {
                    val xi = p.x.roundToInt().coerceIn(2, terrain.width - 3)
                    val yLeft = terrain.getSurfaceY(xi - 2)
                    val yRight = terrain.getSurfaceY(xi + 2)
                    val dir = when {
                        yRight > yLeft -> 1f
                        yLeft > yRight -> -1f
                        else -> if (p.vx >= 0f) 1f else -1f
                    }
                    val newX = p.x + dir * 135f * subDt
                    val newXi = newX.roundToInt().coerceIn(0, terrain.width - 1)
                    val newY = (terrain.getSurfaceY(newXi) - 3).toFloat()
                    val timer = p.rollTimer + subDt

                    // Check tank collision while rolling
                    val hitTank = findHitTank(newX, newY, tanks, ignoreOwner = false, p.ownerId)
                    val stuckInValley = (yLeft <= terrain.getSurfaceY(xi) && yRight <= terrain.getSurfaceY(xi) && timer > 0.35f)
                    if (hitTank != null || stuckInValley || timer > 2.6f || newX <= 3f || newX >= terrain.width - 4f) {
                        impacts.add(ImpactEvent(newX, newY, p.weapon, p.ownerId))
                        destroyed = true
                        break
                    }
                    p = p.copy(
                        x = newX,
                        y = newY,
                        vx = dir * 135f,
                        vy = 0f,
                        rollTimer = timer,
                        trail = (p.trail + (newX to newY)).takeLast(22)
                    )
                    continue
                }

                // Napalm sub-droplets flow & burn briefly
                if (p.weapon == WeaponType.NAPALM && p.isSubMunition) {
                    val nextTimer = p.napalmBurnTimer - subDt
                    val nVx = p.vx * 0.992f
                    val nVy = p.vy + gravity * subDt
                    var nx = p.x + nVx * subDt
                    var ny = p.y + nVy * subDt

                    if (nx < 1f || nx >= terrain.width - 2f || ny >= terrain.height - 2f || nextTimer <= 0f) {
                        impacts.add(ImpactEvent(p.x.coerceIn(2f, terrain.width - 3f), p.y.coerceIn(2f, terrain.height - 3f), WeaponType.NAPALM, p.ownerId, isSubMunition = true))
                        destroyed = true
                        break
                    }

                    val hitTank = findHitTank(nx, ny, tanks, ignoreOwner = false, p.ownerId)
                    if (hitTank != null) {
                        impacts.add(ImpactEvent(nx, ny, WeaponType.NAPALM, p.ownerId, isSubMunition = true))
                        destroyed = true
                        break
                    }

                    if (terrain.isSolid(nx.roundToInt(), ny.roundToInt())) {
                        // Slide downhill along surface
                        val xi = nx.roundToInt().coerceIn(2, terrain.width - 3)
                        val yL = terrain.getSurfaceY(xi - 2)
                        val yR = terrain.getSurfaceY(xi + 2)
                        val slideDir = if (yR > yL) 1f else if (yL > yR) -1f else if (nVx >= 0) 0.5f else -0.5f
                        nx = (p.x + slideDir * 75f * subDt).coerceIn(2f, terrain.width - 3f)
                        ny = (terrain.getSurfaceY(nx.roundToInt()) - 2).toFloat()
                        p = p.copy(x = nx, y = ny, vx = slideDir * 60f, vy = 0f, napalmBurnTimer = nextTimer)
                    } else {
                        p = p.copy(x = nx, y = ny, vx = nVx, vy = nVy, napalmBurnTimer = nextTimer)
                    }

                    if (step == 0 && Random.nextFloat() < 0.55f) {
                        particles.add(
                            Particle(
                                x = p.x, y = p.y,
                                vx = Random.nextFloat() * 24f - 12f,
                                vy = -Random.nextFloat() * 45f - 10f,
                                size = Random.nextFloat() * 5f + 3f,
                                colorHex = if (Random.nextBoolean()) 0xFFFB923C else 0xFFFDE047,
                                life = 0.35f, maxLife = 0.35f, kind = ParticleKind.NAPALM_FLAME
                            )
                        )
                    }
                    continue
                }

                // Standard ballistic flight (Railgun ignores wind and has low gravity drop)
                val windAccel = if (p.weapon == WeaponType.RAILGUN) 0f else wind * WIND_ACCEL_SCALE
                val effGravity = if (p.weapon == WeaponType.RAILGUN) gravity * 0.25f else gravity

                var nvx = p.vx + windAccel * subDt
                var nvy = p.vy + effGravity * subDt
                var nx = p.x + nvx * subDt
                var ny = p.y + nvy * subDt

                // Wall boundary rules
                when (wallMode) {
                    WallMode.OPEN -> {
                        if (nx < -20f || nx > terrain.width + 20f || ny > terrain.height + 10f) {
                            destroyed = true
                            break
                        }
                    }
                    WallMode.BOUNCE -> {
                        if (nx < 2f) {
                            nx = 2f
                            nvx = abs(nvx) * 0.85f
                        } else if (nx > terrain.width - 3f) {
                            nx = terrain.width - 3f
                            nvx = -abs(nvx) * 0.85f
                        }
                        if (ny > terrain.height + 10f) {
                            destroyed = true
                            break
                        }
                    }
                    WallMode.WRAP -> {
                        if (nx < 0f) nx += terrain.width
                        else if (nx >= terrain.width) nx -= terrain.width
                        if (ny > terrain.height + 10f) {
                            destroyed = true
                            break
                        }
                    }
                }

                // Check tank collision (ignore owner for first few frames so barrel doesn't self-hit)
                val hitTank = findHitTank(nx, ny, tanks, ignoreOwner = p.trail.size < 6, p.ownerId)
                if (hitTank != null) {
                    impacts.add(ImpactEvent(nx, ny, p.weapon, p.ownerId, p.isSubMunition))
                    destroyed = true
                    break
                }

                // Check terrain collision
                val xi = nx.roundToInt()
                val yi = ny.roundToInt()
                if (yi >= 0 && xi in 0 until terrain.width && terrain.isSolid(xi, yi)) {
                    when (p.weapon) {
                        WeaponType.ROLLER -> {
                            p = p.copy(
                                x = nx,
                                y = (terrain.getSurfaceY(xi) - 3).toFloat(),
                                vx = nvx,
                                vy = 0f,
                                isRolling = true,
                                rollTimer = 0f
                            )
                            continue
                        }
                        WeaponType.DIGGER -> {
                            val dist = hypot((nx - p.x).toDouble(), (ny - p.y).toDouble()).toFloat()
                            val rem = p.digRemaining - dist
                            terrain.carveCrater(nx, ny, 7f)
                            if (rem <= 0f || ny >= terrain.height - 18f) {
                                impacts.add(ImpactEvent(nx, ny, p.weapon, p.ownerId))
                                destroyed = true
                                break
                            } else {
                                p = p.copy(
                                    x = nx,
                                    y = ny,
                                    vx = nvx * 0.96f,
                                    vy = nvy * 0.96f,
                                    isDigging = true,
                                    digRemaining = rem,
                                    trail = (p.trail + (nx to ny)).takeLast(24)
                                )
                                continue
                            }
                        }
                        WeaponType.BUNKER_BUSTER -> {
                            val dist = hypot((nx - p.x).toDouble(), (ny - p.y).toDouble()).toFloat()
                            val rem = p.digRemaining - dist
                            terrain.carveCrater(nx, ny, 10f)
                            if (rem <= 0f || ny >= terrain.height - 22f) {
                                impacts.add(ImpactEvent(nx, ny, p.weapon, p.ownerId))
                                destroyed = true
                                break
                            } else {
                                // Drills sharply downward into hills/bunkers
                                p = p.copy(
                                    x = nx,
                                    y = ny,
                                    vx = nvx * 0.35f,
                                    vy = max(nvy, 250f),
                                    isDigging = true,
                                    digRemaining = rem,
                                    trail = (p.trail + (nx to ny)).takeLast(26)
                                )
                                continue
                            }
                        }
                        WeaponType.PLASMA_SKIPPER -> {
                            if (p.bouncesRemaining > 0) {
                                terrain.carveCrater(nx, ny, 11f)
                                val bounceVx = nvx * 0.78f
                                val bounceVy = -(abs(nvy) * 0.62f + 70f)
                                repeat(8) {
                                    particles.add(
                                        Particle(
                                            x = nx, y = ny - 3f,
                                            vx = Random.nextFloat() * 120f - 60f,
                                            vy = -Random.nextFloat() * 90f - 20f,
                                            size = 4f, colorHex = 0xFFEC4899,
                                            life = 0.35f, maxLife = 0.35f, kind = ParticleKind.SPARK
                                        )
                                    )
                                }
                                p = p.copy(
                                    x = nx,
                                    y = (ny - 5f).coerceAtLeast(4f),
                                    vx = bounceVx,
                                    vy = bounceVy,
                                    bouncesRemaining = p.bouncesRemaining - 1,
                                    trail = (p.trail + (nx to ny)).takeLast(28)
                                )
                                continue
                            } else {
                                impacts.add(ImpactEvent(nx, ny, p.weapon, p.ownerId))
                                destroyed = true
                                break
                            }
                        }
                        WeaponType.METEOR_SHOWER -> {
                            if (!p.isSubMunition) {
                                // Beacon impact calls down 4 orbital meteors from above!
                                val offsets = listOf(-72f, -24f, 24f, 72f)
                                offsets.forEachIndexed { idx, ox ->
                                    val mx = (nx + ox + Random.nextFloat() * 14f - 7f).coerceIn(20f, terrain.width - 20f)
                                    surviving.add(
                                        Projectile(
                                            id = nextId(),
                                            ownerId = p.ownerId,
                                            weapon = WeaponType.METEOR_SHOWER,
                                            x = mx - 35f,
                                            y = -30f - idx * 65f,
                                            vx = 48f,
                                            vy = 320f + idx * 18f,
                                            isSubMunition = true,
                                            trail = listOf((mx - 35f) to (-30f - idx * 65f))
                                        )
                                    )
                                }
                                impacts.add(ImpactEvent(nx, ny, WeaponType.METEOR_SHOWER, p.ownerId, isSubMunition = false))
                                destroyed = true
                                break
                            } else {
                                impacts.add(ImpactEvent(nx, ny, WeaponType.METEOR_SHOWER, p.ownerId, isSubMunition = true))
                                destroyed = true
                                break
                            }
                        }
                        WeaponType.NAPALM -> {
                            if (!p.isSubMunition) {
                                // Spawn 7 burning napalm droplets
                                repeat(7) { idx ->
                                    val spread = (idx - 3) * 34f + Random.nextFloat() * 14f - 7f
                                    surviving.add(
                                        Projectile(
                                            id = nextId(),
                                            ownerId = p.ownerId,
                                            weapon = WeaponType.NAPALM,
                                            x = nx,
                                            y = (ny - 4f).coerceAtLeast(10f),
                                            vx = spread,
                                            vy = -Random.nextFloat() * 90f - 45f,
                                            isSubMunition = true,
                                            napalmBurnTimer = Random.nextFloat() * 0.9f + 0.9f
                                        )
                                    )
                                }
                                impacts.add(ImpactEvent(nx, ny, WeaponType.NAPALM, p.ownerId, isSubMunition = false))
                                destroyed = true
                                break
                            }
                        }
                        else -> {
                            impacts.add(ImpactEvent(nx, ny, p.weapon, p.ownerId, p.isSubMunition))
                            destroyed = true
                            break
                        }
                    }
                }

                // Trail smoke puff
                if (step == 0 && p.y > 0f && Random.nextFloat() < 0.45f) {
                    particles.add(
                        Particle(
                            x = nx,
                            y = ny,
                            vx = wind * 0.25f + Random.nextFloat() * 10f - 5f,
                            vy = Random.nextFloat() * 10f - 5f,
                            size = if (p.weapon == WeaponType.BABY_NUKE) 6f else 3.2f,
                            colorHex = if (p.weapon == WeaponType.RAILGUN) 0xFF22D3EE else 0xFFCBD5E1,
                            life = 0.42f,
                            maxLife = 0.42f,
                            kind = ParticleKind.SMOKE
                        )
                    )
                }

                val newTrail = if (step == subSteps - 1) {
                    (p.trail + (nx to ny)).takeLast(26)
                } else p.trail

                p = p.copy(x = nx, y = ny, vx = nvx, vy = nvy, trail = newTrail)
            }

            if (!destroyed) {
                surviving.add(p)
            }
        }

        return ProjectileStepResult(surviving, impacts, particles)
    }

    private fun findHitTank(
        x: Float,
        y: Float,
        tanks: List<Tank>,
        ignoreOwner: Boolean,
        ownerId: Int
    ): Tank? {
        for (tank in tanks) {
            if (!tank.alive) continue
            if (ignoreOwner && tank.playerId == ownerId) continue
            val dx = x - tank.x
            val dy = y - (tank.y - WorldConfig.TANK_HEIGHT * 0.5f)
            if (abs(dx) <= WorldConfig.TANK_WIDTH * 0.52f && abs(dy) <= WorldConfig.TANK_HEIGHT * 0.65f) {
                return tank
            }
        }
        return null
    }

    /** Applies an explosion's terrain deformation and splash damage to all tanks. */
    fun applyImpact(
        impact: ImpactEvent,
        tanks: List<Tank>,
        terrain: TerrainEngine
    ): Pair<List<Tank>, List<DamageEvent>> {
        val weapon = impact.weapon
        if (weapon == WeaponType.DIRT_BOMB) {
            terrain.addDirtMound(impact.x, impact.y, weapon.blastRadius)
            return tanks to emptyList()
        }

        val radius = when {
            weapon == WeaponType.NAPALM && !impact.isSubMunition -> 22f
            weapon == WeaponType.METEOR_SHOWER && !impact.isSubMunition -> 16f
            else -> weapon.blastRadius
        }
        val maxDamage = when {
            weapon == WeaponType.NAPALM && !impact.isSubMunition -> 14f
            weapon == WeaponType.METEOR_SHOWER && !impact.isSubMunition -> 8f
            else -> weapon.maxDamage
        }
        val rimMat = if (weapon == WeaponType.CRYO_SHELL) TerrainEngine.MAT_ICE else TerrainEngine.MAT_SCORCHED
        terrain.carveCrater(impact.x, impact.y, radius, rimMaterial = rimMat)

        val damageEvents = mutableListOf<DamageEvent>()
        val updatedTanks = tanks.map { tank ->
            if (!tank.alive) return@map tank
            val centerY = tank.y - WorldConfig.TANK_HEIGHT * 0.5f
            val dist = hypot((tank.x - impact.x).toDouble(), (centerY - impact.y).toDouble()).toFloat()
            val effectiveRadius = radius + WorldConfig.TANK_WIDTH * 0.45f
            if (dist > effectiveRadius || maxDamage <= 0f) return@map tank

            val falloff = (1f - (dist / effectiveRadius)).coerceIn(0.12f, 1f)
            val rawDamage = maxDamage * falloff
            var remainingDmg = rawDamage
            var newShield = tank.shield
            var shieldAbsorbed = 0f

            if (newShield > 0f) {
                if (weapon == WeaponType.EMP_PULSE) {
                    // EMP shreds shields at 3x effectiveness!
                    val shieldDmg = rawDamage * 3.0f
                    shieldAbsorbed = min(newShield, shieldDmg)
                    newShield = (newShield - shieldDmg).coerceAtLeast(0f)
                    remainingDmg = rawDamage * 0.65f
                } else {
                    shieldAbsorbed = min(newShield, remainingDmg)
                    newShield -= shieldAbsorbed
                    remainingDmg -= shieldAbsorbed
                }
            }

            val newHealth = (tank.health - remainingDmg).coerceAtLeast(0f)
            val killed = newHealth <= 0.5f
            val clampedPower = tank.power.coerceAtMost(
                ((newHealth / tank.maxHealth).coerceIn(0.25f, 1f) * WorldConfig.MAX_POWER).toInt()
                    .coerceIn(250, WorldConfig.MAX_POWER)
            )

            val label = when {
                killed -> "DESTROYED!"
                weapon == WeaponType.EMP_PULSE && shieldAbsorbed > 0f -> "EMP SHIELD -${shieldAbsorbed.roundToInt()}"
                remainingDmg < 1f && shieldAbsorbed > 0f -> "SHIELD -${shieldAbsorbed.roundToInt()}"
                falloff > 0.82f -> "DIRECT -${remainingDmg.roundToInt()}"
                else -> "-${remainingDmg.roundToInt()}"
            }

            damageEvents.add(
                DamageEvent(
                    targetId = tank.playerId,
                    attackerId = impact.ownerId,
                    shieldAbsorbed = shieldAbsorbed,
                    hullDamage = remainingDmg,
                    killed = killed,
                    x = tank.x,
                    y = tank.y - 28f,
                    label = label
                )
            )

            tank.copy(
                health = if (killed) 0f else newHealth,
                shield = newShield,
                alive = !killed,
                power = clampedPower
            )
        }

        return updatedTanks to damageEvents
    }

    /** Drops tanks whose ground was destroyed; deploys parachutes or applies fall damage on landing. */
    fun stepTankFalling(
        tanks: List<Tank>,
        terrain: TerrainEngine,
        gravity: Float,
        dt: Float
    ): TankFallResult {
        var anyFalling = false
        val damages = mutableListOf<DamageEvent>()

        val updated = tanks.map { tank ->
            if (!tank.alive) return@map tank
            val groundY = terrain.getSurfaceY(tank.x.roundToInt()).toFloat()

            // If buried slightly by a Dirt Bomb, rise smoothly to the top of the mound
            if (!tank.isFalling && groundY < tank.y - 2f) {
                return@map tank.copy(
                    y = groundY,
                    slopeAngleDeg = terrain.getSlopeDegrees(tank.x)
                )
            }

            if (tank.y < groundY - 1.5f) {
                anyFalling = true
                val startedFalling = !tank.isFalling
                val startY = if (startedFalling) tank.y else tank.fallStartY
                val fallDistSoFar = tank.y - startY

                // Deploy parachute automatically if tank has one and falls > 18px
                val shouldDeployChute = tank.parachuteDeployed || (tank.parachutes > 0 && fallDistSoFar > 18f)
                val consumedChutes = if (!tank.parachuteDeployed && shouldDeployChute) {
                    (tank.parachutes - 1).coerceAtLeast(0)
                } else tank.parachutes

                val newVy = if (shouldDeployChute) {
                    min(tank.vy + gravity * 0.25f * dt, 58f)
                } else {
                    tank.vy + gravity * dt
                }
                val newY = (tank.y + newVy * dt).coerceAtMost(groundY)

                if (newY >= groundY - 0.5f) {
                    // Landed!
                    val totalDrop = groundY - startY
                    var newHealth = tank.health
                    var killed = false
                    if (!shouldDeployChute && totalDrop > 32f) {
                        val fallDmg = ((totalDrop - 32f) * 0.38f).coerceAtMost(75f)
                        newHealth = (tank.health - fallDmg).coerceAtLeast(0f)
                        killed = newHealth <= 0.5f
                        damages.add(
                            DamageEvent(
                                targetId = tank.playerId,
                                attackerId = -1,
                                shieldAbsorbed = 0f,
                                hullDamage = fallDmg,
                                killed = killed,
                                x = tank.x,
                                y = groundY - 26f,
                                label = if (killed) "CRUSHED!" else "FALL -${fallDmg.roundToInt()}"
                            )
                        )
                    }
                    tank.copy(
                        y = groundY,
                        vy = 0f,
                        isFalling = false,
                        parachuteDeployed = false,
                        parachutes = consumedChutes,
                        health = if (killed) 0f else newHealth,
                        alive = !killed,
                        slopeAngleDeg = terrain.getSlopeDegrees(tank.x)
                    )
                } else {
                    tank.copy(
                        y = newY,
                        vy = newVy,
                        isFalling = true,
                        fallStartY = startY,
                        parachuteDeployed = shouldDeployChute,
                        parachutes = consumedChutes
                    )
                }
            } else {
                tank.copy(
                    y = groundY,
                    vy = 0f,
                    isFalling = false,
                    parachuteDeployed = false,
                    slopeAngleDeg = terrain.getSlopeDegrees(tank.x)
                )
            }
        }

        return TankFallResult(updated, anyFalling, damages)
    }

    /** Generates volumetric explosion particles and expanding shockwave ring. */
    fun createExplosionEffects(
        x: Float,
        y: Float,
        weapon: WeaponType
    ): Pair<List<Particle>, Shockwave?> {
        if (weapon == WeaponType.DIRT_BOMB) {
            val dirtParticles = List(24) {
                val angle = Random.nextDouble(0.0, PI * 2)
                val spd = Random.nextFloat() * 140f + 30f
                Particle(
                    x = x, y = y,
                    vx = (cos(angle) * spd).toFloat(),
                    vy = (sin(angle) * spd).toFloat() - 55f,
                    size = Random.nextFloat() * 6f + 3f,
                    colorHex = 0xFFB07D4F,
                    life = Random.nextFloat() * 0.6f + 0.35f,
                    maxLife = 0.95f,
                    kind = ParticleKind.DEBRIS
                )
            }
            return dirtParticles to Shockwave(x, y, weapon.blastRadius * 1.15f, 0xFFD97706)
        }

        val count = when (weapon) {
            WeaponType.BABY_NUKE -> 88
            WeaponType.HEAVY_MISSILE -> 48
            else -> 32
        }
        val radius = weapon.blastRadius
        val particles = mutableListOf<Particle>()

        repeat(count) { i ->
            val angle = Random.nextDouble(0.0, PI * 2)
            val spd = Random.nextFloat() * (radius * 4.2f) + 25f
            val isSmoke = i % 3 == 0
            val isSpark = i % 5 == 0
            val color = when {
                isSmoke -> if (weapon == WeaponType.CRYO_SHELL) 0xFFBAE6FD else 0xFF475569
                isSpark -> if (weapon == WeaponType.EMP_PULSE) 0xFF22D3EE else 0xFFFEF08A
                weapon == WeaponType.BABY_NUKE -> if (i % 2 == 0) 0xFFEF4444 else 0xFFF97316
                weapon == WeaponType.RAILGUN || weapon == WeaponType.EMP_PULSE -> 0xFF22D3EE
                weapon == WeaponType.CRYO_SHELL -> if (i % 2 == 0) 0xFF93C5FD else 0xFFE0F2FE
                weapon == WeaponType.PLASMA_SKIPPER -> if (i % 2 == 0) 0xFFEC4899 else 0xFFF472B6
                else -> if (i % 2 == 0) 0xFFF97316 else 0xFFFACC15
            }
            val life = if (isSmoke) Random.nextFloat() * 0.9f + 0.6f else Random.nextFloat() * 0.55f + 0.25f
            particles.add(
                Particle(
                    x = x + Random.nextFloat() * 8f - 4f,
                    y = y + Random.nextFloat() * 8f - 4f,
                    vx = (cos(angle) * spd).toFloat(),
                    vy = (sin(angle) * spd).toFloat() - if (isSmoke) 45f else 25f,
                    size = when {
                        isSmoke -> Random.nextFloat() * (radius * 0.32f) + 6f
                        isSpark -> Random.nextFloat() * 3.5f + 2f
                        else -> Random.nextFloat() * (radius * 0.24f) + 5f
                    },
                    colorHex = color,
                    life = life,
                    maxLife = life,
                    kind = when {
                        isSmoke -> ParticleKind.SMOKE
                        isSpark -> ParticleKind.SPARK
                        else -> ParticleKind.FIRE
                    }
                )
            )
        }

        val shockColor = when (weapon) {
            WeaponType.BABY_NUKE -> 0xFFEF4444
            WeaponType.RAILGUN -> 0xFF38BDF8
            else -> 0xFFFBBF24
        }
        return particles to Shockwave(x, y, radius * 1.85f, shockColor)
    }
}
