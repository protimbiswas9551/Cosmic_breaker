package com.example.game

import kotlin.math.PI

enum class ScreenRoute {
    MAIN_MENU,
    GAMEPLAY,
    SPACESHIP_HANGAR,
    WEAPON_ARMORY,
    REWARDS,
    HOW_TO_PLAY,
    SETTINGS,
    HIGH_SCORE
}

enum class GamePhase {
    IDLE,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class ShipId {
    NOVA,
    PHANTOM,
    TITAN,
    VORTEX,
    PULSAR,
    ECLIPSE
}

enum class ShipSkin(val displayName: String, val priceCoins: Int, val primaryHex: Long, val accentHex: Long) {
    CYBER_DEFAULT("Cyber Alloy", 0, 0xFF94A3B8, 0xFF00F0FF),
    NEON_COBALT("Neon Cobalt", 150, 0xFF2563EB, 0xFF38BDF8),
    SOLAR_GOLD("Solar Vanguard", 300, 0xFFD97706, 0xFFFFD147),
    CRIMSON_VOID("Crimson Void", 450, 0xFF991B1B, 0xFFFF3B5C),
    AURORA_PRISM("Aurora Prism", 650, 0xFF7C3AED, 0xFFE879F9)
}

enum class EngineTrail(val displayName: String, val priceCoins: Int) {
    PLASMA_CYAN("Plasma Cyan", 0),
    VIOLET_NEBULA("Violet Nebula", 120),
    SOLAR_FLARE("Solar Flare", 240),
    EMERALD_ION("Emerald Ion", 360),
    HYPER_PRISM("Hyper Prism", 550)
}

enum class WeaponType(
    val displayName: String,
    val description: String,
    val unlockPrice: Int,
    val upgradeCosts: List<Int>, // [to Lv2, to Lv3]
    val baseDamage: Float,
    val cooldownFactor: Float
) {
    BASIC_LASER(
        displayName = "BASIC LASER",
        description = "Reliable rapid cyan laser bolts effective against all light targets.",
        unlockPrice = 0,
        upgradeCosts = listOf(120, 280),
        baseDamage = 1.0f,
        cooldownFactor = 1.0f
    ),
    DOUBLE_LASER(
        displayName = "DOUBLE LASER",
        description = "Twin synchronized wing beams doubling forward lane coverage.",
        unlockPrice = 180,
        upgradeCosts = listOf(180, 360),
        baseDamage = 0.85f,
        cooldownFactor = 1.0f
    ),
    TRIPLE_LASER(
        displayName = "TRIPLE LASER",
        description = "Three-beam tri-directional volley covering center and flanks.",
        unlockPrice = 340,
        upgradeCosts = listOf(220, 420),
        baseDamage = 0.80f,
        cooldownFactor = 1.06f
    ),
    SPREAD_SHOT(
        displayName = "SPREAD SHOT",
        description = "Five-bolt wide plasma fan built to clear dense asteroid clusters.",
        unlockPrice = 520,
        upgradeCosts = listOf(260, 480),
        baseDamage = 0.68f,
        cooldownFactor = 1.15f
    ),
    PLASMA_CANNON(
        displayName = "PLASMA CANNON",
        description = "Heavy high-energy orb bolts delivering massive armor-piercing blasts.",
        unlockPrice = 750,
        upgradeCosts = listOf(320, 560),
        baseDamage = 2.45f,
        cooldownFactor = 1.32f
    ),
    MISSILE_LAUNCHER(
        displayName = "MISSILE LAUNCHER",
        description = "Fires smart homing missiles that lock onto nearby asteroids and bosses.",
        unlockPrice = 980,
        upgradeCosts = listOf(380, 640),
        baseDamage = 2.15f,
        cooldownFactor = 1.45f
    );

    fun damageMultiplierForLevel(level: Int): Float = when (level.coerceIn(1, 3)) {
        1 -> 1.0f
        2 -> 1.35f
        else -> 1.75f
    }

    fun fireRateMultiplierForLevel(level: Int): Float = when (level.coerceIn(1, 3)) {
        1 -> 1.0f
        2 -> 0.85f // 15% faster cooldown
        else -> 0.72f // 28% faster cooldown
    }

    fun upgradeCostForNextLevel(currentLevel: Int): Int? = when (currentLevel) {
        1 -> upgradeCosts[0]
        2 -> upgradeCosts[1]
        else -> null
    }
}

data class SpaceshipSpec(
    val id: ShipId,
    val name: String,
    val role: String,
    val description: String,
    val priceCoins: Int,
    val speedMultiplier: Float,
    val maxLives: Int,
    val fireCooldownSec: Float,
    val laserDamage: Float,
    val hitRadiusW: Float,
    val specialTitle: String,
    val specialDescription: String,
    val speedRating: Float,
    val healthRating: Float,
    val fireRateRating: Float,
    val damageRating: Float
)

object ShipCatalog {
    val ships: List<SpaceshipSpec> = listOf(
        SpaceshipSpec(
            id = ShipId.NOVA,
            name = "NOVA",
            role = "Balanced Interceptor",
            description = "Versatile vanguard fighter engineered for agile dodging and steady plasma fire.",
            priceCoins = 0,
            speedMultiplier = 1.0f,
            maxLives = 3,
            fireCooldownSec = 0.27f,
            laserDamage = 1.0f,
            hitRadiusW = 0.040f,
            specialTitle = "Adaptive Core",
            specialDescription = "+20% bonus coins earned from destroyed asteroids.",
            speedRating = 0.65f,
            healthRating = 0.65f,
            fireRateRating = 0.62f,
            damageRating = 0.58f
        ),
        SpaceshipSpec(
            id = ShipId.PHANTOM,
            name = "PHANTOM",
            role = "Stealth Swiftcraft",
            description = "Razor-thin stealth interceptor built for lightning-fast evasion with a lighter hull.",
            priceCoins = 250,
            speedMultiplier = 1.32f,
            maxLives = 2,
            fireCooldownSec = 0.24f,
            laserDamage = 1.0f,
            hitRadiusW = 0.033f,
            specialTitle = "Phase Frame",
            specialDescription = "32% faster steering & ultra-compact hitbox for tight asteroid gaps.",
            speedRating = 0.96f,
            healthRating = 0.42f,
            fireRateRating = 0.72f,
            damageRating = 0.58f
        ),
        SpaceshipSpec(
            id = ShipId.TITAN,
            name = "TITAN",
            role = "Heavy Dreadnought",
            description = "Armored twin-hull cruiser with reinforced plating and extra hull integrity.",
            priceCoins = 450,
            speedMultiplier = 0.82f,
            maxLives = 4,
            fireCooldownSec = 0.30f,
            laserDamage = 1.20f,
            hitRadiusW = 0.044f,
            specialTitle = "Bastion Armor",
            specialDescription = "Starts with 4 lives and extended post-impact invulnerability.",
            speedRating = 0.46f,
            healthRating = 0.98f,
            fireRateRating = 0.52f,
            damageRating = 0.68f
        ),
        SpaceshipSpec(
            id = ShipId.VORTEX,
            name = "VORTEX",
            role = "Rapid Striker",
            description = "Tri-wing assault ship calibrated for high-frequency laser bursts.",
            priceCoins = 700,
            speedMultiplier = 1.08f,
            maxLives = 3,
            fireCooldownSec = 0.19f,
            laserDamage = 0.85f,
            hitRadiusW = 0.039f,
            specialTitle = "Twin Capacitor",
            specialDescription = "Rapid-fire blasters & +25% longer collectible weapon upgrades.",
            speedRating = 0.74f,
            healthRating = 0.65f,
            fireRateRating = 0.96f,
            damageRating = 0.52f
        ),
        SpaceshipSpec(
            id = ShipId.PULSAR,
            name = "PULSAR",
            role = "Plasma Railship",
            description = "Heavy-caliber energy cruiser that shatters armored boulders in fewer shots.",
            priceCoins = 950,
            speedMultiplier = 0.94f,
            maxLives = 3,
            fireCooldownSec = 0.31f,
            laserDamage = 1.75f,
            hitRadiusW = 0.041f,
            specialTitle = "Overcharge Bolts",
            specialDescription = "75% stronger laser impact & +10 bonus score per asteroid kill.",
            speedRating = 0.58f,
            healthRating = 0.65f,
            fireRateRating = 0.54f,
            damageRating = 0.95f
        ),
        SpaceshipSpec(
            id = ShipId.ECLIPSE,
            name = "ECLIPSE",
            role = "Quantum Sovereign",
            description = "Experimental obsidian-gold craft equipped with an autonomous Aegis shield core.",
            priceCoins = 1400,
            speedMultiplier = 1.06f,
            maxLives = 3,
            fireCooldownSec = 0.24f,
            laserDamage = 1.25f,
            hitRadiusW = 0.038f,
            specialTitle = "Aegis Protocol",
            specialDescription = "Deploys a 4s energy shield at launch & recharges a 3.5s shield every 28s.",
            speedRating = 0.72f,
            healthRating = 0.72f,
            fireRateRating = 0.72f,
            damageRating = 0.74f
        )
    )

