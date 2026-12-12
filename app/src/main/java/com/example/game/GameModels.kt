package com.example.game

import kotlin.math.PI

enum class ScreenRoute {
    MAIN_MENU,
    CAMPAIGN_MAP,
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
    VICTORY,
    GAME_OVER
}

enum class GameMode {
    SURVIVAL,
    CAMPAIGN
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
        2 -> 0.85f
        else -> 0.72f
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

enum class CampaignStage(
    val number: Int,
    val title: String,
    val bgTopHex: Long,
    val bgMidHex: Long,
    val nebulaPrimaryHex: Long,
    val accentHex: Long
) {
    OUTER_RIM(1, "STAGE 1 – THE OUTER RIM", 0xFF03050F, 0xFF0A1438, 0xFF2D7DFF, 0xFF00F0FF),
    NEBULA_FRONTIER(2, "STAGE 2 – NEBULA FRONTIER", 0xFF0A0418, 0xFF241046, 0xFFEC4899, 0xFFE879F9),
    LOST_GALAXY(3, "STAGE 3 – THE LOST GALAXY", 0xFF020F16, 0xFF082E3A, 0xFF10B981, 0xFF34D399),
    FINAL_ENCOUNTER(4, "STAGE 4 – THE FINAL ENCOUNTER", 0xFF15040A, 0xFF330A18, 0xFFFF3B5C, 0xFFFFD147)
}

data class CampaignLevelSpec(
    val levelNumber: Int,
    val name: String,
    val stage: CampaignStage,
    val objectiveText: String,
    val targetScore: Int,
    val targetSurvivalSec: Float,
    val targetAsteroids: Int = 0,
    val bossKind: BossKind? = null,
    val twoStarScore: Int,
    val threeStarScore: Int,
    val rewardCoins: Int,
    val speedMultiplier: Float,
    val swayIntensity: Float,
    val spawnRateMultiplier: Float
)

object CampaignCatalog {
    val levels: List<CampaignLevelSpec> = listOf(
        CampaignLevelSpec(
            levelNumber = 1,
            name = "First Contact",
            stage = CampaignStage.OUTER_RIM,
            objectiveText = "Score 140 pts & survive 25s in the Outer Rim.",
            targetScore = 140,
            targetSurvivalSec = 25f,
            targetAsteroids = 4,
            twoStarScore = 240,
            threeStarScore = 360,
            rewardCoins = 40,
            speedMultiplier = 0.95f,
            swayIntensity = 0.3f,
            spawnRateMultiplier = 0.95f
        ),
        CampaignLevelSpec(
            levelNumber = 2,
            name = "Asteroid Field",
            stage = CampaignStage.OUTER_RIM,
            objectiveText = "Shatter 12 asteroids & reach 220 pts.",
            targetScore = 220,
            targetSurvivalSec = 28f,
            targetAsteroids = 12,
            twoStarScore = 360,
            threeStarScore = 540,
            rewardCoins = 50,
            speedMultiplier = 1.08f,
            swayIntensity = 0.5f,
            spawnRateMultiplier = 1.15f
        ),
        CampaignLevelSpec(
            levelNumber = 3,
            name = "Meteor Storm",
            stage = CampaignStage.OUTER_RIM,
            objectiveText = "Survive the storm & defeat Iron Dreadnought.",
            targetScore = 320,
            targetSurvivalSec = 24f,
            bossKind = BossKind.IRON_DREADNOUGHT,
            twoStarScore = 650,
            threeStarScore = 900,
            rewardCoins = 75,
            speedMultiplier = 1.18f,
            swayIntensity = 0.8f,
            spawnRateMultiplier = 1.22f
        ),
        CampaignLevelSpec(
            levelNumber = 4,
            name = "Cosmic Turbulence",
            stage = CampaignStage.NEBULA_FRONTIER,
            objectiveText = "Navigate swaying plasma rocks for 35s (350 pts).",
            targetScore = 350,
            targetSurvivalSec = 35f,
            targetAsteroids = 16,
            twoStarScore = 540,
            threeStarScore = 760,
            rewardCoins = 65,
            speedMultiplier = 1.24f,
            swayIntensity = 1.35f,
            spawnRateMultiplier = 1.25f
        ),
        CampaignLevelSpec(
            levelNumber = 5,
            name = "Enemy Territory",
            stage = CampaignStage.NEBULA_FRONTIER,
            objectiveText = "Infiltrate the frontier & defeat Void Sentinel.",
            targetScore = 400,
            targetSurvivalSec = 22f,
            bossKind = BossKind.VOID_SENTINEL,
            twoStarScore = 920,
            threeStarScore = 1250,
            rewardCoins = 90,
            speedMultiplier = 1.28f,
            swayIntensity = 1.1f,
            spawnRateMultiplier = 1.28f
        ),
        CampaignLevelSpec(
            levelNumber = 6,
            name = "Dark Nebula",
            stage = CampaignStage.NEBULA_FRONTIER,
            objectiveText = "Shatter magma cores & defeat Crimson Leviathan.",
            targetScore = 500,
            targetSurvivalSec = 24f,
            bossKind = BossKind.CRIMSON_LEVIATHAN,
            twoStarScore = 1250,
            threeStarScore = 1650,
            rewardCoins = 110,
            speedMultiplier = 1.35f,
            swayIntensity = 1.25f,
            spawnRateMultiplier = 1.35f
        ),
        CampaignLevelSpec(
            levelNumber = 7,
            name = "Deep Space",
            stage = CampaignStage.LOST_GALAXY,
            objectiveText = "Survive 42s in deep space & score 600 pts.",
            targetScore = 600,
            targetSurvivalSec = 42f,
            targetAsteroids = 22,
            twoStarScore = 850,
            threeStarScore = 1150,
            rewardCoins = 95,
            speedMultiplier = 1.42f,
            swayIntensity = 1.45f,
            spawnRateMultiplier = 1.40f
        ),
        CampaignLevelSpec(
            levelNumber = 8,
            name = "Galactic Assault",
            stage = CampaignStage.LOST_GALAXY,
            objectiveText = "Break the matrix & defeat Chrono Vortex.",
            targetScore = 650,
            targetSurvivalSec = 24f,
            bossKind = BossKind.CHRONO_VORTEX,
            twoStarScore = 1650,
            threeStarScore = 2100,
            rewardCoins = 125,
            speedMultiplier = 1.48f,
            swayIntensity = 1.40f,
            spawnRateMultiplier = 1.42f
        ),
        CampaignLevelSpec(
            levelNumber = 9,
            name = "The Final Frontier",
            stage = CampaignStage.LOST_GALAXY,
            objectiveText = "Overcome Omega Obliterator at the galaxy edge.",
            targetScore = 750,
            targetSurvivalSec = 24f,
            bossKind = BossKind.OMEGA_OBLITERATOR,
            twoStarScore = 2100,
            threeStarScore = 2650,
            rewardCoins = 150,
            speedMultiplier = 1.56f,
            swayIntensity = 1.55f,
            spawnRateMultiplier = 1.50f
        ),
        CampaignLevelSpec(
            levelNumber = 10,
            name = "Cosmic Overlord",
            stage = CampaignStage.FINAL_ENCOUNTER,
            objectiveText = "FINAL BOSS: Defeat the Cosmic Overlord Flagship!",
            targetScore = 900,
            targetSurvivalSec = 20f,
            bossKind = BossKind.COSMIC_OVERLORD,
            twoStarScore = 2800,
            threeStarScore = 3600,
            rewardCoins = 250,
            speedMultiplier = 1.65f,
            swayIntensity = 1.6f,
            spawnRateMultiplier = 1.45f
        )
    )

