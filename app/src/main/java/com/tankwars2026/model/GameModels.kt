package com.tankwars2026.model

/**
 * Core logical battlefield dimensions mapped onto the unobstructed battlefield viewport.
 */
object WorldConfig {
    const val WIDTH = 1280
    const val HEIGHT = 720
    const val TANK_WIDTH = 34f
    const val TANK_HEIGHT = 18f
    const val BARREL_LENGTH = 24f
    const val MAX_POWER = 1000
    const val STARTING_CASH = 1500
}

enum class WeaponType(
    val displayName: String,
    val shortName: String,
    val description: String,
    val price: Int,
    val packSize: Int,
    val blastRadius: Float,
    val maxDamage: Float,
    val speedScale: Float = 1.0f,
    val isUnlimited: Boolean = false,
    val accentColorHex: Long
) {
    STANDARD(
        displayName = "Standard Shell",
        shortName = "SHELL",
        description = "Reliable tactical artillery round. Unlimited supply.",
        price = 0,
        packSize = 0,
        blastRadius = 34f,
        maxDamage = 36f,
        isUnlimited = true,
        accentColorHex = 0xFF38BDF8
    ),
    HEAVY_MISSILE(
        displayName = "Heavy Missile",
        shortName = "HEAVY",
        description = "High-explosive warhead with wider crater & blast.",
        price = 400,
        packSize = 3,
        blastRadius = 56f,
        maxDamage = 58f,
        accentColorHex = 0xFFF59E0B
    ),
    MIRV(
        displayName = "MIRV Cluster",
        shortName = "MIRV",
        description = "Splits at apex into 5 sub-munitions blanketing the target zone.",
        price = 750,
        packSize = 2,
        blastRadius = 30f,
        maxDamage = 32f,
        accentColorHex = 0xFFA855F7
    ),
    ROLLER(
        displayName = "Valley Roller",
        shortName = "ROLLER",
        description = "Rolls downhill along terrain slopes before detonating.",
        price = 450,
        packSize = 3,
        blastRadius = 46f,
        maxDamage = 50f,
        accentColorHex = 0xFF22C55E
    ),
    DIGGER(
        displayName = "Mole Digger",
        shortName = "DIGGER",
        description = "Burrows underground through rock before exploding beneath cover.",
        price = 500,
        packSize = 3,
        blastRadius = 48f,
        maxDamage = 52f,
        accentColorHex = 0xFFEAB308
    ),
    DIRT_BOMB(
        displayName = "Dirt Bomb",
        shortName = "DIRT",
        description = "Deploys a massive mound of earth to bury enemies or build cover.",
        price = 350,
        packSize = 3,
        blastRadius = 54f,
        maxDamage = 0f,
        accentColorHex = 0xFFD97706
    ),
    NAPALM(
        displayName = "Napalm Strike",
        shortName = "NAPALM",
        description = "Releases burning incendiary droplets that flow downhill.",
        price = 650,
        packSize = 2,
        blastRadius = 26f,
        maxDamage = 26f,
        accentColorHex = 0xFFFB923C
    ),
    RAILGUN(
        displayName = "Railgun Slug",
        shortName = "RAIL",
        description = "Hypersonic wind-immune precision kinetic penetrator.",
        price = 800,
        packSize = 2,
        blastRadius = 32f,
        maxDamage = 64f,
        speedScale = 1.65f,
        accentColorHex = 0xFF06B6D4
    ),
    // --- 5 New Creative & Balanced Weapons ---
    PLASMA_SKIPPER(
        displayName = "Plasma Skipper",
        shortName = "SKIP",
        description = "Skips off terrain up to 2 times like a stone to bank into valleys.",
        price = 550,
        packSize = 3,
        blastRadius = 44f,
        maxDamage = 48f,
        accentColorHex = 0xFFEC4899
    ),
    EMP_PULSE(
        displayName = "EMP Disruptor",
        shortName = "EMP",
        description = "Wide electromagnetic blast that shreds Energy Shields (3x shield dmg).",
        price = 600,
        packSize = 2,
        blastRadius = 74f,
        maxDamage = 24f,
        accentColorHex = 0xFF22D3EE
    ),
    CRYO_SHELL(
        displayName = "Frost Mortar",
        shortName = "CRYO",
        description = "Cryogenic shell that blasts targets and freezes a crust of ice over craters.",
        price = 500,
        packSize = 3,
        blastRadius = 52f,
        maxDamage = 42f,
        accentColorHex = 0xFF93C5FD
    ),
    BUNKER_BUSTER(
        displayName = "Bunker Buster",
        shortName = "BUSTER",
        description = "Punches a deep vertical shaft into hills before detonating underground.",
        price = 700,
        packSize = 2,
        blastRadius = 58f,
        maxDamage = 62f,
        accentColorHex = 0xFFF43F5E
    ),
    METEOR_SHOWER(
        displayName = "Meteor Beacon",
        shortName = "METEOR",
        description = "Marks impact zone and calls down 4 orbital meteors from the sky.",
        price = 950,
        packSize = 2,
        blastRadius = 36f,
        maxDamage = 34f,
        accentColorHex = 0xFFFB7185
    ),
    BABY_NUKE(
        displayName = "Tactical Nuke",
        shortName = "NUKE",
        description = "Devastating thermobaric blast with massive shockwave & crater.",
        price = 1400,
        packSize = 1,
        blastRadius = 96f,
        maxDamage = 92f,
        accentColorHex = 0xFFEF4444
    )
}

