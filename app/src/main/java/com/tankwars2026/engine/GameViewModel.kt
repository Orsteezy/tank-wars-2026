package com.tankwars2026.engine

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tankwars2026.audio.SoundEngine
import com.tankwars2026.model.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

class GameViewModel : ViewModel() {

    val terrain = TerrainEngine()
    private val sound = SoundEngine()

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var gameLoopJob: Job? = null
    private var aiJob: Job? = null
    private val roundKills = mutableMapOf<Int, Int>()
    private val roundCashEarned = mutableMapOf<Int, Int>()

    // --- Navigation & Setup ---

    fun openMatchSetup() {
        sound.playClick()
        _uiState.update { it.copy(screen = GameScreen.MATCH_SETUP) }
    }

    fun returnToMainMenu() {
        sound.playClick()
        stopLoops()
        _uiState.update { it.copy(screen = GameScreen.MAIN_MENU, showWeaponSheet = false) }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        sound.enabled = next
        _uiState.update { it.copy(soundEnabled = next) }
        if (next) sound.playClick()
    }

    fun updateSettings(transform: (MatchSettings) -> MatchSettings) {
        sound.playClick()
        _uiState.update { it.copy(settings = transform(it.settings)) }
    }

    fun addPlayer() {
        val current = _uiState.value.settings.players
        if (current.size >= 6) return
        val nextId = (current.maxOfOrNull { it.id } ?: -1) + 1
        val color = PLAYER_COLORS[current.size % PLAYER_COLORS.size]
        val botNames = listOf("Valkyrie", "Ironclad", "Specter", "Titan", "Nova", "Blitz")
        val newPlayer = PlayerConfig(
            id = nextId,
            name = botNames[current.size % botNames.size],
            isHuman = false,
            aiDifficulty = AiDifficulty.MARKSMAN,
            colorHex = color
        )
        updateSettings { it.copy(players = it.players + newPlayer) }
    }

    fun removePlayer(playerId: Int) {
        val current = _uiState.value.settings.players
        if (current.size <= 2) return
        updateSettings { it.copy(players = it.players.filterNot { p -> p.id == playerId }) }
    }

    fun updatePlayer(playerId: Int, transform: (PlayerConfig) -> PlayerConfig) {
        updateSettings { s ->
            s.copy(players = s.players.map { if (it.id == playerId) transform(it) else it })
        }
    }

    // --- Match & Round Lifecycle ---

    fun startQuickPlay() {
        sound.playClick()
        startNewMatch(_uiState.value.settings)
    }

    fun startNewMatch(settings: MatchSettings = _uiState.value.settings) {
        sound.playClick()
        stopLoops()

        val sandbox = settings.sandboxLoadout
        val initialTanks = settings.players.map { cfg ->
            val baseTank = Tank(
                playerId = cfg.id,
                name = cfg.name,
                isHuman = cfg.isHuman,
                aiDifficulty = cfg.aiDifficulty,
                colorHex = cfg.colorHex,
                x = 100f,
                y = 400f,
                cash = WorldConfig.STARTING_CASH,
                inventory = mapOf(WeaponType.HEAVY_MISSILE to 2)
            )
            applySandboxToTank(baseTank, sandbox)
        }

        _uiState.update {
            it.copy(
                settings = settings,
                currentRound = 1,
                tanks = initialTanks,
                showWeaponSheet = false,
                showSandboxDialog = false
            )
        }
        startRound(roundNumber = 1, carryTanks = initialTanks)
    }

    // --- Sandbox / Custom Loadout Controls ---

    fun setSandboxDialogVisible(visible: Boolean) {
        sound.playClick()
        _uiState.update { it.copy(showSandboxDialog = visible) }
    }

    fun maxOutSandboxLoadout() {
        sound.playClick()
        val current = _uiState.value.settings.sandboxLoadout
        val maxed = SandboxLoadout.maxedOut(applyToHumanOnly = current.applyToHumanOnly)
        updateSandboxLoadout(maxed)
    }

    fun resetSandboxLoadout() {
        sound.playClick()
        updateSandboxLoadout(SandboxLoadout())
    }

    fun toggleSandboxHumanOnly() {
        sound.playClick()
        val current = _uiState.value.settings.sandboxLoadout
        updateSandboxLoadout(current.copy(applyToHumanOnly = !current.applyToHumanOnly))
    }

    fun updateSandboxWeaponAmmo(weapon: WeaponType, delta: Int) {
        if (weapon.isUnlimited) return
        sound.playClick()
        val current = _uiState.value.settings.sandboxLoadout
        val curQty = current.weaponAmmo[weapon] ?: 0
        val nextQty = (curQty + delta).coerceIn(0, SandboxLoadout.MAX_AMMO)
        val updated = current.copy(
            enabled = true,
            weaponAmmo = current.weaponAmmo + (weapon to nextQty)
        )
        updateSandboxLoadout(updated)
    }

