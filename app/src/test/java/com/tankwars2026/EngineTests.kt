package com.tankwars2026

import com.tankwars2026.engine.AiController
import com.tankwars2026.engine.ImpactEvent
import com.tankwars2026.engine.PhysicsEngine
import com.tankwars2026.engine.TerrainEngine
import com.tankwars2026.model.*
import org.junit.Assert.*
import org.junit.Test

class EngineTests {

    @Test
    fun terrainCarveAndSettleDropsOverhangingDirt() {
        val terrain = TerrainEngine(width = 320, height = 200)
        terrain.generate(TerrainShape.ROLLING_HILLS, SkyTheme.DAYTIME, seed = 42L)
        val x = 160
        val beforeSurface = terrain.getSurfaceY(x)
        assertTrue(beforeSurface in 40..175)

        terrain.carveCrater(x.toFloat(), (beforeSurface + 30).toFloat(), 18f)
        assertTrue(terrain.hasUnstableTerrain)

        terrain.settleAllImmediate()
        assertFalse(terrain.hasUnstableTerrain)

        val afterSurface = terrain.getSurfaceY(x)
        assertTrue("Expected surface to drop after settling, before=$beforeSurface after=$afterSurface", afterSurface > beforeSurface)
    }

    @Test
    fun dirtBombAddsTerrainMound() {
        val terrain = TerrainEngine(width = 320, height = 200)
        terrain.generate(TerrainShape.DESERT_DUNES, SkyTheme.SUNSET, seed = 99L)
        val x = 150
        val beforeY = terrain.getSurfaceY(x)

        terrain.addDirtMound(x.toFloat(), beforeY.toFloat(), 24f)
        terrain.settleAllImmediate()

        val afterY = terrain.getSurfaceY(x)
        assertTrue("Expected dirt mound to raise terrain, before=$beforeY after=$afterY", afterY < beforeY)
    }

    @Test
    fun mirvSplitsAtApexIntoFiveSubMunitions() {
        val terrain = TerrainEngine(width = 640, height = 360)
        terrain.generate(TerrainShape.ROLLING_HILLS, SkyTheme.MORNING, seed = 7L)

        val tank = Tank(
            playerId = 0, name = "P1", isHuman = true, aiDifficulty = AiDifficulty.MARKSMAN,
            colorHex = PLAYER_COLORS[0], x = 120f, y = 260f,
            turretAngleDeg = 60f, power = 500, selectedWeapon = WeaponType.MIRV
        )
        var projectiles = listOf(PhysicsEngine.createShot(tank))
        var sawSplit = false

        for (frame in 0 until 200) {
            val res = PhysicsEngine.stepProjectiles(
                projectiles = projectiles,
                tanks = listOf(tank),
                terrain = terrain,
                wind = 0f,
                gravity = GravityMode.EARTH.gravity,
                wallMode = WallMode.OPEN,
                dt = 0.02f
            )
            projectiles = res.activeProjectiles
            if (projectiles.size == 5 && projectiles.all { it.isSubMunition }) {
                sawSplit = true
                break
            }
        }
        assertTrue("MIRV should split into 5 sub-munitions at apex", sawSplit)
    }

    @Test
    fun shieldAbsorbsExplosionDamageBeforeHull() {
        val terrain = TerrainEngine(width = 400, height = 240)
        terrain.generate(TerrainShape.ROLLING_HILLS, SkyTheme.NIGHT, seed = 11L)
        val y = terrain.getSurfaceY(200).toFloat()

        val target = Tank(
            playerId = 1, name = "Target", isHuman = false, aiDifficulty = AiDifficulty.ROOKIE,
            colorHex = PLAYER_COLORS[1], x = 200f, y = y, health = 100f, shield = 60f
        )
        val impact = ImpactEvent(200f, y - 4f, WeaponType.STANDARD, ownerId = 0)
        val (updated, events) = PhysicsEngine.applyImpact(impact, listOf(target), terrain)

        assertEquals(1, events.size)
        assertTrue(updated.first().shield < 60f)
        assertEquals("Shield should absorb full Standard Shell hit", 100f, updated.first().health, 0.01f)
    }