enum class DefenseItem(
    val displayName: String,
    val description: String,
    val price: Int,
    val accentColorHex: Long
) {
    SHIELD(
        displayName = "Energy Shield",
        description = "Adds +60 shield barrier that absorbs incoming blast damage.",
        price = 600,
        accentColorHex = 0xFF38BDF8
    ),
    PARACHUTE(
        displayName = "Auto-Parachute",
        description = "Deploys automatically when falling to prevent impact damage.",
        price = 300,
        accentColorHex = 0xFF34D399
    ),
    REPAIR_KIT(
        displayName = "Nano Repair",
        description = "Upgrades +15 max hull integrity and restores full armor.",
        price = 450,
        accentColorHex = 0xFF4ADE80
    ),
    FUEL_CELLS(
        displayName = "Fuel Cells (+40)",
        description = "Allows driving left or right along slopes to reposition.",
        price = 250,
        accentColorHex = 0xFFFBBF24
    )
}

enum class AiDifficulty(val label: String, val angleJitter: Float, val powerJitter: Float) {
    ROOKIE("Rookie AI", 10.5f, 115f),
    MARKSMAN("Marksman AI", 5.2f, 60f),
    TACTICIAN("Tactician AI", 2.4f, 28f),
    ACE("Cyborg Ace", 0.9f, 11f)
}

enum class TerrainShape(val label: String) {
    RANDOM("Random"),
    ROLLING_HILLS("Rolling Hills"),
    ALPINE_PEAKS("Alpine Peaks"),
    CANYON_VALLEY("Canyon Valley"),
    DESERT_DUNES("Desert Dunes")
}

enum class TimeOfDayOption(val label: String) {
    RANDOM("Random"),
    DAYTIME("Daytime"),
    MORNING("Morning"),
    SUNSET("Sunset"),
    NIGHT("Night")
}