    fun toggleSandboxWeaponMax(weapon: WeaponType) {
        if (weapon.isUnlimited) return
        sound.playClick()
        val current = _uiState.value.settings.sandboxLoadout
        val curQty = current.weaponAmmo[weapon] ?: 0
        val nextQty = if (curQty >= SandboxLoadout.MAX_AMMO) 0 else SandboxLoadout.MAX_AMMO
        val updated = current.copy(
            enabled = true,
            weaponAmmo = current.weaponAmmo + (weapon to nextQty)
        )
        updateSandboxLoadout(updated)
    }

    fun updateSandboxArmor(
        shield: Float? = null,
        parachutes: Int? = null,
        fuel: Float? = null,
        maxHealth: Float? = null
    ) {
        sound.playClick()
        val current = _uiState.value.settings.sandboxLoadout
        val updated = current.copy(
            enabled = true,
            startingShield = (shield ?: current.startingShield).coerceIn(0f, SandboxLoadout.MAX_SHIELD),
            startingParachutes = (parachutes ?: current.startingParachutes).coerceIn(0, SandboxLoadout.MAX_PARACHUTES),
            startingFuel = (fuel ?: current.startingFuel).coerceIn(0f, SandboxLoadout.MAX_FUEL),
            startingMaxHealth = (maxHealth ?: current.startingMaxHealth).coerceIn(100f, SandboxLoadout.MAX_HULL)
        )
        updateSandboxLoadout(updated)
    }

    private fun updateSandboxLoadout(loadout: SandboxLoadout) {
        _uiState.update { state ->
            val newSettings = state.settings.copy(sandboxLoadout = loadout)
            // If currently in battle or shop, immediately apply to matching living tanks!
            val updatedTanks = if (loadout.enabled && (state.screen == GameScreen.BATTLE || state.screen == GameScreen.SHOP)) {
                state.tanks.map { t ->
                    if (!t.alive) t else applySandboxToTank(t, loadout)
                }
            } else state.tanks
            state.copy(settings = newSettings, tanks = updatedTanks)
        }
    }

    private fun applySandboxToTank(tank: Tank, sandbox: SandboxLoadout): Tank {
        if (!sandbox.enabled) return tank
        if (sandbox.applyToHumanOnly && !tank.isHuman) return tank

        val mergedInv = tank.inventory.toMutableMap()
        for ((weapon, qty) in sandbox.weaponAmmo) {
            if (!weapon.isUnlimited) {
                mergedInv[weapon] = qty
            }
        }
        return tank.copy(
            inventory = mergedInv,
            shield = sandbox.startingShield,
            parachutes = sandbox.startingParachutes,
            fuel = sandbox.startingFuel,
            maxHealth = sandbox.startingMaxHealth,
            health = sandbox.startingMaxHealth,
            cash = maxOf(tank.cash, sandbox.startingCash)
        )
    }

    fun setFastForward(active: Boolean) {
        _uiState.update { it.copy(isFastForward = active) }
    }

    private fun resolveSkyTheme(roundNumber: Int, settings: MatchSettings, previous: SkyTheme): SkyTheme {
        if (roundNumber > 1 && !settings.switchTimeEachRound) return previous
        return when (settings.timeOfDayOption) {
            TimeOfDayOption.DAYTIME -> SkyTheme.DAYTIME
            TimeOfDayOption.MORNING -> SkyTheme.MORNING
            TimeOfDayOption.SUNSET -> SkyTheme.SUNSET
            TimeOfDayOption.NIGHT -> SkyTheme.NIGHT
            TimeOfDayOption.RANDOM -> {
                val all = SkyTheme.entries
                if (roundNumber > 1 && all.size > 1) {
                    all.filterNot { it == previous }.random()
                } else {
                    all.random()
                }
            }
        }
    }

    private fun resolveWeather(roundNumber: Int, settings: MatchSettings, previous: WeatherType): WeatherType {
        if (roundNumber > 1 && !settings.switchWeatherEachRound) return previous
        return when (settings.weatherOption) {
            WeatherOption.CLEAR -> WeatherType.CLEAR
            WeatherOption.CLOUDY -> WeatherType.CLOUDY
            WeatherOption.RAIN -> WeatherType.RAIN
            WeatherOption.SNOW -> WeatherType.SNOW
            WeatherOption.HAIL -> WeatherType.HAIL
            WeatherOption.FOG -> WeatherType.FOG
            WeatherOption.SANDSTORM -> WeatherType.SANDSTORM
            WeatherOption.THUNDERSTORM -> WeatherType.THUNDERSTORM
            WeatherOption.RANDOM -> {
                val all = WeatherType.entries
                if (roundNumber > 1 && all.size > 1) {
                    all.filterNot { it == previous }.random()
                } else {
                    all.random()
                }
            }
        }
    }