    @Test
    fun empDisruptorShredsShieldsAtTripleDamage() {
        val terrain = TerrainEngine(width = 400, height = 240)
        terrain.generate(TerrainShape.ROLLING_HILLS, SkyTheme.DAYTIME, seed = 13L)
        val y = terrain.getSurfaceY(200).toFloat()

        val target = Tank(
            playerId = 1, name = "Shielded", isHuman = false, aiDifficulty = AiDifficulty.ROOKIE,
            colorHex = PLAYER_COLORS[1], x = 200f, y = y, health = 100f, shield = 65f
        )
        val impact = ImpactEvent(200f, y - 4f, WeaponType.EMP_PULSE, ownerId = 0)
        val (updated, _) = PhysicsEngine.applyImpact(impact, listOf(target), terrain)

        assertTrue("EMP should strip most or all of a 65 shield", updated.first().shield < 10f)
    }

    @Test
    fun parachutePreventsFallDamage() {
        val terrain = TerrainEngine(width = 400, height = 260)
        terrain.generate(TerrainShape.ROLLING_HILLS, SkyTheme.DAYTIME, seed = 12L)
        val groundY = terrain.getSurfaceY(200).toFloat()

        val tankWithChute = Tank(
            playerId = 0, name = "Chute", isHuman = true, aiDifficulty = AiDifficulty.MARKSMAN,
            colorHex = PLAYER_COLORS[0], x = 200f, y = groundY - 120f,
            health = 100f, parachutes = 1
        )
        val tankNoChute = tankWithChute.copy(
            playerId = 1,
            name = "NoChute",
            x = 250f,
            y = terrain.getSurfaceY(250).toFloat() - 120f,
            parachutes = 0
        )

        var tanks = listOf(tankWithChute, tankNoChute)
        repeat(240) {
            val res = PhysicsEngine.stepTankFalling(tanks, terrain, GravityMode.EARTH.gravity, 0.02f)
            tanks = res.updatedTanks
            if (!res.anyFalling) return@repeat
        }

        val landedChute = tanks[0]
        val landedNoChute = tanks[1]
        assertEquals("Parachute should prevent fall damage", 100f, landedChute.health, 0.01f)
        assertEquals("Parachute should be consumed on landing", 0, landedChute.parachutes)
        assertTrue("Tank without parachute should take fall damage", landedNoChute.health < 100f)
    }

    @Test
    fun damagedTankHasReducedMaxPowerAndAiFindsShot() {
        val terrain = TerrainEngine()
        terrain.generate(TerrainShape.ROLLING_HILLS, SkyTheme.DAYTIME, seed = 5L)

        val shooter = Tank(
            playerId = 0, name = "AI", isHuman = false, aiDifficulty = AiDifficulty.ACE,
            colorHex = PLAYER_COLORS[0], x = 220f, y = terrain.getSurfaceY(220).toFloat(),
            health = 50f, maxHealth = 100f
        )
        assertEquals(500, shooter.maxAllowedPower)

        val enemy = Tank(
            playerId = 1, name = "Enemy", isHuman = true, aiDifficulty = AiDifficulty.ROOKIE,
            colorHex = PLAYER_COLORS[1], x = 860f, y = terrain.getSurfaceY(860).toFloat()
        )
        val decision = AiController.chooseShot(
            shooter = shooter,
            tanks = listOf(shooter, enemy),
            terrain = terrain,
            wind = 15f,
            gravity = GravityMode.EARTH.gravity,
            wallMode = WallMode.OPEN
        )
        assertEquals(enemy.playerId, decision.targetId)
        assertTrue("AI should aim right toward enemy", decision.angleDeg in 5f..89f)
        assertTrue("AI power must respect damaged max power", decision.power <= shooter.maxAllowedPower)
    }

    @Test
    fun sandboxMaxedOutLoadoutPopulatesAllFourteenWeaponsAndArmor() {
        val maxed = SandboxLoadout.maxedOut()
        assertTrue(maxed.enabled)
        assertEquals(SandboxLoadout.MAX_SHIELD, maxed.startingShield, 0.01f)
        assertEquals(SandboxLoadout.MAX_HULL, maxed.startingMaxHealth, 0.01f)
        assertEquals(SandboxLoadout.MAX_PARACHUTES, maxed.startingParachutes)
        assertEquals(SandboxLoadout.MAX_FUEL, maxed.startingFuel, 0.01f)
        assertEquals(14, WeaponType.entries.size)
        for (weapon in WeaponType.entries.filterNot { it.isUnlimited }) {
            assertEquals(SandboxLoadout.MAX_AMMO, maxed.weaponAmmo[weapon])
        }
    }
}
