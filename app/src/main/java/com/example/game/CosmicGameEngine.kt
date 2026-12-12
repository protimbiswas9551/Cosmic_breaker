package com.example.game

import com.example.audio.SoundEffect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Pure Kotlin 2D space survival, campaign, boss battle, combo, and weapon progression engine.
 * Operates in normalized screen coordinates [0..1] for width-independent scaling and unit-testability.
 */
class CosmicGameEngine(
    private val random: Random = Random.Default,
    private val onSoundEffect: (SoundEffect) -> Unit = {}
) {
    private var nextEntityId = 1L
    private var asteroidSpawnTimer = 0.85f
    private var collectibleSpawnTimer = 1.05f
    private var powerUpSpawnTimer = 9.0f
    private var weaponUpgradeSpawnTimer = 13.5f
    private var exhaustTimer = 0f
    private var survivalScoreTimer = 0f
    private var fireCooldownTimer = 0f
    private var nextMilestoneSec = 30
    private var nextEclipseShieldSec = 28f
    private var nextBossSpawnSec = 25f
    private var targetShipX = 0.5f

    var world: GameWorldState = createInitialWorld()
        private set

    private fun createInitialWorld(): GameWorldState {
        val stars = buildList {
            repeat(90) { add(makeStar(layer = 0, randomY = true)) }
            repeat(55) { add(makeStar(layer = 1, randomY = true)) }
            repeat(28) { add(makeStar(layer = 2, randomY = true)) }
        }
        val nebulae = listOf(
            NebulaCloud(x = 0.22f, y = 0.18f, radiusW = 0.55f, speedFactor = 0.015f, colorIndex = 0, alpha = 0.22f),
            NebulaCloud(x = 0.80f, y = 0.48f, radiusW = 0.62f, speedFactor = 0.012f, colorIndex = 1, alpha = 0.18f),
            NebulaCloud(x = 0.35f, y = 0.82f, radiusW = 0.52f, speedFactor = 0.018f, colorIndex = 2, alpha = 0.16f)
        )
        val planets = listOf(
            DistantPlanet(x = 0.82f, y = 0.20f, radiusW = 0.13f, speedFactor = 0.022f, hasRing = true, ringTiltRad = -0.35f, colorIndex = 0),
            DistantPlanet(x = 0.16f, y = 0.62f, radiusW = 0.07f, speedFactor = 0.030f, hasRing = false, ringTiltRad = 0f, colorIndex = 1)
        )
        return GameWorldState(
            phase = GamePhase.IDLE,
            bgStars = stars,
            nebulae = nebulae,
            planets = planets
        )
    }

    private fun makeStar(layer: Int, randomY: Boolean): StarParticle {
        val speed = when (layer) {
            0 -> 0.035f + random.nextFloat() * 0.025f
            1 -> 0.095f + random.nextFloat() * 0.055f
            else -> 0.22f + random.nextFloat() * 0.12f
        }
        val radius = when (layer) {
            0 -> 0.8f + random.nextFloat() * 0.9f
            1 -> 1.2f + random.nextFloat() * 1.1f
            else -> 1.7f + random.nextFloat() * 1.4f
        }
        val alpha = when (layer) {
            0 -> 0.28f + random.nextFloat() * 0.32f
            1 -> 0.48f + random.nextFloat() * 0.36f
            else -> 0.72f + random.nextFloat() * 0.28f
        }
        return StarParticle(
            x = random.nextFloat(),
            y = if (randomY) random.nextFloat() else -0.02f,
            radiusDp = radius,
            speedFactor = speed,
            layer = layer,
            alpha = alpha,
            twinkleOffset = random.nextFloat() * GameWorldState.TWO_PI,
            tintIndex = random.nextInt(10).let { if (it < 6) 0 else if (it < 8) 1 else 2 }
        )
    }

    fun syncLoadout(
        spec: SpaceshipSpec,
        skin: ShipSkin,
        trail: EngineTrail,
        equippedWeapon: WeaponType,
        weaponLevels: Map<WeaponType, Int>
    ) {
        world = world.copy(
            selectedShip = spec,
            selectedSkin = skin,
            selectedTrail = trail,
            equippedWeapon = equippedWeapon,
            weaponLevels = weaponLevels,
            shipHitRadiusW = spec.hitRadiusW,
            maxLives = spec.maxLives,
            lives = if (world.phase == GamePhase.IDLE) spec.maxLives else world.lives
        )
    }

    fun startNewGame(
        ship: SpaceshipSpec = world.selectedShip,
        skin: ShipSkin = world.selectedSkin,
        trail: EngineTrail = world.selectedTrail,
        equippedWeapon: WeaponType = world.equippedWeapon,
        weaponLevels: Map<WeaponType, Int> = world.weaponLevels,
        gameMode: GameMode = GameMode.SURVIVAL,
        campaignLevelSpec: CampaignLevelSpec? = null
    ) {
        asteroidSpawnTimer = 0.75f
        collectibleSpawnTimer = 0.9f
        powerUpSpawnTimer = 8.5f
        weaponUpgradeSpawnTimer = 12.0f
        exhaustTimer = 0f
        survivalScoreTimer = 0f
        fireCooldownTimer = 0f
        nextMilestoneSec = 30
        nextEclipseShieldSec = 28f
        nextBossSpawnSec = 25f
        targetShipX = 0.5f

        val startingShield = if (ship.id == ShipId.ECLIPSE) 4.0f else 0f
        val effectiveCampaignLv = campaignLevelSpec?.levelNumber ?: 1

        world = world.copy(
            phase = GamePhase.PLAYING,
            gameMode = gameMode,
            activeCampaignLevel = campaignLevelSpec,
            campaignBossSpawned = false,
            campaignVictoryStars = 0,
            campaignVictoryFirstClear = false,
            campaignVictoryRewardCoins = 0,
            damageTakenThisRun = 0,
            selectedShip = ship,
            selectedSkin = skin,
            selectedTrail = trail,
            equippedWeapon = equippedWeapon,
            weaponLevels = weaponLevels,
            shipX = 0.5f,
            shipY = 0.84f,
            shipBankAngleDeg = 0f,
            shipHitRadiusW = ship.hitRadiusW,
            invulnerableSec = 0f,
            screenShakeSec = 0f,
            screenShakeIntensity = 0f,
            screenFlashAlpha = 0f,
            slowMoSec = 0f,
            shipDestroyed = false,
            lives = ship.maxLives,
            maxLives = ship.maxLives,
            score = 0,
            starsCollected = 0,
            coinsEarnedThisRun = 0,
            asteroidsDestroyed = 0,
            bossesDefeatedThisRun = 0,
            campaignLevel = effectiveCampaignLv,
            survivalTimeSec = 0f,
            difficultyLevel = 1,
            comboCount = 0,
            comboMultiplier = 1,
            comboTimerSec = 0f,
            maxComboThisRun = 0,
            comboAnnouncementText = null,
            comboAnnouncementSec = 0f,
            activePowerUps = ActivePowerUps(shieldRemainingSec = startingShield),
            isNewHighScore = false,
            activeBoss = null,
            bossAnnouncementText = campaignLevelSpec?.let { "LEVEL ${it.levelNumber}: ${it.name.uppercase()}" },
            bossAnnouncementSec = if (campaignLevelSpec != null) 2.2f else 0f,
            enemyProjectiles = emptyList(),
            bossWarnings = emptyList(),
            lasers = emptyList(),
            asteroids = emptyList(),
            collectibles = emptyList(),
            powerUps = emptyList(),
            weaponUpgrades = emptyList(),
            particles = emptyList(),
            floatingTexts = emptyList()
        )
    }

    fun startCampaignLevel(
        levelSpec: CampaignLevelSpec,
        ship: SpaceshipSpec = world.selectedShip,
        skin: ShipSkin = world.selectedSkin,
        trail: EngineTrail = world.selectedTrail,
        equippedWeapon: WeaponType = world.equippedWeapon,
        weaponLevels: Map<WeaponType, Int> = world.weaponLevels
    ) {
        startNewGame(
            ship = ship,
            skin = skin,
            trail = trail,
            equippedWeapon = equippedWeapon,
            weaponLevels = weaponLevels,
            gameMode = GameMode.CAMPAIGN,
            campaignLevelSpec = levelSpec
        )
    }

    fun applyVictoryRewardSummary(stars: Int, rewardCoins: Int, isFirstClear: Boolean) {
        world = world.copy(
            campaignVictoryStars = stars,
            campaignVictoryRewardCoins = rewardCoins,
            campaignVictoryFirstClear = isFirstClear
        )
    }

    fun pauseGame() {
        if (world.phase == GamePhase.PLAYING) {
            world = world.copy(phase = GamePhase.PAUSED)
        }
    }

    fun resumeGame() {
        if (world.phase == GamePhase.PAUSED) {
            world = world.copy(phase = GamePhase.PLAYING)
        }
    }

    fun returnToMenu() {
        val ship = world.selectedShip
        world = world.copy(
            phase = GamePhase.IDLE,
            gameMode = GameMode.SURVIVAL,
            activeCampaignLevel = null,
            shipX = 0.5f,
            shipBankAngleDeg = 0f,
            shipDestroyed = false,
            lives = ship.maxLives,
            maxLives = ship.maxLives,
            comboCount = 0,
            comboMultiplier = 1,
            comboTimerSec = 0f,
            comboAnnouncementText = null,
            comboAnnouncementSec = 0f,
            screenShakeSec = 0f,
            screenShakeIntensity = 0f,
            screenFlashAlpha = 0f,
            slowMoSec = 0f,
            activeBoss = null,
            bossAnnouncementText = null,
            bossAnnouncementSec = 0f,
            enemyProjectiles = emptyList(),
            bossWarnings = emptyList(),
            lasers = emptyList(),
            asteroids = emptyList(),
            collectibles = emptyList(),
            powerUps = emptyList(),
            weaponUpgrades = emptyList(),
            particles = emptyList(),
            floatingTexts = emptyList(),
            activePowerUps = ActivePowerUps()
        )
    }

    fun moveShipByNormalizedDelta(deltaX: Float) {
        if (world.phase != GamePhase.PLAYING) return
        val margin = 0.075f
        val scaledDelta = deltaX * world.selectedShip.speedMultiplier
        targetShipX = (targetShipX + scaledDelta).coerceIn(margin, 1f - margin)
    }

    fun fireLaserOnce(): Boolean {
        if (world.phase != GamePhase.PLAYING || fireCooldownTimer > 0f) return false

        val ship = world.selectedShip
        val weapon = world.activeWeaponType
        val level = world.activeWeaponLevel

        val dmg = ship.laserDamage * weapon.baseDamage * weapon.damageMultiplierForLevel(level)
        fireCooldownTimer = (ship.fireCooldownSec * weapon.cooldownFactor * weapon.fireRateMultiplierForLevel(level))
            .coerceAtLeast(0.10f)

        val newBolts = mutableListOf<LaserBolt>()
        val spawnY = world.shipY - 0.048f

        var recoilShakeSec = world.screenShakeSec
        var recoilIntensity = world.screenShakeIntensity

        when (weapon) {
            WeaponType.BASIC_LASER -> {
                val radius = if (level == 3) 0.014f else 0.011f
                newBolts.add(
                    LaserBolt(
                        id = nextEntityId++,
                        x = world.shipX,
                        y = spawnY,
                        vx = 0f,
                        vy = -1.30f,
                        damage = dmg,
                        radiusW = radius,
                        weaponType = weapon,
                        weaponLevel = level,
                        isHoming = false,
                        shipId = ship.id
                    )
                )
                onSoundEffect(SoundEffect.LASER_SHOOT)
            }

            WeaponType.DOUBLE_LASER -> {
                for (ox in listOf(-0.025f, 0.025f)) {
                    newBolts.add(
                        LaserBolt(
                            id = nextEntityId++,
                            x = (world.shipX + ox).coerceIn(0.03f, 0.97f),
                            y = spawnY + 0.008f,
                            vx = 0f,
                            vy = -1.32f,
                            damage = dmg,
                            radiusW = if (level == 3) 0.013f else 0.011f,
                            weaponType = weapon,
                            weaponLevel = level,
                            isHoming = false,
                            shipId = ship.id
                        )
                    )
                }
                onSoundEffect(SoundEffect.LASER_SHOOT)
            }

            WeaponType.TRIPLE_LASER -> {
                for (vx in listOf(-0.19f, 0f, 0.19f)) {
                    newBolts.add(
                        LaserBolt(
                            id = nextEntityId++,
                            x = world.shipX,
                            y = spawnY,
                            vx = vx,
                            vy = -1.26f,
                            damage = dmg,
                            radiusW = 0.011f,
                            weaponType = weapon,
                            weaponLevel = level,
                            isHoming = false,
                            shipId = ship.id
                        )
                    )
                }
                onSoundEffect(SoundEffect.SPREAD_SHOOT)
            }

            WeaponType.SPREAD_SHOT -> {
                val angles = if (level == 3) {
                    listOf(-0.36f, -0.18f, 0f, 0.18f, 0.36f)
                } else {
                    listOf(-0.30f, -0.15f, 0f, 0.15f, 0.30f)
                }
                for (vx in angles) {
                    newBolts.add(
                        LaserBolt(
                            id = nextEntityId++,
                            x = world.shipX,
                            y = spawnY,
                            vx = vx,
                            vy = -1.20f,
                            damage = dmg,
                            radiusW = 0.011f,
                            weaponType = weapon,
                            weaponLevel = level,
                            isHoming = false,
                            shipId = ship.id
                        )
                    )
                }
                onSoundEffect(SoundEffect.SPREAD_SHOOT)
            }

            WeaponType.PLASMA_CANNON -> {
                newBolts.add(
                    LaserBolt(
                        id = nextEntityId++,
                        x = world.shipX,
                        y = spawnY - 0.01f,
                        vx = 0f,
                        vy = -1.06f,
                        damage = dmg,
                        radiusW = if (level == 3) 0.026f else 0.022f,
                        weaponType = weapon,
                        weaponLevel = level,
                        isHoming = false,
                        shipId = ship.id
                    )
                )
                recoilShakeSec = maxOf(recoilShakeSec, 0.08f)
                recoilIntensity = maxOf(recoilIntensity, 0.22f)
                onSoundEffect(SoundEffect.ENERGY_BLAST_SHOOT)
            }

            WeaponType.MISSILE_LAUNCHER -> {
                val offsets = if (level == 3) listOf(-0.026f, 0.026f) else listOf(0f)
                val perMissileDmg = if (level == 3) dmg * 0.65f else dmg
                for (ox in offsets) {
                    newBolts.add(
                        LaserBolt(
                            id = nextEntityId++,
                            x = (world.shipX + ox).coerceIn(0.04f, 0.96f),
                            y = spawnY,
                            vx = ox * 3f,
                            vy = -0.82f,
                            damage = perMissileDmg,
                            radiusW = 0.016f,
                            weaponType = weapon,
                            weaponLevel = level,
                            isHoming = true,
                            shipId = ship.id
                        )
                    )
                }
                recoilShakeSec = maxOf(recoilShakeSec, 0.08f)
                recoilIntensity = maxOf(recoilIntensity, 0.24f)
                onSoundEffect(SoundEffect.MISSILE_LAUNCH)
            }
        }

        val particles = world.particles.toMutableList()
        spawnBurst(
            particles = particles,
            x = world.shipX,
            y = spawnY,
            count = if (weapon == WeaponType.PLASMA_CANNON) 6 else 3,
            color = if (weapon == WeaponType.MISSILE_LAUNCHER) ParticleColor.ORANGE else ParticleColor.CYAN,
            speedScale = 0.14f
        )

        world = world.copy(
            lasers = world.lasers + newBolts,
            particles = particles,
            screenShakeSec = recoilShakeSec,
            screenShakeIntensity = recoilIntensity
        )
        return true
    }

    fun markNewHighScore() {
        world = world.copy(isNewHighScore = true)
    }

    internal fun injectForTest(transform: (GameWorldState) -> GameWorldState) {
        world = transform(world)
    }

    fun stepAmbient(dtRaw: Float) {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        val nextTime = world.totalTimeSec + dt
        val updatedStars = stepStars(world.bgStars, dt, speedMultiplier = 0.85f)
        val updatedNebulae = stepNebulae(world.nebulae, dt)
        val updatedPlanets = stepPlanets(world.planets, dt)
        val updatedParticles = stepParticles(world.particles, dt)
        val updatedTexts = stepFloatingTexts(world.floatingTexts, dt)
        val nextShake = (world.screenShakeSec - dt).coerceAtLeast(0f)
        val nextFlash = (world.screenFlashAlpha - dt * 1.6f).coerceAtLeast(0f)

        world = world.copy(
            bgStars = updatedStars,
            nebulae = updatedNebulae,
            planets = updatedPlanets,
            particles = updatedParticles,
            floatingTexts = updatedTexts,
            screenShakeSec = nextShake,
            screenShakeIntensity = if (nextShake > 0f) world.screenShakeIntensity else 0f,
            screenFlashAlpha = nextFlash,
            totalTimeSec = nextTime
        )
    }

    fun stepGame(
        dtRaw: Float,
        aspectRatio: Float = 0.5625f,
        shouldFire: Boolean = false
    ): GameStepResult {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        if (world.phase != GamePhase.PLAYING) {
            if (world.phase == GamePhase.GAME_OVER || world.phase == GamePhase.VICTORY || world.phase == GamePhase.IDLE) {
                stepAmbient(dt)
            }
            return GameStepResult(justEnded = false, justWon = false)
        }

        val nextSlowMo = (world.slowMoSec - dt).coerceAtLeast(0f)
        val simDt = if (world.slowMoSec > 0f) dt * 0.35f else dt

        val safeAspect = aspectRatio.coerceIn(0.35f, 2.2f)
        val ship = world.selectedShip
        val campaignSpec = world.activeCampaignLevel
        val isCampaign = world.gameMode == GameMode.CAMPAIGN && campaignSpec != null

        val newSurvivalSec = world.survivalTimeSec + simDt
        val newTotalTimeSec = world.totalTimeSec + dt

        fireCooldownTimer = (fireCooldownTimer - simDt).coerceAtLeast(0f)
        if (shouldFire && fireCooldownTimer <= 0f) {
            fireLaserOnce()
        }

        val difficultyLevel = if (isCampaign && campaignSpec != null) {
            campaignSpec.levelNumber
        } else {
            when {
                newSurvivalSec < 20f -> 1
                newSurvivalSec < 40f -> 2
                newSurvivalSec < 60f -> 3
                else -> 4 + ((newSurvivalSec - 60f) / 25f).toInt()
            }
        }

        val speedMultiplier = if (isCampaign && campaignSpec != null) {
            campaignSpec.speedMultiplier + (newSurvivalSec / 60f) * 0.16f
        } else {
            when {
                newSurvivalSec < 20f -> 1.0f + (newSurvivalSec / 20f) * 0.14f
                newSurvivalSec < 40f -> 1.15f + ((newSurvivalSec - 20f) / 20f) * 0.25f
                newSurvivalSec < 60f -> 1.40f + ((newSurvivalSec - 40f) / 20f) * 0.25f
                else -> (1.65f + ((newSurvivalSec - 60f) / 60f) * 0.45f).coerceAtMost(2.55f)
            }
        }

        // Smooth ship tracking & banking
        val margin = 0.075f
        val prevShipX = world.shipX
        val trackRate = (22f * ship.speedMultiplier).coerceIn(14f, 32f)
        val newShipX = (prevShipX + (targetShipX - prevShipX) * (simDt * trackRate).coerceAtMost(1f))
            .coerceIn(margin, 1f - margin)
        val shipVx = (newShipX - prevShipX) / simDt.coerceAtLeast(0.0005f)
        val targetBank = (shipVx * 18f).coerceIn(-22f, 22f)
        val newBank = world.shipBankAngleDeg + (targetBank - world.shipBankAngleDeg) * (simDt * 12f).coerceAtMost(1f)

        // Power-up & temporary weapon timers
        val nextTempWeaponRem = (world.activePowerUps.temporaryWeaponRemainingSec - simDt).coerceAtLeast(0f)
        var activePowerUps = ActivePowerUps(
            shieldRemainingSec = (world.activePowerUps.shieldRemainingSec - simDt).coerceAtLeast(0f),
            magnetRemainingSec = (world.activePowerUps.magnetRemainingSec - simDt).coerceAtLeast(0f),
            doubleScoreRemainingSec = (world.activePowerUps.doubleScoreRemainingSec - simDt).coerceAtLeast(0f),
            temporaryWeapon = if (nextTempWeaponRem > 0f) world.activePowerUps.temporaryWeapon else null,
            temporaryWeaponRemainingSec = nextTempWeaponRem
        )

        val floatingTexts = world.floatingTexts.toMutableList()
        val particles = world.particles.toMutableList()

        // Eclipse periodic Aegis shield recharge
        if (ship.id == ShipId.ECLIPSE && newSurvivalSec >= nextEclipseShieldSec) {
            nextEclipseShieldSec += 28f
            activePowerUps = activePowerUps.copy(
                shieldRemainingSec = maxOf(activePowerUps.shieldRemainingSec, 3.5f)
            )
            onSoundEffect(SoundEffect.POWERUP_ACTIVATE)
            floatingTexts.add(
                FloatingScoreText(
                    id = nextEntityId++,
                    x = newShipX,
                    y = (world.shipY - 0.07f).coerceAtLeast(0.14f),
                    text = "AEGIS SHIELD",
                    lifeSec = 1.0f,
                    maxLifeSec = 1.0f,
                    isBonus = true
                )
            )
        }

        val invulnerableSec = (world.invulnerableSec - simDt).coerceAtLeast(0f)
        var nextShakeSec = (world.screenShakeSec - dt).coerceAtLeast(0f)
        var nextShakeIntensity = if (nextShakeSec > 0f) world.screenShakeIntensity else 0f
        var nextFlashAlpha = (world.screenFlashAlpha - dt * 1.8f).coerceAtLeast(0f)
        var nextSlowMoOut = nextSlowMo

        fun raiseShake(durationSec: Float, intensity: Float) {
            if (durationSec > nextShakeSec) nextShakeSec = durationSec
            if (intensity > nextShakeIntensity) nextShakeIntensity = intensity
        }

        val nextBossAnnSec = (world.bossAnnouncementSec - dt).coerceAtLeast(0f)
        var bossAnnouncement = if (nextBossAnnSec > 0f) world.bossAnnouncementText else null

        // Combo timers
        var comboCount = world.comboCount
        var comboMultiplier = world.comboMultiplier
        var comboTimerSec = (world.comboTimerSec - simDt).coerceAtLeast(0f)
        var maxComboThisRun = world.maxComboThisRun
        if (comboCount > 0 && comboTimerSec <= 0f) {
            comboCount = 0
            comboMultiplier = 1
        }
        var comboAnnSec = (world.comboAnnouncementSec - dt).coerceAtLeast(0f)
        var comboAnnText = if (comboAnnSec > 0f) world.comboAnnouncementText else null

        // Background layers
        val bgSpeedBoost = 1f + (speedMultiplier - 1f) * 0.55f
        val updatedStars = stepStars(world.bgStars, simDt, bgSpeedBoost)
        val updatedNebulae = stepNebulae(world.nebulae, simDt)
        val updatedPlanets = stepPlanets(world.planets, simDt)

        // Custom Engine Trail exhaust particles
        exhaustTimer -= simDt
        if (exhaustTimer <= 0f) {
            exhaustTimer = 0.028f
            val spread = (random.nextFloat() - 0.5f) * 0.016f
            val exhaustColor = when (world.selectedTrail) {
                EngineTrail.PLASMA_CYAN -> if (random.nextBoolean()) ParticleColor.CYAN else ParticleColor.BLUE
                EngineTrail.VIOLET_NEBULA -> ParticleColor.MAGENTA
                EngineTrail.SOLAR_FLARE -> if (random.nextBoolean()) ParticleColor.GOLD else ParticleColor.ORANGE
                EngineTrail.EMERALD_ION -> ParticleColor.EMERALD
                EngineTrail.HYPER_PRISM -> listOf(
                    ParticleColor.CYAN,
                    ParticleColor.MAGENTA,
                    ParticleColor.GOLD,
                    ParticleColor.EMERALD
                )[random.nextInt(4)]
            }
            particles.add(
                FxParticle(
                    x = newShipX + spread,
                    y = world.shipY + 0.042f,
                    vx = spread * 1.4f,
                    vy = 0.22f + random.nextFloat() * 0.12f,
                    radiusW = 0.009f + random.nextFloat() * 0.008f,
                    lifeSec = 0.26f,
                    maxLifeSec = 0.26f,
                    colorType = exhaustColor
                )
            )
        }

        // Survival passive score & milestone coin rewards
        var scoreGain = 0
        var coinsGain = 0
        survivalScoreTimer += simDt
        if (survivalScoreTimer >= 0.5f) {
            survivalScoreTimer -= 0.5f
            scoreGain += if (activePowerUps.isDoubleScoreActive) 2 else 1
        }

        if (newSurvivalSec >= nextMilestoneSec) {
            val milestoneReward = when {
                nextMilestoneSec <= 30 -> 15
                nextMilestoneSec <= 60 -> 25
                nextMilestoneSec <= 90 -> 35
                else -> 45
            }
            coinsGain += milestoneReward
            nextMilestoneSec += 30
            onSoundEffect(SoundEffect.COIN_COLLECT)
            floatingTexts.add(
                FloatingScoreText(
                    id = nextEntityId++,
                    x = 0.5f,
                    y = 0.25f,
                    text = "+$milestoneReward COINS",
                    lifeSec = 1.2f,
                    maxLifeSec = 1.2f,
                    isBonus = true
                )
            )
        }

        // Boss Spawning (Campaign Bosses OR Survival Milestone Bosses)
        var activeBoss = world.activeBoss
        var campaignLevel = world.campaignLevel
        var campaignBossSpawned = world.campaignBossSpawned
        var bossAnnSecOut = nextBossAnnSec

        if (isCampaign && campaignSpec != null) {
            val bossKind = campaignSpec.bossKind
            val bossTriggerSec = if (campaignSpec.levelNumber == 10) 3.5f else 11.0f
            if (bossKind != null && activeBoss == null && !campaignBossSpawned && newSurvivalSec >= bossTriggerSec) {
                campaignBossSpawned = true
                val bossHp = bossKind.baseHp
                activeBoss = BossEntity(
                    id = nextEntityId++,
                    kind = bossKind,
                    x = 0.5f,
                    y = -0.14f,
                    targetY = 0.19f,
                    vx = 0.17f + (campaignSpec.levelNumber * 0.015f),
                    radiusW = if (bossKind == BossKind.COSMIC_OVERLORD) 0.145f else 0.125f,
                    hp = bossHp,
                    maxHp = bossHp,
                    phase = 1,
                    attackTimerSec = 1.5f,
                    attackPatternIndex = 0,
                    hitFlashSec = 0f,
                    ageSec = 0f
                )
                bossAnnouncement = if (bossKind == BossKind.COSMIC_OVERLORD) {
                    "FINAL BOSS: ${bossKind.displayName}"
                } else {
                    "WARNING: ${bossKind.displayName}"
                }
                bossAnnSecOut = 2.6f
                raiseShake(0.22f, 0.52f)
                onSoundEffect(SoundEffect.BOSS_WARNING)
            }
        } else {
            if (activeBoss == null && newSurvivalSec >= nextBossSpawnSec) {
                val bossKinds = BossKind.entries
                val kind = bossKinds[(campaignLevel - 1) % bossKinds.size]
                val cycleMultiplier = 1f + ((campaignLevel - 1) / bossKinds.size) * 0.45f
                val bossHp = kind.baseHp * cycleMultiplier

                activeBoss = BossEntity(
                    id = nextEntityId++,
                    kind = kind,
                    x = 0.5f,
                    y = -0.14f,
                    targetY = 0.19f,
                    vx = 0.16f + (campaignLevel * 0.02f).coerceAtMost(0.14f),
                    radiusW = if (kind == BossKind.COSMIC_OVERLORD) 0.145f else 0.125f,
                    hp = bossHp,
                    maxHp = bossHp,
                    phase = 1,
                    attackTimerSec = 1.6f,
                    attackPatternIndex = 0,
                    hitFlashSec = 0f,
                    ageSec = 0f
                )
                bossAnnouncement = "WARNING: ${kind.displayName}"
                bossAnnSecOut = 2.4f
                raiseShake(0.20f, 0.48f)
                onSoundEffect(SoundEffect.BOSS_WARNING)
            }
        }

        // Regular Spawners
        val asteroids = world.asteroids.toMutableList()
        asteroidSpawnTimer -= simDt
        if (asteroidSpawnTimer <= 0f) {
            val baseInterval = if (isCampaign && campaignSpec != null) {
                val interval = (if (activeBoss != null) 1.35f else 0.85f) / campaignSpec.spawnRateMultiplier
                interval.coerceAtLeast(0.32f)
            } else {
                when {
                    activeBoss != null -> 1.35f
                    newSurvivalSec < 20f -> 0.98f
                    newSurvivalSec < 40f -> 0.78f
                    newSurvivalSec < 60f -> 0.58f
                    else -> (0.52f - (newSurvivalSec - 60f) * 0.0028f).coerceAtLeast(0.28f)
                }
            }
            asteroidSpawnTimer = baseInterval * (0.82f + random.nextFloat() * 0.36f)
            spawnAsteroid(
                list = asteroids,
                survivalSec = newSurvivalSec,
                speedMultiplier = speedMultiplier,
                swayBonus = campaignSpec?.swayIntensity ?: 1.0f,
                levelBias = campaignSpec?.levelNumber ?: 1
            )

            if (activeBoss == null && (newSurvivalSec >= 45f || (campaignSpec != null && campaignSpec.levelNumber >= 4)) && random.nextFloat() < 0.30f) {
                spawnAsteroid(
                    list = asteroids,
                    survivalSec = newSurvivalSec,
                    speedMultiplier = speedMultiplier,
                    swayBonus = campaignSpec?.swayIntensity ?: 1.0f,
                    levelBias = campaignSpec?.levelNumber ?: 1
                )
            }
        }

        val collectibles = world.collectibles.toMutableList()
        collectibleSpawnTimer -= simDt
        if (collectibleSpawnTimer <= 0f) {
            collectibleSpawnTimer = 1.05f + random.nextFloat() * 0.85f
            spawnCollectible(collectibles, speedMultiplier)
        }

        val powerUps = world.powerUps.toMutableList()
        powerUpSpawnTimer -= simDt
        if (powerUpSpawnTimer <= 0f) {
            powerUpSpawnTimer = 10.5f + random.nextFloat() * 5.0f
            spawnPowerUp(powerUps, speedMultiplier)
        }

        val weaponUpgrades = world.weaponUpgrades.toMutableList()
        weaponUpgradeSpawnTimer -= simDt
        if (weaponUpgradeSpawnTimer <= 0f) {
            weaponUpgradeSpawnTimer = 13.5f + random.nextFloat() * 6.0f
            spawnWeaponUpgrade(weaponUpgrades, speedMultiplier)
        }

        // Boss Movement, Phase Transition & Telegraphed Attacks
        val bossWarnings = world.bossWarnings.toMutableList()
        val enemyProjectiles = world.enemyProjectiles.toMutableList()

        if (activeBoss != null) {
            val boss = activeBoss
            val age = boss.ageSec + simDt
            val ny = if (boss.y < boss.targetY) {
                (boss.y + 0.22f * simDt).coerceAtMost(boss.targetY)
            } else {
                boss.targetY + sin(age * 1.8f) * 0.018f
            }

            var nvx = boss.vx
            var nx = boss.x + nvx * simDt
            val minBx = 0.16f
            val maxBx = 0.84f
            if (nx < minBx) {
                nx = minBx
                nvx = abs(nvx)
            } else if (nx > maxBx) {
                nx = maxBx
                nvx = -abs(nvx)
            }

            val nextPhase = if (boss.hp <= boss.maxHp * 0.5f) 2 else 1
            if (nextPhase == 2 && boss.phase == 1) {
                bossAnnouncement = "${boss.kind.displayName}: PHASE II"
                bossAnnSecOut = 1.8f
                raiseShake(0.24f, 0.55f)
                onSoundEffect(SoundEffect.BOSS_WARNING)
                nvx *= 1.35f
            }

            var nextAttackTimer = boss.attackTimerSec - simDt
            var nextPatternIdx = boss.attackPatternIndex
            if (boss.y >= boss.targetY - 0.02f && nextAttackTimer <= 0f) {
                val baseCd = when (boss.kind) {
                    BossKind.IRON_DREADNOUGHT -> 2.1f
                    BossKind.VOID_SENTINEL -> 1.9f
                    BossKind.CRIMSON_LEVIATHAN -> 1.75f
                    BossKind.CHRONO_VORTEX -> 1.6f
                    BossKind.OMEGA_OBLITERATOR -> 1.45f
                    BossKind.COSMIC_OVERLORD -> 1.32f
                }
                nextAttackTimer = if (nextPhase == 2) baseCd * 0.72f else baseCd

                when (nextPatternIdx % 4) {
                    0 -> {
                        val count = when {
                            boss.kind == BossKind.COSMIC_OVERLORD && nextPhase == 2 -> 7
                            nextPhase == 2 -> 5
                            else -> 3
                        }
                        val spread = if (nextPhase == 2) 0.21f else 0.16f
                        for (k in 0 until count) {
                            val offsetIdx = k - (count - 1) / 2f
                            enemyProjectiles.add(
                                EnemyProjectile(
                                    id = nextEntityId++,
                                    x = nx,
                                    y = ny + boss.radiusW * 0.6f,
                                    vx = offsetIdx * spread,
                                    vy = 0.34f + nextPhase * 0.04f,
                                    radiusW = 0.020f,
                                    kind = EnemyProjectileKind.PLASMA_ORB,
                                    lifeSec = 4.5f
                                )
                            )
                        }
                    }

                    1 -> {
                        val laneX = newShipX.coerceIn(0.12f, 0.88f)
                        bossWarnings.add(
                            BossWarning(
                                id = nextEntityId++,
                                x = laneX,
                                widthW = 0.055f,
                                label = "LASER BEAM",
                                remainingSec = 0.90f,
                                maxSec = 0.90f,
                                attackType = EnemyProjectileKind.LASER_BEAM
                            )
                        )
                        if (boss.kind == BossKind.COSMIC_OVERLORD && nextPhase == 2) {
                            val secondLane = (laneX + if (laneX > 0.5f) -0.26f else 0.26f).coerceIn(0.12f, 0.88f)
                            bossWarnings.add(
                                BossWarning(
                                    id = nextEntityId++,
                                    x = secondLane,
                                    widthW = 0.055f,
                                    label = "LASER BEAM",
                                    remainingSec = 0.90f,
                                    maxSec = 0.90f,
                                    attackType = EnemyProjectileKind.LASER_BEAM
                                )
                            )
                        }
                        raiseShake(0.16f, 0.40f)
                        onSoundEffect(SoundEffect.BOSS_WARNING)
                    }

                    2 -> {
                        bossWarnings.add(
                            BossWarning(
                                id = nextEntityId++,
                                x = nx,
                                widthW = 0.05f,
                                label = "MISSILE LOCK",
                                remainingSec = 0.65f,
                                maxSec = 0.65f,
                                attackType = EnemyProjectileKind.HOMING_MISSILE
                            )
                        )
                        raiseShake(0.14f, 0.36f)
                    }

                    else -> {
                        val drops = if (nextPhase == 2) 3 else 2
                        repeat(drops) {
                            spawnAsteroid(
                                list = asteroids,
                                survivalSec = newSurvivalSec + 20f,
                                speedMultiplier = speedMultiplier * 1.1f,
                                swayBonus = campaignSpec?.swayIntensity ?: 1.0f,
                                levelBias = campaignSpec?.levelNumber ?: 1
                            )
                        }
                    }
                }
                nextPatternIdx++
            }

            activeBoss = boss.copy(
                x = nx,
                y = ny,
                vx = nvx,
                phase = nextPhase,
                attackTimerSec = nextAttackTimer,
                attackPatternIndex = nextPatternIdx,
                hitFlashSec = (boss.hitFlashSec - simDt).coerceAtLeast(0f),
                ageSec = age
            )
        }

        // Step Boss Warnings -> Fire telegraphed attacks
        val remainingWarnings = ArrayList<BossWarning>(bossWarnings.size)
        for (warn in bossWarnings) {
            val nextRem = warn.remainingSec - simDt
            if (nextRem <= 0f) {
                when (warn.attackType) {
                    EnemyProjectileKind.LASER_BEAM -> {
                        enemyProjectiles.add(
                            EnemyProjectile(
                                id = nextEntityId++,
                                x = warn.x,
                                y = (activeBoss?.y ?: 0.18f) + 0.06f,
                                vx = 0f,
                                vy = 1.15f,
                                radiusW = 0.026f,
                                kind = EnemyProjectileKind.LASER_BEAM,
                                lifeSec = 2.0f
                            )
                        )
                        raiseShake(0.20f, 0.50f)
                        onSoundEffect(SoundEffect.ENERGY_BLAST_SHOOT)
                    }

                    EnemyProjectileKind.HOMING_MISSILE -> {
                        val originX = activeBoss?.x ?: warn.x
                        val originY = (activeBoss?.y ?: 0.18f) + 0.08f
                        enemyProjectiles.add(
                            EnemyProjectile(
                                id = nextEntityId++,
                                x = originX,
                                y = originY,
                                vx = 0f,
                                vy = 0.34f,
                                radiusW = 0.020f,
                                kind = EnemyProjectileKind.HOMING_MISSILE,
                                lifeSec = 4.2f,
                                homingDurationSec = 1.5f
                            )
                        )
                        raiseShake(0.15f, 0.38f)
                        onSoundEffect(SoundEffect.MISSILE_LAUNCH)
                    }

                    EnemyProjectileKind.PLASMA_ORB -> Unit
                }
            } else {
                remainingWarnings.add(warn.copy(remainingSec = nextRem))
            }
        }

        // Step Player Lasers & Homing Missiles
        val activeLasers = ArrayList<LaserBolt>(world.lasers.size)
        for (laser in world.lasers) {
            var vx = laser.vx
            var vy = laser.vy

            if (laser.isHoming) {
                var targetX: Float? = null
                var targetY: Float? = null
                var bestDistSq = Float.MAX_VALUE

                val curBoss = activeBoss
                if (curBoss != null) {
                    val dx = curBoss.x - laser.x
                    val dy = (curBoss.y - laser.y) / safeAspect
                    bestDistSq = dx * dx + dy * dy
                    targetX = curBoss.x
                    targetY = curBoss.y
                }
                for (ast in asteroids) {
                    if (ast.y < laser.y + 0.05f) {
                        val dx = ast.x - laser.x
                        val dy = (ast.y - laser.y) / safeAspect
                        val dSq = dx * dx + dy * dy
                        if (dSq < bestDistSq) {
                            bestDistSq = dSq
                            targetX = ast.x
                            targetY = ast.y
                        }
                    }
                }
                if (targetX != null && targetY != null) {
                    val dx = targetX - laser.x
                    val dy = (targetY - laser.y) / safeAspect
                    val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
                    val speed = 0.92f
                    val desiredVx = (dx / dist) * speed
                    val desiredVy = ((dy / dist) * speed * safeAspect)
                    vx += (desiredVx - vx) * (simDt * 7.5f).coerceAtMost(1f)
                    vy += (desiredVy - vy) * (simDt * 7.5f).coerceAtMost(1f)
                }
            }

            val lx = laser.x + vx * simDt
            val ly = laser.y + vy * simDt
            val nextLife = laser.lifeSec - simDt
            if (nextLife > 0f && ly >= -0.06f && ly <= 1.06f && lx >= -0.05f && lx <= 1.05f) {
                activeLasers.add(laser.copy(x = lx, y = ly, vx = vx, vy = vy, lifeSec = nextLife))
            }
        }

        // Resolve Player Laser vs Boss & Asteroids
        val survivingLasers = ArrayList<LaserBolt>(activeLasers.size)
        var destroyedCountGain = 0
        var bossesDefeatedGain = 0

        for (laser in activeLasers) {
            var consumed = false

            val boss = activeBoss
            if (boss != null) {
                val dx = laser.x - boss.x
                val dy = (laser.y - boss.y) / safeAspect
                val hitR = laser.radiusW + boss.radiusW * 0.88f
                if (dx * dx + dy * dy <= hitR * hitR) {
                    consumed = true
                    val remHp = boss.hp - laser.damage
                    spawnBurst(
                        particles = particles,
                        x = laser.x,
                        y = laser.y,
                        count = if (laser.weaponType == WeaponType.PLASMA_CANNON || laser.isHoming) 10 else 5,
                        color = if (laser.isHoming) ParticleColor.ORANGE else ParticleColor.CYAN,
                        speedScale = 0.28f
                    )
                    if (remHp <= 0f) {
                        onSoundEffect(SoundEffect.BOSS_DEFEAT)
                        spawnExplosion(particles, boss.x, boss.y, major = true)
                        raiseShake(0.65f, 1.0f)
                        nextFlashAlpha = 0.62f
                        nextSlowMoOut = 0.42f
                        bossesDefeatedGain++

                        val powerUpMult = if (activePowerUps.isDoubleScoreActive) 2 else 1
                        val bossScore = boss.kind.rewardScore * powerUpMult
                        scoreGain += bossScore
                        coinsGain += boss.kind.rewardCoins

                        floatingTexts.add(
                            FloatingScoreText(
                                id = nextEntityId++,
                                x = boss.x,
                                y = boss.y,
                                text = "+$bossScore / +${boss.kind.rewardCoins}C",
                                lifeSec = 1.4f,
                                maxLifeSec = 1.4f,
                                isBonus = true
                            )
                        )
                        bossAnnouncement = if (isCampaign) {
                            "${boss.kind.displayName} DEFEATED!"
                        } else {
                            "SECTOR $campaignLevel CLEARED!"
                        }
                        bossAnnSecOut = 2.4f
                        if (!isCampaign) {
                            campaignLevel += 1
                            nextBossSpawnSec = newSurvivalSec + 28f
                        }

                        repeat(4) { idx ->
                            collectibles.add(
                                Collectible(
                                    id = nextEntityId++,
                                    x = (boss.x + (idx - 1.5f) * 0.07f).coerceIn(0.08f, 0.92f),
                                    y = boss.y + 0.02f,
                                    vx = (idx - 1.5f) * 0.05f,
                                    vy = 0.22f,
                                    radiusW = 0.028f,
                                    rotationRad = 0f,
                                    kind = CollectibleKind.COSMIC_COIN,
                                    pulsePhase = 0f
                                )
                            )
                        }
                        repeat(4) { idx ->
                            collectibles.add(
                                Collectible(
                                    id = nextEntityId++,
                                    x = (boss.x + (idx - 1.5f) * 0.06f).coerceIn(0.08f, 0.92f),
                                    y = boss.y - 0.02f,
                                    vx = (idx - 1.5f) * 0.04f,
                                    vy = 0.19f,
                                    radiusW = 0.030f,
                                    rotationRad = 0f,
                                    kind = CollectibleKind.GOLDEN_STAR,
                                    pulsePhase = 0f
                                )
                            )
                        }

                        activeBoss = null
                        remainingWarnings.clear()
                    } else {
                        activeBoss = boss.copy(hp = remHp, hitFlashSec = 0.08f)
                    }
                }
            }

            if (consumed) continue

            var hitIndex = -1
            for (i in asteroids.indices) {
                val ast = asteroids[i]
                val dx = laser.x - ast.x
                val dy = (laser.y - ast.y) / safeAspect
                val hitR = laser.radiusW + ast.radiusW * 0.92f
                if (dx * dx + dy * dy <= hitR * hitR) {
                    hitIndex = i
                    break
                }
            }

            if (hitIndex >= 0) {
                val ast = asteroids[hitIndex]
                val remainingHp = ast.hp - laser.damage
                val isHeavy = laser.weaponType == WeaponType.PLASMA_CANNON || laser.isHoming
                spawnBurst(
                    particles = particles,
                    x = laser.x,
                    y = laser.y,
                    count = if (isHeavy) 12 else 6,
                    color = if (laser.isHoming) ParticleColor.ORANGE else ParticleColor.CYAN,
                    speedScale = 0.30f
                )
                if (isHeavy) {
                    particles.add(
                        FxParticle(
                            x = laser.x,
                            y = laser.y,
                            vx = 0f,
                            vy = 0f,
                            radiusW = 0.08f,
                            lifeSec = 0.22f,
                            maxLifeSec = 0.22f,
                            colorType = ParticleColor.CYAN,
                            isRing = true
                        )
                    )
                }

                if (remainingHp <= 0f) {
                    asteroids.removeAt(hitIndex)
                    destroyedCountGain++
                    onSoundEffect(SoundEffect.ASTEROID_DESTROY)

                    // Combo Multiplier Progression
                    val prevMult = comboMultiplier
                    comboCount += 1
                    comboTimerSec = ComboSystem.COMBO_WINDOW_SEC
                    comboMultiplier = ComboSystem.multiplierForCount(comboCount)
                    maxComboThisRun = maxOf(maxComboThisRun, comboMultiplier)

                    if (comboMultiplier > prevMult) {
                        val tierBanner = ComboSystem.announcementForMultiplier(comboMultiplier)
                        if (tierBanner != null) {
                            comboAnnText = tierBanner
                            comboAnnSec = 1.7f
                            onSoundEffect(SoundEffect.CRYSTAL_COLLECT)
                            spawnBurst(particles, ast.x, ast.y, 16, ParticleColor.GOLD, speedScale = 0.48f)
                            particles.add(
                                FxParticle(
                                    x = ast.x,
                                    y = ast.y,
                                    vx = 0f,
                                    vy = 0f,
                                    radiusW = 0.14f,
                                    lifeSec = 0.32f,
                                    maxLifeSec = 0.32f,
                                    colorType = ParticleColor.GOLD,
                                    isRing = true
                                )
                            )
                        }
                    }

                    val isLargeOrMagma = ast.kind == AsteroidKind.LARGE_SLOW || ast.kind == AsteroidKind.MAGMA_CRACKED
                    if (isLargeOrMagma) {
                        raiseShake(0.18f, 0.46f)
                        particles.add(
                            FxParticle(
                                x = ast.x,
                                y = ast.y,
                                vx = 0f,
                                vy = 0f,
                                radiusW = ast.radiusW * 1.85f,
                                lifeSec = 0.34f,
                                maxLifeSec = 0.34f,
                                colorType = ParticleColor.ORANGE,
                                isRing = true
                            )
                        )
                    } else {
                        raiseShake(0.07f, 0.18f)
                    }

                    val debrisCount = if (ast.kind == AsteroidKind.LARGE_SLOW) 18 else 11
                    spawnBurst(particles, ast.x, ast.y, debrisCount, ParticleColor.ROCK_GREY, speedScale = 0.42f)
                    spawnBurst(
                        particles,
                        ast.x,
                        ast.y,
                        if (ast.kind == AsteroidKind.MAGMA_CRACKED) 10 else 6,
                        ParticleColor.ORANGE,
                        speedScale = 0.35f
                    )

                    val baseKillPts = when (ast.kind) {
                        AsteroidKind.SMALL_FAST -> 15
                        AsteroidKind.MEDIUM_IRREGULAR -> 25
                        AsteroidKind.MAGMA_CRACKED -> 35
                        AsteroidKind.LARGE_SLOW -> 50
                    } + if (ship.id == ShipId.PULSAR) 10 else 0
                    val powerUpMult = if (activePowerUps.isDoubleScoreActive) 2 else 1
                    val pts = baseKillPts * comboMultiplier * powerUpMult
                    scoreGain += pts

                    val label = if (comboMultiplier > 1) "+$pts (${comboMultiplier}X)" else "+$pts"
                    floatingTexts.add(
                        FloatingScoreText(
                            id = nextEntityId++,
                            x = ast.x,
                            y = ast.y.coerceAtLeast(0.12f),
                            text = label,
                            lifeSec = 0.78f,
                            maxLifeSec = 0.78f,
                            isBonus = comboMultiplier > 1 || isLargeOrMagma || powerUpMult > 1
                        )
                    )

                    if (isLargeOrMagma) {
                        val comboCoinBonus = if (comboMultiplier >= 5) 1 else 0
                        coinsGain += (if (ship.id == ShipId.NOVA) 2 else 1) + comboCoinBonus
                    } else if (comboMultiplier >= 10) {
                        coinsGain += 1
                    }
                    val dropChance = when (ast.kind) {
                        AsteroidKind.LARGE_SLOW -> 0.65f
                        AsteroidKind.MAGMA_CRACKED -> 0.55f
                        AsteroidKind.MEDIUM_IRREGULAR -> 0.35f
                        AsteroidKind.SMALL_FAST -> 0.22f
                    } + if (ship.id == ShipId.NOVA) 0.12f else 0f

                    if (random.nextFloat() < dropChance) {
                        collectibles.add(
                            Collectible(
                                id = nextEntityId++,
                                x = ast.x.coerceIn(0.06f, 0.94f),
                                y = ast.y,
                                vx = (random.nextFloat() - 0.5f) * 0.04f,
                                vy = 0.20f,
                                radiusW = 0.028f,
                                rotationRad = 0f,
                                kind = CollectibleKind.COSMIC_COIN,
                                pulsePhase = 0f
                            )
                        )
                    }
                } else {
                    asteroids[hitIndex] = ast.copy(hp = remainingHp, hitFlashSec = 0.09f)
                }
            } else {
                survivingLasers.add(laser)
            }
        }

        // Step & Collide Collectibles
        var starsGain = 0
        val magnetRadiusW = 0.36f
        val updatedCollectibles = ArrayList<Collectible>(collectibles.size)
        for (item in collectibles) {
            var nx = item.x + item.vx * simDt
            var ny = item.y + item.vy * simDt
            val rot = (item.rotationRad + simDt * 2.4f) % GameWorldState.TWO_PI

            if (activePowerUps.isMagnetActive) {
                val dx = newShipX - nx
                val dy = (world.shipY - ny) / safeAspect
                val dist = sqrt(dx * dx + dy * dy)
                if (dist in 0.001f..magnetRadiusW) {
                    val pullSpeed = 0.95f
                    nx += (dx / dist) * pullSpeed * simDt
                    ny += ((dy / dist) * pullSpeed * safeAspect) * simDt
                }
            }

            nx = nx.coerceIn(item.radiusW + 0.02f, 1f - item.radiusW - 0.02f)

            val dx = nx - newShipX
            val dy = (ny - world.shipY) / safeAspect
            val hitDist = item.radiusW + world.shipHitRadiusW + 0.012f
            if (dx * dx + dy * dy <= hitDist * hitDist) {
                when (item.kind) {
                    CollectibleKind.GOLDEN_STAR -> {
                        val mult = if (activePowerUps.isDoubleScoreActive) 2 else 1
                        val pts = 10 * mult
                        scoreGain += pts
                        starsGain += 1
                        onSoundEffect(SoundEffect.STAR_COLLECT)
                        spawnBurst(particles, nx, ny, 10, ParticleColor.GOLD, speedScale = 0.32f)
                        floatingTexts.add(
                            FloatingScoreText(
                                id = nextEntityId++,
                                x = nx,
                                y = (ny - 0.03f).coerceAtLeast(0.12f),
                                text = "+$pts",
                                lifeSec = 0.85f,
                                maxLifeSec = 0.85f,
                                isBonus = mult > 1
                            )
                        )
                    }

                    CollectibleKind.BLUE_CRYSTAL -> {
                        val mult = if (activePowerUps.isDoubleScoreActive) 2 else 1
                        val pts = 50 * mult
                        scoreGain += pts
                        onSoundEffect(SoundEffect.CRYSTAL_COLLECT)
                        spawnBurst(particles, nx, ny, 14, ParticleColor.CYAN, speedScale = 0.38f)
                        floatingTexts.add(
                            FloatingScoreText(
                                id = nextEntityId++,
                                x = nx,
                                y = (ny - 0.03f).coerceAtLeast(0.12f),
                                text = "+$pts",
                                lifeSec = 0.85f,
                                maxLifeSec = 0.85f,
                                isBonus = true
                            )
                        )
                    }

                    CollectibleKind.COSMIC_COIN -> {
                        val coinAmt = if (ship.id == ShipId.NOVA) 6 else 5
                        coinsGain += coinAmt
                        onSoundEffect(SoundEffect.COIN_COLLECT)
                        spawnBurst(particles, nx, ny, 10, ParticleColor.GOLD, speedScale = 0.28f)
                        floatingTexts.add(
                            FloatingScoreText(
                                id = nextEntityId++,
                                x = nx,
                                y = (ny - 0.03f).coerceAtLeast(0.12f),
                                text = "+$coinAmt C",
                                lifeSec = 0.85f,
                                maxLifeSec = 0.85f,
                                isBonus = true
                            )
                        )
                    }
                }
            } else if (ny <= 1.08f) {
                updatedCollectibles.add(
                    item.copy(
                        x = nx,
                        y = ny,
                        rotationRad = rot,
                        pulsePhase = item.pulsePhase + simDt * 5f
                    )
                )
            }
        }

        // Step & Collide Power-ups
        var nextPowerUpsState = activePowerUps
        val updatedPowerUps = ArrayList<PowerUpItem>(powerUps.size)
        for (pu in powerUps) {
            val ny = pu.y + pu.vy * simDt
            val dx = pu.x - newShipX
            val dy = (ny - world.shipY) / safeAspect
            val hitDist = pu.radiusW + world.shipHitRadiusW + 0.012f
            if (dx * dx + dy * dy <= hitDist * hitDist) {
                onSoundEffect(SoundEffect.POWERUP_ACTIVATE)
                nextPowerUpsState = when (pu.kind) {
                    PowerUpKind.SHIELD -> nextPowerUpsState.copy(shieldRemainingSec = pu.kind.durationSec)
                    PowerUpKind.MAGNET -> nextPowerUpsState.copy(magnetRemainingSec = pu.kind.durationSec)
                    PowerUpKind.DOUBLE_SCORE -> nextPowerUpsState.copy(doubleScoreRemainingSec = pu.kind.durationSec)
                }
                val burstColor = when (pu.kind) {
                    PowerUpKind.SHIELD -> ParticleColor.CYAN
                    PowerUpKind.MAGNET -> ParticleColor.MAGENTA
                    PowerUpKind.DOUBLE_SCORE -> ParticleColor.GOLD
                }
                spawnBurst(particles, pu.x, ny, 16, burstColor, speedScale = 0.42f)
                floatingTexts.add(
                    FloatingScoreText(
                        id = nextEntityId++,
                        x = pu.x,
                        y = (ny - 0.04f).coerceAtLeast(0.12f),
                        text = pu.kind.label,
                        lifeSec = 1.05f,
                        maxLifeSec = 1.05f,
                        isBonus = true
                    )
                )
            } else if (ny <= 1.08f) {
                updatedPowerUps.add(pu.copy(y = ny, pulsePhase = pu.pulsePhase + simDt * 4.5f))
            }
        }

        // Step & Collide Collectible Weapon Pods
        val updatedWeaponUpgrades = ArrayList<WeaponUpgradeItem>(weaponUpgrades.size)
        for (wu in weaponUpgrades) {
            val ny = wu.y + wu.vy * simDt
            val dx = wu.x - newShipX
            val dy = (ny - world.shipY) / safeAspect
            val hitDist = wu.radiusW + world.shipHitRadiusW + 0.012f
            if (dx * dx + dy * dy <= hitDist * hitDist) {
                onSoundEffect(SoundEffect.POWERUP_ACTIVATE)
                val durationBonus = if (ship.id == ShipId.VORTEX) 1.25f else 1.0f
                nextPowerUpsState = nextPowerUpsState.copy(
                    temporaryWeapon = wu.weaponType,
                    temporaryWeaponRemainingSec = 10f * durationBonus
                )
                spawnBurst(particles, wu.x, ny, 16, ParticleColor.CYAN, speedScale = 0.44f)
                floatingTexts.add(
                    FloatingScoreText(
                        id = nextEntityId++,
                        x = wu.x,
                        y = (ny - 0.04f).coerceAtLeast(0.12f),
                        text = wu.weaponType.displayName,
                        lifeSec = 1.05f,
                        maxLifeSec = 1.05f,
                        isBonus = true
                    )
                )
            } else if (ny <= 1.08f) {
                updatedWeaponUpgrades.add(wu.copy(y = ny, pulsePhase = wu.pulsePhase + simDt * 4.5f))
            }
        }

        // Step & Collide Enemy Projectiles + Asteroids with Player Ship
        var livesRemaining = world.lives
        var nextInvulnerable = invulnerableSec
        var shipDestroyedNow = false
        var damageTakenGain = 0

        fun onPlayerDamaged() {
            damageTakenGain++
            // Reset combo upon taking damage
            comboCount = 0
            comboMultiplier = 1
            comboTimerSec = 0f
            comboAnnText = null
            comboAnnSec = 0f

            livesRemaining = (livesRemaining - 1).coerceAtLeast(0)
            nextInvulnerable = if (ship.id == ShipId.TITAN) 2.1f else 1.5f
            if (livesRemaining <= 0) {
                shipDestroyedNow = true
                raiseShake(0.58f, 1.0f)
                nextFlashAlpha = 0.55f
                nextSlowMoOut = 0.35f
                onSoundEffect(SoundEffect.EXPLOSION)
                spawnExplosion(particles, newShipX, world.shipY, major = true)
            } else {
                raiseShake(0.36f, 0.78f)
                nextFlashAlpha = 0.32f
                onSoundEffect(SoundEffect.ASTEROID_HIT)
                spawnBurst(particles, newShipX, world.shipY, 18, ParticleColor.ORANGE, speedScale = 0.48f)
                particles.add(
                    FxParticle(
                        x = newShipX, y = world.shipY, vx = 0f, vy = 0f,
                        radiusW = 0.12f, lifeSec = 0.35f, maxLifeSec = 0.35f,
                        colorType = ParticleColor.ORANGE, isRing = true
                    )
                )
            }
        }

        val survivingEnemyProjectiles = ArrayList<EnemyProjectile>(enemyProjectiles.size)
        for (ep in enemyProjectiles) {
            var evx = ep.vx
            var evy = ep.vy
            val homingRem = (ep.homingDurationSec - simDt).coerceAtLeast(0f)

            if (ep.kind == EnemyProjectileKind.HOMING_MISSILE && homingRem > 0f) {
                val dx = newShipX - ep.x
                val dy = (world.shipY - ep.y) / safeAspect
                val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
                val speed = 0.40f
                val desVx = (dx / dist) * speed
                val desVy = ((dy / dist) * speed * safeAspect)
                evx += (desVx - evx) * (simDt * 3.2f).coerceAtMost(1f)
                evy += (desVy - evy) * (simDt * 3.2f).coerceAtMost(1f)
            }

            val nx = ep.x + evx * simDt
            val ny = ep.y + evy * simDt
            val life = ep.lifeSec - simDt
            if (life <= 0f || ny > 1.08f || ny < -0.1f || nx < -0.1f || nx > 1.1f) {
                continue
            }

            val dx = nx - newShipX
            val dy = (ny - world.shipY) / safeAspect
            val hitDist = ep.radiusW + world.shipHitRadiusW
            if (dx * dx + dy * dy <= hitDist * hitDist) {
                if (nextPowerUpsState.isShieldActive) {
                    onSoundEffect(SoundEffect.SHIELD_DEFLECT)
                    spawnBurst(particles, nx, ny, 10, ParticleColor.CYAN, speedScale = 0.35f)
                    continue
                } else if (nextInvulnerable <= 0f) {
                    onPlayerDamaged()
                    continue
                }
            }
            survivingEnemyProjectiles.add(
                ep.copy(x = nx, y = ny, vx = evx, vy = evy, lifeSec = life, homingDurationSec = homingRem)
            )
        }

        val updatedAsteroids = ArrayList<Asteroid>(asteroids.size)
        for (ast in asteroids) {
            val age = ast.ageSec + simDt
            val swayVx = if (ast.swayAmplitude > 0f) {
                cos(age * ast.swayFrequency) * ast.swayAmplitude
            } else 0f

            var nx = ast.x + (ast.vx + swayVx) * simDt
            val ny = ast.y + ast.vy * simDt
            var nvx = ast.vx

            val minX = ast.radiusW + 0.015f
            val maxX = 1f - ast.radiusW - 0.015f
            if (nx < minX) {
                nx = minX
                nvx = abs(nvx)
            } else if (nx > maxX) {
                nx = maxX
                nvx = -abs(nvx)
            }

            val rot = (ast.rotationRad + ast.rotationSpeed * simDt) % GameWorldState.TWO_PI
            val nextHitFlash = (ast.hitFlashSec - simDt).coerceAtLeast(0f)

            val dx = nx - newShipX
            val dy = (ny - world.shipY) / safeAspect
            val hitDist = ast.radiusW * 0.86f + world.shipHitRadiusW

            if (dx * dx + dy * dy <= hitDist * hitDist) {
                if (nextPowerUpsState.isShieldActive) {
                    onSoundEffect(SoundEffect.SHIELD_DEFLECT)
                    spawnBurst(particles, nx, ny, 14, ParticleColor.CYAN, speedScale = 0.45f)
                    spawnBurst(particles, nx, ny, 8, ParticleColor.ROCK_GREY, speedScale = 0.35f)
                    particles.add(
                        FxParticle(
                            x = nx, y = ny, vx = 0f, vy = 0f,
                            radiusW = ast.radiusW * 1.4f, lifeSec = 0.25f, maxLifeSec = 0.25f,
                            colorType = ParticleColor.CYAN, isRing = true
                        )
                    )
                    raiseShake(0.14f, 0.32f)
                    continue
                } else if (nextInvulnerable <= 0f) {
                    spawnBurst(particles, nx, ny, 12, ParticleColor.ROCK_GREY, speedScale = 0.36f)
                    onPlayerDamaged()
                    continue
                }
            }

            if (ny <= 1.12f) {
                updatedAsteroids.add(
                    ast.copy(
                        x = nx,
                        y = ny,
                        vx = nvx,
                        rotationRad = rot,
                        hitFlashSec = nextHitFlash,
                        ageSec = age
                    )
                )
            }
        }

        val finalScore = world.score + scoreGain
        val totalAsteroidsNow = world.asteroidsDestroyed + destroyedCountGain
        val totalBossesNow = world.bossesDefeatedThisRun + bossesDefeatedGain
        val totalDamageNow = world.damageTakenThisRun + damageTakenGain

        // Check Campaign Level Victory
        var campaignWonNow = false
        if (isCampaign && campaignSpec != null && !shipDestroyedNow) {
            val metBoss = campaignSpec.bossKind == null || (campaignBossSpawned && activeBoss == null && totalBossesNow >= 1)
            val metSurvival = if (campaignSpec.bossKind != null) true else newSurvivalSec >= campaignSpec.targetSurvivalSec
            val metScore = if (campaignSpec.bossKind != null && bossesDefeatedGain > 0) true else finalScore >= campaignSpec.targetScore
            val metKills = totalAsteroidsNow >= campaignSpec.targetAsteroids
            if (metBoss && metSurvival && metScore && metKills) {
                campaignWonNow = true
                onSoundEffect(SoundEffect.SHIP_UNLOCK)
            }
        }

        if (shipDestroyedNow && !campaignWonNow) {
            val missionCompletionCoins = if (finalScore >= 40) (finalScore / 60).coerceAtLeast(5) else 0
            coinsGain += missionCompletionCoins
        }

        val finalParticles = stepParticles(particles, dt)
        val finalTexts = stepFloatingTexts(floatingTexts, dt)
        val nextPhase = when {
            shipDestroyedNow -> GamePhase.GAME_OVER
            campaignWonNow -> GamePhase.VICTORY
            else -> GamePhase.PLAYING
        }

        val earnedStars = if (campaignWonNow && campaignSpec != null) {
            when {
                finalScore >= campaignSpec.threeStarScore && totalDamageNow <= 1 -> 3
                finalScore >= campaignSpec.twoStarScore -> 2
                else -> 1
            }
        } else 0

        world = world.copy(
            phase = nextPhase,
            campaignBossSpawned = campaignBossSpawned,
            campaignVictoryStars = if (campaignWonNow) earnedStars else world.campaignVictoryStars,
            damageTakenThisRun = totalDamageNow,
            shipX = newShipX,
            shipBankAngleDeg = newBank,
            invulnerableSec = nextInvulnerable,
            screenShakeSec = nextShakeSec,
            screenShakeIntensity = nextShakeIntensity,
            screenFlashAlpha = nextFlashAlpha,
            slowMoSec = nextSlowMoOut,
            shipDestroyed = shipDestroyedNow,
            lives = livesRemaining,
            score = finalScore,
            starsCollected = world.starsCollected + starsGain,
            coinsEarnedThisRun = world.coinsEarnedThisRun + coinsGain,
            asteroidsDestroyed = totalAsteroidsNow,
            bossesDefeatedThisRun = totalBossesNow,
            campaignLevel = campaignLevel,
            survivalTimeSec = newSurvivalSec,
            difficultyLevel = difficultyLevel,
            comboCount = comboCount,
            comboMultiplier = comboMultiplier,
            comboTimerSec = comboTimerSec,
            maxComboThisRun = maxComboThisRun,
            comboAnnouncementText = comboAnnText,
            comboAnnouncementSec = comboAnnSec,
            activePowerUps = nextPowerUpsState,
            activeBoss = activeBoss,
            bossAnnouncementText = bossAnnouncement,
            bossAnnouncementSec = bossAnnSecOut,
            enemyProjectiles = survivingEnemyProjectiles,
            bossWarnings = remainingWarnings,
            lasers = survivingLasers,
            asteroids = updatedAsteroids,
            collectibles = updatedCollectibles,
            powerUps = updatedPowerUps,
            weaponUpgrades = updatedWeaponUpgrades,
            particles = finalParticles,
            floatingTexts = finalTexts,
            bgStars = updatedStars,
            nebulae = updatedNebulae,
            planets = updatedPlanets,
            totalTimeSec = newTotalTimeSec
        )

        return GameStepResult(justEnded = shipDestroyedNow, justWon = campaignWonNow)
    }

    private fun spawnAsteroid(
        list: MutableList<Asteroid>,
        survivalSec: Float,
        speedMultiplier: Float,
        swayBonus: Float = 1.0f,
        levelBias: Int = 1
    ) {
        val roll = random.nextFloat()
        val effectiveSec = survivalSec + (levelBias - 1) * 8f
        val kind = when {
            effectiveSec < 20f -> {
                if (roll < 0.45f) AsteroidKind.SMALL_FAST
                else if (roll < 0.85f) AsteroidKind.MEDIUM_IRREGULAR
                else AsteroidKind.LARGE_SLOW
            }
            effectiveSec < 40f -> {
                when {
                    roll < 0.35f -> AsteroidKind.SMALL_FAST
                    roll < 0.65f -> AsteroidKind.MEDIUM_IRREGULAR
                    roll < 0.84f -> AsteroidKind.LARGE_SLOW
                    else -> AsteroidKind.MAGMA_CRACKED
                }
            }
            else -> {
                when {
                    roll < 0.28f -> AsteroidKind.SMALL_FAST
                    roll < 0.54f -> AsteroidKind.MEDIUM_IRREGULAR
                    roll < 0.78f -> AsteroidKind.LARGE_SLOW
                    else -> AsteroidKind.MAGMA_CRACKED
                }
            }
        }

        val radiusW = when (kind) {
            AsteroidKind.SMALL_FAST -> 0.036f + random.nextFloat() * 0.010f
            AsteroidKind.MEDIUM_IRREGULAR -> 0.052f + random.nextFloat() * 0.012f
            AsteroidKind.LARGE_SLOW -> 0.074f + random.nextFloat() * 0.016f
            AsteroidKind.MAGMA_CRACKED -> 0.056f + random.nextFloat() * 0.016f
        }

        val hpScale = 1f + (effectiveSec / 60f) * 0.36f
        val baseHp = when (kind) {
            AsteroidKind.SMALL_FAST -> if (effectiveSec > 35f) 1.8f else 1.0f
            AsteroidKind.MEDIUM_IRREGULAR -> 2.8f * hpScale
            AsteroidKind.MAGMA_CRACKED -> 3.8f * hpScale
            AsteroidKind.LARGE_SLOW -> 5.8f * hpScale
        }

        val baseVy = when (kind) {
            AsteroidKind.SMALL_FAST -> 0.34f + random.nextFloat() * 0.08f
            AsteroidKind.MEDIUM_IRREGULAR -> 0.25f + random.nextFloat() * 0.06f
            AsteroidKind.LARGE_SLOW -> 0.17f + random.nextFloat() * 0.04f
            AsteroidKind.MAGMA_CRACKED -> 0.24f + random.nextFloat() * 0.07f
        }

        val vxRange = if (effectiveSec >= 20f) 0.14f else 0.05f
        val vx = (random.nextFloat() * 2f - 1f) * vxRange
        val swayAmp = if ((effectiveSec >= 35f || swayBonus > 1.1f) && kind == AsteroidKind.SMALL_FAST && random.nextFloat() < 0.45f) {
            0.09f * swayBonus
        } else 0f

        val minX = radiusW + 0.025f
        val maxX = 1f - radiusW - 0.025f
        val x = minX + random.nextFloat() * (maxX - minX)

        val vertexCount = when (kind) {
            AsteroidKind.SMALL_FAST -> 7
            AsteroidKind.MEDIUM_IRREGULAR -> 9
            AsteroidKind.LARGE_SLOW -> 11
            AsteroidKind.MAGMA_CRACKED -> 10
        }
        val vertexScales = List(vertexCount) { 0.78f + random.nextFloat() * 0.34f }
        val craterCount = if (kind == AsteroidKind.LARGE_SLOW) 3 else 2
        val craters = List(craterCount) {
            val angle = random.nextFloat() * GameWorldState.TWO_PI
            val dist = 0.22f + random.nextFloat() * 0.30f
            Pair(cos(angle) * dist, sin(angle) * dist)
        }

        list.add(
            Asteroid(
                id = nextEntityId++,
                x = x,
                y = -radiusW - 0.04f,
                vx = vx,
                vy = baseVy * speedMultiplier,
                radiusW = radiusW,
                rotationRad = random.nextFloat() * GameWorldState.TWO_PI,
                rotationSpeed = (random.nextFloat() * 2f - 1f) * 2.6f,
                kind = kind,
                vertexScales = vertexScales,
                craterOffsets = craters,
                swayAmplitude = swayAmp,
                swayFrequency = 2.4f + random.nextFloat() * 1.5f,
                hp = baseHp,
                maxHp = baseHp
            )
        )
    }

    private fun spawnCollectible(list: MutableList<Collectible>, speedMultiplier: Float) {
        val roll = random.nextFloat()
        val kind = when {
            roll < 0.66f -> CollectibleKind.GOLDEN_STAR
            roll < 0.86f -> CollectibleKind.COSMIC_COIN
            else -> CollectibleKind.BLUE_CRYSTAL
        }
        val radiusW = when (kind) {
            CollectibleKind.GOLDEN_STAR -> 0.030f
            CollectibleKind.BLUE_CRYSTAL -> 0.032f
            CollectibleKind.COSMIC_COIN -> 0.028f
        }
        val minX = radiusW + 0.04f
        val maxX = 1f - radiusW - 0.04f
        val x = minX + random.nextFloat() * (maxX - minX)

        list.add(
            Collectible(
                id = nextEntityId++,
                x = x,
                y = -0.05f,
                vx = (random.nextFloat() - 0.5f) * 0.03f,
                vy = (0.21f + random.nextFloat() * 0.05f) * (1f + (speedMultiplier - 1f) * 0.45f),
                radiusW = radiusW,
                rotationRad = random.nextFloat() * GameWorldState.TWO_PI,
                kind = kind,
                pulsePhase = random.nextFloat() * GameWorldState.TWO_PI
            )
        )
    }

    private fun spawnPowerUp(list: MutableList<PowerUpItem>, speedMultiplier: Float) {
        val kinds = PowerUpKind.entries
        val kind = kinds[random.nextInt(kinds.size)]
        val radiusW = 0.036f
        val minX = radiusW + 0.05f
        val maxX = 1f - radiusW - 0.05f
        val x = minX + random.nextFloat() * (maxX - minX)

        list.add(
            PowerUpItem(
                id = nextEntityId++,
                x = x,
                y = -0.06f,
                vy = 0.20f * (1f + (speedMultiplier - 1f) * 0.35f),
                radiusW = radiusW,
                kind = kind,
                pulsePhase = random.nextFloat() * GameWorldState.TWO_PI
            )
        )
    }

    private fun spawnWeaponUpgrade(list: MutableList<WeaponUpgradeItem>, speedMultiplier: Float) {
        val dropTypes = listOf(
            WeaponType.DOUBLE_LASER,
            WeaponType.TRIPLE_LASER,
            WeaponType.SPREAD_SHOT,
            WeaponType.PLASMA_CANNON,
            WeaponType.MISSILE_LAUNCHER
        )
        val weaponType = dropTypes[random.nextInt(dropTypes.size)]
        val radiusW = 0.037f
        val minX = radiusW + 0.05f
        val maxX = 1f - radiusW - 0.05f
        val x = minX + random.nextFloat() * (maxX - minX)

        list.add(
            WeaponUpgradeItem(
                id = nextEntityId++,
                x = x,
                y = -0.06f,
                vy = 0.21f * (1f + (speedMultiplier - 1f) * 0.32f),
                radiusW = radiusW,
                weaponType = weaponType,
                pulsePhase = random.nextFloat() * GameWorldState.TWO_PI
            )
        )
    }

    private fun spawnBurst(
        particles: MutableList<FxParticle>,
        x: Float,
        y: Float,
        count: Int,
        color: ParticleColor,
        speedScale: Float
    ) {
        repeat(count) {
            val angle = random.nextFloat() * GameWorldState.TWO_PI
            val speed = (0.12f + random.nextFloat() * 0.88f) * speedScale
            val life = 0.28f + random.nextFloat() * 0.28f
            particles.add(
                FxParticle(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    radiusW = 0.006f + random.nextFloat() * 0.008f,
                    lifeSec = life,
                    maxLifeSec = life,
                    colorType = color
                )
            )
        }
    }

    private fun spawnExplosion(particles: MutableList<FxParticle>, x: Float, y: Float, major: Boolean = false) {
        particles.add(
            FxParticle(
                x = x, y = y, vx = 0f, vy = 0f,
                radiusW = if (major) 0.36f else 0.28f, lifeSec = 0.85f, maxLifeSec = 0.85f,
                colorType = ParticleColor.ORANGE, isRing = true
            )
        )
        particles.add(
            FxParticle(
                x = x, y = y, vx = 0f, vy = 0f,
                radiusW = if (major) 0.26f else 0.20f, lifeSec = 0.65f, maxLifeSec = 0.65f,
                colorType = ParticleColor.CYAN, isRing = true
            )
        )
        if (major) {
            particles.add(
                FxParticle(
                    x = x, y = y, vx = 0f, vy = 0f,
                    radiusW = 0.44f, lifeSec = 0.95f, maxLifeSec = 0.95f,
                    colorType = ParticleColor.GOLD, isRing = true
                )
            )
        }
        val colors = listOf(
            ParticleColor.ORANGE,
            ParticleColor.RED,
            ParticleColor.GOLD,
            ParticleColor.CYAN,
            ParticleColor.WHITE
        )
        repeat(if (major) 58 else 42) {
            val angle = random.nextFloat() * GameWorldState.TWO_PI
            val speed = 0.08f + random.nextFloat() * (if (major) 0.64f else 0.52f)
            val life = 0.6f + random.nextFloat() * 0.9f
            particles.add(
                FxParticle(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    radiusW = 0.008f + random.nextFloat() * 0.015f,
                    lifeSec = life,
                    maxLifeSec = life,
                    colorType = colors[random.nextInt(colors.size)]
                )
            )
        }
    }

    private fun stepStars(
        stars: List<StarParticle>,
        dt: Float,
        speedMultiplier: Float
    ): List<StarParticle> = stars.map { star ->
        var ny = star.y + star.speedFactor * speedMultiplier * dt
        var nx = star.x
        if (ny > 1.02f) {
            ny = -0.02f
            nx = random.nextFloat()
        }
        star.copy(x = nx, y = ny)
    }

    private fun stepNebulae(nebulae: List<NebulaCloud>, dt: Float): List<NebulaCloud> =
        nebulae.map { cloud ->
            var ny = cloud.y + cloud.speedFactor * dt
            if (ny - cloud.radiusW > 1.15f) {
                ny = -cloud.radiusW - 0.1f
            }
            cloud.copy(y = ny)
        }

    private fun stepPlanets(planets: List<DistantPlanet>, dt: Float): List<DistantPlanet> =
        planets.map { planet ->
            var ny = planet.y + planet.speedFactor * dt
            var nx = planet.x
            if (ny - planet.radiusW > 1.18f) {
                ny = -planet.radiusW - 0.15f
                nx = 0.15f + random.nextFloat() * 0.70f
            }
            planet.copy(x = nx, y = ny)
        }

    private fun stepParticles(particles: List<FxParticle>, dt: Float): List<FxParticle> {
        if (particles.isEmpty()) return emptyList()
        val result = ArrayList<FxParticle>(particles.size)
        for (p in particles) {
            val nextLife = p.lifeSec - dt
            if (nextLife > 0f) {
                result.add(
                    p.copy(
                        x = p.x + p.vx * dt,
                        y = p.y + p.vy * dt,
                        vx = p.vx * 0.98f,
                        vy = p.vy * 0.98f,
                        lifeSec = nextLife
                    )
                )
            }
        }
        return result
    }

    private fun stepFloatingTexts(
        texts: List<FloatingScoreText>,
        dt: Float
    ): List<FloatingScoreText> {
        if (texts.isEmpty()) return emptyList()
        val result = ArrayList<FloatingScoreText>(texts.size)
        for (t in texts) {
            val nextLife = t.lifeSec - dt
            if (nextLife > 0f) {
                result.add(t.copy(y = t.y - 0.08f * dt, lifeSec = nextLife))
            }
        }
        return result
    }
}

data class GameStepResult(
    val justEnded: Boolean,
    val justWon: Boolean = false
)