    fun byId(id: ShipId): SpaceshipSpec = ships.firstOrNull { it.id == id } ?: ships.first()
}

enum class BossKind(
    val displayName: String,
    val subtitle: String,
    val baseHp: Float,
    val rewardCoins: Int,
    val rewardScore: Int
) {
    IRON_DREADNOUGHT("IRON DREADNOUGHT", "Armored Warship", 46f, 45, 350),
    VOID_SENTINEL("VOID SENTINEL", "Alien Tripod Mech", 76f, 65, 550),
    CRIMSON_LEVIATHAN("CRIMSON LEVIATHAN", "Magma Siege Cruiser", 110f, 85, 800),
    CHRONO_VORTEX("CHRONO VORTEX", "Cosmic Matrix Core", 148f, 110, 1100),
    OMEGA_OBLITERATOR("OMEGA OBLITERATOR", "Quantum Titan Flagship", 195f, 150, 1500)
}

data class BossEntity(
    val id: Long,
    val kind: BossKind,
    val x: Float,
    val y: Float,
    val targetY: Float,
    val vx: Float,
    val radiusW: Float,
    val hp: Float,
    val maxHp: Float,
    val phase: Int, // 1 or 2
    val attackTimerSec: Float,
    val attackPatternIndex: Int,
    val hitFlashSec: Float,
    val ageSec: Float
) {
    val hpFraction: Float get() = (hp / maxHp).coerceIn(0f, 1f)
    val hpPercent: Int get() = ((hpFraction * 100f).toInt()).coerceIn(0, 100)
}

enum class EnemyProjectileKind {
    PLASMA_ORB,
    HOMING_MISSILE,
    LASER_BEAM
}

data class EnemyProjectile(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radiusW: Float,
    val kind: EnemyProjectileKind,
    val lifeSec: Float,
    val homingDurationSec: Float = 0f
)

data class BossWarning(
    val id: Long,
    val x: Float,
    val widthW: Float,
    val label: String,
    val remainingSec: Float,
    val maxSec: Float,
    val attackType: EnemyProjectileKind
)

enum class AsteroidKind {
    SMALL_FAST,
    MEDIUM_IRREGULAR,
    LARGE_SLOW,
    MAGMA_CRACKED
}

enum class CollectibleKind {
    GOLDEN_STAR,
    BLUE_CRYSTAL,
    COSMIC_COIN
}

enum class PowerUpKind(val durationSec: Float, val label: String) {
    SHIELD(5f, "SHIELD"),
    MAGNET(8f, "MAGNET"),
    DOUBLE_SCORE(10f, "2X SCORE")
}

data class LaserBolt(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val damage: Float,
    val radiusW: Float,
    val weaponType: WeaponType,
    val weaponLevel: Int,
    val isHoming: Boolean,
    val shipId: ShipId,
    val lifeSec: Float = 3.0f
)

data class StarParticle(
    val x: Float,
    val y: Float,
    val radiusDp: Float,
    val speedFactor: Float,
    val layer: Int,
    val alpha: Float,
    val twinkleOffset: Float,
    val tintIndex: Int
)

data class NebulaCloud(
    val x: Float,
    val y: Float,
    val radiusW: Float,
    val speedFactor: Float,
    val colorIndex: Int,
    val alpha: Float
)

data class DistantPlanet(
    val x: Float,
    val y: Float,
    val radiusW: Float,
    val speedFactor: Float,
    val hasRing: Boolean,
    val ringTiltRad: Float,
    val colorIndex: Int
)

data class Asteroid(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radiusW: Float,
    val rotationRad: Float,
    val rotationSpeed: Float,
    val kind: AsteroidKind,
    val vertexScales: List<Float>,
    val craterOffsets: List<Pair<Float, Float>>,
    val swayAmplitude: Float,
    val swayFrequency: Float,
    val hp: Float,
    val maxHp: Float,
    val hitFlashSec: Float = 0f,
    val ageSec: Float = 0f
)

data class Collectible(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radiusW: Float,
    val rotationRad: Float,
    val kind: CollectibleKind,
    val pulsePhase: Float
)

data class PowerUpItem(
    val id: Long,
    val x: Float,
    val y: Float,
    val vy: Float,
    val radiusW: Float,
    val kind: PowerUpKind,
    val pulsePhase: Float
)

data class WeaponUpgradeItem(
    val id: Long,
    val x: Float,
    val y: Float,
    val vy: Float,
    val radiusW: Float,
    val weaponType: WeaponType,
    val pulsePhase: Float
)

data class FxParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radiusW: Float,
    val lifeSec: Float,
    val maxLifeSec: Float,
    val colorType: ParticleColor,
    val isRing: Boolean = false
)

