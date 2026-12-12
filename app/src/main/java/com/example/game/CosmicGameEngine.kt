package com.example.game

import com.example.audio.SoundEffect
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Pure Kotlin 2D space survival & laser combat engine.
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

    fun setSelectedShip(spec: SpaceshipSpec) {
        world = world.copy(
            selectedShip = spec,
            shipHitRadiusW = spec.hitRadiusW,
            maxLives = spec.maxLives,
            lives = if (world.phase == GamePhase.IDLE) spec.maxLives else world.lives
        )
    }

    fun startNewGame(ship: SpaceshipSpec = world.selectedShip) {
        asteroidSpawnTimer = 0.75f
        collectibleSpawnTimer = 0.9f
        powerUpSpawnTimer = 8.5f
        weaponUpgradeSpawnTimer = 12.0f
        exhaustTimer = 0f
        survivalScoreTimer = 0f
        fireCooldownTimer = 0f
        nextMilestoneSec = 30
        nextEclipseShieldSec = 28f
        targetShipX = 0.5f

        val startingShield = if (ship.id == ShipId.ECLIPSE) 4.0f else 0f

        world = world.copy(
            phase = GamePhase.PLAYING,
            selectedShip = ship,
            shipX = 0.5f,
            shipY = 0.84f,
            shipBankAngleDeg = 0f,
            shipHitRadiusW = ship.hitRadiusW,
            invulnerableSec = 0f,
            screenShakeSec = 0f,
            shipDestroyed = false,
            lives = ship.maxLives,
            maxLives = ship.maxLives,
            score = 0,
            starsCollected = 0,
            coinsEarnedThisRun = 0,
            asteroidsDestroyed = 0,
            survivalTimeSec = 0f,
            difficultyLevel = 1,
            activePowerUps = ActivePowerUps(shieldRemainingSec = startingShield),
            isNewHighScore = false,
            lasers = emptyList(),
            asteroids = emptyList(),
            collectibles = emptyList(),
            powerUps = emptyList(),
            weaponUpgrades = emptyList(),
            particles = emptyList(),
            floatingTexts = emptyList()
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
            shipX = 0.5f,
            shipBankAngleDeg = 0f,
            shipDestroyed = false,
            lives = ship.maxLives,
            maxLives = ship.maxLives,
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
        val weapon = world.activePowerUps.activeWeapon
            ?.takeIf { world.activePowerUps.weaponRemainingSec > 0f }

        val newBolts = mutableListOf<LaserBolt>()
        val spawnY = world.shipY - 0.048f

        when (weapon) {
            null -> {
                fireCooldownTimer = ship.fireCooldownSec
                newBolts.add(
                    LaserBolt(
                        id = nextEntityId++,
                        x = world.shipX,
                        y = spawnY,
                        vx = 0f,
                        vy = -1.28f,
                        damage = ship.laserDamage,
                        radiusW = 0.011f,
                        isEnergyBlast = false,
                        shipId = ship.id
                    )
                )
                onSoundEffect(SoundEffect.LASER_SHOOT)
            }

            WeaponUpgradeKind.DOUBLE_LASER -> {
                fireCooldownTimer = ship.fireCooldownSec * 0.95f
                val dmg = ship.laserDamage * 0.88f
                newBolts.add(
                    LaserBolt(
                        id = nextEntityId++,
                        x = (world.shipX - 0.025f).coerceIn(0.03f, 0.97f),
                        y = spawnY + 0.008f,
                        vx = 0f,
                        vy = -1.32f,
                        damage = dmg,
                        radiusW = 0.011f,
                        isEnergyBlast = false,
                        shipId = ship.id
                    )
                )
                newBolts.add(
                    LaserBolt(
                        id = nextEntityId++,
                        x = (world.shipX + 0.025f).coerceIn(0.03f, 0.97f),
                        y = spawnY + 0.008f,
                        vx = 0f,
                        vy = -1.32f,
                        damage = dmg,
                        radiusW = 0.011f,
                        isEnergyBlast = false,
                        shipId = ship.id
                    )
                )
                onSoundEffect(SoundEffect.LASER_SHOOT)
            }

            WeaponUpgradeKind.SPREAD_SHOT -> {
                fireCooldownTimer = ship.fireCooldownSec * 1.05f
                val dmg = ship.laserDamage * 0.85f
                for (vx in listOf(-0.26f, 0f, 0.26f)) {
                    newBolts.add(
                        LaserBolt(
                            id = nextEntityId++,
                            x = world.shipX,
                            y = spawnY,
                            vx = vx,
                            vy = -1.22f,
                            damage = dmg,
                            radiusW = 0.011f,
                            isEnergyBlast = false,
                            shipId = ship.id
                        )
                    )
                }
                onSoundEffect(SoundEffect.LASER_SHOOT)
            }

            WeaponUpgradeKind.ENERGY_BLAST -> {
                fireCooldownTimer = ship.fireCooldownSec * 1.28f
                newBolts.add(
                    LaserBolt(
                        id = nextEntityId++,
                        x = world.shipX,
                        y = spawnY - 0.01f,
                        vx = 0f,
                        vy = -1.06f,
                        damage = ship.laserDamage * 2.65f,
                        radiusW = 0.022f,
                        isEnergyBlast = true,
                        shipId = ship.id
                    )
                )
                onSoundEffect(SoundEffect.ENERGY_BLAST_SHOOT)
            }
        }

        val particles = world.particles.toMutableList()
        spawnBurst(
            particles = particles,
            x = world.shipX,
            y = spawnY,
            count = if (weapon == WeaponUpgradeKind.ENERGY_BLAST) 6 else 3,
            color = ParticleColor.CYAN,
            speedScale = 0.14f
        )

        world = world.copy(
            lasers = world.lasers + newBolts,
            particles = particles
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

        world = world.copy(
            bgStars = updatedStars,
            nebulae = updatedNebulae,
            planets = updatedPlanets,
            particles = updatedParticles,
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
            if (world.phase == GamePhase.GAME_OVER || world.phase == GamePhase.IDLE) {
                stepAmbient(dt)
            }
            return GameStepResult(justEnded = false)
        }

        val safeAspect = aspectRatio.coerceIn(0.35f, 2.2f)
        val ship = world.selectedShip
        val newSurvivalSec = world.survivalTimeSec + dt
        val newTotalTimeSec = world.totalTimeSec + dt

        fireCooldownTimer = (fireCooldownTimer - dt).coerceAtLeast(0f)
        if (shouldFire && fireCooldownTimer <= 0f) {
            fireLaserOnce()
        }

        val difficultyLevel = when {
            newSurvivalSec < 20f -> 1
            newSurvivalSec < 40f -> 2
            newSurvivalSec < 60f -> 3
            else -> 4 + ((newSurvivalSec - 60f) / 25f).toInt()
        }
        val speedMultiplier = when {
            newSurvivalSec < 20f -> 1.0f + (newSurvivalSec / 20f) * 0.14f
            newSurvivalSec < 40f -> 1.15f + ((newSurvivalSec - 20f) / 20f) * 0.25f
            newSurvivalSec < 60f -> 1.40f + ((newSurvivalSec - 40f) / 20f) * 0.25f
            else -> (1.65f + ((newSurvivalSec - 60f) / 60f) * 0.45f).coerceAtMost(2.55f)
        }

        // Smooth ship tracking & banking tilt
        val margin = 0.075f
        val prevShipX = world.shipX
        val trackRate = (22f * ship.speedMultiplier).coerceIn(14f, 32f)
        val newShipX = (prevShipX + (targetShipX - prevShipX) * (dt * trackRate).coerceAtMost(1f))
            .coerceIn(margin, 1f - margin)
        val shipVx = (newShipX - prevShipX) / dt
        val targetBank = (shipVx * 18f).coerceIn(-22f, 22f)
        val newBank = world.shipBankAngleDeg + (targetBank - world.shipBankAngleDeg) * (dt * 12f).coerceAtMost(1f)

        // Power-up & weapon countdown timers
        val nextWeaponRem = (world.activePowerUps.weaponRemainingSec - dt).coerceAtLeast(0f)
        var activePowerUps = ActivePowerUps(
            shieldRemainingSec = (world.activePowerUps.shieldRemainingSec - dt).coerceAtLeast(0f),
            magnetRemainingSec = (world.activePowerUps.magnetRemainingSec - dt).coerceAtLeast(0f),
            doubleScoreRemainingSec = (world.activePowerUps.doubleScoreRemainingSec - dt).coerceAtLeast(0f),
            activeWeapon = if (nextWeaponRem > 0f) world.activePowerUps.activeWeapon else null,
            weaponRemainingSec = nextWeaponRem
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

        val invulnerableSec = (world.invulnerableSec - dt).coerceAtLeast(0f)
        val screenShakeSec = (world.screenShakeSec - dt).coerceAtLeast(0f)

        // Background layers
        val bgSpeedBoost = 1f + (speedMultiplier - 1f) * 0.55f
        val updatedStars = stepStars(world.bgStars, dt, bgSpeedBoost)
        val updatedNebulae = stepNebulae(world.nebulae, dt)
        val updatedPlanets = stepPlanets(world.planets, dt)

        // Engine thruster exhaust particles
        exhaustTimer -= dt
        if (exhaustTimer <= 0f) {
            exhaustTimer = 0.028f
            val spread = (random.nextFloat() - 0.5f) * 0.016f
            val exhaustColor = when (ship.id) {
                ShipId.PHANTOM -> ParticleColor.MAGENTA
                ShipId.ECLIPSE -> ParticleColor.GOLD
                else -> if (random.nextBoolean()) ParticleColor.CYAN else ParticleColor.BLUE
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

        // Survival time passive score (+2/sec, doubled during 2X) & milestone coin rewards
        var scoreGain = 0
        var coinsGain = 0
        survivalScoreTimer += dt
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

        // Spawners
        val asteroids = world.asteroids.toMutableList()
        asteroidSpawnTimer -= dt
        if (asteroidSpawnTimer <= 0f) {
            val baseInterval = when {
                newSurvivalSec < 20f -> 0.98f
                newSurvivalSec < 40f -> 0.78f
                newSurvivalSec < 60f -> 0.58f
                else -> (0.52f - (newSurvivalSec - 60f) * 0.0028f).coerceAtLeast(0.28f)
            }
            asteroidSpawnTimer = baseInterval * (0.82f + random.nextFloat() * 0.36f)
            spawnAsteroid(asteroids, newSurvivalSec, speedMultiplier)

            if (newSurvivalSec >= 45f && random.nextFloat() < 0.30f) {
                spawnAsteroid(asteroids, newSurvivalSec, speedMultiplier)
            }
        }

        val collectibles = world.collectibles.toMutableList()
        collectibleSpawnTimer -= dt
        if (collectibleSpawnTimer <= 0f) {
            collectibleSpawnTimer = 1.05f + random.nextFloat() * 0.85f
            spawnCollectible(collectibles, speedMultiplier)
        }

        val powerUps = world.powerUps.toMutableList()
        powerUpSpawnTimer -= dt
        if (powerUpSpawnTimer <= 0f) {
            powerUpSpawnTimer = 10.5f + random.nextFloat() * 5.0f
            spawnPowerUp(powerUps, speedMultiplier)
        }

        val weaponUpgrades = world.weaponUpgrades.toMutableList()
        weaponUpgradeSpawnTimer -= dt
        if (weaponUpgradeSpawnTimer <= 0f) {
            weaponUpgradeSpawnTimer = 13.0f + random.nextFloat() * 6.0f
            spawnWeaponUpgrade(weaponUpgrades, speedMultiplier)
        }

        // Step Lasers & Resolve Laser vs Asteroid Collisions
        val activeLasers = ArrayList<LaserBolt>(world.lasers.size)
        for (laser in world.lasers) {
            val lx = laser.x + laser.vx * dt
            val ly = laser.y + laser.vy * dt
            if (ly < -0.06f || lx < -0.05f || lx > 1.05f) {
                continue
            }
            activeLasers.add(laser.copy(x = lx, y = ly))
        }

        val survivingLasers = ArrayList<LaserBolt>(activeLasers.size)
        var destroyedCountGain = 0
        for (laser in activeLasers) {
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
                spawnBurst(
                    particles = particles,
                    x = laser.x,
                    y = laser.y,
                    count = if (laser.isEnergyBlast) 12 else 6,
                    color = if (laser.isEnergyBlast) ParticleColor.CYAN else ParticleColor.BLUE,
                    speedScale = 0.30f
                )
                if (laser.isEnergyBlast) {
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
                    val mult = if (activePowerUps.isDoubleScoreActive) 2 else 1
                    val pts = baseKillPts * mult
                    scoreGain += pts

                    floatingTexts.add(
                        FloatingScoreText(
                            id = nextEntityId++,
                            x = ast.x,
                            y = ast.y.coerceAtLeast(0.12f),
                            text = "+$pts",
                            lifeSec = 0.75f,
                            maxLifeSec = 0.75f,
                            isBonus = ast.kind == AsteroidKind.LARGE_SLOW || mult > 1
                        )
                    )

                    // Direct coin reward on heavy kills + coin drop chance
                    if (ast.kind == AsteroidKind.LARGE_SLOW || ast.kind == AsteroidKind.MAGMA_CRACKED) {
                        coinsGain += if (ship.id == ShipId.NOVA) 2 else 1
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

        // Step & collide Collectibles (Stars, Crystals, Coins) with Magnet pull
        var starsGain = 0
        val magnetRadiusW = 0.36f
        val updatedCollectibles = ArrayList<Collectible>(collectibles.size)
        for (item in collectibles) {
            var nx = item.x + item.vx * dt
            var ny = item.y + item.vy * dt
            val rot = (item.rotationRad + dt * 2.4f) % GameWorldState.TWO_PI

            if (activePowerUps.isMagnetActive) {
                val dx = newShipX - nx
                val dy = (world.shipY - ny) / safeAspect
                val dist = sqrt(dx * dx + dy * dy)
                if (dist in 0.001f..magnetRadiusW) {
                    val pullSpeed = 0.95f
                    nx += (dx / dist) * pullSpeed * dt
                    ny += ((dy / dist) * pullSpeed * safeAspect) * dt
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
                        pulsePhase = item.pulsePhase + dt * 5f
                    )
                )
            }
        }

        // Step & collide Power-ups
        var nextPowerUpsState = activePowerUps
        val updatedPowerUps = ArrayList<PowerUpItem>(powerUps.size)
        for (pu in powerUps) {
            val ny = pu.y + pu.vy * dt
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
                updatedPowerUps.add(
                    pu.copy(
                        y = ny,
                        pulsePhase = pu.pulsePhase + dt * 4.5f
                    )
                )
            }
        }

        // Step & collide Collectible Weapon Upgrades
        val updatedWeaponUpgrades = ArrayList<WeaponUpgradeItem>(weaponUpgrades.size)
        for (wu in weaponUpgrades) {
            val ny = wu.y + wu.vy * dt
            val dx = wu.x - newShipX
            val dy = (ny - world.shipY) / safeAspect
            val hitDist = wu.radiusW + world.shipHitRadiusW + 0.012f
            if (dx * dx + dy * dy <= hitDist * hitDist) {
                onSoundEffect(SoundEffect.POWERUP_ACTIVATE)
                val durationBonus = if (ship.id == ShipId.VORTEX) 1.25f else 1.0f
                nextPowerUpsState = nextPowerUpsState.copy(
                    activeWeapon = wu.kind,
                    weaponRemainingSec = wu.kind.durationSec * durationBonus
                )
                spawnBurst(particles, wu.x, ny, 16, ParticleColor.CYAN, speedScale = 0.44f)
                floatingTexts.add(
                    FloatingScoreText(
                        id = nextEntityId++,
                        x = wu.x,
                        y = (ny - 0.04f).coerceAtLeast(0.12f),
                        text = wu.kind.label,
                        lifeSec = 1.05f,
                        maxLifeSec = 1.05f,
                        isBonus = true
                    )
                )
            } else if (ny <= 1.08f) {
                updatedWeaponUpgrades.add(
                    wu.copy(
                        y = ny,
                        pulsePhase = wu.pulsePhase + dt * 4.5f
                    )
                )
            }
        }

        // Step & collide Asteroids with Player Ship
        var livesRemaining = world.lives
        var nextInvulnerable = invulnerableSec
        var nextShake = screenShakeSec
        var shipDestroyedNow = false

        val updatedAsteroids = ArrayList<Asteroid>(asteroids.size)
        for (ast in asteroids) {
            val age = ast.ageSec + dt
            val swayVx = if (ast.swayAmplitude > 0f) {
                cos(age * ast.swayFrequency) * ast.swayAmplitude
            } else 0f

            var nx = ast.x + (ast.vx + swayVx) * dt
            val ny = ast.y + ast.vy * dt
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

            val rot = (ast.rotationRad + ast.rotationSpeed * dt) % GameWorldState.TWO_PI
            val nextHitFlash = (ast.hitFlashSec - dt).coerceAtLeast(0f)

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
                            x = nx,
                            y = ny,
                            vx = 0f,
                            vy = 0f,
                            radiusW = ast.radiusW * 1.4f,
                            lifeSec = 0.25f,
                            maxLifeSec = 0.25f,
                            colorType = ParticleColor.CYAN,
                            isRing = true
                        )
                    )
                    nextShake = 0.14f
                    continue
                } else if (nextInvulnerable <= 0f) {
                    livesRemaining = (livesRemaining - 1).coerceAtLeast(0)
                    nextInvulnerable = if (ship.id == ShipId.TITAN) 2.1f else 1.5f
                    nextShake = 0.35f

                    spawnBurst(particles, nx, ny, 12, ParticleColor.ROCK_GREY, speedScale = 0.36f)

                    if (livesRemaining <= 0) {
                        shipDestroyedNow = true
                        onSoundEffect(SoundEffect.EXPLOSION)
                        spawnExplosion(particles, newShipX, world.shipY)
                    } else {
                        onSoundEffect(SoundEffect.ASTEROID_HIT)
                        spawnBurst(particles, newShipX, world.shipY, 18, ParticleColor.ORANGE, speedScale = 0.48f)
                        particles.add(
                            FxParticle(
                                x = newShipX,
                                y = world.shipY,
                                vx = 0f,
                                vy = 0f,
                                radiusW = 0.12f,
                                lifeSec = 0.35f,
                                maxLifeSec = 0.35f,
                                colorType = ParticleColor.ORANGE,
                                isRing = true
                            )
                        )
                    }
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
        if (shipDestroyedNow) {
            val missionCompletionCoins = if (finalScore >= 40) (finalScore / 60).coerceAtLeast(5) else 0
            coinsGain += missionCompletionCoins
        }

        val finalParticles = stepParticles(particles, dt)
        val finalTexts = stepFloatingTexts(floatingTexts, dt)
        val nextPhase = if (shipDestroyedNow) GamePhase.GAME_OVER else GamePhase.PLAYING

        world = world.copy(
            phase = nextPhase,
            shipX = newShipX,
            shipBankAngleDeg = newBank,
            invulnerableSec = nextInvulnerable,
            screenShakeSec = nextShake,
            shipDestroyed = shipDestroyedNow,
            lives = livesRemaining,
            score = finalScore,
            starsCollected = world.starsCollected + starsGain,
            coinsEarnedThisRun = world.coinsEarnedThisRun + coinsGain,
            asteroidsDestroyed = world.asteroidsDestroyed + destroyedCountGain,
            survivalTimeSec = newSurvivalSec,
            difficultyLevel = difficultyLevel,
            activePowerUps = nextPowerUpsState,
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

        return GameStepResult(justEnded = shipDestroyedNow)
    }

    private fun spawnAsteroid(
        list: MutableList<Asteroid>,
        survivalSec: Float,
        speedMultiplier: Float
    ) {
        val roll = random.nextFloat()
        val kind = when {
            survivalSec < 20f -> {
                if (roll < 0.45f) AsteroidKind.SMALL_FAST
                else if (roll < 0.85f) AsteroidKind.MEDIUM_IRREGULAR
                else AsteroidKind.LARGE_SLOW
            }
            survivalSec < 40f -> {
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

        val hpScale = 1f + (survivalSec / 60f) * 0.40f
        val baseHp = when (kind) {
            AsteroidKind.SMALL_FAST -> if (survivalSec > 35f) 1.8f else 1.0f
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

        val vxRange = if (survivalSec >= 20f) 0.14f else 0.05f
        val vx = (random.nextFloat() * 2f - 1f) * vxRange
        val swayAmp = if (survivalSec >= 35f && kind == AsteroidKind.SMALL_FAST && random.nextFloat() < 0.45f) {
            0.09f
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
            roll < 0.68f -> CollectibleKind.GOLDEN_STAR
            roll < 0.85f -> CollectibleKind.COSMIC_COIN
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
        val kinds = WeaponUpgradeKind.entries
        val kind = kinds[random.nextInt(kinds.size)]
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
                kind = kind,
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

    private fun spawnExplosion(particles: MutableList<FxParticle>, x: Float, y: Float) {
        particles.add(
            FxParticle(
                x = x, y = y, vx = 0f, vy = 0f,
                radiusW = 0.28f, lifeSec = 0.75f, maxLifeSec = 0.75f,
                colorType = ParticleColor.ORANGE, isRing = true
            )
        )
        particles.add(
            FxParticle(
                x = x, y = y, vx = 0f, vy = 0f,
                radiusW = 0.20f, lifeSec = 0.55f, maxLifeSec = 0.55f,
                colorType = ParticleColor.CYAN, isRing = true
            )
        )
        val colors = listOf(
            ParticleColor.ORANGE,
            ParticleColor.RED,
            ParticleColor.GOLD,
            ParticleColor.CYAN,
            ParticleColor.WHITE
        )
        repeat(42) {
            val angle = random.nextFloat() * GameWorldState.TWO_PI
            val speed = 0.08f + random.nextFloat() * 0.52f
            val life = 0.6f + random.nextFloat() * 0.9f
            particles.add(
                FxParticle(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    radiusW = 0.008f + random.nextFloat() * 0.014f,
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
    val justEnded: Boolean
)
