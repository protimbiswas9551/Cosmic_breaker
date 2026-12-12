package com.example

import com.example.audio.AudioController
import com.example.audio.SoundEffect
import com.example.data.CosmicRecords
import com.example.data.RecordsRepository
import com.example.game.ActivePowerUps
import com.example.game.Asteroid
import com.example.game.AsteroidKind
import com.example.game.Collectible
import com.example.game.CollectibleKind
import com.example.game.CosmicGameEngine
import com.example.game.CosmicViewModel
import com.example.game.GamePhase
import com.example.game.PowerUpItem
import com.example.game.PowerUpKind
import com.example.game.ScreenRoute
import com.example.game.ShipCatalog
import com.example.game.ShipId
import com.example.game.WeaponUpgradeItem
import com.example.game.WeaponUpgradeKind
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
    fun `laser shooting spawns bolts for standard, double, spread, and energy blast modes`() {
        val sounds = mutableListOf<SoundEffect>()
        val engine = CosmicGameEngine(random = Random(42), onSoundEffect = { sounds.add(it) })
        engine.startNewGame()

        assertTrue(engine.fireLaserOnce())
        assertEquals(1, engine.world.lasers.size)
        assertTrue(sounds.contains(SoundEffect.LASER_SHOOT))

        // Double laser spawns 2 bolts
        engine.injectForTest { state ->
            state.copy(
                lasers = emptyList(),
                activePowerUps = ActivePowerUps(
                    activeWeapon = WeaponUpgradeKind.DOUBLE_LASER,
                    weaponRemainingSec = 10f
                )
            )
        }
        repeat(20) { engine.stepGame(0.02f) } // clear cooldown
        assertTrue(engine.fireLaserOnce())
        assertEquals(2, engine.world.lasers.size)

        // Spread shot spawns 3 bolts
        engine.injectForTest { state ->
            state.copy(
                lasers = emptyList(),
                activePowerUps = ActivePowerUps(
                    activeWeapon = WeaponUpgradeKind.SPREAD_SHOT,
                    weaponRemainingSec = 9f
                )
            )
        }
        repeat(20) { engine.stepGame(0.02f) }
        assertTrue(engine.fireLaserOnce())
        assertEquals(3, engine.world.lasers.size)

        // Energy blast spawns 1 heavy blast
        engine.injectForTest { state ->
            state.copy(
                lasers = emptyList(),
                activePowerUps = ActivePowerUps(
                    activeWeapon = WeaponUpgradeKind.ENERGY_BLAST,
                    weaponRemainingSec = 8f
                )
            )
        }
        repeat(25) { engine.stepGame(0.02f) }
        assertTrue(engine.fireLaserOnce())
        assertEquals(1, engine.world.lasers.size)
        assertTrue(engine.world.lasers.first().isEnergyBlast)
        assertTrue(sounds.contains(SoundEffect.ENERGY_BLAST_SHOOT))
    }

    @Test
    fun `lasers destroy small asteroid in 1 hit and damage large asteroid across multiple hits`() {
        val sounds = mutableListOf<SoundEffect>()
        val engine = CosmicGameEngine(random = Random(42), onSoundEffect = { sounds.add(it) })
        engine.startNewGame()

        // Small asteroid at hp=1 destroyed by 1 laser hit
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
        assertTrue(engine.world.asteroids.isEmpty())
        assertEquals(1, engine.world.asteroidsDestroyed)
        assertTrue(engine.world.score >= 15)
        assertTrue(sounds.contains(SoundEffect.ASTEROID_DESTROY))

        // Large asteroid at hp=5 survives 1 hit with reduced HP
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
                        kind = WeaponUpgradeKind.SPREAD_SHOT,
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
        assertEquals(WeaponUpgradeKind.SPREAD_SHOT, engine.world.activePowerUps.activeWeapon)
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
    fun `viewModel handles navigation, ship unlock, auto-shoot toggle, and persistence`() = runTest {
        val stateFlow = MutableStateFlow(CosmicRecords(highScore = 100, coins = 300))
        val fakeRepo = object : RecordsRepository {
            override val recordsFlow: Flow<CosmicRecords> = stateFlow
            override suspend fun recordMissionResult(score: Int, starsCollected: Int, survivalMs: Long, coinsEarned: Int): Boolean {
                val isNew = score > stateFlow.value.highScore
                stateFlow.value = stateFlow.value.copy(
                    highScore = maxOf(stateFlow.value.highScore, score),
                    coins = stateFlow.value.coins + coinsEarned
                )
                return isNew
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
            override suspend fun resetRecords() {
                stateFlow.value = stateFlow.value.copy(highScore = 0)
            }
        }
        var engineActive = false
        val fakeAudio = object : AudioController {
            override fun setMusicEnabled(enabled: Boolean) {}
            override fun setSfxEnabled(enabled: Boolean) {}
            override fun setEngineActive(active: Boolean) { engineActive = active }
            override fun setAppForeground(inForeground: Boolean) {}
            override fun playSfx(effect: SoundEffect) {}
            override fun release() {}
        }

        val vm = CosmicViewModel(fakeRepo, fakeAudio)
        advanceUntilIdle()

        vm.navigateTo(ScreenRoute.SPACESHIP_HANGAR)
        assertEquals(ScreenRoute.SPACESHIP_HANGAR, vm.currentScreen.value)

        // Unlock Phantom (250 coins) with 300 coins available
        vm.unlockShip(ShipCatalog.byId(ShipId.PHANTOM))
        advanceUntilIdle()
        assertEquals(50, stateFlow.value.coins)
        assertTrue(ShipId.PHANTOM in stateFlow.value.unlockedShipIds)
        assertEquals(ShipId.PHANTOM, stateFlow.value.selectedShipId)

        // Toggle Auto-Shoot
        vm.setAutoShootEnabled(true)
        advanceUntilIdle()
        assertTrue(stateFlow.value.autoShootEnabled)

        vm.startMission()
        assertEquals(ScreenRoute.GAMEPLAY, vm.currentScreen.value)
        assertTrue(engineActive)
        assertEquals(ShipId.PHANTOM, vm.worldState.value.selectedShip.id)
        assertEquals(2, vm.worldState.value.maxLives)

        vm.triggerShootTap()
        assertEquals(1, vm.worldState.value.lasers.size)
    }
}