enum class ParticleColor {
    CYAN,
    BLUE,
    GOLD,
    ORANGE,
    RED,
    ROCK_GREY,
    MAGENTA,
    EMERALD,
    WHITE
}

data class FloatingScoreText(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val lifeSec: Float,
    val maxLifeSec: Float,
    val isBonus: Boolean
)

data class ActivePowerUps(
    val shieldRemainingSec: Float = 0f,
    val magnetRemainingSec: Float = 0f,
    val doubleScoreRemainingSec: Float = 0f,
    val temporaryWeapon: WeaponType? = null,
    val temporaryWeaponRemainingSec: Float = 0f
) {
    val isShieldActive: Boolean get() = shieldRemainingSec > 0f
    val isMagnetActive: Boolean get() = magnetRemainingSec > 0f
    val isDoubleScoreActive: Boolean get() = doubleScoreRemainingSec > 0f
    val isTemporaryWeaponActive: Boolean get() = temporaryWeapon != null && temporaryWeaponRemainingSec > 0f
}

data class DailyMissionSpec(
    val id: String,
    val title: String,
    val target: Int,
    val rewardCoins: Int
)

object MissionCatalog {
    val dailyMissions = listOf(
        DailyMissionSpec("daily_asteroids", "Shatter 25 Asteroids", 25, 50),
        DailyMissionSpec("daily_stars", "Collect 25 Golden Stars", 25, 45),
        DailyMissionSpec("daily_boss", "Defeat 1 Sector Boss", 1, 80)
    )
}