    fun byNumber(levelNumber: Int): CampaignLevelSpec =
        levels.firstOrNull { it.levelNumber == levelNumber } ?: levels.first()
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
    OMEGA_OBLITERATOR("OMEGA OBLITERATOR", "Quantum Titan Flagship", 195f, 150, 1500),
    COSMIC_OVERLORD("COSMIC OVERLORD", "Supreme Galaxy Destroyer", 250f, 250, 2200)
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
    val phase: Int,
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
    val allDailyMissions: List<DailyMissionSpec> = listOf(
        DailyMissionSpec("daily_asteroids", "Destroy 20 asteroids", 20, 45),
        DailyMissionSpec("daily_stars", "Collect 15 golden stars", 15, 40),
        DailyMissionSpec("daily_score", "Earn 300 points in one run", 300, 50),
        DailyMissionSpec("daily_boss", "Defeat 1 sector boss", 1, 80),
        DailyMissionSpec("daily_matches", "Play 3 matches", 3, 45),
        DailyMissionSpec("daily_coins", "Collect 50 coins", 50, 55)
    )

    /**
     * Rotates 3 distinct daily missions every 24h deterministically by epoch day.
     */
    fun dailyMissionsForEpoch(dayEpoch: Long): List<DailyMissionSpec> {
        val total = allDailyMissions.size
        val start = ((dayEpoch % total) + total).toInt() % total
        return listOf(
            allDailyMissions[start],
            allDailyMissions[(start + 2) % total],
            allDailyMissions[(start + 4) % total]
        )
    }