    private fun createWeatherDrops(weather: WeatherType): List<WeatherDrop> {
        val count = when (weather) {
            WeatherType.RAIN -> 85
            WeatherType.THUNDERSTORM -> 115
            WeatherType.SNOW -> 70
            WeatherType.HAIL -> 65
            WeatherType.SANDSTORM -> 95
            else -> 0
        }
        return List(count) {
            WeatherDrop(
                x = Random.nextFloat() * WorldConfig.WIDTH,
                y = Random.nextFloat() * WorldConfig.HEIGHT,
                speed = when (weather) {
                    WeatherType.SNOW -> Random.nextFloat() * 55f + 45f
                    WeatherType.HAIL -> Random.nextFloat() * 190f + 380f
                    WeatherType.SANDSTORM -> Random.nextFloat() * 80f + 40f
                    else -> Random.nextFloat() * 160f + 360f
                },
                size = when (weather) {
                    WeatherType.SNOW -> Random.nextFloat() * 2.5f + 2f
                    WeatherType.HAIL -> Random.nextFloat() * 2.5f + 2.5f
                    WeatherType.SANDSTORM -> Random.nextFloat() * 2f + 1.5f
                    else -> Random.nextFloat() * 8f + 10f
                }
            )
        }
    }

    private fun startRound(roundNumber: Int, carryTanks: List<Tank>) {
        stopLoops()
        roundKills.clear()
        roundCashEarned.clear()

        val currentState = _uiState.value
        val settings = currentState.settings
        val theme = resolveSkyTheme(roundNumber, settings, currentState.skyTheme)
        val weather = resolveWeather(roundNumber, settings, currentState.weather)
        terrain.generate(settings.terrainShape, theme)

        // Distribute tanks evenly across the battlefield with shuffled order
        val count = carryTanks.size
        val margin = 110f
        val usableWidth = WorldConfig.WIDTH - margin * 2f
        val spacing = if (count > 1) usableWidth / (count - 1) else 0f
        val slots = (0 until count).shuffled()

        val positioned = carryTanks.mapIndexed { idx, tank ->
            val slot = slots[idx]
            val jitter = Random.nextFloat() * 34f - 17f
            val x = (margin + slot * spacing + jitter).coerceIn(70f, WorldConfig.WIDTH - 70f)
            terrain.flattenPad(x.roundToInt(), halfWidth = 22)
            val y = terrain.getSurfaceY(x.roundToInt()).toFloat()
            val slope = terrain.getSlopeDegrees(x)
            val defaultAngle = if (x < WorldConfig.WIDTH * 0.5f) 52f else 128f

            val validWeapon = if (tank.ammoCount(tank.selectedWeapon) > 0) {
                tank.selectedWeapon
            } else WeaponType.STANDARD

            tank.copy(
                x = x,
                y = y,
                slopeAngleDeg = slope,
                turretAngleDeg = defaultAngle,
                power = 520.coerceAtMost(WorldConfig.MAX_POWER),
                health = tank.maxHealth,
                alive = true,
                isFalling = false,
                vy = 0f,
                parachuteDeployed = false,
                recoilOffset = 0f,
                selectedWeapon = validWeapon,
                aiLastTargetId = -1
            )
        }

        val initialWind = when (settings.windMode) {
            WindMode.OFF -> 0f
            WindMode.PER_ROUND, WindMode.SHIFTING ->
                ((Random.nextFloat() * 140f - 70f) * weather.windMultiplier).coerceIn(-95f, 95f)
        }

        val clouds = List(weather.cloudCount) {
            Cloud(
                x = Random.nextFloat() * WorldConfig.WIDTH,
                y = Random.nextFloat() * 185f + 30f,
                width = Random.nextFloat() * 130f + 95f,
                height = Random.nextFloat() * 28f + 24f,
                alpha = (Random.nextFloat() * 0.18f + 0.12f + weather.cloudAlphaBoost).coerceAtMost(0.55f),
                speedFactor = Random.nextFloat() * 0.5f + 0.5f
            )
        }
        val weatherDrops = createWeatherDrops(weather)

        val firstIdx = Random.nextInt(positioned.size)
        val firstTank = positioned[firstIdx]

        _uiState.update {
            it.copy(
                screen = GameScreen.BATTLE,
                currentRound = roundNumber,
                skyTheme = theme,
                weather = weather,
                weatherDrops = weatherDrops,
                lightningAlpha = 0f,
                wind = initialWind,
                tanks = positioned,
                activeTankIndex = firstIdx,
                turnPhase = if (firstTank.isHuman) TurnPhase.AIMING else TurnPhase.AI_THINKING,
                projectiles = emptyList(),
                particles = emptyList(),
                shockwaves = emptyList(),
                floatingTexts = emptyList(),
                clouds = clouds,
                screenShake = 0f,
                isFastForward = false,
                statusBanner = "ROUND $roundNumber • ${firstTank.name.uppercase()}'S TURN",
                terrainRevision = it.terrainRevision + 1,
                showWeaponSheet = false
            )
        }

        startGameLoop()
        if (!firstTank.isHuman) {
            scheduleAiTurn()
        }
    }

