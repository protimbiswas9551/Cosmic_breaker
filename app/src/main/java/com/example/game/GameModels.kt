package com.example.game

import kotlin.math.PI

enum class ScreenRoute {
    MAIN_MENU,
    GAMEPLAY,
    SPACESHIP_HANGAR,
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
    val speedRating: Float,      // 0..1 for UI bars
    val healthRating: Float,     // 0..1 for UI bars
    val fireRateRating: Float,   // 0..1 for UI bars
    val damageRating: Float      // 0..1 for UI bars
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
            fireCooldownSec = 0.18f,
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

    fun byName(raw: String): SpaceshipSpec =
        ships.firstOrNull { it.id.name == raw } ?: ships.first()
}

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

enum class WeaponUpgradeKind(val durationSec: Float, val label: String) {
    DOUBLE_LASER(10f, "DOUBLE LASER"),
    SPREAD_SHOT(9f, "SPREAD SHOT"),
    ENERGY_BLAST(8f, "ENERGY BLAST")
}

data class LaserBolt(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val damage: Float,
    val radiusW: Float,
    val isEnergyBlast: Boolean,
    val shipId: ShipId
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
    val kind: WeaponUpgradeKind,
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
    val activeWeapon: WeaponUpgradeKind? = null,
    val weaponRemainingSec: Float = 0f
) {
    val isShieldActive: Boolean get() = shieldRemainingSec > 0f
    val isMagnetActive: Boolean get() = magnetRemainingSec > 0f
    val isDoubleScoreActive: Boolean get() = doubleScoreRemainingSec > 0f
    val isWeaponUpgraded: Boolean get() = activeWeapon != null && weaponRemainingSec > 0f
}

data class GameWorldState(
    val phase: GamePhase = GamePhase.IDLE,
    val selectedShip: SpaceshipSpec = ShipCatalog.ships.first(),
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
    val survivalTimeSec: Float = 0f,
    val difficultyLevel: Int = 1,
    val activePowerUps: ActivePowerUps = ActivePowerUps(),
    val isNewHighScore: Boolean = false,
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
    companion object {
        const val TWO_PI = (2.0 * PI).toFloat()
    }
}