    fun byId(id: String): DailyMissionSpec? = allDailyMissions.firstOrNull { it.id == id }
}

enum class AchievementId(
    val title: String,
    val description: String,
    val target: Int,
    val rewardCoins: Int
) {
    FIRST_FLIGHT("First Flight", "Play your first mission in space", 1, 25),
    ASTEROID_HUNTER("Asteroid Hunter", "Destroy 50 asteroids across runs", 50, 50),
    STAR_COLLECTOR("Star Collector", "Collect 100 golden stars", 100, 65),
    SURVIVOR("Survivor", "Survive for 5 minutes total in space", 300, 85),
    UNTOUCHABLE("Untouchable", "Complete a campaign level without taking damage", 1, 90),
    BOSS_SLAYER("Boss Slayer", "Defeat your first enemy boss", 1, 80),
    WEAPON_MASTER("Weapon Master", "Reach maximum Level 3 on any weapon", 3, 100),
    MILLIONAIRE("Millionaire", "Accumulate 1,000 Cosmic Coins earned", 1000, 150),
    GALACTIC_CHAMPION("Galactic Champion", "Complete all 10 levels of the Campaign", 1, 250)
}

object ComboSystem {
    const val COMBO_WINDOW_SEC = 3.2f

    fun multiplierForCount(comboCount: Int): Int = when {
        comboCount >= 20 -> 10
        comboCount >= 10 -> 5
        comboCount >= 5 -> 3
        comboCount >= 2 -> 2
        else -> 1
    }

    fun announcementForMultiplier(multiplier: Int): String? = when (multiplier) {
        2 -> "DOUBLE COMBO! 2X"
        3 -> "TRIPLE COMBO! 3X"
        5 -> "MEGA COMBO! 5X"
        10 -> "LEGENDARY COMBO! 10X"
        else -> null
    }
}

data class GameWorldState(
    val phase: GamePhase = GamePhase.IDLE,
    val gameMode: GameMode = GameMode.SURVIVAL,
    val activeCampaignLevel: CampaignLevelSpec? = null,
    val campaignBossSpawned: Boolean = false,
    val campaignVictoryStars: Int = 0,
    val campaignVictoryFirstClear: Boolean = false,
    val campaignVictoryRewardCoins: Int = 0,
    val damageTakenThisRun: Int = 0,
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
    val screenShakeIntensity: Float = 0f,
    val screenFlashAlpha: Float = 0f,
    val slowMoSec: Float = 0f,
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
    val comboCount: Int = 0,
    val comboMultiplier: Int = 1,
    val comboTimerSec: Float = 0f,
    val maxComboThisRun: Int = 0,
    val comboAnnouncementText: String? = null,
    val comboAnnouncementSec: Float = 0f,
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