    // --- Player Controls ---

    fun adjustAngle(deltaDeg: Float) {
        val state = _uiState.value
        val active = state.activeTank ?: return
        if (state.turnPhase != TurnPhase.AIMING || !active.isHuman) return
        val newAngle = (active.turretAngleDeg + deltaDeg).coerceIn(0f, 180f)
        updateActiveTank { it.copy(turretAngleDeg = newAngle) }
    }

    fun setAngle(angleDeg: Float) {
        val state = _uiState.value
        val active = state.activeTank ?: return
        if (state.turnPhase != TurnPhase.AIMING || !active.isHuman) return
        updateActiveTank { it.copy(turretAngleDeg = angleDeg.coerceIn(0f, 180f)) }
    }

    fun adjustPower(delta: Int) {
        val state = _uiState.value
        val active = state.activeTank ?: return
        if (state.turnPhase != TurnPhase.AIMING || !active.isHuman) return
        val newPow = (active.power + delta).coerceIn(50, active.maxAllowedPower)
        updateActiveTank { it.copy(power = newPow) }
    }

    fun setPower(power: Int) {
        val state = _uiState.value
        val active = state.activeTank ?: return
        if (state.turnPhase != TurnPhase.AIMING || !active.isHuman) return
        updateActiveTank { it.copy(power = power.coerceIn(50, it.maxAllowedPower)) }
    }

    /** Direct touch-and-drag aiming from anywhere on the canvas. */
    fun aimTowardWorldPoint(worldX: Float, worldY: Float) {
        val state = _uiState.value
        val active = state.activeTank ?: return
        if (state.turnPhase != TurnPhase.AIMING || !active.isHuman) return

        val pivotX = active.x
        val pivotY = active.y - WorldConfig.TANK_HEIGHT * 0.65f
        val dx = worldX - pivotX
        val dy = pivotY - worldY // positive upward
        val angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat().coerceIn(0f, 180f)
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        val mappedPower = ((dist / 360f) * WorldConfig.MAX_POWER).roundToInt()
            .coerceIn(80, active.maxAllowedPower)

        updateActiveTank { it.copy(turretAngleDeg = angleDeg, power = mappedPower) }
    }

    fun setWeaponSheetVisible(visible: Boolean) {
        sound.playClick()
        _uiState.update { it.copy(showWeaponSheet = visible) }
    }

    fun selectWeapon(weapon: WeaponType) {
        val state = _uiState.value
        val active = state.activeTank ?: return
        if (state.turnPhase != TurnPhase.AIMING || !active.isHuman) return
        if (active.ammoCount(weapon) <= 0) return
        sound.playClick()
        updateActiveTank { it.copy(selectedWeapon = weapon) }
        _uiState.update { it.copy(showWeaponSheet = false) }
    }

    fun moveActiveTank(direction: Int) {
        val state = _uiState.value
        val active = state.activeTank ?: return
        if (state.turnPhase != TurnPhase.AIMING || !active.isHuman || active.fuel <= 0f) return

        val stepX = direction * 6f
        val newX = (active.x + stepX).coerceIn(36f, WorldConfig.WIDTH - 36f)
        val currentY = active.y
        val targetY = terrain.getSurfaceY(newX.roundToInt()).toFloat()
        // Prevent climbing sheer vertical cliffs
        if (currentY - targetY > 14f) return

        updateActiveTank {
            it.copy(
                x = newX,
                y = targetY,
                slopeAngleDeg = terrain.getSlopeDegrees(newX),
                fuel = (it.fuel - 2f).coerceAtLeast(0f)
            )
        }
    }