enum class SkyTheme(
    val label: String,
    val skyTop: Long,
    val skyMid: Long,
    val skyHorizon: Long,
    val mountainFar: Long,
    val mountainNear: Long,
    val topCrustArgb: Int,
    val subSoilArgb: Int,
    val rockLayerArgb: Int,
    val bedrockArgb: Int,
    val isNight: Boolean = false
) {
    DAYTIME(
        label = "Daytime",
        skyTop = 0xFF1D6FA5,
        skyMid = 0xFF4CA1D8,
        skyHorizon = 0xFFA7D8F0,
        mountainFar = 0xFF537B9C,
        mountainNear = 0xFF375975,
        topCrustArgb = 0xFF4D9453.toInt(),
        subSoilArgb = 0xFF7B5B3E.toInt(),
        rockLayerArgb = 0xFF57535A.toInt(),
        bedrockArgb = 0xFF2E323D.toInt()
    ),
    MORNING(
        label = "Morning",
        skyTop = 0xFF1B3B6F,
        skyMid = 0xFF4A6FA5,
        skyHorizon = 0xFFE8A87C,
        mountainFar = 0xFF3B4D6B,
        mountainNear = 0xFF26334A,
        topCrustArgb = 0xFF588B5D.toInt(),
        subSoilArgb = 0xFF6B5340.toInt(),
        rockLayerArgb = 0xFF47434A.toInt(),
        bedrockArgb = 0xFF252831.toInt()
    ),
    SUNSET(
        label = "Sunset",
        skyTop = 0xFF1B1026,
        skyMid = 0xFF7C3242,
        skyHorizon = 0xFFEA8449,
        mountainFar = 0xFF4A2530,
        mountainNear = 0xFF301A22,
        topCrustArgb = 0xFFC88A4B.toInt(),
        subSoilArgb = 0xFF9E5D35.toInt(),
        rockLayerArgb = 0xFF6D3B28.toInt(),
        bedrockArgb = 0xFF3A201A.toInt()
    ),
    NIGHT(
        label = "Night",
        skyTop = 0xFF04070F,
        skyMid = 0xFF0B1426,
        skyHorizon = 0xFF172A46,
        mountainFar = 0xFF0F1D33,
        mountainNear = 0xFF0A1220,
        topCrustArgb = 0xFF2F5E4E.toInt(),
        subSoilArgb = 0xFF283A3B.toInt(),
        rockLayerArgb = 0xFF1D2832.toInt(),
        bedrockArgb = 0xFF111822.toInt(),
        isNight = true
    )
}

enum class WeatherOption(val label: String) {
    RANDOM("Random"),
    CLEAR("Clear"),
    CLOUDY("Cloudy"),
    RAIN("Rain"),
    SNOW("Snow"),
    HAIL("Hail"),
    FOG("Fog"),
    SANDSTORM("Sandstorm"),
    THUNDERSTORM("Storm")
}

enum class WeatherType(
    val label: String,
    val windMultiplier: Float = 1.0f,
    val cloudCount: Int = 6,
    val cloudAlphaBoost: Float = 0f
) {
    CLEAR("Clear", windMultiplier = 1.0f, cloudCount = 4),
    CLOUDY("Cloudy", windMultiplier = 1.05f, cloudCount = 10, cloudAlphaBoost = 0.14f),
    RAIN("Rain", windMultiplier = 1.15f, cloudCount = 10, cloudAlphaBoost = 0.16f),
    SNOW("Snow", windMultiplier = 0.90f, cloudCount = 9, cloudAlphaBoost = 0.15f),
    HAIL("Hail", windMultiplier = 1.25f, cloudCount = 10, cloudAlphaBoost = 0.18f),
    FOG("Fog", windMultiplier = 0.70f, cloudCount = 7, cloudAlphaBoost = 0.12f),
    SANDSTORM("Sandstorm", windMultiplier = 1.35f, cloudCount = 6, cloudAlphaBoost = 0.08f),
    THUNDERSTORM("Storm", windMultiplier = 1.30f, cloudCount = 12, cloudAlphaBoost = 0.20f)
}

enum class WindMode(val label: String) {
    OFF("No Wind"),
    PER_ROUND("Constant / Round"),
    SHIFTING("Shifting / Turn")
}

enum class WallMode(val label: String) {
    OPEN("Open Sky"),
    BOUNCE("Rubber Walls"),
    WRAP("Wrap Around")
}

enum class GravityMode(val label: String, val gravity: Float) {
    EARTH("Earth (1.0g)", 320f),
    MOON("Lunar (0.45g)", 145f),
    HEAVY("Heavy (1.5g)", 480f)
}

