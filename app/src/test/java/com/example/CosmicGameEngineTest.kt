package com.example

import com.example.audio.AudioController
import com.example.audio.SoundEffect
import com.example.data.CampaignClearResult
import com.example.data.CosmicRecords
import com.example.data.RecordsRepository
import com.example.game.AchievementId
import com.example.game.ActivePowerUps
import com.example.game.Asteroid
import com.example.game.AsteroidKind
import com.example.game.BossKind
import com.example.game.CampaignCatalog
import com.example.game.Collectible
import com.example.game.CollectibleKind
import com.example.game.ComboSystem
import com.example.game.CosmicGameEngine
import com.example.game.CosmicViewModel
import com.example.game.EngineTrail
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.MissionCatalog
import com.example.game.PowerUpItem
import com.example.game.PowerUpKind
import com.example.game.ScreenRoute
import com.example.game.ShipCatalog
import com.example.game.ShipId
import com.example.game.ShipSkin
import com.example.game.WeaponType
import com.example.game.WeaponUpgradeItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class CosmicGameEngineTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `startNewGame initializes 3 lives, zero score, and PLAYING phase`() {
        val engine = CosmicGameEngine(random = Random(42))
        engine.startNewGame()

        val world = engine.world
        assertEquals(GamePhase.PLAYING, world.phase)
        assertEquals(3, world.lives)
        assertEquals(0, world.score)
        assertEquals(0, world.starsCollected)
        assertEquals(1, world.campaignLevel)
        assertEquals(0.5f, world.shipX, 0.001f)
    }

    @Test
    fun `different spaceships apply distinct lives and starting abilities`() {
        val engine = CosmicGameEngine(random = Random(42))

        engine.startNewGame(ShipCatalog.byId(ShipId.PHANTOM))
        assertEquals(2, engine.world.lives)
        assertEquals(2, engine.world.maxLives)

        engine.startNewGame(ShipCatalog.byId(ShipId.TITAN))
        assertEquals(4, engine.world.lives)
        assertEquals(4, engine.world.maxLives)

        engine.startNewGame(ShipCatalog.byId(ShipId.ECLIPSE))
        assertEquals(3, engine.world.lives)
        assertTrue(engine.world.activePowerUps.isShieldActive)
    }

    @Test
    fun `all 6 weapon types fire expected bolt counts, sounds, and Lv3 damage scaling`() {
        val sounds = mutableListOf<SoundEffect>()
        val engine = CosmicGameEngine(random = Random(42), onSoundEffect = { sounds.add(it) })
        engine.startNewGame()

        // 1. Basic Laser Lv.1
        assertTrue(engine.fireLaserOnce())
        assertEquals(1, engine.world.lasers.size)
        val lv1Dmg = engine.world.lasers.first().damage
        assertTrue(sounds.contains(SoundEffect.LASER_SHOOT))

        // 2. Basic Laser Lv.3 deals 1.75x Lv.1 damage
        engine.startNewGame(
            equippedWeapon = WeaponType.BASIC_LASER,
            weaponLevels = mapOf(WeaponType.BASIC_LASER to 3)
        )
        assertTrue(engine.fireLaserOnce())
        val lv3Dmg = engine.world.lasers.first().damage
        assertEquals(lv1Dmg * 1.75f, lv3Dmg, 0.01f)

        // 3. Double Laser spawns 2 bolts
        engine.injectForTest { state ->
            state.copy(
                lasers = emptyList(),
                activePowerUps = ActivePowerUps(
                    temporaryWeapon = WeaponType.DOUBLE_LASER,
                    temporaryWeaponRemainingSec = 10f
                )
            )
        }
        repeat(25) { engine.stepGame(0.02f) }
        assertTrue(engine.fireLaserOnce())
        assertEquals(2, engine.world.lasers.size)

        // 4. Triple Laser spawns 3 bolts
        engine.injectForTest { state ->
            state.copy(
                lasers = emptyList(),
                activePowerUps = ActivePowerUps(
                    temporaryWeapon = WeaponType.TRIPLE_LASER,
                    temporaryWeaponRemainingSec = 9f
                )
            )
        }
        repeat(25) { engine.stepGame(0.02f) }
        assertTrue(engine.fireLaserOnce())
        assertEquals(3, engine.world.lasers.size)
        assertTrue(sounds.contains(SoundEffect.SPREAD_SHOOT))

        // 5. Spread Shot spawns 5 bolts
        engine.injectForTest { state ->
            state.copy(
                lasers = emptyList(),
                activePowerUps = ActivePowerUps(
                    temporaryWeapon = WeaponType.SPREAD_SHOT,
                    temporaryWeaponRemainingSec = 9f
                )
            )
        }
        repeat(25) { engine.stepGame(0.02f) }
        assertTrue(engine.fireLaserOnce())
        assertEquals(5, engine.world.lasers.size)

        // 6. Plasma Cannon spawns heavy orb bolt & causes recoil shake
        engine.injectForTest { state ->
            state.copy(
                lasers = emptyList(),
                activePowerUps = ActivePowerUps(
                    temporaryWeapon = WeaponType.PLASMA_CANNON,
                    temporaryWeaponRemainingSec = 8f
                )
            )
        }
        repeat(30) { engine.stepGame(0.02f) }
        assertTrue(engine.fireLaserOnce())
        assertEquals(1, engine.world.lasers.size)
        assertEquals(WeaponType.PLASMA_CANNON, engine.world.lasers.first().weaponType)
        assertTrue(engine.world.screenShakeSec > 0f)
        assertTrue(sounds.contains(SoundEffect.ENERGY_BLAST_SHOOT))

        // 7. Missile Launcher Lv.3 launches 2 homing missiles
        engine.startNewGame(
            equippedWeapon = WeaponType.MISSILE_LAUNCHER,
            weaponLevels = mapOf(WeaponType.MISSILE_LAUNCHER to 3)
        )
        assertTrue(engine.fireLaserOnce())
        assertEquals(2, engine.world.lasers.size)
        assertTrue(engine.world.lasers.all { it.isHoming })
        assertTrue(sounds.contains(SoundEffect.MISSILE_LAUNCH))
    }

    @Test
    fun `homing missile steers horizontally toward off-center target`() {
        val engine = CosmicGameEngine(random = Random(42))
        engine.startNewGame(
            equippedWeapon = WeaponType.MISSILE_LAUNCHER,
            weaponLevels = mapOf(WeaponType.MISSILE_LAUNCHER to 1)
        )
        engine.injectForTest { state ->
            state.copy(
                asteroids = listOf(
                    Asteroid(
                        id = 777L,
                        x = 0.85f,
                        y = 0.45f,
                        vx = 0f,
                        vy = 0f,
                        radiusW = 0.05f,
                        rotationRad = 0f,
                        rotationSpeed = 0f,
                        kind = AsteroidKind.LARGE_SLOW,
                        vertexScales = listOf(1f, 1f, 1f, 1f, 1f, 1f, 1f),
                        craterOffsets = emptyList(),
                        swayAmplitude = 0f,
                        swayFrequency = 0f,
                        hp = 10f,
                        maxHp = 10f
                    )
                )
            )
        }
        assertTrue(engine.fireLaserOnce())
        val initialX = engine.world.lasers.first().x
        repeat(10) { engine.stepGame(0.02f) }
        val missile = engine.world.lasers.firstOrNull { it.isHoming }
        assertNotNull(missile)
        assertTrue("Expected missile to steer right toward 0.85, was ${missile!!.x}", missile.x > initialX + 0.01f)
    }

    @Test
    fun `lasers destroy small asteroid in 1 hit and damage large asteroid across multiple hits`() {
        val sounds = mutableListOf<SoundEffect>()
        val engine = CosmicGameEngine(random = Random(42), onSoundEffect = { sounds.add(it) })
        engine.startNewGame()

        engine.injectForTest { state ->
            state.copy(
                asteroids = listOf(
                    Asteroid(
                        id = 900,
                        x = 0.5f,
                        y = 0.5f,
                        vx = 0f,
                        vy = 0f,
                        radiusW = 0.04f,
                        rotationRad = 0f,
                        rotationSpeed = 0f,
                        kind = AsteroidKind.SMALL_FAST,
                        vertexScales = listOf(1f, 1f, 1f, 1f, 1f, 1f, 1f),
                        craterOffsets = emptyList(),
                        swayAmplitude = 0f,
                        swayFrequency = 0f,
                        hp = 1.0f,
                        maxHp = 1.0f
                    )
                )
            )
        }
        engine.fireLaserOnce()
        repeat(35) { engine.stepGame(0.016f) }
        assertTrue(engine.world.asteroids.none { it.id == 900L })
        assertEquals(1, engine.world.asteroidsDestroyed)
        assertTrue(engine.world.score >= 15)
        assertTrue(sounds.contains(SoundEffect.ASTEROID_DESTROY))

        engine.injectForTest { state ->
            state.copy(
                asteroids = listOf(
                    Asteroid(
                        id = 901,
                        x = 0.5f,
                        y = 0.5f,
                        vx = 0f,
                        vy = 0f,
                        radiusW = 0.075f,
                        rotationRad = 0f,
                        rotationSpeed = 0f,
                        kind = AsteroidKind.LARGE_SLOW,
                        vertexScales = listOf(1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f),
                        craterOffsets = emptyList(),
                        swayAmplitude = 0f,
                        swayFrequency = 0f,
                        hp = 5.0f,
                        maxHp = 5.0f
                    )
                )
            )
        }
        repeat(20) { engine.stepGame(0.02f) }
        engine.fireLaserOnce()
        repeat(30) { engine.stepGame(0.016f) }
        val largeRock = engine.world.asteroids.first { it.id == 901L }
        assertEquals(4.0f, largeRock.hp, 0.01f)
    }

    @Test
    fun `combo multiplier scales 2x 3x 5x 10x, multiplies score, and resets on damage or expiry`() {
        assertEquals(1, ComboSystem.multiplierForCount(1))
        assertEquals(2, ComboSystem.multiplierForCount(2))
        assertEquals(3, ComboSystem.multiplierForCount(5))
        assertEquals(5, ComboSystem.multiplierForCount(10))
        assertEquals(10, ComboSystem.multiplierForCount(20))

        val engine = CosmicGameEngine(random = Random(42))
        engine.startNewGame()

        // Destroy 2 small asteroids quickly -> triggers 2X combo & banner
        repeat(2) { idx ->
            engine.injectForTest { state ->
                state.copy(
                    asteroids = listOf(
                        Asteroid(
                            id = 1200L + idx,
                            x = 0.5f,
                            y = 0.72f,
                            vx = 0f,
                            vy = 0f,
                            radiusW = 0.04f,
                            rotationRad = 0f,
                            rotationSpeed = 0f,
                            kind = AsteroidKind.SMALL_FAST,
                            vertexScales = listOf(1f, 1f, 1f, 1f, 1f, 1f, 1f),
                            craterOffsets = emptyList(),
                            swayAmplitude = 0f,
                            swayFrequency = 0f,
                            hp = 1.0f,
                            maxHp = 1.0f
                        )
                    )
                )
            }
            assertTrue(engine.fireLaserOnce())
            repeat(20) { engine.stepGame(0.02f) }
        }
        assertEquals(2, engine.world.comboCount)
        assertEquals(2, engine.world.comboMultiplier)
        assertEquals("DOUBLE COMBO! 2X", engine.world.comboAnnouncementText)
        assertTrue(engine.world.score >= 45) // 15 + (15 * 2) = 45

        // Taking damage immediately resets combo
        engine.injectForTest { state ->
            state.copy(
                invulnerableSec = 0f,
                asteroids = listOf(
                    Asteroid(
                        id = 1299L,
                        x = state.shipX,
                        y = state.shipY,
                        vx = 0f,
                        vy = 0f,
                        radiusW = 0.045f,
                        rotationRad = 0f,
                        rotationSpeed = 0f,
                        kind = AsteroidKind.SMALL_FAST,
                        vertexScales = listOf(1f, 1f, 1f, 1f, 1f, 1f, 1f),
                        craterOffsets = emptyList(),
                        swayAmplitude = 0f,
                        swayFrequency = 0f,
                        hp = 1f,
                        maxHp = 1f
                    )
                )
            )
        }
        engine.stepGame(0.016f)
        assertEquals(0, engine.world.comboCount)
        assertEquals(1, engine.world.comboMultiplier)

        // Combo also resets when 3.2s window expires
        engine.injectForTest { state ->
            state.copy(comboCount = 6, comboMultiplier = 3, comboTimerSec = 0.02f, asteroids = emptyList())
        }
        engine.stepGame(0.05f)
        assertEquals(0, engine.world.comboCount)
        assertEquals(1, engine.world.comboMultiplier)
    }

    @Test
    fun `campaign mode launches 10 levels across 4 stages, scores 1-3 stars, and defeats Final Boss`() {
        assertEquals(10, CampaignCatalog.levels.size)
        val lv1 = CampaignCatalog.byNumber(1)
        val lv10 = CampaignCatalog.byNumber(10)
        assertEquals(BossKind.COSMIC_OVERLORD, lv10.bossKind)

        val engine = CosmicGameEngine(random = Random(42))
        engine.startCampaignLevel(lv1)
        assertEquals(GameMode.CAMPAIGN, engine.world.gameMode)
        assertEquals(1, engine.world.activeCampaignLevel?.levelNumber)

        // Meet lv1 objective with 3-star score & 0 damage
        engine.injectForTest { state ->
            state.copy(
                score = lv1.threeStarScore + 10,
                survivalTimeSec = lv1.targetSurvivalSec + 1f,
                asteroidsDestroyed = lv1.targetAsteroids + 1,
                damageTakenThisRun = 0,
                asteroids = emptyList()
            )
        }
        val winRes = engine.stepGame(0.02f)
        assertTrue(winRes.justWon)
        assertEquals(GamePhase.VICTORY, engine.world.phase)
        assertEquals(3, engine.world.campaignVictoryStars)

        // Launch Level 10 Final Boss and defeat COSMIC_OVERLORD -> VICTORY
        engine.startCampaignLevel(lv10)
        engine.injectForTest { state ->
            state.copy(survivalTimeSec = 4.0f, invulnerableSec = 5f, asteroids = emptyList())
        }
        engine.stepGame(0.02f)
        assertNotNull(engine.world.activeBoss)
        assertEquals(BossKind.COSMIC_OVERLORD, engine.world.activeBoss!!.kind)

        engine.injectForTest { state ->
            state.copy(
                score = lv10.twoStarScore,
                asteroids = emptyList(),
                activeBoss = state.activeBoss!!.copy(x = 0.5f, y = 0.22f, vx = 0f, hp = 0.5f)
            )
        }
        assertTrue(engine.fireLaserOnce())
        var wonFinal = false
        repeat(45) {
            if (!wonFinal) {
                val r = engine.stepGame(0.02f)
                if (r.justWon) wonFinal = true
            }
        }
        assertTrue(wonFinal)
        assertEquals(GamePhase.VICTORY, engine.world.phase)
        assertTrue(engine.world.campaignVictoryStars >= 2)
        assertTrue(engine.world.screenFlashAlpha > 0f)
    }

    @Test
    fun `boss spawns on milestone, enters phase 2 below 50 percent HP, and defeat grants rewards`() {
        val sounds = mutableListOf<SoundEffect>()
        val engine = CosmicGameEngine(random = Random(42), onSoundEffect = { sounds.add(it) })
        engine.startNewGame()

        // Advance just past 25s survival milestone to trigger Boss 1 spawn
        engine.injectForTest { it.copy(survivalTimeSec = 24.98f, invulnerableSec = 5f) }
        engine.stepGame(0.04f)
        assertNotNull(engine.world.activeBoss)
        assertEquals(BossKind.IRON_DREADNOUGHT, engine.world.activeBoss!!.kind)
        assertEquals(1, engine.world.activeBoss!!.phase)
        assertTrue(sounds.contains(SoundEffect.BOSS_WARNING))

        // Put boss in firing range & drop HP below 50% -> enters Phase 2, then defeat it
        val bossBefore = engine.world.activeBoss!!
        engine.injectForTest { state ->
            state.copy(
                activeBoss = bossBefore.copy(y = 0.22f, hp = bossBefore.maxHp * 0.45f),
                equippedWeapon = WeaponType.PLASMA_CANNON,
                weaponLevels = mapOf(WeaponType.PLASMA_CANNON to 3)
            )
        }
        engine.stepGame(0.02f)
        assertEquals(2, engine.world.activeBoss!!.phase)

        // Fire Plasma Cannon directly into centered boss with low HP
        val coinsBefore = engine.world.coinsEarnedThisRun
        engine.injectForTest { state ->
            state.copy(
                asteroids = emptyList(),
                activeBoss = state.activeBoss!!.copy(x = 0.5f, y = 0.22f, vx = 0f, hp = 1.0f)
            )
        }
        assertTrue(engine.fireLaserOnce())
        repeat(45) { engine.stepGame(0.02f) }

        assertNull(engine.world.activeBoss)
        assertEquals(1, engine.world.bossesDefeatedThisRun)
        assertEquals(2, engine.world.campaignLevel)
        assertTrue(engine.world.coinsEarnedThisRun >= coinsBefore + BossKind.IRON_DREADNOUGHT.rewardCoins)
        assertTrue(sounds.contains(SoundEffect.BOSS_DEFEAT))
    }

    @Test
    fun `collecting weapon upgrade and cosmic coin updates active weapon and coins`() {
        val engine = CosmicGameEngine(random = Random(42))
        engine.startNewGame()

        engine.injectForTest { state ->
            state.copy(
                weaponUpgrades = listOf(
                    WeaponUpgradeItem(
                        id = 500,
                        x = state.shipX,
                        y = state.shipY,
                        vy = 0f,
                        radiusW = 0.036f,
                        weaponType = WeaponType.SPREAD_SHOT,
                        pulsePhase = 0f
                    )
                ),
                collectibles = listOf(
                    Collectible(
                        id = 501,
                        x = state.shipX,
                        y = state.shipY,
                        vx = 0f,
                        vy = 0f,
                        radiusW = 0.028f,
                        rotationRad = 0f,
                        kind = CollectibleKind.COSMIC_COIN,
                        pulsePhase = 0f
                    )
                )
            )
        }

        engine.stepGame(0.016f)
        assertEquals(WeaponType.SPREAD_SHOT, engine.world.activePowerUps.temporaryWeapon)
        assertEquals(WeaponType.SPREAD_SHOT, engine.world.activeWeaponType)
        assertTrue(engine.world.coinsEarnedThisRun >= 5)
    }

    @Test
    fun `ship movement clamps strictly inside screen bounds`() {
        val engine = CosmicGameEngine(random = Random(42))
        engine.startNewGame()

        engine.moveShipByNormalizedDelta(-5.0f)
        repeat(40) { engine.stepGame(0.016f) }
        assertTrue(engine.world.shipX >= 0.07f)

        engine.moveShipByNormalizedDelta(5.0f)
        repeat(40) { engine.stepGame(0.016f) }
        assertTrue(engine.world.shipX <= 0.93f)
    }

    @Test
    fun `collecting star awards 10 points and crystal awards 50 points, doubled by 2x powerup`() {
        val sounds = mutableListOf<SoundEffect>()
        val engine = CosmicGameEngine(random = Random(42), onSoundEffect = { sounds.add(it) })
        engine.startNewGame()

        engine.injectForTest { state ->
            state.copy(
                collectibles = listOf(
                    Collectible(
                        id = 100, x = state.shipX, y = state.shipY, vx = 0f, vy = 0f,
                        radiusW = 0.03f, rotationRad = 0f, kind = CollectibleKind.GOLDEN_STAR, pulsePhase = 0f
                    ),
                    Collectible(
                        id = 101, x = state.shipX, y = state.shipY, vx = 0f, vy = 0f,
                        radiusW = 0.03f, rotationRad = 0f, kind = CollectibleKind.BLUE_CRYSTAL, pulsePhase = 0f
                    )
                )
            )
        }

        engine.stepGame(0.016f)
        assertEquals(60, engine.world.score)
        assertEquals(1, engine.world.starsCollected)
        assertTrue(sounds.contains(SoundEffect.STAR_COLLECT))
        assertTrue(sounds.contains(SoundEffect.CRYSTAL_COLLECT))

        engine.injectForTest { state ->
            state.copy(
                activePowerUps = state.activePowerUps.copy(doubleScoreRemainingSec = 10f),
                collectibles = listOf(
                    Collectible(
                        id = 102, x = state.shipX, y = state.shipY, vx = 0f, vy = 0f,
                        radiusW = 0.03f, rotationRad = 0f, kind = CollectibleKind.GOLDEN_STAR, pulsePhase = 0f
                    )
                )
            )
        }
        engine.stepGame(0.016f)
        assertEquals(80, engine.world.score)
        assertEquals(2, engine.world.starsCollected)
    }

    @Test
    fun `shield powerup protects lives and shatters colliding asteroid`() {
        val sounds = mutableListOf<SoundEffect>()
        val engine = CosmicGameEngine(random = Random(42), onSoundEffect = { sounds.add(it) })
        engine.startNewGame()

        engine.injectForTest { state ->
            state.copy(
                powerUps = listOf(
                    PowerUpItem(
                        id = 200, x = state.shipX, y = state.shipY, vy = 0f,
                        radiusW = 0.036f, kind = PowerUpKind.SHIELD, pulsePhase = 0f
                    )
                ),
                asteroids = listOf(
                    Asteroid(
                        id = 201, x = state.shipX, y = state.shipY, vx = 0f, vy = 0f,
                        radiusW = 0.05f, rotationRad = 0f, rotationSpeed = 0f,
                        kind = AsteroidKind.MEDIUM_IRREGULAR,
                        vertexScales = listOf(1f, 1f, 1f, 1f, 1f, 1f, 1f),
                        craterOffsets = emptyList(), swayAmplitude = 0f, swayFrequency = 0f,
                        hp = 3f, maxHp = 3f
                    )
                )
            )
        }

        engine.stepGame(0.016f)
        assertEquals(3, engine.world.lives)
        assertTrue(engine.world.activePowerUps.isShieldActive)
        assertTrue(engine.world.asteroids.isEmpty())
        assertTrue(sounds.contains(SoundEffect.POWERUP_ACTIVATE))
        assertTrue(sounds.contains(SoundEffect.SHIELD_DEFLECT))
    }

    @Test
    fun `magnet attracts nearby star toward spaceship`() {
        val engine = CosmicGameEngine(random = Random(42))
        engine.startNewGame()

        engine.injectForTest { state ->
            state.copy(
                activePowerUps = ActivePowerUps(magnetRemainingSec = 8f),
                collectibles = listOf(
                    Collectible(
                        id = 300, x = 0.72f, y = state.shipY, vx = 0f, vy = 0f,
                        radiusW = 0.03f, rotationRad = 0f, kind = CollectibleKind.GOLDEN_STAR, pulsePhase = 0f
                    )
                )
            )
        }

        engine.stepGame(0.03f)
        val starX = engine.world.collectibles.first().x
        assertTrue("Expected magnet to pull star closer from 0.72, was $starX", starX < 0.72f)
    }

    @Test
    fun `losing all 3 lives triggers GAME_OVER and explosion sound`() {
        val sounds = mutableListOf<SoundEffect>()
        val engine = CosmicGameEngine(random = Random(42), onSoundEffect = { sounds.add(it) })
        engine.startNewGame()

        repeat(3) { hitIndex ->
            engine.injectForTest { state ->
                state.copy(
                    invulnerableSec = 0f,
                    asteroids = listOf(
                        Asteroid(
                            id = 400L + hitIndex, x = state.shipX, y = state.shipY, vx = 0f, vy = 0f,
                            radiusW = 0.05f, rotationRad = 0f, rotationSpeed = 0f,
                            kind = AsteroidKind.SMALL_FAST,
                            vertexScales = listOf(1f, 1f, 1f, 1f, 1f, 1f, 1f),
                            craterOffsets = emptyList(), swayAmplitude = 0f, swayFrequency = 0f,
                            hp = 1f, maxHp = 1f
                        )
                    )
                )
            }
            val res = engine.stepGame(0.016f)
            if (hitIndex < 2) {
                assertFalse(res.justEnded)
                assertEquals(2 - hitIndex, engine.world.lives)
            } else {
                assertTrue(res.justEnded)
                assertEquals(0, engine.world.lives)
                assertEquals(GamePhase.GAME_OVER, engine.world.phase)
                assertTrue(engine.world.shipDestroyed)
                assertTrue(sounds.contains(SoundEffect.EXPLOSION))
            }
        }
    }

    @Test
    fun `pause freezes survival timer and score while resume continues`() {
        val engine = CosmicGameEngine(random = Random(42))
        engine.startNewGame()

        repeat(40) { engine.stepGame(0.016f) }
        val timeBeforePause = engine.world.survivalTimeSec
        val scoreBeforePause = engine.world.score

        engine.pauseGame()
        assertEquals(GamePhase.PAUSED, engine.world.phase)

        repeat(60) { engine.stepGame(0.016f) }
        assertEquals(timeBeforePause, engine.world.survivalTimeSec, 0.0001f)
        assertEquals(scoreBeforePause, engine.world.score)

        engine.resumeGame()
        assertEquals(GamePhase.PLAYING, engine.world.phase)
        repeat(20) { engine.stepGame(0.016f) }
        assertTrue(engine.world.survivalTimeSec > timeBeforePause)
    }

    @Test
    fun `daily missions rotate per day epoch and achievements evaluate all 9 criteria`() {
        val day0 = MissionCatalog.dailyMissionsForEpoch(100L)
        val day1 = MissionCatalog.dailyMissionsForEpoch(101L)
        assertEquals(3, day0.size)
        assertEquals(3, day1.size)
        assertNotEquals(day0.map { it.id }, day1.map { it.id })

        val fullRecords = CosmicRecords(
            totalMissionsPlayed = 5,
            totalAsteroidsDestroyed = 60,
            totalStarsLifetime = 120,
            totalSurvivalMs = 310_000L,
            untouchableCleared = true,
            totalBossesDefeated = 2,
            weaponLevels = mapOf(WeaponType.BASIC_LASER to 3),
            totalCoinsEarned = 1200,
            campaignCompleted = true
        )
        AchievementId.entries.forEach { ach ->
            assertTrue(
                "Expected achievement ${ach.name} to be met",
                fullRecords.achievementProgress(ach) >= ach.target
            )
        }
    }

    @Test
    fun `viewModel handles campaign launch, weapon upgrades, shake toggle, and prevents duplicate reward claims`() = runTest {
        val today = System.currentTimeMillis() / 86_400_000L
        val todaysFirstMissionId = MissionCatalog.dailyMissionsForEpoch(today).first().id
        val stateFlow = MutableStateFlow(
            CosmicRecords(
                highScore = 100,
                coins = 600,
                totalMissionsPlayed = 2,
                totalAsteroidsDestroyed = 40,
                dailyDayEpoch = today,
                dailyAsteroids = 30,
                dailyStars = 20,
                dailyBestScore = 400,
                dailyBosses = 2,
                dailyMatches = 4,
                dailyCoins = 100
            )
        )
        val fakeRepo = object : RecordsRepository {
            override val recordsFlow: Flow<CosmicRecords> = stateFlow
            override suspend fun recordMissionResult(
                score: Int,
                starsCollected: Int,
                survivalMs: Long,
                coinsEarned: Int,
                asteroidsDestroyed: Int,
                bossesDefeated: Int,
                campaignLevelReached: Int,
                currentDayEpoch: Long,
                maxComboMultiplier: Int
            ): Boolean {
                val isNew = score > stateFlow.value.highScore
                stateFlow.value = stateFlow.value.copy(
                    highScore = maxOf(stateFlow.value.highScore, score),
                    coins = stateFlow.value.coins + coinsEarned
                )
                return isNew
            }

            override suspend fun recordCampaignVictory(
                levelNumber: Int,
                starsEarned: Int,
                baseRewardCoins: Int,
                damageTaken: Int,
                score: Int,
                starsCollected: Int,
                survivalMs: Long,
                coinsEarnedInRun: Int,
                asteroidsDestroyed: Int,
                bossesDefeated: Int,
                maxComboMultiplier: Int,
                currentDayEpoch: Long
            ): CampaignClearResult {
                val cur = stateFlow.value
                val isFirst = (cur.campaignStars[levelNumber] ?: 0) == 0
                val bonus = if (isFirst) baseRewardCoins else (baseRewardCoins / 3).coerceAtLeast(10)
                val updatedStars = cur.campaignStars.toMutableMap().apply {
                    put(levelNumber, maxOf(this[levelNumber] ?: 0, starsEarned))
                }
                stateFlow.value = cur.copy(
                    coins = cur.coins + coinsEarnedInRun + bonus,
                    highestUnlockedCampaignLevel = maxOf(cur.highestUnlockedCampaignLevel, (levelNumber + 1).coerceAtMost(10)),
                    campaignStars = updatedStars
                )
                return CampaignClearResult(bonus, isFirst, score > cur.highScore)
            }

            override suspend fun setMusicEnabled(enabled: Boolean) {
                stateFlow.value = stateFlow.value.copy(musicEnabled = enabled)
            }

            override suspend fun setSfxEnabled(enabled: Boolean) {
                stateFlow.value = stateFlow.value.copy(sfxEnabled = enabled)
            }

            override suspend fun setAutoShootEnabled(enabled: Boolean) {
                stateFlow.value = stateFlow.value.copy(autoShootEnabled = enabled)
            }

            override suspend fun setScreenShakeEnabled(enabled: Boolean) {
                stateFlow.value = stateFlow.value.copy(screenShakeEnabled = enabled)
            }

            override suspend fun unlockShip(shipId: ShipId, priceCoins: Int): Boolean {
                val cur = stateFlow.value
                if (cur.coins < priceCoins) return false
                stateFlow.value = cur.copy(
                    coins = cur.coins - priceCoins,
                    unlockedShipIds = cur.unlockedShipIds + shipId,
                    selectedShipId = shipId
                )
                return true
            }

            override suspend fun selectShip(shipId: ShipId) {
                stateFlow.value = stateFlow.value.copy(selectedShipId = shipId)
            }

            override suspend fun unlockSkin(skin: ShipSkin): Boolean {
                val cur = stateFlow.value
                if (cur.coins < skin.priceCoins) return false
                stateFlow.value = cur.copy(
                    coins = cur.coins - skin.priceCoins,
                    unlockedSkins = cur.unlockedSkins + skin,
                    selectedSkin = skin
                )
                return true
            }

            override suspend fun selectSkin(skin: ShipSkin) {
                stateFlow.value = stateFlow.value.copy(selectedSkin = skin)
            }

            override suspend fun unlockTrail(trail: EngineTrail): Boolean {
                val cur = stateFlow.value
                if (cur.coins < trail.priceCoins) return false
                stateFlow.value = cur.copy(
                    coins = cur.coins - trail.priceCoins,
                    unlockedTrails = cur.unlockedTrails + trail,
                    selectedTrail = trail
                )
                return true
            }

            override suspend fun selectTrail(trail: EngineTrail) {
                stateFlow.value = stateFlow.value.copy(selectedTrail = trail)
            }

            override suspend fun unlockOrUpgradeWeapon(weapon: WeaponType): Boolean {
                val cur = stateFlow.value
                val lv = cur.weaponLevels[weapon] ?: 0
                val cost = if (lv == 0) weapon.unlockPrice else weapon.upgradeCostForNextLevel(lv)
                if (cost == null || cur.coins < cost) return false
                val updated = cur.weaponLevels.toMutableMap().apply { put(weapon, lv + 1) }
                stateFlow.value = cur.copy(
                    coins = cur.coins - cost,
                    weaponLevels = updated,
                    equippedWeapon = weapon
                )
                return true
            }

            override suspend fun selectWeapon(weapon: WeaponType) {
                stateFlow.value = stateFlow.value.copy(equippedWeapon = weapon)
            }

            override suspend fun claimDailyMission(missionId: String, currentDayEpoch: Long): Int {
                val cur = stateFlow.value
                if (missionId in cur.claimedDailyMissionIds) return 0
                val spec = MissionCatalog.byId(missionId) ?: return 0
                stateFlow.value = cur.copy(
                    coins = cur.coins + spec.rewardCoins,
                    claimedDailyMissionIds = cur.claimedDailyMissionIds + missionId
                )
                return spec.rewardCoins
            }

            override suspend fun claimAchievement(achievement: AchievementId): Int {
                val cur = stateFlow.value
                if (achievement in cur.claimedAchievements) return 0
                stateFlow.value = cur.copy(
                    coins = cur.coins + achievement.rewardCoins,
                    claimedAchievements = cur.claimedAchievements + achievement
                )
                return achievement.rewardCoins
            }

            override suspend fun resetRecords() {
                stateFlow.value = stateFlow.value.copy(highScore = 0)
            }
        }
        var isEngineOn = false
        val fakeAudio = object : AudioController {
            override fun setMusicEnabled(enabled: Boolean) {}
            override fun setSfxEnabled(enabled: Boolean) {}
            override fun setEngineActive(active: Boolean) { isEngineOn = active }
            override fun setAppForeground(inForeground: Boolean) {}
            override fun playSfx(effect: SoundEffect) {}
            override fun release() {}
        }

        val vm = CosmicViewModel(fakeRepo, fakeAudio)
        advanceUntilIdle()

        // Unlock Double Laser (180 C) and upgrade to Lv.2 (180 C)
        vm.unlockOrUpgradeWeapon(WeaponType.DOUBLE_LASER)
        advanceUntilIdle()
        assertEquals(1, stateFlow.value.weaponLevels[WeaponType.DOUBLE_LASER])
        assertEquals(WeaponType.DOUBLE_LASER, stateFlow.value.equippedWeapon)

        vm.unlockOrUpgradeWeapon(WeaponType.DOUBLE_LASER)
        advanceUntilIdle()
        assertEquals(2, stateFlow.value.weaponLevels[WeaponType.DOUBLE_LASER])
        assertEquals(240, stateFlow.value.coins)

        // Unlock Neon Cobalt skin (150 C)
        vm.unlockSkin(ShipSkin.NEON_COBALT)
        advanceUntilIdle()
        assertEquals(ShipSkin.NEON_COBALT, stateFlow.value.selectedSkin)
        assertEquals(90, stateFlow.value.coins)

        // Screen shake toggle persists
        vm.setScreenShakeEnabled(false)
        advanceUntilIdle()
        assertFalse(stateFlow.value.screenShakeEnabled)

        // Claim daily mission & achievement once, verify duplicate claims are rejected
        val expectedMissionReward = MissionCatalog.byId(todaysFirstMissionId)!!.rewardCoins
        vm.claimDailyMission(todaysFirstMissionId)
        advanceUntilIdle()
        assertEquals(90 + expectedMissionReward, stateFlow.value.coins)
        assertNotNull(vm.rewardCelebration.value)

        vm.claimDailyMission(todaysFirstMissionId)
        advanceUntilIdle()
        assertEquals(90 + expectedMissionReward, stateFlow.value.coins) // No duplicate coins!

        vm.claimAchievement(AchievementId.FIRST_FLIGHT)
        advanceUntilIdle()
        assertEquals(90 + expectedMissionReward + AchievementId.FIRST_FLIGHT.rewardCoins, stateFlow.value.coins)

        vm.claimAchievement(AchievementId.FIRST_FLIGHT)
        advanceUntilIdle()
        assertEquals(90 + expectedMissionReward + AchievementId.FIRST_FLIGHT.rewardCoins, stateFlow.value.coins)

        // Launching Campaign Level 1 preserves Lv.2 Double Laser & Skin
        vm.startCampaignLevel(1)
        assertEquals(ScreenRoute.GAMEPLAY, vm.currentScreen.value)
        assertEquals(GameMode.CAMPAIGN, vm.worldState.value.gameMode)
        assertEquals(1, vm.worldState.value.activeCampaignLevel?.levelNumber)
        assertTrue(isEngineOn)
        assertEquals(WeaponType.DOUBLE_LASER, vm.worldState.value.activeWeaponType)
        assertEquals(2, vm.worldState.value.activeWeaponLevel)
        assertEquals(ShipSkin.NEON_COBALT, vm.worldState.value.selectedSkin)
    }
}