    fun fireActiveWeapon() {
        val state = _uiState.value
        val active = state.activeTank ?: return
        if (state.turnPhase != TurnPhase.AIMING && state.turnPhase != TurnPhase.AI_THINKING) return
        if (!active.alive) return

        val weapon = if (active.ammoCount(active.selectedWeapon) > 0) {
            active.selectedWeapon
        } else WeaponType.STANDARD

        val firingTank = active.copy(selectedWeapon = weapon)
        val shot = PhysicsEngine.createShot(firingTank)

        // Deduct ammo if limited
        val updatedInventory = if (weapon.isUnlimited) {
            active.inventory
        } else {
            val rem = ((active.inventory[weapon] ?: 0) - 1).coerceAtLeast(0)
            active.inventory + (weapon to rem)
        }
        val nextSelected = if (!weapon.isUnlimited && (updatedInventory[weapon] ?: 0) <= 0) {
            WeaponType.STANDARD
        } else weapon

        val (mx, my) = PhysicsEngine.getMuzzlePosition(firingTank)
        val muzzleFlash = List(8) {
            Particle(
                x = mx, y = my,
                vx = shot.vx * 0.18f + Random.nextFloat() * 40f - 20f,
                vy = shot.vy * 0.18f + Random.nextFloat() * 40f - 20f,
                size = Random.nextFloat() * 4.5f + 3f,
                colorHex = 0xFFFDE047,
                life = 0.22f, maxLife = 0.22f, kind = ParticleKind.FIRE
            )
        }

        sound.playFire(isHeavy = weapon == WeaponType.BABY_NUKE || weapon == WeaponType.HEAVY_MISSILE)

        _uiState.update { st ->
            val updatedTanks = st.tanks.mapIndexed { i, t ->
                if (i == st.activeTankIndex) {
                    t.copy(
                        inventory = updatedInventory,
                        selectedWeapon = nextSelected,
                        recoilOffset = 6f
                    )
                } else t
            }
            st.copy(
                tanks = updatedTanks,
                turnPhase = TurnPhase.PROJECTILE_FLIGHT,
                projectiles = listOf(shot),
                particles = st.particles + muzzleFlash,
                showWeaponSheet = false,
                statusBanner = "${active.name.uppercase()} FIRED ${weapon.shortName}!"
            )
        }
    }

    // --- 60 FPS Simulation Loop ---