val PLAYER_COLORS = listOf(
    0xFF38BDF8L, // Cyan
    0xFFF43F5EL, // Crimson
    0xFF22C55EL, // Emerald
    0xFFF59E0BL, // Amber
    0xFFA855F7L, // Violet
    0xFFFB7185L  // Coral
)

data class PlayerConfig(
    val id: Int,
    val name: String,
    val isHuman: Boolean,
    val aiDifficulty: AiDifficulty = AiDifficulty.MARKSMAN,
    val colorHex: Long
)

data class SandboxLoadout(
    val enabled: Boolean = false,
    val applyToHumanOnly: Boolean = true,
    val weaponAmmo: Map<WeaponType, Int> = emptyMap(),
    val startingShield: Float = 0f,
    val startingParachutes: Int = 0,
    val startingFuel: Float = 0f,
    val startingMaxHealth: Float = 100f,
    val startingCash: Int = WorldConfig.STARTING_CASH
) {
    companion object {
        const val MAX_AMMO = 99
        const val MAX_SHIELD = 150f
        const val MAX_PARACHUTES = 10
        const val MAX_FUEL = 160f
        const val MAX_HULL = 160f

        fun maxedOut(applyToHumanOnly: Boolean = true): SandboxLoadout = SandboxLoadout(
            enabled = true,
            applyToHumanOnly = applyToHumanOnly,
            weaponAmmo = WeaponType.entries
                .filterNot { it.isUnlimited }
                .associateWith { MAX_AMMO },
            startingShield = MAX_SHIELD,
            startingParachutes = MAX_PARACHUTES,
            startingFuel = MAX_FUEL,
            startingMaxHealth = MAX_HULL,
            startingCash = 99999
        )
    }
}

data class MatchSettings(
    val players: List<PlayerConfig> = listOf(
        PlayerConfig(0, "Commander", isHuman = true, colorHex = PLAYER_COLORS[0]),
        PlayerConfig(1, "Valkyrie", isHuman = false, aiDifficulty = AiDifficulty.MARKSMAN, colorHex = PLAYER_COLORS[1]),
        PlayerConfig(2, "Ironclad", isHuman = false, aiDifficulty = AiDifficulty.TACTICIAN, colorHex = PLAYER_COLORS[2])
    ),
    val totalRounds: Int = 5,
    val terrainShape: TerrainShape = TerrainShape.RANDOM,
    val timeOfDayOption: TimeOfDayOption = TimeOfDayOption.DAYTIME,
    val switchTimeEachRound: Boolean = true,
    val weatherOption: WeatherOption = WeatherOption.RANDOM,
    val switchWeatherEachRound: Boolean = true,
    val windMode: WindMode = WindMode.SHIFTING,
    val wallMode: WallMode = WallMode.OPEN,
    val gravityMode: GravityMode = GravityMode.EARTH,
    val sandboxLoadout: SandboxLoadout = SandboxLoadout()
)

data class Tank(
    val playerId: Int,
    val name: String,
    val isHuman: Boolean,
    val aiDifficulty: AiDifficulty,
    val colorHex: Long,
    val x: Float,
    val y: Float,
    val slopeAngleDeg: Float = 0f,
    val turretAngleDeg: Float = 45f, // 0 = right, 90 = up, 180 = left
    val power: Int = 500,
    val health: Float = 100f,
    val maxHealth: Float = 100f,
    val shield: Float = 0f,
    val parachutes: Int = 0,
    val fuel: Float = 0f,
    val cash: Int = WorldConfig.STARTING_CASH,
    val score: Int = 0,
    val wins: Int = 0,
    val kills: Int = 0,
    val selectedWeapon: WeaponType = WeaponType.STANDARD,
    val inventory: Map<WeaponType, Int> = emptyMap(),
    val alive: Boolean = true,
    val isFalling: Boolean = false,
    val fallStartY: Float = 0f,
    val vy: Float = 0f,
    val parachuteDeployed: Boolean = false,
    val recoilOffset: Float = 0f,
    val aiLastTargetId: Int = -1,
    val aiLastMissDx: Float = 0f
) {
    /** Classic Tank Wars rule: damaged tanks have reduced maximum firing power. */
    val maxAllowedPower: Int
        get() = ((health / maxHealth).coerceIn(0.25f, 1f) * WorldConfig.MAX_POWER).toInt()
            .coerceIn(250, WorldConfig.MAX_POWER)

    fun ammoCount(weapon: WeaponType): Int =
        if (weapon.isUnlimited) Int.MAX_VALUE else (inventory[weapon] ?: 0)
}