enum class AchievementId(
    val title: String,
    val description: String,
    val target: Int,
    val rewardCoins: Int
) {
    FIRST_BLOOD("Asteroid Hunter", "Destroy 15 asteroids in combat", 15, 35),
    BOSS_SLAYER("Boss Breaker", "Defeat your first Sector Boss", 1, 75),
    STAR_COLLECTOR("Star Gatherer", "Collect 80 golden stars", 80, 60),
    SURVIVOR_60("Deep Space Survivor", "Survive 60 seconds in a single run", 60, 70),
    FLEET_CAPTAIN("Fleet Captain", "Unlock 3 different spaceships", 3, 100),
    MAX_ARMORY("Master Gunner", "Upgrade any weapon to Level 3", 1, 90)
}

data class GameWorldState(
    val phase: GamePhase = GamePhase.IDLE,
    val selectedShip: SpaceshipSpec = ShipCatalog.ships.first(),
    val selectedSkin: ShipSkin = ShipSkin.CYBER_DEFAULT,
    val selectedTrail: EngineTrail = EngineTrail.PLASMA_CYAN,
    val equippedWeapon: WeaponType = WeaponType.BASIC_LASER,
    val weaponLevels: Map<WeaponType, Int> = mapOf(WeaponType.BASIC_LASER to 1),
    val shipX: Float = 0.5f,
    val shipY: Float = 0.84f,
    val shipBankAngleDeg: Float = 0f,
    val shipHitRadiusW: Float = 0.040f,
    val invulnerableSec: Float = 0f,
    val screenShakeSec: Float = 0f,
    val shipDestroyed: Boolean = false,
    val lives: Int = 3,
    val maxLives: Int = 3,
    val score: Int = 0,
    val starsCollected: Int = 0,
    val coinsEarnedThisRun: Int = 0,
    val asteroidsDestroyed: Int = 0,
    val bossesDefeatedThisRun: Int = 0,
    val campaignLevel: Int = 1,
    val survivalTimeSec: Float = 0f,
    val difficultyLevel: Int = 1,
    val activePowerUps: ActivePowerUps = ActivePowerUps(),
    val isNewHighScore: Boolean = false,
    val activeBoss: BossEntity? = null,
    val bossAnnouncementText: String? = null,
    val bossAnnouncementSec: Float = 0f,
    val enemyProjectiles: List<EnemyProjectile> = emptyList(),
    val bossWarnings: List<BossWarning> = emptyList(),
    val lasers: List<LaserBolt> = emptyList(),
    val asteroids: List<Asteroid> = emptyList(),
    val collectibles: List<Collectible> = emptyList(),
    val powerUps: List<PowerUpItem> = emptyList(),
    val weaponUpgrades: List<WeaponUpgradeItem> = emptyList(),
    val particles: List<FxParticle> = emptyList(),
    val floatingTexts: List<FloatingScoreText> = emptyList(),
    val bgStars: List<StarParticle> = emptyList(),
    val nebulae: List<NebulaCloud> = emptyList(),
    val planets: List<DistantPlanet> = emptyList(),
    val totalTimeSec: Float = 0f
) {
    val activeWeaponType: WeaponType
        get() = activePowerUps.temporaryWeapon?.takeIf { activePowerUps.isTemporaryWeaponActive }
            ?: equippedWeapon

    val activeWeaponLevel: Int
        get() {
            val w = activeWeaponType
            val ownedLv = weaponLevels[w] ?: 1
            return if (activePowerUps.isTemporaryWeaponActive && w == equippedWeapon) {
                (ownedLv + 1).coerceAtMost(3)
            } else if (activePowerUps.isTemporaryWeaponActive) {
                maxOf(ownedLv, 1)
            } else {
                ownedLv
            }
        }

    companion object {
        const val TWO_PI = (2.0 * PI).toFloat()
    }
}