    private fun startGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            var lastTimeNs = System.nanoTime()
            while (isActive) {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTimeNs) / 1_000_000_000f).coerceIn(0.004f, 0.033f)
                lastTimeNs = nowNs
                val steps = if (_uiState.value.isFastForward) 2 else 1
                repeat(steps) {
                    stepSimulation(dt)
                }
                delay(16L)
            }
        }
    }

    private fun stepSimulation(dt: Float) {
        val state = _uiState.value
        if (state.screen != GameScreen.BATTLE) return

        val gravity = state.settings.gravityMode.gravity

        // 1. Animate clouds & weather precipitation driven by wind
        val updatedClouds = state.clouds.map { c ->
            var nx = c.x + (state.wind * 0.35f + 8f) * c.speedFactor * dt
            if (nx > WorldConfig.WIDTH + c.width) nx = -c.width
            if (nx < -c.width) nx = WorldConfig.WIDTH + c.width
            c.copy(x = nx)
        }

        val updatedDrops = if (state.weatherDrops.isEmpty()) state.weatherDrops else {
            val windDrift = when (state.weather) {
                WeatherType.SANDSTORM -> (if (state.wind >= 0) 260f else -260f) + state.wind * 2.2f
                WeatherType.SNOW -> state.wind * 0.9f
                else -> state.wind * 1.4f
            }
            state.weatherDrops.map { d ->
                var nx = d.x + windDrift * dt
                var ny = d.y + d.speed * dt
                if (ny > WorldConfig.HEIGHT) {
                    ny = -8f
                    nx = Random.nextFloat() * WorldConfig.WIDTH
                }
                if (nx > WorldConfig.WIDTH) nx -= WorldConfig.WIDTH
                if (nx < 0f) nx += WorldConfig.WIDTH
                d.copy(x = nx, y = ny)
            }
        }

        val nextLightning = if (state.weather == WeatherType.THUNDERSTORM) {
            if (state.lightningAlpha > 0.02f) {
                (state.lightningAlpha - dt * 2.8f).coerceAtLeast(0f)
            } else if (Random.nextFloat() < 0.0035f) {
                0.55f
            } else 0f
        } else 0f

        // 2. Decay barrel recoil, particles, shockwaves, floating texts, screen shake
        var tanks = state.tanks.map { t ->
            if (t.recoilOffset > 0.05f) t.copy(recoilOffset = (t.recoilOffset - dt * 28f).coerceAtLeast(0f)) else t
        }

        val nextParticles = state.particles.mapNotNull { p ->
            val newLife = p.life - dt
            if (newLife <= 0f) null
            else {
                val pGrav = when (p.kind) {
                    ParticleKind.DEBRIS -> gravity * 0.9f
                    ParticleKind.SMOKE -> -28f
                    else -> gravity * 0.2f
                }
                p.copy(
                    x = p.x + p.vx * dt,
                    y = p.y + p.vy * dt,
                    vx = p.vx * 0.97f + if (p.kind == ParticleKind.SMOKE) state.wind * 0.15f * dt else 0f,
                    vy = p.vy + pGrav * dt,
                    life = newLife
                )
            }
        }.toMutableList()

        val nextShockwaves = state.shockwaves.mapNotNull { sw ->
            val np = sw.progress + dt * 2.6f
            if (np >= 1f) null else sw.copy(progress = np)
        }.toMutableList()

        val nextFloatingTexts = state.floatingTexts.mapNotNull { ft ->
            val nl = ft.life - dt
            if (nl <= 0f) null else ft.copy(y = ft.y - 28f * dt, life = nl)
        }.toMutableList()

        var screenShake = (state.screenShake - dt * 26f).coerceAtLeast(0f)
        var terrainRev = state.terrainRevision
        var projectiles = state.projectiles
        var turnPhase = state.turnPhase

        // 3. Step projectiles if in flight
        if (turnPhase == TurnPhase.PROJECTILE_FLIGHT) {
            val stepRes = PhysicsEngine.stepProjectiles(
                projectiles = projectiles,
                tanks = tanks,
                terrain = terrain,
                wind = state.wind,
                gravity = gravity,
                wallMode = state.settings.wallMode,
                dt = dt
            )
            projectiles = stepRes.activeProjectiles
            nextParticles.addAll(stepRes.spawnedParticles)

            for (impact in stepRes.impacts) {
                val (afterImpactTanks, dmgEvents) = PhysicsEngine.applyImpact(impact, tanks, terrain)
                tanks = afterImpactTanks
                terrainRev++

                val (expParticles, sw) = PhysicsEngine.createExplosionEffects(impact.x, impact.y, impact.weapon)
                nextParticles.addAll(expParticles)
                if (sw != null) nextShockwaves.add(sw)

                val isNuke = impact.weapon == WeaponType.BABY_NUKE
                screenShake = maxOf(
                    screenShake,
                    when (impact.weapon) {
                        WeaponType.BABY_NUKE -> 18f
                        WeaponType.HEAVY_MISSILE, WeaponType.BUNKER_BUSTER -> 9f
                        WeaponType.DIRT_BOMB -> 4f
                        else -> 5.5f
                    }
                )
                sound.playExplosion(isNuke = isNuke)

                for (dmg in dmgEvents) {
                    val color = when {
                        dmg.killed -> 0xFFEF4444
                        dmg.shieldAbsorbed > 0f && dmg.hullDamage < 1f -> 0xFF38BDF8
                        else -> 0xFFFACC15
                    }
                    nextFloatingTexts.add(FloatingText(dmg.x, dmg.y, dmg.label, color))

                    if (dmg.attackerId != -1 && dmg.attackerId != dmg.targetId) {
                        val hitCash = (dmg.hullDamage * 6f).roundToInt() + if (dmg.killed) 450 else 0
                        val hitScore = (dmg.hullDamage * 2f).roundToInt() + if (dmg.killed) 250 else 0
                        roundCashEarned[dmg.attackerId] = (roundCashEarned[dmg.attackerId] ?: 0) + hitCash
                        if (dmg.killed) {
                            roundKills[dmg.attackerId] = (roundKills[dmg.attackerId] ?: 0) + 1
                        }
                        tanks = tanks.map { t ->
                            if (t.playerId == dmg.attackerId) {
                                t.copy(
                                    cash = t.cash + hitCash,
                                    score = t.score + hitScore,
                                    kills = t.kills + if (dmg.killed) 1 else 0
                                )
                            } else t
                        }
                    }

                    if (dmg.killed) {
                        val (deathP, deathSw) = PhysicsEngine.createExplosionEffects(dmg.x, dmg.y + 16f, WeaponType.HEAVY_MISSILE)
                        nextParticles.addAll(deathP)
                        if (deathSw != null) nextShockwaves.add(deathSw)
                    }
                }
            }

            if (projectiles.isEmpty()) {
                turnPhase = TurnPhase.SETTLING_TERRAIN
            }
        }

        // 4. Step cascading falling dirt & falling tanks
        if (turnPhase == TurnPhase.SETTLING_TERRAIN) {
            val dirtMoved = terrain.settleStep(maxPixelsPerStep = 6)
            if (dirtMoved) terrainRev++

            val fallRes = PhysicsEngine.stepTankFalling(tanks, terrain, gravity, dt)
            tanks = fallRes.updatedTanks
            for (dmg in fallRes.fallDamages) {
                nextFloatingTexts.add(FloatingText(dmg.x, dmg.y, dmg.label, 0xFFFB7185))
                if (dmg.killed) {
                    sound.playExplosion(false)
                    val (dp, dsw) = PhysicsEngine.createExplosionEffects(dmg.x, dmg.y + 16f, WeaponType.STANDARD)
                    nextParticles.addAll(dp)
                    if (dsw != null) nextShockwaves.add(dsw)
                }
            }

            if (!dirtMoved && !fallRes.anyFalling && nextShockwaves.isEmpty()) {
                val aliveTanks = tanks.filter { it.alive }
                if (aliveTanks.size <= 1) {
                    turnPhase = TurnPhase.ROUND_ENDING
                    _uiState.update {
                        it.copy(
                            tanks = tanks,
                            projectiles = projectiles,
                            particles = nextParticles,
                            shockwaves = nextShockwaves,
                            floatingTexts = nextFloatingTexts,
                            clouds = updatedClouds,
                            weatherDrops = updatedDrops,
                            lightningAlpha = nextLightning,
                            screenShake = screenShake,
                            terrainRevision = terrainRev,
                            turnPhase = turnPhase,
                            statusBanner = if (aliveTanks.size == 1) {
                                "${aliveTanks.first().name.uppercase()} WINS ROUND ${it.currentRound}!"
                            } else {
                                "MUTUAL DESTRUCTION!"
                            }
                        )
                    }
                    viewModelScope.launch {
                        delay(if (_uiState.value.isFastForward) 650L else 1400L)
                        finishRound()
                    }
                    return
                } else {
                    val nextIdx = findNextAliveIndex(tanks, state.activeTankIndex)
                    val nextTank = tanks[nextIdx]
                    val nextWind = if (state.settings.windMode == WindMode.SHIFTING) {
                        (state.wind + (Random.nextFloat() * 44f - 22f) * state.weather.windMultiplier).coerceIn(-95f, 95f)
                    } else state.wind

                    val nextPhase = if (nextTank.isHuman) TurnPhase.AIMING else TurnPhase.AI_THINKING
                    _uiState.update {
                        it.copy(
                            tanks = tanks,
                            activeTankIndex = nextIdx,
                            wind = nextWind,
                            projectiles = emptyList(),
                            particles = nextParticles,
                            shockwaves = nextShockwaves,
                            floatingTexts = nextFloatingTexts,
                            clouds = updatedClouds,
                            weatherDrops = updatedDrops,
                            lightningAlpha = nextLightning,
                            screenShake = screenShake,
                            terrainRevision = terrainRev,
                            turnPhase = nextPhase,
                            statusBanner = "${nextTank.name.uppercase()}'S TURN"
                        )
                    }
                    if (!nextTank.isHuman) {
                        scheduleAiTurn()
                    }
                    return
                }
            }
        }

        _uiState.update {
            it.copy(
                tanks = tanks,
                projectiles = projectiles,
                particles = nextParticles,
                shockwaves = nextShockwaves,
                floatingTexts = nextFloatingTexts,
                clouds = updatedClouds,
                weatherDrops = updatedDrops,
                lightningAlpha = nextLightning,
                screenShake = screenShake,
                terrainRevision = terrainRev,
                turnPhase = turnPhase
            )
        }
    }

    private fun scheduleAiTurn() {
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            delay(if (_uiState.value.isFastForward) 260L else 620L)
            val state = _uiState.value
            val shooter = state.activeTank ?: return@launch
            if (state.screen != GameScreen.BATTLE || state.turnPhase != TurnPhase.AI_THINKING) return@launch

            val decision = AiController.chooseShot(
                shooter = shooter,
                tanks = state.tanks,
                terrain = terrain,
                wind = state.wind,
                gravity = state.settings.gravityMode.gravity,
                wallMode = state.settings.wallMode
            )

            val startAngle = shooter.turretAngleDeg
            val steps = 12
            for (s in 1..steps) {
                val frac = s.toFloat() / steps
                val interp = startAngle + (decision.angleDeg - startAngle) * frac
                updateActiveTank {
                    it.copy(
                        turretAngleDeg = interp,
                        power = decision.power,
                        selectedWeapon = decision.weapon,
                        aiLastTargetId = decision.targetId
                    )
                }
                delay(if (_uiState.value.isFastForward) 12L else 28L)
            }
            delay(if (_uiState.value.isFastForward) 70L else 180L)
            fireActiveWeapon()
        }
    }

    private fun finishRound() {
        stopLoops()
        val state = _uiState.value
        val aliveTanks = state.tanks.filter { it.alive }
        val winnerId = if (aliveTanks.size == 1) aliveTanks.first().playerId else -1

        val rewardedTanks = state.tanks.map { t ->
            val survived = t.alive
            val winBonus = if (t.playerId == winnerId) 650 else 0
            val consolation = 200
            val totalBonus = winBonus + consolation
            roundCashEarned[t.playerId] = (roundCashEarned[t.playerId] ?: 0) + totalBonus
            t.copy(
                cash = t.cash + totalBonus,
                wins = t.wins + if (t.playerId == winnerId) 1 else 0,
                score = t.score + if (t.playerId == winnerId) 500 else 0
            )
        }

        val stats = rewardedTanks.map { t ->
            RoundStatEntry(
                playerId = t.playerId,
                name = t.name,
                colorHex = t.colorHex,
                survived = t.alive,
                killsThisRound = roundKills[t.playerId] ?: 0,
                cashEarned = roundCashEarned[t.playerId] ?: 0,
                totalScore = t.score,
                totalWins = t.wins
            )
        }.sortedByDescending { it.totalScore }

        val isFinalRound = state.currentRound >= state.settings.totalRounds
        _uiState.update {
            it.copy(
                tanks = rewardedTanks,
                roundStats = stats,
                screen = if (isFinalRound) GameScreen.MATCH_OVER else GameScreen.ROUND_SUMMARY
            )
        }
    }

    // --- Between-Round Shop ---

    fun proceedFromRoundSummary() {
        sound.playClick()
        val state = _uiState.value
        // AI players shop automatically right away
        val afterAiShop = state.tanks.map { t ->
            if (t.isHuman) t else AiController.performAiShopping(t)
        }
        val firstHumanIdx = afterAiShop.indexOfFirst { it.isHuman }
        if (firstHumanIdx == -1) {
            // All-AI spectator match
            startRound(state.currentRound + 1, afterAiShop)
        } else {
            _uiState.update {
                it.copy(
                    tanks = afterAiShop,
                    shopPlayerIndex = firstHumanIdx,
                    screen = GameScreen.SHOP
                )
            }
        }
    }

    fun buyWeapon(weapon: WeaponType) {
        val state = _uiState.value
        val idx = state.shopPlayerIndex
        val tank = state.tanks.getOrNull(idx) ?: return
        if (weapon.isUnlimited || tank.cash < weapon.price) return
        sound.playClick()

        val updated = tank.copy(
            cash = tank.cash - weapon.price,
            inventory = tank.inventory + (weapon to ((tank.inventory[weapon] ?: 0) + weapon.packSize))
        )
        _uiState.update { st ->
            st.copy(tanks = st.tanks.mapIndexed { i, t -> if (i == idx) updated else t })
        }
    }

    fun buyDefense(item: DefenseItem) {
        val state = _uiState.value
        val idx = state.shopPlayerIndex
        val tank = state.tanks.getOrNull(idx) ?: return
        if (tank.cash < item.price) return
        sound.playClick()

        val updated = when (item) {
            DefenseItem.SHIELD -> tank.copy(
                cash = tank.cash - item.price,
                shield = (tank.shield + 60f).coerceAtMost(150f)
            )
            DefenseItem.PARACHUTE -> tank.copy(
                cash = tank.cash - item.price,
                parachutes = tank.parachutes + 1
            )
            DefenseItem.REPAIR_KIT -> tank.copy(
                cash = tank.cash - item.price,
                maxHealth = (tank.maxHealth + 15f).coerceAtMost(160f)
            )
            DefenseItem.FUEL_CELLS -> tank.copy(
                cash = tank.cash - item.price,
                fuel = (tank.fuel + 40f).coerceAtMost(160f)
            )
        }

        _uiState.update { st ->
            st.copy(tanks = st.tanks.mapIndexed { i, t -> if (i == idx) updated else t })
        }
    }

    fun finishCurrentPlayerShopping() {
        sound.playClick()
        val state = _uiState.value
        val nextHumanIdx = state.tanks.withIndex()
            .firstOrNull { (i, t) -> i > state.shopPlayerIndex && t.isHuman }?.index

        if (nextHumanIdx != null) {
            _uiState.update { it.copy(shopPlayerIndex = nextHumanIdx) }
        } else {
            startRound(state.currentRound + 1, state.tanks)
        }
    }

    // --- Helpers ---

    private fun findNextAliveIndex(tanks: List<Tank>, currentIndex: Int): Int {
        for (offset in 1..tanks.size) {
            val idx = (currentIndex + offset) % tanks.size
            if (tanks[idx].alive) return idx
        }
        return currentIndex
    }

    private fun updateActiveTank(transform: (Tank) -> Tank) {
        _uiState.update { st ->
            st.copy(
                tanks = st.tanks.mapIndexed { i, t ->
                    if (i == st.activeTankIndex) transform(t) else t
                }
            )
        }
    }

    private fun stopLoops() {
        gameLoopJob?.cancel()
        aiJob?.cancel()
    }

    override fun onCleared() {
        super.onCleared()
        stopLoops()
        sound.release()
    }
}