data class Projectile(
    val id: Long,
    val ownerId: Int,
    val weapon: WeaponType,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val isSubMunition: Boolean = false,
    val hasSplit: Boolean = false,
    val isRolling: Boolean = false,
    val rollTimer: Float = 0f,
    val digRemaining: Float = 0f,
    val isDigging: Boolean = false,
    val bouncesRemaining: Int = 0,
    val napalmBurnTimer: Float = 0f,
    val trail: List<Pair<Float, Float>> = emptyList()
)

enum class ParticleKind {
    FIRE, SMOKE, SPARK, DEBRIS, NAPALM_FLAME, ICE, EMP
}

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val colorHex: Long,
    val life: Float,
    val maxLife: Float,
    val kind: ParticleKind
)

data class Shockwave(
    val x: Float,
    val y: Float,
    val maxRadius: Float,
    val colorHex: Long,
    val progress: Float = 0f // 0..1
)

data class FloatingText(
    val x: Float,
    val y: Float,
    val text: String,
    val colorHex: Long,
    val life: Float = 1.4f,
    val maxLife: Float = 1.4f
)

data class Cloud(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val alpha: Float,
    val speedFactor: Float
)

data class WeatherDrop(
    val x: Float,
    val y: Float,
    val speed: Float,
    val size: Float
)

data class RoundStatEntry(
    val playerId: Int,
    val name: String,
    val colorHex: Long,
    val survived: Boolean,
    val killsThisRound: Int,
    val cashEarned: Int,
    val totalScore: Int,
    val totalWins: Int
)

enum class GameScreen {
    MAIN_MENU,
    MATCH_SETUP,
    BATTLE,
    SHOP,
    ROUND_SUMMARY,
    MATCH_OVER
}

enum class TurnPhase {
    AIMING,
    AI_THINKING,
    PROJECTILE_FLIGHT,
    SETTLING_TERRAIN,
    ROUND_ENDING
}

data class GameUiState(
    val screen: GameScreen = GameScreen.MAIN_MENU,
    val settings: MatchSettings = MatchSettings(),
    val currentRound: Int = 1,
    val skyTheme: SkyTheme = SkyTheme.DAYTIME,
    val weather: WeatherType = WeatherType.CLEAR,
    val weatherDrops: List<WeatherDrop> = emptyList(),
    val lightningAlpha: Float = 0f,
    val wind: Float = 0f, // -100..+100
    val tanks: List<Tank> = emptyList(),
    val activeTankIndex: Int = 0,
    val turnPhase: TurnPhase = TurnPhase.AIMING,
    val projectiles: List<Projectile> = emptyList(),
    val particles: List<Particle> = emptyList(),
    val shockwaves: List<Shockwave> = emptyList(),
    val floatingTexts: List<FloatingText> = emptyList(),
    val clouds: List<Cloud> = emptyList(),
    val screenShake: Float = 0f,
    val statusBanner: String = "",
    val soundEnabled: Boolean = true,
    val isFastForward: Boolean = false,
    val shopPlayerIndex: Int = 0,
    val roundStats: List<RoundStatEntry> = emptyList(),
    val terrainRevision: Int = 0,
    val showWeaponSheet: Boolean = false,
    val showSandboxDialog: Boolean = false
) {
    val activeTank: Tank?
        get() = tanks.getOrNull(activeTankIndex)
}
